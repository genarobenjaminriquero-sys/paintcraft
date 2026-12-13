package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CommunityStoreRepository
import com.example.data.OptionsStore
import com.example.data.PaintCraftDatabase
import com.example.data.PaintCraftRepository
import com.example.data.StoreItem
import com.example.data.WorldEntity
import com.example.engine.CommandExecutor
import com.example.engine.GameSimulation
import com.example.model.AssetKind
import com.example.model.BlockCatalog
import com.example.model.CraftingRecipe
import com.example.model.CustomAsset
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.GameOptions
import com.example.model.MobKind
import com.example.model.ScriptProgram
import com.example.model.WorldType
import com.example.network.DiscoveredLanWorld
import com.example.network.LanMultiplayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class PaintCraftViewModel(app: Application) : AndroidViewModel(app) {
    private val db = PaintCraftDatabase.getInstance(app)
    private val repo = PaintCraftRepository(app, db)
    private val optionsStore = OptionsStore(app)
    val storeRepo = CommunityStoreRepository(app)
    val lanManager = LanMultiplayerManager(app, viewModelScope)

    val optionsState: StateFlow<GameOptions> = optionsStore.optionsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, GameOptions())

    val worldsState: StateFlow<List<WorldEntity>> = repo.worldsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customAssetsState: StateFlow<List<CustomAsset>> = repo.customAssetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scriptsState: StateFlow<List<ScriptProgram>> = repo.scriptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val discoveredLanWorlds: StateFlow<List<DiscoveredLanWorld>> = lanManager.discoveredHosts
    val lanStatus: StateFlow<String> = lanManager.statusMessage
    val isLanHosting: StateFlow<Boolean> = lanManager.isHosting
    val isLanClient: StateFlow<Boolean> = lanManager.isConnectedClient
    val lanPeerCount: StateFlow<Int> = lanManager.connectedPeerCount
    val lanChatFeed: StateFlow<List<String>> = lanManager.chatFeed

    private val _activeSimulation = MutableStateFlow<GameSimulation?>(null)
    val activeSimulation: StateFlow<GameSimulation?> = _activeSimulation.asStateFlow()

    private val _isLoadingWorld = MutableStateFlow(false)
    val isLoadingWorld: StateFlow<Boolean> = _isLoadingWorld.asStateFlow()

    private val _commandOutput = MutableStateFlow<String>("")
    val commandOutput: StateFlow<String> = _commandOutput.asStateFlow()

    init {
        viewModelScope.launch {
            repo.syncCustomAssetsIntoEngine()
        }
        lanManager.onRemoteCustomAssetReceived = { asset ->
            viewModelScope.launch {
                repo.saveCustomAsset(asset)
                _activeSimulation.value?.let { sim ->
                    when (asset.kind) {
                        AssetKind.CREATURE -> {
                            sim.customCreatures = repo.getAllCustomAssetsOnce().filter { it.kind == AssetKind.CREATURE }
                        }
                        AssetKind.SKIN -> Unit
                        AssetKind.BLOCK, AssetKind.TOOL -> {
                            sim.giveItemToPlayer(asset.runtimeId, 1)
                        }
                    }
                }
            }
        }
        lanManager.onRemoteScriptReceived = { script ->
            viewModelScope.launch {
                repo.saveScript(script)
                _activeSimulation.value?.activeScripts = repo.getAllScriptsOnce()
            }
        }
    }

    fun updateOptions(transform: (GameOptions) -> GameOptions) {
        viewModelScope.launch {
            optionsStore.updateOptions(transform)
        }
    }

    fun savePlayerSkinPixels(pixels: List<Int>) {
        if (pixels.size != 256) return
        lanManager.updateSkinColors(pixels)
        updateOptions { it.copy(playerSkinPixels = pixels.toList()) }
    }

    fun createAndLaunchWorld(
        name: String,
        seedText: String,
        worldType: WorldType,
        gameMode: GameMode,
        difficulty: Difficulty,
        onReady: () -> Unit
    ) {
        viewModelScope.launch {
            _isLoadingWorld.value = true
            val seed = seedText.toLongOrNull() ?: seedText.hashCode().toLong().let {
                if (seedText.isBlank()) System.currentTimeMillis() else it
            }
            val meta = repo.createWorld(name, seed, worldType, gameMode, difficulty)
            val sim = repo.loadSimulation(meta.id)
            _activeSimulation.value = sim
            _isLoadingWorld.value = false
            if (sim != null) onReady()
        }
    }

    fun openSavedWorld(worldId: String, onReady: () -> Unit) {
        viewModelScope.launch {
            _isLoadingWorld.value = true
            val sim = repo.loadSimulation(worldId)
            _activeSimulation.value = sim
            _isLoadingWorld.value = false
            if (sim != null) onReady()
        }
    }

    fun saveAndExitWorld(onDone: () -> Unit) {
        viewModelScope.launch {
            val sim = _activeSimulation.value
            if (sim != null && !sim.worldId.startsWith("lan_")) {
                repo.saveSimulation(sim)
            }
            lanManager.stopAll()
            _activeSimulation.value = null
            onDone()
        }
    }

    fun saveCurrentWorldInBackground() {
        viewModelScope.launch {
            val sim = _activeSimulation.value
            if (sim != null && !sim.worldId.startsWith("lan_")) {
                repo.saveSimulation(sim)
                sim.postBanner("World saved locally!")
            }
        }
    }

    fun deleteWorld(worldId: String) {
        viewModelScope.launch { repo.deleteWorld(worldId) }
    }

    suspend fun allocateCustomRuntimeId(kind: AssetKind): Int = repo.allocateRuntimeId(kind)

    fun saveCustomAsset(asset: CustomAsset, shareToLan: Boolean = false) {
        viewModelScope.launch {
            repo.saveCustomAsset(asset)
            if (asset.kind == AssetKind.SKIN) {
                savePlayerSkinPixels(asset.pixelsArgb)
            }
            val sim = _activeSimulation.value
            if (sim != null) {
                when (asset.kind) {
                    AssetKind.CREATURE -> {
                        sim.customCreatures = repo.getAllCustomAssetsOnce().filter { it.kind == AssetKind.CREATURE }
                    }
                    AssetKind.SKIN -> {
                        sim.postBanner("Skin '${asset.name}' equiped!")
                    }
                    AssetKind.BLOCK, AssetKind.TOOL -> {
                        sim.giveItemToPlayer(asset.runtimeId, 4)
                    }
                }
            }
            if (shareToLan && (lanManager.isHosting.value || lanManager.isConnectedClient.value)) {
                lanManager.shareCustomAsset(asset)
            }
        }
    }

    suspend fun publishCustomAssetToStore(asset: CustomAsset, description: String): Result<String> {
        return storeRepo.publishAsset(
            asset = asset,
            authorName = optionsState.value.playerName,
            description = description
        )
    }

    suspend fun importStoreItemToGame(item: StoreItem): Result<String> {
        val kind = item.parsedKind()
        val rid = repo.allocateRuntimeId(kind)
        val pixels = item.pixelsAsIntList()
        val localAsset = CustomAsset(
            id = "store_${item.id}",
            runtimeId = rid,
            name = item.name,
            kind = kind,
            pixelsArgb = pixels,
            accentColorHex = item.accentColorHex,
            hardness = item.hardness.toFloat(),
            emitsLight = item.emitsLight,
            powerTier = item.powerTier.toInt(),
            attackDamage = item.attackDamage.toFloat(),
            creatureShape = item.parsedShape(),
            creatureBehavior = item.parsedBehavior(),
            maxHealth = item.maxHealth.toFloat()
        )
        repo.saveCustomAsset(localAsset)
        if (kind == AssetKind.SKIN) {
            savePlayerSkinPixels(pixels)
        }
        _activeSimulation.value?.let { sim ->
            when (kind) {
                AssetKind.CREATURE -> {
                    sim.customCreatures = repo.getAllCustomAssetsOnce().filter { it.kind == AssetKind.CREATURE }
                }
                AssetKind.SKIN -> {
                    sim.postBanner("Downloaded & equipped skin: ${item.name}")
                }
                AssetKind.BLOCK, AssetKind.TOOL -> {
                    sim.giveItemToPlayer(rid, 8)
                }
            }
        }
        storeRepo.recordDownload(item.id)
        val summary = when (kind) {
            AssetKind.SKIN -> "'${item.name}' descargado y equipado como tu skin!"
            AssetKind.CREATURE -> "'${item.name}' agregado a tus criaturas!"
            else -> "'${item.name}' agregado a Paint Studio y Mundos!"
        }
        return Result.success(summary)
    }

    fun deleteCustomAsset(id: String) {
        viewModelScope.launch { repo.deleteCustomAsset(id) }
    }

    fun spawnCustomCreatureInWorld(asset: CustomAsset) {
        val sim = _activeSimulation.value ?: return
        val baseKind = when (asset.creatureShape) {
            com.example.model.CreatureShape.QUADRUPED -> MobKind.PAINT_PUP
            com.example.model.CreatureShape.BIPED -> MobKind.CAVE_GOLEM
            com.example.model.CreatureShape.SLIME_FLOATER -> MobKind.INK_SLIME
            com.example.model.CreatureShape.SEA_SERPENT -> MobKind.REEF_SERPENT
        }
        sim.spawnMobNearPlayer(baseKind, distance = 4.5f, customAsset = asset)
        sim.postBanner("Spawned custom creature: ${asset.name}!")
    }

    fun giveCustomAssetInWorld(asset: CustomAsset) {
        val sim = _activeSimulation.value ?: return
        when (asset.kind) {
            AssetKind.CREATURE -> spawnCustomCreatureInWorld(asset)
            AssetKind.SKIN -> {
                savePlayerSkinPixels(asset.pixelsArgb)
                sim.postBanner("Equipped skin: ${asset.name}")
            }
            AssetKind.BLOCK, AssetKind.TOOL -> {
                sim.giveItemToPlayer(asset.runtimeId, 16)
                sim.postBanner("Added ${asset.name} to inventory!")
            }
        }
    }

    fun saveScript(script: ScriptProgram, shareToLan: Boolean = false) {
        viewModelScope.launch {
            repo.saveScript(script)
            _activeSimulation.value?.activeScripts = repo.getAllScriptsOnce()
            if (shareToLan && (lanManager.isHosting.value || lanManager.isConnectedClient.value)) {
                lanManager.shareScript(script)
            }
        }
    }

    fun deleteScript(id: String) {
        viewModelScope.launch {
            repo.deleteScript(id)
            _activeSimulation.value?.activeScripts = repo.getAllScriptsOnce()
        }
    }

    fun testRunScriptNow(script: ScriptProgram) {
        val sim = _activeSimulation.value ?: return
        com.example.engine.ScriptEngine.evaluateTrigger(script.trigger, listOf(script), sim, script.commandTag)
    }

    fun executeCommand(rawCmd: String) {
        val sim = _activeSimulation.value ?: return
        val out = CommandExecutor.execute(rawCmd, sim)
        _commandOutput.value = out
        if (out.isNotBlank()) sim.postBanner(out)
    }

    fun craftRecipe(recipe: CraftingRecipe): Boolean {
        val sim = _activeSimulation.value ?: return false
        if (sim.gameMode == GameMode.SURVIVAL) {
            if (recipe.requiresFurnace && !sim.nearbyFurnace) {
                sim.postBanner("Stand near a Paint Furnace to smelt this!")
                return false
            }
            for (ing in recipe.ingredients) {
                if (sim.countItem(ing.itemId) < ing.count) {
                    sim.postBanner("Missing ingredients for ${BlockCatalog.get(recipe.outputId)?.name ?: "item"}")
                    return false
                }
            }
            for (ing in recipe.ingredients) {
                sim.consumeItem(ing.itemId, ing.count)
            }
        }
        sim.giveItemToPlayer(recipe.outputId, recipe.outputCount)
        sim.postBanner("Crafted ${recipe.outputCount}x ${BlockCatalog.get(recipe.outputId)?.name ?: ""}")
        return true
    }

    fun startLanDiscovery() {
        lanManager.startDiscovery()
    }

    fun stopLanDiscovery() {
        lanManager.stopDiscovery()
    }

    fun hostCurrentWorldOnLan() {
        val sim = _activeSimulation.value ?: return
        viewModelScope.launch {
            val assets = repo.getAllCustomAssetsOnce()
            val scripts = repo.getAllScriptsOnce()
            lanManager.startHosting(
                sim = sim,
                playerName = optionsState.value.playerName,
                sharedAssets = assets,
                sharedScripts = scripts,
                skinPixels = optionsState.value.playerSkinPixels
            )
        }
    }

    fun joinLanWorld(hostIp: String, port: Int, onReady: () -> Unit) {
        viewModelScope.launch {
            val assets = repo.getAllCustomAssetsOnce()
            val scripts = repo.getAllScriptsOnce()
            lanManager.joinWorld(
                hostIp = hostIp,
                port = port,
                playerName = optionsState.value.playerName,
                localAssets = assets,
                localScripts = scripts,
                skinPixels = optionsState.value.playerSkinPixels
            ) { sim ->
                viewModelScope.launch {
                    sim.activeScripts = scripts
                    _activeSimulation.value = sim
                    onReady()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        lanManager.stopAll()
    }
}
