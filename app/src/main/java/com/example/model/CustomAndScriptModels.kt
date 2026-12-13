package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CustomAsset(
    val id: String,
    val runtimeId: Int,
    val name: String,
    val kind: AssetKind,
    val pixelsArgb: List<Int>, // 16x16 = 256 ARGB ints
    val accentColorHex: Long,
    val hardness: Float = 1.2f,
    val emitsLight: Boolean = false,
    val powerTier: Int = 3,
    val attackDamage: Float = 8f,
    val creatureShape: CreatureShape = CreatureShape.QUADRUPED,
    val creatureBehavior: CreatureBehavior = CreatureBehavior.TAMEABLE,
    val maxHealth: Float = 20f,
    val attachedScriptId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class TombData(
    val id: String,
    val x: Int,
    val y: Int,
    val z: Int,
    val items: List<InventorySlot>,
    val armor: List<InventorySlot>,
    val createdAt: Long = System.currentTimeMillis()
)

enum class TriggerType(val label: String, val colorHex: Long) {
    ON_BLOCK_PLACED("When Block Placed", 0xFFEAB308),
    ON_BLOCK_BROKEN("When Block Broken", 0xFFEAB308),
    ON_PLAYER_TOUCH("When Player Touches", 0xFFF59E0B),
    ON_TIMER_TICK("Every 3 Seconds", 0xFFF59E0B),
    ON_MOB_DEFEATED("When Mob Defeated", 0xFFD97706),
    ON_COMMAND("When /run <tag> Typed", 0xFFEAB308)
}

enum class ConditionType(val label: String) {
    ALWAYS("Always True"),
    IF_SURVIVAL("If Mode is Survival"),
    IF_CREATIVE("If Mode is Creative"),
    IF_NIGHTMARE("If Difficulty is Nightmare"),
    IF_LOW_HEALTH("If Player Health < 50%"),
    IF_RANDOM_50("If Random 50% Chance")
}

enum class ActionType(val label: String) {
    SPAWN_CREATURE("Spawn Creature"),
    GIVE_ITEM("Give Item / Block"),
    HEAL_PLAYER("Heal Player +6"),
    LAUNCH_UP("Launch Player Up"),
    PLACE_BLOCK_ABOVE("Place Block Above"),
    SEND_MESSAGE("Show HUD Banner"),
    PARTICLE_BURST("Painted Particle Burst"),
    TOGGLE_STORM("Toggle Storm / Eclipse"),
    SUMMON_BOSS("Summon Boss"),
    SPAWN_EXPLODING_CAT("Spawn Exploding Cat"),
    GENERATE_CASTLE("Generate Castle Structure"),
    SPAWN_STRUCTURE("Generate Structure")
}

@JsonClass(generateAdapter = true)
data class ScriptProgram(
    val id: String,
    val name: String,
    val commandTag: String = "magic",
    val trigger: TriggerType = TriggerType.ON_BLOCK_PLACED,
    val condition: ConditionType = ConditionType.ALWAYS,
    val actions: List<ScriptActionNode> = emptyList(),
    val enabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ScriptActionNode(
    val action: ActionType,
    val paramText: String = "",
    val paramNumber: Int = 1
)
