package com.example.model

enum class WorldType(val label: String, val subtitle: String) {
    NORMAL("Normal", "16 Biomes, caves, 8 minerals, shrines, towers & 2 bosses"),
    FLAT("Flat", "Perfectly flat painted grass canvas for building"),
    INFINITE_SEA("Infinite Sea", "Endless ocean, islands, galleons, ruins & sea monsters")
}

enum class GameMode(val label: String) {
    SURVIVAL("Survival"),
    CREATIVE("Creative")
}

enum class Difficulty(val label: String, val description: String) {
    NORMAL("Normal", "Balanced nights, classic mob AI, standard survival"),
    NIGHTMARE(
        "Nightmare",
        "Blood-Ink storms, rain-out torches, cave chill, mob sieges & Phase-2 boss mechanics"
    )
}

enum class CameraMode(val label: String) {
    FIRST_PERSON("First Person"),
    THIRD_PERSON_BACK("Third Person (Back)"),
    THIRD_PERSON_FRONT("Third Person (Front)")
}

enum class ControlScheme(val label: String) {
    JOYSTICK("Virtual Joystick"),
    DPAD("Classic D-Pad"),
    TAP_SWIPE("Tap & Swipe")
}

enum class ScreenOrientationPref(val label: String) {
    AUTO("Auto Rotate"),
    LANDSCAPE("Horizontal"),
    PORTRAIT("Vertical")
}

enum class AssetKind(val label: String) {
    BLOCK("3D Block"),
    TOOL("Weapon / Item"),
    CREATURE("3D Creature"),
    SKIN("Player Skin")
}

enum class ArmorSlot(val label: String) {
    HELMET("Helmet"),
    CHESTPLATE("Chestplate"),
    LEGGINGS("Leggings"),
    BOOTS("Boots")
}

enum class CreatureShape(val label: String) {
    QUADRUPED("Quadruped (4 Legs)"),
    BIPED("Biped (2 Legs)"),
    SLIME_FLOATER("Blob / Floater"),
    SEA_SERPENT("Sea Swimmer")
}

enum class CreatureBehavior(val label: String) {
    PASSIVE("Passive"),
    TAMEABLE("Tameable"),
    HOSTILE("Hostile"),
    AQUATIC_HOSTILE("Sea Monster")
}

object PlayerSkinPresets {
    /**
     * Generates a 16x16 painted skin face/head-front canvas.
     * Default: All white (#FFFFFF) with two little black eyes (#111827).
     */
    fun generateSkin(
        bodyColorArgb: Int = 0xFFFFFFFF.toInt(),
        eyeColorArgb: Int = 0xFF111827.toInt()
    ): List<Int> {
        val list = MutableList(256) { bodyColorArgb }
        // Subtle 1px shading tint at very bottom/top edges only if non-white or keep crisp clean white
        // Two cute eyes at rows 6..8, cols 4..5 and 10..11
        val eyeCoords = listOf(
            4 to 6, 5 to 6, 4 to 7, 5 to 7,
            10 to 6, 11 to 6, 10 to 7, 11 to 7
        )
        for ((ex, ey) in eyeCoords) {
            list[ey * 16 + ex] = eyeColorArgb
        }
        return list
    }

    fun defaultWhiteBlackEyes(): List<Int> = generateSkin(
        bodyColorArgb = 0xFFFFFFFF.toInt(),
        eyeColorArgb = 0xFF111827.toInt()
    )
}

data class GameOptions(
    val cameraMode: CameraMode = CameraMode.FIRST_PERSON,
    val controlScheme: ControlScheme = ControlScheme.JOYSTICK,
    val orientationPref: ScreenOrientationPref = ScreenOrientationPref.AUTO,
    val lookSensitivity: Float = 1.0f,
    val fovDegrees: Float = 72f,
    val renderDistanceChunks: Int = 3,
    val autoJump: Boolean = true,
    val leftHandedControls: Boolean = false,
    val invertYAxis: Boolean = false,
    val viewBobbing: Boolean = true,
    val hudScale: Float = 1.0f,
    val hudOpacity: Float = 0.88f,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showCoordinates: Boolean = true,
    val darkMenuTheme: Boolean = false,
    val turnWhenMoving: Boolean = true,
    val dayCycleMinutes: Float = 3.0f,
    val playerName: String = "Painter",
    val playerSkinPixels: List<Int> = PlayerSkinPresets.defaultWhiteBlackEyes()
)
