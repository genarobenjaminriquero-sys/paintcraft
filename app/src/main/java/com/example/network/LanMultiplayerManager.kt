package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Base64
import android.util.Log
import com.example.engine.ChunkData
import com.example.engine.GameSimulation
import com.example.model.CustomAsset
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.RemotePlayerState
import com.example.model.ScriptProgram
import com.example.model.WorldType
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

data class DiscoveredLanWorld(
    val serviceName: String,
    val hostAddress: String,
    val port: Int,
    val displayTitle: String
)

@JsonClass(generateAdapter = true)
data class LanPacket(
    val type: String, // WORLD_INIT, CHUNK, BLOCK, PLAYER, ASSET, SCRIPT, CHAT
    val senderId: String = "",
    val senderName: String = "",
    val worldName: String = "",
    val seed: Long = 0L,
    val worldType: String = "",
    val gameMode: String = "",
    val difficulty: String = "",
    val cx: Int = 0,
    val cz: Int = 0,
    val bx: Int = 0,
    val by: Int = 0,
    val bz: Int = 0,
    val blockId: Int = 0,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val yaw: Float = 0f,
    val pitch: Float = 0f,
    val colorArgb: Int = 0xFF2563EB.toInt(),
    val skinHeadColor: Int = 0xFFFFFFFF.toInt(),
    val skinEyeColor: Int = 0xFF111827.toInt(),
    val payload: String = ""
)

class LanMultiplayerManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val nsdManager: NsdManager? = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val packetAdapter = moshi.adapter(LanPacket::class.java)
    private val assetAdapter = moshi.adapter(CustomAsset::class.java)
    private val scriptAdapter = moshi.adapter(ScriptProgram::class.java)

    val localPlayerId: String = UUID.randomUUID().toString().take(8)
    private var localPlayerName: String = "Painter"
    private val localColorArgb: Int = listOf(0xFF2563EB, 0xFF16A34A, 0xFFEA580C, 0xFF7C3AED, 0xFFEC4899).random().toInt()
    @Volatile private var localSkinHeadColor: Int = 0xFFFFFFFF.toInt()
    @Volatile private var localSkinEyeColor: Int = 0xFF111827.toInt()

    fun updateSkinColors(skinPixels: List<Int>) {
        if (skinPixels.size == 256) {
            localSkinHeadColor = skinPixels[0]
            localSkinEyeColor = skinPixels[6 * 16 + 4]
        }
    }

    private val _discoveredHosts = MutableStateFlow<List<DiscoveredLanWorld>>(emptyList())
    val discoveredHosts: StateFlow<List<DiscoveredLanWorld>> = _discoveredHosts.asStateFlow()

    private val _statusMessage = MutableStateFlow<String>("Ready for local Wi-Fi LAN")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _isHosting = MutableStateFlow(false)
    val isHosting: StateFlow<Boolean> = _isHosting.asStateFlow()

    private val _isConnectedClient = MutableStateFlow(false)
    val isConnectedClient: StateFlow<Boolean> = _isConnectedClient.asStateFlow()

    private val _connectedPeerCount = MutableStateFlow(0)
    val connectedPeerCount: StateFlow<Int> = _connectedPeerCount.asStateFlow()

    private val _chatFeed = MutableStateFlow<List<String>>(emptyList())
    val chatFeed: StateFlow<List<String>> = _chatFeed.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null
    private val peerWriters = CopyOnWriteArrayList<BufferedWriter>()
    private var hostJob: Job? = null
    private var syncJob: Job? = null

    private var regListener: NsdManager.RegistrationListener? = null
    private var discListener: NsdManager.DiscoveryListener? = null
    private var ownServiceName: String? = null

    private var boundSim: GameSimulation? = null
    var onRemoteCustomAssetReceived: ((CustomAsset) -> Unit)? = null
    var onRemoteScriptReceived: ((ScriptProgram) -> Unit)? = null

    fun startDiscovery() {
        stopDiscovery()
        _discoveredHosts.value = emptyList()
        _statusMessage.value = "Scanning local Wi-Fi for PaintCraft worlds..."
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("paintcraft")) return
                if (serviceInfo.serviceName == ownServiceName) return
                try {
                    nsdManager?.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val host = resolved.host?.hostAddress ?: return
                            val item = DiscoveredLanWorld(
                                serviceName = resolved.serviceName,
                                hostAddress = host,
                                port = resolved.port,
                                displayTitle = resolved.serviceName.removePrefix("PaintCraft-")
                            )
                            val updated = _discoveredHosts.value.filterNot { it.serviceName == item.serviceName } + item
                            _discoveredHosts.value = updated
                        }
                    })
                } catch (t: Throwable) {
                    Log.w(TAG, "Resolve error", t)
                }
            }
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                _discoveredHosts.value = _discoveredHosts.value.filterNot { it.serviceName == serviceInfo.serviceName }
            }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _statusMessage.value = "Wi-Fi discovery unavailable ($errorCode). You can still join via IP."
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discListener = listener
        runCatching {
            nsdManager?.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            _statusMessage.value = "Wi-Fi NSD unavailable; manual IP join ready."
        }
    }

    fun stopDiscovery() {
        discListener?.let { l -> runCatching { nsdManager?.stopServiceDiscovery(l) } }
        discListener = null
    }

    fun startHosting(
        sim: GameSimulation,
        playerName: String,
        sharedAssets: List<CustomAsset>,
        sharedScripts: List<ScriptProgram>,
        skinPixels: List<Int> = emptyList()
    ) {
        stopAll()
        localPlayerName = playerName
        updateSkinColors(skinPixels)
        boundSim = sim
        sim.onBlockChangedListener = { wx, wy, wz, blockId ->
            broadcastPacket(
                LanPacket(
                    type = "BLOCK",
                    senderId = localPlayerId,
                    bx = wx, by = wy, bz = wz, blockId = blockId
                )
            )
        }

        hostJob = scope.launch(Dispatchers.IO) {
            try {
                val srv = ServerSocket(0)
                serverSocket = srv
                val port = srv.localPort
                _isHosting.value = true
                _statusMessage.value = "Hosting '${sim.worldName}' on Wi-Fi port $port"
                registerNsdService("${sim.worldName}-$localPlayerId", port)
                startPositionSyncLoop(sim)

                while (isActive && !srv.isClosed) {
                    val sock = srv.accept()
                    val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                    peerWriters.add(writer)
                    _connectedPeerCount.value = peerWriters.size

                    // Send world metadata + modified chunks + custom assets + scripts
                    sendLine(
                        writer,
                        packetAdapter.toJson(
                            LanPacket(
                                type = "WORLD_INIT",
                                senderId = localPlayerId,
                                senderName = localPlayerName,
                                worldName = sim.worldName,
                                seed = sim.seed,
                                worldType = sim.worldType.name,
                                gameMode = sim.gameMode.name,
                                difficulty = sim.difficulty.name,
                                x = sim.playerX, y = sim.playerY, z = sim.playerZ
                            )
                        )
                    )
                    for ((coord, chunk) in sim.chunks) {
                        if (chunk.isModifiedByPlayer) {
                            val b64 = Base64.encodeToString(chunk.toCompressedBytes(), Base64.NO_WRAP)
                            sendLine(writer, packetAdapter.toJson(LanPacket(type = "CHUNK", cx = coord.cx, cz = coord.cz, payload = b64)))
                        }
                    }
                    for (asset in sharedAssets) {
                        sendLine(writer, packetAdapter.toJson(LanPacket(type = "ASSET", payload = assetAdapter.toJson(asset))))
                    }
                    for (script in sharedScripts) {
                        sendLine(writer, packetAdapter.toJson(LanPacket(type = "SCRIPT", payload = scriptAdapter.toJson(script))))
                    }

                    launch(Dispatchers.IO) {
                        readPeerLoop(sock, writer, isHost = true)
                    }
                }
            } catch (t: Throwable) {
                if (_isHosting.value) {
                    _statusMessage.value = "LAN Host stopped: ${t.message}"
                }
            }
        }
    }

    fun joinWorld(
        hostIp: String,
        port: Int,
        playerName: String,
        localAssets: List<CustomAsset>,
        localScripts: List<ScriptProgram>,
        skinPixels: List<Int> = emptyList(),
        onWorldInitialized: (GameSimulation) -> Unit
    ) {
        stopAll()
        localPlayerName = playerName
        updateSkinColors(skinPixels)
        _statusMessage.value = "Connecting to $hostIp:$port..."

        hostJob = scope.launch(Dispatchers.IO) {
            try {
                val sock = Socket(InetAddress.getByName(hostIp), port)
                clientSocket = sock
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream()))
                clientWriter = writer
                _isConnectedClient.value = true
                _statusMessage.value = "Connected to LAN World at $hostIp:$port"

                // Share our custom assets & scripts with the host too!
                for (asset in localAssets) {
                    sendLine(writer, packetAdapter.toJson(LanPacket(type = "ASSET", senderId = localPlayerId, payload = assetAdapter.toJson(asset))))
                }
                for (script in localScripts) {
                    sendLine(writer, packetAdapter.toJson(LanPacket(type = "SCRIPT", senderId = localPlayerId, payload = scriptAdapter.toJson(script))))
                }

                readPeerLoop(sock, writer, isHost = false, onWorldInitialized = onWorldInitialized)
            } catch (t: Throwable) {
                _statusMessage.value = "Could not connect: ${t.message}"
                _isConnectedClient.value = false
            }
        }
    }

    fun shareCustomAsset(asset: CustomAsset) {
        val json = assetAdapter.toJson(asset)
        val pkt = LanPacket(type = "ASSET", senderId = localPlayerId, senderName = localPlayerName, payload = json)
        sendPacket(pkt)
    }

    fun shareScript(script: ScriptProgram) {
        val json = scriptAdapter.toJson(script)
        val pkt = LanPacket(type = "SCRIPT", senderId = localPlayerId, senderName = localPlayerName, payload = json)
        sendPacket(pkt)
    }

    fun sendChat(msg: String) {
        val pkt = LanPacket(type = "CHAT", senderId = localPlayerId, senderName = localPlayerName, payload = msg)
        appendChat("$localPlayerName: $msg")
        sendPacket(pkt)
    }

    private suspend fun readPeerLoop(
        sock: Socket,
        writer: BufferedWriter,
        isHost: Boolean,
        onWorldInitialized: ((GameSimulation) -> Unit)? = null
    ) {
        try {
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            while (true) {
                val line = reader.readLine() ?: break
                val pkt = runCatching { packetAdapter.fromJson(line) }.getOrNull() ?: continue
                if (pkt.senderId == localPlayerId) continue

                if (isHost) {
                    // Relay to all other clients
                    for (pw in peerWriters) {
                        if (pw !== writer) sendLine(pw, line)
                    }
                }

                when (pkt.type) {
                    "WORLD_INIT" -> {
                        val sim = GameSimulation(
                            worldId = "lan_${pkt.seed}",
                            worldName = "${pkt.worldName} (LAN)",
                            seed = pkt.seed,
                            worldType = runCatching { WorldType.valueOf(pkt.worldType) }.getOrDefault(WorldType.NORMAL),
                            initialGameMode = runCatching { GameMode.valueOf(pkt.gameMode) }.getOrDefault(GameMode.SURVIVAL),
                            initialDifficulty = runCatching { Difficulty.valueOf(pkt.difficulty) }.getOrDefault(Difficulty.NORMAL)
                        )
                        sim.initializeSpawn()
                        sim.playerX = pkt.x + 2f
                        sim.playerY = pkt.y
                        sim.playerZ = pkt.z + 2f
                        sim.onBlockChangedListener = { wx, wy, wz, blockId ->
                            sendPacket(LanPacket(type = "BLOCK", senderId = localPlayerId, bx = wx, by = wy, bz = wz, blockId = blockId))
                        }
                        boundSim = sim
                        startPositionSyncLoop(sim)
                        onWorldInitialized?.invoke(sim)
                    }
                    "CHUNK" -> {
                        val sim = boundSim ?: continue
                        val bytes = Base64.decode(pkt.payload, Base64.NO_WRAP)
                        val chunk = ChunkData.fromCompressedBytes(pkt.cx, pkt.cz, bytes)
                        sim.chunks[com.example.engine.ChunkCoord(pkt.cx, pkt.cz)] = chunk
                    }
                    "BLOCK" -> {
                        boundSim?.setBlock(pkt.bx, pkt.by, pkt.bz, pkt.blockId, byPlayer = true, fromNetwork = true)
                    }
                    "PLAYER" -> {
                        boundSim?.upsertRemotePlayer(
                            RemotePlayerState(
                                id = pkt.senderId,
                                name = pkt.senderName,
                                x = pkt.x, y = pkt.y, z = pkt.z,
                                yaw = pkt.yaw, pitch = pkt.pitch,
                                colorArgb = pkt.colorArgb,
                                skinHeadColor = pkt.skinHeadColor,
                                skinEyeColor = pkt.skinEyeColor
                            )
                        )
                    }
                    "ASSET" -> {
                        runCatching { assetAdapter.fromJson(pkt.payload) }.getOrNull()?.let { asset ->
                            onRemoteCustomAssetReceived?.invoke(asset)
                            boundSim?.postBanner("${pkt.senderName} shared custom ${asset.kind.label}: ${asset.name}!")
                        }
                    }
                    "SCRIPT" -> {
                        runCatching { scriptAdapter.fromJson(pkt.payload) }.getOrNull()?.let { script ->
                            onRemoteScriptReceived?.invoke(script)
                            boundSim?.postBanner("${pkt.senderName} shared Scratch script: ${script.name}!")
                        }
                    }
                    "CHAT" -> {
                        appendChat("${pkt.senderName}: ${pkt.payload}")
                        boundSim?.postBanner("${pkt.senderName}: ${pkt.payload}")
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            peerWriters.remove(writer)
            _connectedPeerCount.value = peerWriters.size
            runCatching { sock.close() }
        }
    }

    private fun startPositionSyncLoop(sim: GameSimulation) {
        syncJob?.cancel()
        syncJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(90L)
                sim.pruneStaleRemotePlayers()
                sendPacket(
                    LanPacket(
                        type = "PLAYER",
                        senderId = localPlayerId,
                        senderName = localPlayerName,
                        x = sim.playerX, y = sim.playerY, z = sim.playerZ,
                        yaw = sim.playerYaw, pitch = sim.playerPitch,
                        colorArgb = localColorArgb,
                        skinHeadColor = localSkinHeadColor,
                        skinEyeColor = localSkinEyeColor
                    )
                )
            }
        }
    }

    private fun sendPacket(pkt: LanPacket) {
        val json = packetAdapter.toJson(pkt)
        scope.launch(Dispatchers.IO) {
            if (_isHosting.value) {
                broadcastJson(json)
            } else {
                clientWriter?.let { sendLine(it, json) }
            }
        }
    }

    private fun broadcastPacket(pkt: LanPacket) {
        val json = packetAdapter.toJson(pkt)
        scope.launch(Dispatchers.IO) {
            if (_isHosting.value) broadcastJson(json)
            else clientWriter?.let { sendLine(it, json) }
        }
    }

    private fun broadcastJson(json: String) {
        for (pw in peerWriters) sendLine(pw, json)
    }

    private fun sendLine(writer: BufferedWriter, line: String) {
        runCatching {
            synchronized(writer) {
                writer.write(line)
                writer.newLine()
                writer.flush()
            }
        }
    }

    private fun appendChat(line: String) {
        _chatFeed.value = (_chatFeed.value + line).takeLast(30)
    }

    private fun registerNsdService(name: String, port: Int) {
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = "PaintCraft-$name"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {
                ownServiceName = nsdServiceInfo.serviceName
            }
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(arg0: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        regListener = listener
        runCatching { nsdManager?.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    fun stopAll() {
        syncJob?.cancel()
        hostJob?.cancel()
        regListener?.let { l -> runCatching { nsdManager?.unregisterService(l) } }
        regListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { clientSocket?.close() }
        clientSocket = null
        clientWriter = null
        peerWriters.clear()
        _isHosting.value = false
        _isConnectedClient.value = false
        _connectedPeerCount.value = 0
        boundSim?.onBlockChangedListener = null
        boundSim = null
    }

    companion object {
        private const val TAG = "LanMultiplayer"
        const val SERVICE_TYPE = "_paintcraft._tcp."
    }
}
