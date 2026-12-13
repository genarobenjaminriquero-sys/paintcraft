package com.example

import com.example.engine.BiomeKind
import com.example.engine.ChunkData
import com.example.engine.CommandExecutor
import com.example.engine.GameSimulation
import com.example.engine.WorldGenerator
import com.example.model.ActionType
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.ConditionType
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.GameOptions
import com.example.model.InventorySlot
import com.example.model.MobKind
import com.example.model.PlayerSkinPresets
import com.example.model.ScriptActionNode
import com.example.model.ScriptProgram
import com.example.model.TriggerType
import com.example.model.WorldType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaintCraftEngineTest {

    @Test
    fun catalogMeetsBlockMineralWeaponAndArmorRequirements() {
        assertTrue("Expected at least 100 built-in blocks", BlockCatalog.builtInBlockCount() >= 100)
        assertTrue("Expected at least 22 creature types", MobKind.entries.size >= 22)
        val ores = listOf(
            BlockIds.COAL_ORE, BlockIds.COPPER_ORE, BlockIds.IRON_ORE, BlockIds.GOLD_ORE,
            BlockIds.COBALT_ORE, BlockIds.PRISMITE_ORE, BlockIds.EMBERSTONE_ORE, BlockIds.STARSTEEL_ORE
        )
        assertEquals(8, ores.size)
        ores.forEach { id -> assertTrue(BlockCatalog.get(id) != null) }

        assertTrue(BlockCatalog.get(BlockIds.STARSTEEL_AXE) != null)
        assertTrue(BlockCatalog.get(BlockIds.STARSTEEL_LONGBOW) != null)
        assertTrue(BlockCatalog.get(BlockIds.STARSTEEL_HELMET)?.armorSlot != null)
        assertTrue((BlockCatalog.get(BlockIds.STARSTEEL_CHEST)?.defensePoints ?: 0f) >= 6f)
    }

    @Test
    fun worldGeneratorsProduceExpectedTerrain() {
        val flat = WorldGenerator(123L, WorldType.FLAT).generateChunk(0, 0)
        assertEquals(BlockIds.BEDROCK, flat.get(4, 0, 4))
        assertEquals(BlockIds.SAGE_GRASS, flat.get(4, 16, 4))
        assertEquals(BlockIds.AIR, flat.get(4, 17, 4))

        val sea = WorldGenerator(123L, WorldType.INFINITE_SEA).generateChunk(5, 5)
        var foundWater = false
        for (y in 10..24) {
            if (sea.get(8, y, 8) == BlockIds.WATER) foundWater = true
        }
        assertTrue("Infinite Sea should contain ocean water", foundWater)

        val normal = WorldGenerator(4242L, WorldType.NORMAL).generateChunk(1, 1)
        var foundAltar = false
        for (y in 0 until ChunkData.SIZE_Y) {
            if (normal.get(7, y, 7) == BlockIds.BOSS_ALTAR) foundAltar = true
        }
        assertTrue("Normal world chunk (1,1) should contain Boss Sanctum altar", foundAltar)
    }

    @Test
    fun chunkCompressionRoundtripPreservesBlocks() {
        val chunk = ChunkData(2, -3)
        chunk.set(5, 20, 9, BlockIds.PRISMITE_BLOCK, markModified = true)
        chunk.set(15, 63, 15, BlockIds.TITAN_CORE_BLOCK, markModified = true)

        val bytes = chunk.toCompressedBytes()
        val restored = ChunkData.fromCompressedBytes(2, -3, bytes)
        assertEquals(BlockIds.PRISMITE_BLOCK, restored.get(5, 20, 9))
        assertEquals(BlockIds.TITAN_CORE_BLOCK, restored.get(15, 63, 15))
    }

    @Test
    fun creativeUnlimitedAndSurvivalTombAndArmorWork() {
        val creative = GameSimulation(
            worldId = "c_test",
            worldName = "CreativeTest",
            seed = 77L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.CREATIVE,
            initialDifficulty = Difficulty.NORMAL
        )
        creative.initializeSpawn()
        creative.inventory[0] = InventorySlot(BlockIds.SAKURA_PLANKS, 5)
        creative.selectedHotbarIndex = 0
        creative.creativeQuickItemId = BlockIds.SAKURA_PLANKS
        creative.consumeItem(BlockIds.SAKURA_PLANKS, 1)
        assertEquals("Creative inventory should stay unlimited", 5, creative.inventory[0].count)

        val survival = GameSimulation(
            worldId = "s_test",
            worldName = "SurvivalTest",
            seed = 88L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.SURVIVAL,
            initialDifficulty = Difficulty.NORMAL
        )
        survival.initializeSpawn()
        survival.inventory[10] = InventorySlot(BlockIds.STARSTEEL_INGOT, 7)
        survival.inventory[11] = InventorySlot(BlockIds.STARSTEEL_CHEST, 1)
        assertTrue(survival.equipArmorFromInventory(11))
        assertTrue(survival.totalDefense() >= 6f)

        survival.playerX = 12.5f
        survival.playerY = 18.0f
        survival.playerZ = 12.5f
        survival.handleSurvivalDeath()

        assertEquals(1, survival.tombsSnapshot().size)
        val tomb = survival.tombsSnapshot().first()
        assertEquals(BlockIds.GRAVESTONE, survival.getBlock(tomb.x, tomb.y, tomb.z))
        assertEquals(0, survival.countItem(BlockIds.STARSTEEL_INGOT))

        assertTrue(survival.recoverTombAt(tomb.x, tomb.y, tomb.z))
        assertEquals(7, survival.countItem(BlockIds.STARSTEEL_INGOT))
        assertEquals(BlockIds.STARSTEEL_CHEST, survival.armorSlots[1].itemId)
        assertEquals(0, survival.tombsSnapshot().size)
    }

    @Test
    fun defaultPlayerSkinIsWhiteWithTwoBlackEyes() {
        val skin = PlayerSkinPresets.defaultWhiteBlackEyes()
        assertEquals(256, skin.size)
        assertEquals(0xFFFFFFFF.toInt(), skin[0])
        assertEquals(0xFF111827.toInt(), skin[6 * 16 + 4])
        assertEquals(0xFF111827.toInt(), skin[6 * 16 + 10])

        val redWhiteEyes = PlayerSkinPresets.generateSkin(0xFFEF4444.toInt(), 0xFFFFFFFF.toInt())
        assertEquals(0xFFEF4444.toInt(), redWhiteEyes[0])
        assertEquals(0xFFFFFFFF.toInt(), redWhiteEyes[6 * 16 + 4])
    }

    @Test
    fun commandsAndScratchScriptsOperateOnSimulation() {
        val sim = GameSimulation(
            worldId = "test",
            worldName = "Test",
            seed = 77L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.CREATIVE,
            initialDifficulty = Difficulty.NORMAL
        )
        sim.initializeSpawn()
        CommandExecutor.execute("/fly", sim)
        assertTrue(sim.isFlying)

        CommandExecutor.execute("/difficulty nightmare", sim)
        assertEquals(Difficulty.NIGHTMARE, sim.difficulty)

        val script = ScriptProgram(
            id = "s1",
            name = "Reward",
            commandTag = "reward",
            trigger = TriggerType.ON_COMMAND,
            condition = ConditionType.IF_NIGHTMARE,
            actions = listOf(ScriptActionNode(ActionType.GIVE_ITEM, paramText = "Prismite Block", paramNumber = 5))
        )
        sim.activeScripts = listOf(script)
        val before = sim.countItem(BlockIds.PRISMITE_BLOCK)
        CommandExecutor.execute("/run reward", sim)
        assertEquals(before + 5, sim.countItem(BlockIds.PRISMITE_BLOCK))
    }

    @Test
    fun circuitEnginePropagatesSignalsLogicGatesAndPistons() {
        val sim = GameSimulation(
            worldId = "circuit_test",
            worldName = "CircuitTest",
            seed = 99L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.CREATIVE,
            initialDifficulty = Difficulty.NORMAL
        )
        sim.initializeSpawn()

        // Build Lever -> Wire -> Wire -> Lamp & Piston
        sim.setBlock(4, 17, 4, BlockIds.WIRE_LEVER, byPlayer = true)
        sim.setBlock(5, 17, 4, BlockIds.WIRE_CABLE, byPlayer = true)
        sim.setBlock(6, 17, 4, BlockIds.WIRE_CABLE, byPlayer = true)
        sim.setBlock(7, 17, 4, BlockIds.WIRE_LAMP, byPlayer = true)

        // Flip lever ON and tick simulation
        val msg = sim.circuitEngine.tryInteractBlock(4, 17, 4, BlockIds.WIRE_LEVER) { x, y, z, id ->
            sim.setBlock(x, y, z, id, byPlayer = true)
        }
        assertTrue(msg?.contains("ON") == true)
        repeat(6) { sim.tick(0.05f, com.example.model.GameOptions()) }

        assertEquals(BlockIds.WIRE_LEVER_ON, sim.getBlock(4, 17, 4))
        assertEquals(BlockIds.WIRE_CABLE_ON, sim.getBlock(5, 17, 4))
        assertEquals(BlockIds.WIRE_CABLE_ON, sim.getBlock(6, 17, 4))
        assertEquals(BlockIds.WIRE_LAMP_ON, sim.getBlock(7, 17, 4))
        assertTrue(sim.circuitEngine.getPowerAt(5, 17, 4) > 0)

        // Turn lever OFF -> circuit extinguishes
        sim.circuitEngine.tryInteractBlock(4, 17, 4, BlockIds.WIRE_LEVER_ON) { x, y, z, id ->
            sim.setBlock(x, y, z, id, byPlayer = true)
        }
        repeat(6) { sim.tick(0.05f, com.example.model.GameOptions()) }
        assertEquals(BlockIds.WIRE_CABLE, sim.getBlock(5, 17, 4))
        assertEquals(BlockIds.WIRE_LAMP, sim.getBlock(7, 17, 4))
    }

    @Test
    fun customBreakTimesTurnWhenMovingAndDayNightCycleWork() {
        assertTrue("Expected at least 140 built-in blocks", BlockCatalog.builtInBlockCount() >= 140)
        assertTrue("Expected 32+ creature types", MobKind.entries.size >= 32)

        val bareWireTime = BlockCatalog.estimateBreakSeconds(BlockIds.WIRE_CABLE, BlockIds.AIR)
        val bareObsidianTime = BlockCatalog.estimateBreakSeconds(BlockIds.OBSIDIAN, BlockIds.AIR)
        val starPickObsidianTime = BlockCatalog.estimateBreakSeconds(BlockIds.OBSIDIAN, BlockIds.STARSTEEL_PICKAXE)
        assertTrue("Wires should break much faster than Obsidian", bareWireTime < bareObsidianTime)
        assertTrue("Starsteel Pickaxe must speed up Obsidian mining", starPickObsidianTime < bareObsidianTime)

        val sim = GameSimulation(
            worldId = "v3_sim",
            worldName = "V3Sim",
            seed = 101L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.SURVIVAL,
            initialDifficulty = Difficulty.NORMAL
        )
        sim.initializeSpawn()
        sim.playerYaw = 0f
        sim.avatarBodyYaw = 0f
        sim.inputStrafe = 1f
        sim.inputForward = 0.2f
        val opts = com.example.model.GameOptions(turnWhenMoving = true)
        repeat(10) { sim.tick(0.05f, opts) }
        assertTrue("Moving right should rotate playerYaw/avatarBodyYaw", sim.playerYaw > 5f && sim.avatarBodyYaw > 10f)

        sim.worldTime = 0.25f // High noon
        val dayLight = sim.currentDaylightFactor()
        assertEquals("Day", sim.currentDayPhaseLabel())
        sim.worldTime = 0.75f // Midnight
        val nightLight = sim.currentDaylightFactor()
        assertEquals("Night", sim.currentDayPhaseLabel())
        assertTrue("Daylight ($dayLight) must exceed Nightlight ($nightLight)", dayLight > nightLight)
    }

    @Test
    fun survivalDeathFreezesMovementTriggersFallDamageAndRespawnsCleanly() {
        val sim = GameSimulation(
            worldId = "v4_death",
            worldName = "DeathTest",
            seed = 202L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.SURVIVAL,
            initialDifficulty = Difficulty.NORMAL
        )
        sim.initializeSpawn()
        assertFalse(sim.isPlayerDead)

        // Simulate high fall onto flat ground at y = 17
        sim.playerX = 8.5f
        sim.playerZ = 8.5f
        sim.playerY = 30.0f
        sim.isOnGround = false
        sim.isFlying = false

        val opts = GameOptions()
        repeat(45) {
            sim.tick(0.05f, opts)
        }
        assertTrue("Fall from 13 blocks should reduce health below 20 (health=${sim.health})", sim.health < 20f)

        // Fatal death freezes player and records cause
        sim.handleSurvivalDeath("Caída desde muy alto")
        assertTrue(sim.isPlayerDead)
        assertEquals(0f, sim.health, 0.01f)
        assertEquals("Caída desde muy alto", sim.lastDeathCause)

        val deadX = sim.playerX
        val deadZ = sim.playerZ
        sim.inputForward = 1f
        sim.inputStrafe = 1f
        repeat(10) { sim.tick(0.05f, opts) }
        assertEquals("Dead player must remain frozen on X", deadX, sim.playerX, 0.001f)
        assertEquals("Dead player must remain frozen on Z", deadZ, sim.playerZ, 0.001f)

        // Respawn restores vitals and unfreezes player
        sim.respawnFromDeath()
        assertFalse(sim.isPlayerDead)
        assertEquals(20f, sim.health, 0.01f)
        assertTrue(sim.hunger >= 16f)
    }

    @Test
    fun normalWorldGeneratesManyDistinctBiomesOutOf16() {
        assertTrue("Expected at least 16 biomes", BiomeKind.entries.size >= 16)
        val gen = WorldGenerator(5150L, WorldType.NORMAL)
        val seen = mutableSetOf<BiomeKind>()
        for (gx in -8..8) {
            for (gz in -8..8) {
                seen += gen.sampleBiomeAt(gx * 48, gz * 48)
            }
        }
        assertTrue("Expected at least 8 distinct biomes in normal world grid, found ${seen.size}: $seen", seen.size >= 8)
    }

    @Test
    fun airborneCritHitDealsBonusDamageAndKnockbackSafely() {
        com.example.engine.PaintSoundEngine.play(com.example.engine.PaintSoundEngine.SoundFx.JUMP)

        val sim = GameSimulation(
            worldId = "v5_crit",
            worldName = "CritTest",
            seed = 303L,
            worldType = WorldType.FLAT,
            initialGameMode = GameMode.SURVIVAL,
            initialDifficulty = Difficulty.NORMAL
        )
        sim.initializeSpawn()
        sim.spawnMobNearPlayer(MobKind.INK_SLIME, distance = 2.0f)
        val mob = sim.entitiesSnapshot().first()
        val dx = mob.x - sim.playerX
        val dz = mob.z - sim.playerZ
        sim.playerYaw = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), (-dz).toDouble())).toFloat()
        sim.playerPitch = -15f
        sim.isOnGround = false
        sim.playerVy = -2.0f
        sim.inventory[0] = InventorySlot(BlockIds.WOOD_SWORD, 1)
        sim.selectedHotbarIndex = 0

        val startHp = mob.hp
        val startX = mob.x
        val startZ = mob.z
        sim.tapBreakOrAttack()

        val swordDmg = BlockCatalog.get(BlockIds.WOOD_SWORD)!!.attackDamage
        val dealt = startHp - mob.hp
        assertTrue("Expected critical damage >= ${swordDmg * 1.4f}, got $dealt", dealt >= swordDmg * 1.4f)
        val movedDist = kotlin.math.hypot((mob.x - startX).toDouble(), (mob.z - startZ).toDouble())
        assertTrue("Expected knockback to push mob, moved=$movedDist", movedDist > 0.2)
    }
}


