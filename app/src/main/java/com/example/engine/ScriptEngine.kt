package com.example.engine

import com.example.model.ActionType
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.ConditionType
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.MobKind
import com.example.model.ScriptProgram
import com.example.model.TriggerType
import kotlin.math.abs
import kotlin.random.Random

object ScriptEngine {

    fun evaluateTrigger(
        trigger: TriggerType,
        programs: List<ScriptProgram>,
        sim: GameSimulation,
        commandTag: String? = null
    ) {
        for (prog in programs) {
            if (!prog.enabled) continue
            if (prog.trigger != trigger) continue
            if (trigger == TriggerType.ON_COMMAND && !prog.commandTag.equals(commandTag ?: "", ignoreCase = true)) {
                continue
            }
            if (!checkCondition(prog.condition, sim)) continue

            // Guard cap: max 12 actions per trigger execution
            val capped = prog.actions.take(12)
            for (node in capped) {
                executeAction(node.action, node.paramText, node.paramNumber, sim)
            }
        }
    }

    private fun checkCondition(cond: ConditionType, sim: GameSimulation): Boolean {
        return when (cond) {
            ConditionType.ALWAYS -> true
            ConditionType.IF_SURVIVAL -> sim.gameMode == GameMode.SURVIVAL
            ConditionType.IF_CREATIVE -> sim.gameMode == GameMode.CREATIVE
            ConditionType.IF_NIGHTMARE -> sim.difficulty == Difficulty.NIGHTMARE
            ConditionType.IF_LOW_HEALTH -> sim.health < 10f
            ConditionType.IF_RANDOM_50 -> Random.nextBoolean()
        }
    }

    private fun executeAction(action: ActionType, paramText: String, paramNumber: Int, sim: GameSimulation) {
        when (action) {
            ActionType.SPAWN_CREATURE -> {
                val mob = MobKind.entries.firstOrNull {
                    it.name.equals(paramText.trim(), ignoreCase = true) ||
                        it.displayName.contains(paramText.trim(), ignoreCase = true)
                } ?: MobKind.PAINT_PUP
                repeat(paramNumber.coerceIn(1, 4)) {
                    sim.spawnMobNearPlayer(mob)
                }
            }
            ActionType.GIVE_ITEM -> {
                val q = paramText.trim()
                val item = BlockCatalog.allItems().firstOrNull { it.name.equals(q, ignoreCase = true) }
                    ?: BlockCatalog.allItems().firstOrNull {
                        it.name.contains(q, ignoreCase = true) || it.id.toString() == q
                    }
                val id = item?.id ?: BlockIds.PRISMITE_BLOCK
                sim.giveItemToPlayer(id, paramNumber.coerceIn(1, 64))
            }
            ActionType.HEAL_PLAYER -> {
                sim.health = (sim.health + 6f).coerceAtMost(20f)
                sim.hunger = (sim.hunger + 4f).coerceAtMost(20f)
                sim.postBanner("Script healed +6 HP!")
            }
            ActionType.LAUNCH_UP -> {
                val boost = (paramNumber.coerceIn(5, 25)).toFloat() * 0.7f
                sim.playerVy = boost
                sim.spawnParticleBurst(sim.playerX, sim.playerY, sim.playerZ, 0xFFEAB308.toInt(), 16)
            }
            ActionType.PLACE_BLOCK_ABOVE -> {
                val item = BlockCatalog.allBlocks().firstOrNull {
                    it.name.contains(paramText.trim(), ignoreCase = true)
                }
                val blockId = item?.id ?: BlockIds.WOOL_YELLOW
                sim.setBlock(
                    sim.playerX.toInt(),
                    sim.playerY.toInt() + paramNumber.coerceIn(2, 6),
                    sim.playerZ.toInt(),
                    blockId,
                    byPlayer = true
                )
            }
            ActionType.SEND_MESSAGE -> {
                val msg = paramText.ifBlank { "Script Triggered!" }
                sim.postBanner(msg)
            }
            ActionType.PARTICLE_BURST -> {
                val colors = listOf(0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFFEAB308.toInt(), 0xFFEC4899.toInt())
                sim.spawnParticleBurst(sim.playerX, sim.playerY + 1.2f, sim.playerZ, colors.random(), 24)
            }
            ActionType.TOGGLE_STORM -> {
                sim.isStormActive = !sim.isStormActive
                sim.postBanner(if (sim.isStormActive) "Script: Storm Unleashed!" else "Script: Skies Cleared!")
            }
            ActionType.SUMMON_BOSS -> {
                val boss = if (paramText.contains("void", ignoreCase = true)) MobKind.VOID_SCRIBBLER else MobKind.CANVAS_TITAN
                sim.spawnMobNearPlayer(boss, distance = 8f)
                sim.postBanner("${boss.displayName} summoned by Script!")
            }
            ActionType.SPAWN_EXPLODING_CAT -> {
                sim.spawnMobNearPlayer(MobKind.PAINT_PUP, distance = 3f)
                sim.explodeAt(sim.playerX + 2f, sim.playerY, sim.playerZ, radius = 3)
                sim.postBanner("Exploding Cat created by Script!")
            }
            ActionType.GENERATE_CASTLE -> {
                val cx = sim.playerX.toInt()
                val cy = sim.playerY.toInt()
                val cz = sim.playerZ.toInt()
                for (dx in -4..4) {
                    for (dz in -4..4) {
                        for (dy in 0..5) {
                            val edge = abs(dx) == 4 || abs(dz) == 4
                            val blk = when {
                                dy == 0 -> BlockIds.STONE
                                edge -> BlockIds.MARBLE_PILLAR
                                else -> BlockIds.AIR
                            }
                            sim.setBlock(cx + dx, cy + dy, cz + dz, blk, byPlayer = false)
                        }
                    }
                }
                sim.postBanner("Instant Castle generated by Script!")
            }
            ActionType.SPAWN_STRUCTURE -> {
                val cx = sim.playerX.toInt()
                val cy = sim.playerY.toInt()
                val cz = sim.playerZ.toInt()
                for (dx in -3..3) {
                    for (dz in -3..3) {
                        for (dy in 0..3) {
                            val edge = abs(dx) == 3 || abs(dz) == 3
                            val blk = if (dy == 0) BlockIds.COBBLESTONE else if (edge) BlockIds.OAK_PLANKS else BlockIds.AIR
                            sim.setBlock(cx + dx, cy + dy, cz + dz, blk, byPlayer = false)
                        }
                    }
                }
                sim.setBlock(cx, cy + 1, cz - 3, BlockIds.CHEST)
                sim.postBanner("Instant Camping House generated by Script!")
            }
        }
    }
}
