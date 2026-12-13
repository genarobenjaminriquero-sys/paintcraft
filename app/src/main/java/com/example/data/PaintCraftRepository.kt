package com.example.data

import android.content.Context
import com.example.engine.ChunkCoord
import com.example.engine.ChunkData
import com.example.engine.GameSimulation
import com.example.engine.PaintTextureAtlas
import com.example.model.AssetKind
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.CustomAsset
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.InventorySlot
import com.example.model.ScriptProgram
import com.example.model.TombData
import com.example.model.WorldType
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class PaintCraftRepository(
    private val context: Context,
    private val db: PaintCraftDatabase
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val assetAdapter = moshi.adapter(CustomAsset::class.java)
    private val scriptAdapter = moshi.adapter(ScriptProgram::class.java)
    private val invListType = Types.newParameterizedType(List::class.java, InventorySlot::class.java)
    private val invAdapter = moshi.adapter<List<InventorySlot>>(invListType)
    private val tombListType = Types.newParameterizedType(List::class.java, TombData::class.java)
    private val tombAdapter = moshi.adapter<List<TombData>>(tombListType)

    val worldsFlow: Flow<List<WorldEntity>> = db.worldDao().observeWorlds()

    val customAssetsFlow: Flow<List<CustomAsset>> = db.customAssetDao().observeAssets().map { rows ->
        rows.mapNotNull { row ->
            runCatching { assetAdapter.fromJson(row.jsonPayload) }.getOrNull()
        }
    }

    val scriptsFlow: Flow<List<ScriptProgram>> = db.scriptProgramDao().observeScripts().map { rows ->
        rows.mapNotNull { row ->
            runCatching { scriptAdapter.fromJson(row.jsonPayload) }.getOrNull()
        }
    }

    suspend fun syncCustomAssetsIntoEngine() = withContext(Dispatchers.IO) {
        BlockCatalog.clearCustomAssets()
        val assets = db.customAssetDao().getAllAssetsOnce().mapNotNull {
            runCatching { assetAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }
        for (asset in assets) {
            BlockCatalog.registerCustomAsset(asset)
            if (asset.kind == AssetKind.BLOCK) {
                PaintTextureAtlas.uploadCustomAssetTile(asset)
            }
        }
    }

    suspend fun allocateRuntimeId(kind: AssetKind): Int = withContext(Dispatchers.IO) {
        val existing = db.customAssetDao().getAllAssetsOnce().map { it.runtimeId }.toSet()
        val range = when (kind) {
            AssetKind.BLOCK -> BlockIds.CUSTOM_BLOCK_START..BlockIds.CUSTOM_BLOCK_END
            AssetKind.TOOL -> BlockIds.CUSTOM_TOOL_START..BlockIds.CUSTOM_TOOL_END
            AssetKind.CREATURE -> 600..699
            AssetKind.SKIN -> 700..799
        }
        range.firstOrNull { it !in existing } ?: range.first
    }

    suspend fun saveCustomAsset(asset: CustomAsset) = withContext(Dispatchers.IO) {
        val json = assetAdapter.toJson(asset)
        db.customAssetDao().upsertAsset(
            CustomAssetEntity(
                id = asset.id,
                runtimeId = asset.runtimeId,
                name = asset.name,
                kind = asset.kind.name,
                jsonPayload = json,
                createdAt = asset.createdAt
            )
        )
        BlockCatalog.registerCustomAsset(asset)
        if (asset.kind == AssetKind.BLOCK) {
            PaintTextureAtlas.uploadCustomAssetTile(asset)
        }
    }

    suspend fun deleteCustomAsset(id: String) = withContext(Dispatchers.IO) {
        db.customAssetDao().deleteAsset(id)
        syncCustomAssetsIntoEngine()
    }

    suspend fun saveScript(script: ScriptProgram) = withContext(Dispatchers.IO) {
        val json = scriptAdapter.toJson(script)
        db.scriptProgramDao().upsertScript(
            ScriptProgramEntity(
                id = script.id,
                name = script.name,
                jsonPayload = json,
                enabled = script.enabled,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteScript(id: String) = withContext(Dispatchers.IO) {
        db.scriptProgramDao().deleteScript(id)
    }

    suspend fun getAllScriptsOnce(): List<ScriptProgram> = withContext(Dispatchers.IO) {
        db.scriptProgramDao().getAllScriptsOnce().mapNotNull {
            runCatching { scriptAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }
    }

    suspend fun getAllCustomAssetsOnce(): List<CustomAsset> = withContext(Dispatchers.IO) {
        db.customAssetDao().getAllAssetsOnce().mapNotNull {
            runCatching { assetAdapter.fromJson(it.jsonPayload) }.getOrNull()
        }
    }

    suspend fun createWorld(
        name: String,
        seed: Long,
        worldType: WorldType,
        gameMode: GameMode,
        difficulty: Difficulty
    ): WorldEntity = withContext(Dispatchers.IO) {
        val entity = WorldEntity(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "Painted World" },
            seed = seed,
            worldType = worldType.name,
            gameMode = gameMode.name,
            difficulty = difficulty.name,
            playerX = 8.5f,
            playerY = 26f,
            playerZ = 8.5f,
            worldTime = 0.28f,
            health = 20f,
            hunger = 20f,
            inventoryJson = "[]",
            armorJson = "[]",
            tombsJson = "[]",
            lastPlayedAt = System.currentTimeMillis()
        )
        db.worldDao().upsertWorld(entity)
        entity
    }

    suspend fun loadSimulation(worldId: String): GameSimulation? = withContext(Dispatchers.IO) {
        val meta = db.worldDao().getWorld(worldId) ?: return@withContext null
        syncCustomAssetsIntoEngine()
        val scripts = getAllScriptsOnce()
        val assets = getAllCustomAssetsOnce()

        val sim = GameSimulation(
            worldId = meta.id,
            worldName = meta.name,
            seed = meta.seed,
            worldType = runCatching { WorldType.valueOf(meta.worldType) }.getOrDefault(WorldType.NORMAL),
            initialGameMode = runCatching { GameMode.valueOf(meta.gameMode) }.getOrDefault(GameMode.SURVIVAL),
            initialDifficulty = runCatching { Difficulty.valueOf(meta.difficulty) }.getOrDefault(Difficulty.NORMAL)
        )

        val worldDir = File(context.filesDir, "worlds/${meta.id}")
        val preloaded = HashMap<ChunkCoord, ChunkData>()
        if (worldDir.exists()) {
            worldDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("c_") && file.name.endsWith(".pc")) {
                    val parts = file.name.removePrefix("c_").removeSuffix(".pc").split("_")
                    if (parts.size == 2) {
                        val cx = parts[0].toIntOrNull()
                        val cz = parts[1].toIntOrNull()
                        if (cx != null && cz != null) {
                            runCatching {
                                ChunkData.fromCompressedBytes(cx, cz, file.readBytes())
                            }.getOrNull()?.let { preloaded[ChunkCoord(cx, cz)] = it }
                        }
                    }
                }
            }
        }

        sim.initializeSpawn(preloaded)
        if (meta.inventoryJson != "[]") {
            sim.playerX = meta.playerX
            sim.playerY = meta.playerY
            sim.playerZ = meta.playerZ
            sim.worldTime = meta.worldTime
            sim.health = meta.health
            sim.hunger = meta.hunger
            runCatching { invAdapter.fromJson(meta.inventoryJson) }.getOrNull()?.let { slots ->
                for (i in 0 until minOf(slots.size, sim.inventory.size)) {
                    sim.inventory[i] = slots[i]
                }
            }
        }
        if (meta.armorJson != "[]") {
            runCatching { invAdapter.fromJson(meta.armorJson) }.getOrNull()?.let { slots ->
                for (i in 0 until minOf(slots.size, sim.armorSlots.size)) {
                    sim.armorSlots[i] = slots[i]
                }
            }
        }
        if (meta.tombsJson != "[]") {
            runCatching { tombAdapter.fromJson(meta.tombsJson) }.getOrNull()?.let { list ->
                sim.loadTombs(list)
            }
        }
        sim.activeScripts = scripts
        sim.customCreatures = assets.filter { it.kind == AssetKind.CREATURE }
        sim
    }

    suspend fun saveSimulation(sim: GameSimulation) = withContext(Dispatchers.IO) {
        val invJson = invAdapter.toJson(sim.inventory.toList())
        val armorJson = invAdapter.toJson(sim.armorSlots.toList())
        val tombsJson = tombAdapter.toJson(sim.tombsSnapshot())
        db.worldDao().upsertWorld(
            WorldEntity(
                id = sim.worldId,
                name = sim.worldName,
                seed = sim.seed,
                worldType = sim.worldType.name,
                gameMode = sim.gameMode.name,
                difficulty = sim.difficulty.name,
                playerX = sim.playerX,
                playerY = sim.playerY,
                playerZ = sim.playerZ,
                worldTime = sim.worldTime,
                health = sim.health,
                hunger = sim.hunger,
                inventoryJson = invJson,
                armorJson = armorJson,
                tombsJson = tombsJson,
                lastPlayedAt = System.currentTimeMillis()
            )
        )

        val worldDir = File(context.filesDir, "worlds/${sim.worldId}")
        if (!worldDir.exists()) worldDir.mkdirs()

        for ((coord, chunk) in sim.chunks) {
            if (chunk.isModifiedByPlayer) {
                val f = File(worldDir, "c_${coord.cx}_${coord.cz}.pc")
                f.writeBytes(chunk.toCompressedBytes())
            }
        }
    }

    suspend fun deleteWorld(worldId: String) = withContext(Dispatchers.IO) {
        db.worldDao().deleteWorld(worldId)
        val worldDir = File(context.filesDir, "worlds/$worldId")
        if (worldDir.exists()) worldDir.deleteRecursively()
    }
}
