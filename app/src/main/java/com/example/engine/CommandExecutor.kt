package com.example.engine

import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.MobKind
import com.example.model.TriggerType

object CommandExecutor {

    fun execute(rawInput: String, sim: GameSimulation): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        val clean = if (trimmed.startsWith("/")) trimmed.substring(1) else trimmed
        val parts = clean.split(Regex("\\s+"))
        val cmd = parts[0].lowercase()

        return when (cmd) {
            "help" -> "Commands: /tp x y z, /give <item> [n], /time day|night, /weather clear|storm, /gamemode survival|creative, /difficulty normal|nightmare, /summon <mob|titan|void>, /fly, /heal, /run <tag>"
            "fly" -> {
                if (sim.gameMode == GameMode.CREATIVE) {
                    sim.isFlying = !sim.isFlying
                    "Flight ${if (sim.isFlying) "enabled" else "disabled"}"
                } else {
                    "Flight requires Creative mode (/gamemode creative)"
                }
            }
            "heal" -> {
                sim.health = 20f
                sim.hunger = 20f
                sim.oxygen = 20f
                sim.illnessTimer = 0f
                sim.isPlayerDead = false
                sim.playerHurtTimer = 0f
                "Player restored to full health & hunger"
            }
            "clear" -> {
                sim.clearInventory()
                "Inventory cleared"
            }
            "tp" -> {
                if (parts.size < 4) return "Usage: /tp <x> <y> <z>"
                val x = parts[1].toFloatOrNull()
                val y = parts[2].toFloatOrNull()
                val z = parts[3].toFloatOrNull()
                if (x == null || y == null || z == null) return "Invalid coordinates"
                sim.playerX = x
                sim.playerY = y.coerceIn(1f, 60f)
                sim.playerZ = z
                sim.playerVy = 0f
                "Teleported to ${x.toInt()}, ${y.toInt()}, ${z.toInt()}"
            }
            "time" -> {
                when (parts.getOrNull(1)?.lowercase()) {
                    "day" -> { sim.worldTime = 0.25f; "Time set to Day" }
                    "night" -> { sim.worldTime = 0.78f; "Time set to Night" }
                    else -> "Usage: /time day|night"
                }
            }
            "weather" -> {
                when (parts.getOrNull(1)?.lowercase()) {
                    "storm" -> { sim.isStormActive = true; "Storm started" }
                    "clear" -> { sim.isStormActive = false; "Weather cleared" }
                    else -> "Usage: /weather clear|storm"
                }
            }
            "gamemode" -> {
                when (parts.getOrNull(1)?.lowercase()) {
                    "creative", "c" -> {
                        sim.gameMode = GameMode.CREATIVE
                        sim.isPlayerDead = false
                        sim.health = 20f
                        "Mode switched to Creative"
                    }
                    "survival", "s" -> {
                        sim.gameMode = GameMode.SURVIVAL
                        sim.isFlying = false
                        "Mode switched to Survival"
                    }
                    else -> "Usage: /gamemode survival|creative"
                }
            }
            "difficulty" -> {
                when (parts.getOrNull(1)?.lowercase()) {
                    "normal" -> {
                        sim.difficulty = Difficulty.NORMAL
                        "Difficulty set to Normal"
                    }
                    "nightmare" -> {
                        sim.difficulty = Difficulty.NIGHTMARE
                        "Difficulty set to Nightmare! Beware storms & sieges."
                    }
                    else -> "Usage: /difficulty normal|nightmare"
                }
            }
            "give" -> {
                val query = parts.getOrNull(1) ?: return "Usage: /give <name|id> [count]"
                val count = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 64) ?: 1
                val match = BlockCatalog.allItems().firstOrNull {
                    it.id.toString() == query || it.name.replace(" ", "").contains(query, ignoreCase = true)
                } ?: return "Unknown item: $query"
                sim.giveItemToPlayer(match.id, count)
                "Gave $count x ${match.name}"
            }
            "summon" -> {
                val query = parts.getOrNull(1) ?: return "Usage: /summon <pup|sheep|cow|slime|skeleton|creeper|golem|serpent|shark|titan|void>"
                val mob = MobKind.entries.firstOrNull {
                    it.name.contains(query, ignoreCase = true) || it.displayName.contains(query, ignoreCase = true)
                } ?: return "Unknown creature: $query"
                sim.spawnMobNearPlayer(mob, distance = if (mob.isBoss) 8f else 4f)
                "Summoned ${mob.displayName}"
            }
            "run" -> {
                val tag = parts.getOrNull(1) ?: return "Usage: /run <scriptTag>"
                ScriptEngine.evaluateTrigger(TriggerType.ON_COMMAND, sim.activeScripts, sim, commandTag = tag)
                "Executed scripts matching tag '$tag'"
            }
            else -> "Unknown command '/$cmd'. Type /help"
        }
    }
}
