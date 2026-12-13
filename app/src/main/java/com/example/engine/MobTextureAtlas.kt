package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.MobKind

/**
 * Generates a 256x256 (16x16 grid of 16x16 tiles) painterly pixel-art texture atlas
 * for all 32 built-in creatures and bosses. Each mob owns 3 distinct tiles:
 * - faceTileId(mob)     = mob.ordinal * 3     (Front face ONLY: eyes, snout, fangs, visor)
 * - headSideTileId(mob) = mob.ordinal * 3 + 1 (Sides, back & top of head: fur, skin, bone, bandana, crown — NO eyes!)
 * - bodyTileId(mob)     = mob.ordinal * 3 + 2 (Torso, limbs & wings: wool, spots, ribs, runes, scales)
 */
object MobTextureAtlas {
    const val GRID_TILES = 32
    const val TILE_PX = 16
    const val ATLAS_PX = GRID_TILES * TILE_PX // 512x512

    val bitmap: Bitmap = Bitmap.createBitmap(ATLAS_PX, ATLAS_PX, Bitmap.Config.ARGB_8888)

    init {
        generateAllMobTextures()
    }

    fun faceTileId(mob: MobKind): Int = mob.ordinal * 3
    fun headSideTileId(mob: MobKind): Int = mob.ordinal * 3 + 1
    fun bodyTileId(mob: MobKind): Int = mob.ordinal * 3 + 2

    private fun setPx(tileId: Int, x: Int, y: Int, argb: Int) {
        if (x !in 0..15 || y !in 0..15) return
        val ox = (tileId % GRID_TILES) * TILE_PX
        val oy = (tileId / GRID_TILES) * TILE_PX
        bitmap.setPixel(ox + x, oy + y, argb)
    }

    private fun shadeColor(c: Int, factor: Float): Int {
        val r = (Color.red(c) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(c) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(c) * factor).toInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
    }

    fun tileUvBounds(tileId: Int): FloatArray {
        val safe = tileId.coerceIn(0, GRID_TILES * GRID_TILES - 1)
        val tx = safe % GRID_TILES
        val ty = safe / GRID_TILES
        val eps = 0.0018f
        return floatArrayOf(
            tx.toFloat() / GRID_TILES + eps,
            ty.toFloat() / GRID_TILES + eps,
            (tx + 1).toFloat() / GRID_TILES - eps,
            (ty + 1).toFloat() / GRID_TILES - eps
        )
    }

    private fun headBaseColor(mob: MobKind): Int = when (mob) {
        MobKind.CHARCOAL_SKELETON, MobKind.PIRATE_SKELETON,
        MobKind.ERASER_CREEPER, MobKind.PANDA_CUB, MobKind.RED_PANDA -> mob.bodyColor
        MobKind.CANVAS_TITAN -> 0xFF334155.toInt()
        MobKind.VOID_SCRIBBLER -> 0xFF1E1B4B.toInt()
        MobKind.COPPER_AUTOMATON -> 0xFFC2410C.toInt()
        MobKind.FIRE_DRAGON -> 0xFF991B1B.toInt()
        MobKind.FROST_DRAGON -> 0xFF0369A1.toInt()
        MobKind.STORM_DRAGON -> 0xFF581C87.toInt()
        MobKind.VOID_DRAGON -> 0xFF1E1B4B.toInt()
        MobKind.KRAKEN_LEVIATHAN -> 0xFF0F172A.toInt()
        MobKind.DUNGEON_WRAITH -> 0xFF1E293B.toInt()
        MobKind.CAVE_SPIDER -> 0xFF0F172A.toInt()
        MobKind.FOREST_BEAR -> 0xFF5A2508.toInt()
        MobKind.DESERT_CAMEL -> 0xFFB45309.toInt()
        MobKind.MANTA_RAY -> 0xFF0369A1.toInt()
        MobKind.CLOWNFISH -> 0xFFEA580C.toInt()
        MobKind.DOLPHIN -> 0xFF0284C7.toInt()
        MobKind.THE_PAINTER_STALKER -> 0xFF0F172A.toInt()
        else -> mob.accentColor
    }

    private fun generateAllMobTextures() {
        for (mob in MobKind.entries) {
            paintMobFace(mob, faceTileId(mob))
            paintMobHeadSide(mob, headSideTileId(mob))
            paintMobBody(mob, bodyTileId(mob))
        }
    }

    private fun paintMobHeadSide(mob: MobKind, tileId: Int) {
        val base = headBaseColor(mob)
        val dark = shadeColor(base, 0.80f)
        val light = shadeColor(base, 1.12f)
        val acc = mob.bodyColor

        for (y in 0 until 16) {
            for (x in 0 until 16) {
                var col = when {
                    (x * 3 + y * 5) % 9 == 0 -> dark
                    (x + y * 2) % 7 == 0 -> light
                    else -> base
                }
                when (mob) {
                    MobKind.PANDA_CUB -> {
                        val earSpot = (x in 1..4 || x in 11..14) && y in 1..4
                        col = if (earSpot) 0xFF111827.toInt() else if ((x + y) % 6 == 0) 0xFFF1F5F9.toInt() else 0xFFFFFFFF.toInt()
                    }
                    MobKind.PIRATE_SKELETON -> {
                        col = if (y in 0..3) 0xFFDC2626.toInt() else if ((x + y) % 7 == 0) 0xFFCBD5E1.toInt() else 0xFFE2E8F0.toInt()
                    }
                    MobKind.CHARCOAL_SKELETON -> {
                        col = if ((x * 5 + y * 3) % 8 == 0) 0xFFCBD5E1.toInt() else 0xFFE2E8F0.toInt()
                    }
                    MobKind.CANVAS_TITAN -> {
                        val crown = y in 0..2 && (x % 3 != 0)
                        col = if (crown) 0xFFFACC15.toInt() else if (x == 7 || x == 8) 0xFF1E293B.toInt() else 0xFF334155.toInt()
                    }
                    MobKind.VOID_SCRIBBLER -> {
                        if ((x * 7 + y * 11) % 10 == 0) col = 0xFFA855F7.toInt()
                    }
                    MobKind.ERASER_CREEPER -> {
                        if ((x * 3 + y * 7) % 4 == 0) col = shadeColor(base, 0.66f)
                    }
                    MobKind.DOODLE_COW -> {
                        if ((x in 3..8 && y in 2..7) || (x in 10..14 && y in 8..13)) col = acc
                    }
                    MobKind.BRUSH_SHEEP -> {
                        if (y < 4 || x < 2 || x > 13) col = acc
                    }
                    MobKind.PAINT_PUP, MobKind.SAKURA_FOX, MobKind.RED_PANDA -> {
                        if (y < 5 && (x < 4 || x > 11)) col = acc
                    }
                    MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON -> {
                        val horn = ((x in 1..4 || x in 11..14) && y in 0..4) || (y in 2..3 && x in 6..9)
                        if (horn) col = acc else if ((x + y) % 4 == 0) col = dark
                    }
                    MobKind.CLOWNFISH -> {
                        if (x in 6..9) col = 0xFFFFFFFF.toInt()
                        else if (x == 5 || x == 10) col = 0xFF111827.toInt()
                    }
                    MobKind.DUNGEON_WRAITH -> {
                        if (y in 0..4 || x == 0 || x == 15) col = 0xFF0F172A.toInt()
                        else if ((x + y * 3) % 5 == 0) col = 0xFF06B6D4.toInt()
                    }
                    MobKind.FOREST_BEAR -> {
                        if (y in 1..4 && (x in 1..4 || x in 11..14)) col = dark
                        else if ((x * 3 + y * 2) % 7 == 0) col = shadeColor(base, 0.75f)
                    }
                    MobKind.DESERT_CAMEL -> {
                        if (y in 1..3 && (x in 2..4 || x in 11..13)) col = acc
                    }
                    MobKind.CAVE_SPIDER -> {
                        if ((x in 2..4 || x in 11..13) && y in 3..6) col = 0xFF9333EA.toInt()
                    }
                    else -> {
                        if (y in 0..2) col = shadeColor(base, 0.90f)
                    }
                }
                setPx(tileId, x, y, col)
            }
        }
    }

    private fun paintMobFace(mob: MobKind, tileId: Int) {
        val base = headBaseColor(mob)
        val acc = mob.bodyColor
        val dark = shadeColor(base, 0.80f)
        val light = shadeColor(base, 1.14f)

        for (y in 0 until 16) {
            for (x in 0 until 16) {
                var col = if ((x + y * 3) % 8 == 0) dark else if ((x * 2 + y) % 9 == 0) light else base

                when (mob) {
                    MobKind.PANDA_CUB -> {
                        val ear = (x in 1..4 || x in 11..14) && y in 1..3
                        val eyePatchL = x in 3..6 && y in 6..9
                        val eyePatchR = x in 9..12 && y in 6..9
                        val eyeGlint = (x == 5 && y == 7) || (x == 10 && y == 7)
                        val nose = x in 7..8 && y in 10..11
                        val smile = y == 12 && x in 6..9
                        col = when {
                            eyeGlint -> 0xFFFFFFFF.toInt()
                            ear || eyePatchL || eyePatchR || nose || smile -> 0xFF111827.toInt()
                            else -> 0xFFFFFFFF.toInt()
                        }
                    }
                    MobKind.ERASER_CREEPER -> {
                        val eyeL = x in 3..5 && y in 4..6
                        val eyeR = x in 10..12 && y in 4..6
                        val mouth = (x in 6..9 && y in 8..11) ||
                            ((x in 4..5 || x in 10..11) && y in 10..13)
                        col = if (eyeL || eyeR || mouth) 0xFF0F172A.toInt()
                        else if ((x * 3 + y * 7) % 5 == 0) shadeColor(base, 0.68f) else base
                    }
                    MobKind.CHARCOAL_SKELETON, MobKind.PIRATE_SKELETON -> {
                        val eyeL = x in 3..5 && y in 6..8
                        val eyeR = x in 10..12 && y in 6..8
                        val glint = (x == 4 && y == 7) || (x == 11 && y == 7)
                        val bandana = mob == MobKind.PIRATE_SKELETON && y in 0..3
                        val eyepatch = mob == MobKind.PIRATE_SKELETON && (x in 10..12 && y in 5..8 || y == 5 && x in 6..15)
                        val nose = x in 7..8 && y in 9..10
                        val teeth = y == 12 && x in 4..11 && x % 2 == 0
                        col = when {
                            bandana -> 0xFFDC2626.toInt()
                            eyepatch -> 0xFF0F172A.toInt()
                            glint -> 0xFFEF4444.toInt()
                            eyeL || eyeR || nose -> 0xFF0F172A.toInt()
                            teeth -> 0xFF334155.toInt()
                            else -> 0xFFE2E8F0.toInt()
                        }
                    }
                    MobKind.CANVAS_TITAN -> {
                        val crown = y in 0..2 && (x % 3 != 0)
                        val visor = y in 6..8 && x in 3..12
                        val visorCore = y == 7 && x in 6..9
                        col = when {
                            crown -> 0xFFFACC15.toInt()
                            visorCore -> 0xFFCCFBF1.toInt()
                            visor -> 0xFF14B8A6.toInt()
                            else -> 0xFF334155.toInt()
                        }
                    }
                    MobKind.VOID_SCRIBBLER -> {
                        val eye = ((x in 3..4 || x in 11..12) && y in 6..8) || (x in 7..8 && y in 3..5)
                        val core = (x == 3 && y == 7) || (x == 12 && y == 7) || (x == 7 && y == 4)
                        col = when {
                            core -> 0xFFFFFFFF.toInt()
                            eye -> 0xFFE879F9.toInt()
                            else -> 0xFF1E1B4B.toInt()
                        }
                    }
                    MobKind.COPPER_AUTOMATON -> {
                        val visor = y in 6..8 && x in 3..12
                        val iris = y == 7 && (x == 5 || x == 10)
                        col = when {
                            iris -> 0xFFFEF08A.toInt()
                            visor -> 0xFF2DD4BF.toInt()
                            else -> 0xFFC2410C.toInt()
                        }
                    }
                    MobKind.PAINT_PUP, MobKind.SAKURA_FOX, MobKind.RED_PANDA -> {
                        val eyeL = x in 3..4 && y in 6..8
                        val eyeR = x in 11..12 && y in 6..8
                        val sparkle = (x == 3 && y == 6) || (x == 11 && y == 6)
                        val snout = x in 5..10 && y in 10..14
                        val nose = x in 7..8 && y in 10..11
                        val cheek = (x == 2 || x == 13) && y == 9
                        col = when {
                            sparkle -> 0xFFFFFFFF.toInt()
                            eyeL || eyeR || nose -> 0xFF111827.toInt()
                            cheek -> 0xFFFDA4AF.toInt()
                            snout -> shadeColor(base, 1.16f)
                            y in 0..3 && (x in 1..4 || x in 11..14) -> acc
                            else -> base
                        }
                    }
                    MobKind.DOODLE_COW, MobKind.BRUSH_SHEEP, MobKind.MOOSHROOM_CALF, MobKind.MEADOW_DEER, MobKind.SAVANNA_GAZELLE -> {
                        val eyeL = x in 2..4 && y in 6..7
                        val eyeR = x in 11..13 && y in 6..7
                        val pupil = (x == 3 && y == 7) || (x == 12 && y == 7)
                        val muzzle = x in 4..11 && y in 10..14
                        val nostril = y == 11 && (x == 5 || x == 10)
                        col = when {
                            pupil -> 0xFF0F172A.toInt()
                            eyeL || eyeR -> 0xFFFFFFFF.toInt()
                            nostril -> 0xFF78350F.toInt()
                            muzzle -> 0xFFFBCFE8.toInt()
                            else -> col
                        }
                    }
                    MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON -> {
                        val eyeL = x in 3..5 && y in 5..7
                        val eyeR = x in 10..12 && y in 5..7
                        val pupil = (x == 4 && y in 5..7) || (x == 11 && y in 5..7)
                        val nostril = y == 10 && (x == 6 || x == 9)
                        val fang = y in 11..13 && (x == 4 || x == 7 || x == 11)
                        val glow = when (mob) {
                            MobKind.FIRE_DRAGON -> 0xFFFDE047.toInt()
                            MobKind.FROST_DRAGON -> 0xFFE0F2FE.toInt()
                            MobKind.STORM_DRAGON -> 0xFFFACC15.toInt()
                            else -> 0xFFE879F9.toInt()
                        }
                        col = when {
                            pupil -> 0xFF0F172A.toInt()
                            eyeL || eyeR -> glow
                            fang -> 0xFFF8FAFC.toInt()
                            nostril -> 0xFF0F172A.toInt()
                            y in 0..3 && (x in 2..5 || x in 10..13) -> acc
                            else -> col
                        }
                    }
                    MobKind.KRAKEN_LEVIATHAN -> {
                        val eye1 = (x in 3..5 || x in 10..12) && y in 5..7
                        val eye2 = x in 7..8 && y in 3..5
                        val beak = x in 7..8 && y in 9..11
                        col = when {
                            eye1 || eye2 -> 0xFF22D3EE.toInt()
                            beak -> 0xFFFACC15.toInt()
                            (x + y) % 4 == 0 -> 0xFF0891B2.toInt()
                            else -> 0xFF0F172A.toInt()
                        }
                    }
                    MobKind.DUNGEON_WRAITH -> {
                        val hood = y in 0..3 || x in 0..2 || x in 13..15
                        val hollowEyeL = x in 4..6 && y in 6..8
                        val hollowEyeR = x in 9..11 && y in 6..8
                        val ember = (x == 5 && y == 7) || (x == 10 && y == 7)
                        col = when {
                            ember -> 0xFF22D3EE.toInt()
                            hollowEyeL || hollowEyeR -> 0xFF090D16.toInt()
                            hood -> 0xFF0F172A.toInt()
                            else -> 0xFF334155.toInt()
                        }
                    }
                    MobKind.CAVE_SPIDER -> {
                        val bigEyeL = x in 5..6 && y in 6..7
                        val bigEyeR = x in 9..10 && y in 6..7
                        val smallEyes = ((x == 4 || x == 11) && y in 5..7) || ((x == 7 || x == 8) && y == 5)
                        val fang = y in 10..12 && (x == 6 || x == 9)
                        col = when {
                            bigEyeL || bigEyeR -> 0xFFEF4444.toInt()
                            smallEyes -> 0xFFA855F7.toInt()
                            fang -> 0xFFF1F5F9.toInt()
                            else -> 0xFF0F172A.toInt()
                        }
                    }
                    MobKind.CLOWNFISH -> {
                        val stripe = x in 6..9 && y in 2..13
                        val border = (x == 5 || x == 10) && y in 2..13
                        val eyeL = x == 3 && y in 5..6
                        val eyeR = x == 12 && y in 5..6
                        col = when {
                            eyeL || eyeR -> 0xFF111827.toInt()
                            border -> 0xFF111827.toInt()
                            stripe -> 0xFFFFFFFF.toInt()
                            else -> 0xFFEA580C.toInt()
                        }
                    }
                    MobKind.DOLPHIN -> {
                        val eyeL = x in 3..4 && y in 6..7
                        val eyeR = x in 11..12 && y in 6..7
                        val snout = x in 6..9 && y in 9..13
                        col = when {
                            (x == 4 || x == 11) && y == 6 -> 0xFFFFFFFF.toInt()
                            eyeL || eyeR -> 0xFF0F172A.toInt()
                            snout -> 0xFFE0F2FE.toInt()
                            y > 10 -> 0xFFF8FAFC.toInt()
                            else -> 0xFF0284C7.toInt()
                        }
                    }
                    MobKind.MANTA_RAY -> {
                        val eyeL = (x == 2 || x == 3) && y == 5
                        val eyeR = (x == 12 || x == 13) && y == 5
                        col = when {
                            eyeL || eyeR -> 0xFFFDE047.toInt()
                            y > 9 && x in 5..10 -> 0xFFF8FAFC.toInt()
                            else -> 0xFF0369A1.toInt()
                        }
                    }
                    MobKind.FOREST_BEAR -> {
                        val eyeL = x in 3..4 && y in 6..7
                        val eyeR = x in 11..12 && y in 6..7
                        val muzzle = x in 5..10 && y in 8..12
                        val nose = x in 7..8 && y in 8..9
                        col = when {
                            nose -> 0xFF111827.toInt()
                            muzzle -> 0xFFD97706.toInt()
                            eyeL || eyeR -> 0xFF111827.toInt()
                            else -> 0xFF78350F.toInt()
                        }
                    }
                    MobKind.DESERT_CAMEL -> {
                        val eyeL = x in 3..4 && y in 6..7
                        val eyeR = x in 11..12 && y in 6..7
                        val muzzle = x in 4..11 && y in 9..13
                        val nostril = y == 11 && (x == 5 || x == 10)
                        col = when {
                            nostril -> 0xFF78350F.toInt()
                            muzzle -> 0xFFFEF3C7.toInt()
                            eyeL || eyeR -> 0xFF111827.toInt()
                            else -> 0xFFD97706.toInt()
                        }
                    }
                    MobKind.INK_SLIME, MobKind.LAVA_IMP, MobKind.MAGMA_CRAB, MobKind.DESERT_SCORPION, MobKind.CRYSTAL_DRAKE, MobKind.CANYON_WYVERN -> {
                        val eyeL = x in 3..5 && y in 5..7
                        val eyeR = x in 10..12 && y in 5..7
                        val fang = y in 11..12 && (x == 5 || x == 10)
                        val mouth = y == 10 && x in 5..10
                        val glowCol = when (mob) {
                            MobKind.LAVA_IMP -> 0xFFFEF08A.toInt()
                            MobKind.INK_SLIME -> 0xFF38BDF8.toInt()
                            MobKind.CRYSTAL_DRAKE -> 0xFF22D3EE.toInt()
                            else -> 0xFFEF4444.toInt()
                        }
                        col = when {
                            eyeL || eyeR -> glowCol
                            fang -> 0xFFF8FAFC.toInt()
                            mouth -> 0xFF0F172A.toInt()
                            else -> col
                        }
                    }
                    MobKind.CLOUD_OWL -> {
                        val brow = y == 4 && x in 3..12
                        val eyeL = x in 3..5 && y in 5..8
                        val eyeR = x in 10..12 && y in 5..8
                        val pupil = (x == 4 && y in 6..7) || (x == 11 && y in 6..7)
                        val beak = x in 7..8 && y in 8..11
                        col = when {
                            pupil -> 0xFF0F172A.toInt()
                            eyeL || eyeR -> 0xFFFEF08A.toInt()
                            beak -> 0xFFF97316.toInt()
                            brow -> shadeColor(acc, 0.85f)
                            else -> col
                        }
                    }
                    else -> {
                        val eyeL = x in 3..5 && y in 5..7
                        val eyeR = x in 10..12 && y in 5..7
                        val pupil = (x == 4 && y == 6) || (x == 11 && y == 6)
                        val mouth = y == 11 && x in 6..9
                        col = when {
                            pupil -> 0xFF0F172A.toInt()
                            eyeL || eyeR -> 0xFFFFFFFF.toInt()
                            mouth -> shadeColor(acc, 0.65f)
                            else -> col
                        }
                    }
                }
                setPx(tileId, x, y, col)
            }
        }
    }

    private fun paintMobBody(mob: MobKind, tileId: Int) {
        val base = mob.bodyColor
        val acc = mob.accentColor
        val dark = shadeColor(base, 0.74f)
        val light = shadeColor(base, 1.16f)

        for (y in 0 until 16) {
            for (x in 0 until 16) {
                var col = if ((x * 5 + y * 3) % 7 == 0) dark else if ((x + y) % 5 == 0) light else base

                when (mob) {
                    MobKind.DOODLE_COW -> {
                        if ((x in 3..7 && y in 3..8) || (x in 9..13 && y in 9..14)) col = acc
                    }
                    MobKind.BRUSH_SHEEP -> {
                        if ((x + y * 2) % 3 == 0) col = light
                    }
                    MobKind.MOOSHROOM_CALF -> {
                        if ((x in 3..5 && y in 4..6) || (x in 10..12 && y in 3..5) || (x in 6..9 && y in 10..13)) col = acc
                    }
                    MobKind.PANDA_CUB -> {
                        col = if (y in 3..7) acc else base
                    }
                    MobKind.RED_PANDA -> {
                        col = if (y > 10 || y % 5 == 0) 0xFF7C2D12.toInt() else base
                    }
                    MobKind.CHARCOAL_SKELETON, MobKind.PIRATE_SKELETON -> {
                        val isRib = y in 3..12 && y % 2 == 1 && x in 3..12 && (x != 7 && x != 8)
                        val isSpine = x in 7..8 && y in 2..13
                        col = when {
                            mob == MobKind.PIRATE_SKELETON && y in 10..13 -> acc
                            isRib || isSpine -> base
                            else -> 0xFF1E293B.toInt()
                        }
                    }
                    MobKind.ERASER_CREEPER -> {
                        if ((x * 3 + y * 7) % 4 == 0) col = shadeColor(base, 0.64f)
                        if (y in 12..14) col = acc
                    }
                    MobKind.CAVE_GOLEM, MobKind.COPPER_AUTOMATON -> {
                        if (x in 6..9 && y in 5..8) col = acc
                        else if (x == 8 || y == 8) col = dark
                    }
                    MobKind.CANVAS_TITAN -> {
                        if ((x == 5 || x == 10) && y in 3..12) col = acc
                        if (y == 7 && x in 4..11) col = acc
                    }
                    MobKind.VOID_SCRIBBLER, MobKind.STARLIGHT_JELLY -> {
                        if ((x * 7 + y * 11) % 9 == 0) col = acc
                    }
                    MobKind.REEF_SERPENT, MobKind.ABYSSAL_SHARK, MobKind.CANYON_WYVERN -> {
                        if (y % 4 == 0) col = acc
                    }
                    MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON -> {
                        val belly = x in 5..10 && y in 4..13
                        val spine = (x == 7 || x == 8) && y % 3 == 0
                        col = when {
                            spine -> 0xFFFFFFFF.toInt()
                            belly -> acc
                            else -> if ((x + y) % 3 == 0) dark else base
                        }
                    }
                    MobKind.KRAKEN_LEVIATHAN -> {
                        val sucker = (x in 3..5 || x in 10..12) && y % 3 == 0
                        col = if (sucker) 0xFF22D3EE.toInt() else if ((x * y) % 5 == 0) 0xFF0891B2.toInt() else base
                    }
                    MobKind.CLOWNFISH -> {
                        col = when {
                            y in 4..7 || y in 12..14 -> 0xFFFFFFFF.toInt()
                            y == 3 || y == 8 || y == 11 -> 0xFF111827.toInt()
                            else -> 0xFFEA580C.toInt()
                        }
                    }
                    MobKind.DOLPHIN -> {
                        col = if (y > 9) 0xFFF8FAFC.toInt() else if ((x + y) % 4 == 0) light else base
                    }
                    MobKind.MANTA_RAY -> {
                        col = if (y > 10) 0xFFF1F5F9.toInt() else if (x in 6..9) acc else base
                    }
                    MobKind.CAVE_SPIDER -> {
                        val cross = (x in 7..8 && y in 3..12) || (y in 7..8 && x in 3..12)
                        col = if (cross) acc else if ((x + y) % 4 == 0) 0xFF0F172A.toInt() else base
                    }
                    MobKind.DUNGEON_WRAITH -> {
                        col = if ((x * 3 + y * 7) % 4 == 0) 0xFF06B6D4.toInt() else if (y > 11) 0xFF0F172A.toInt() else base
                    }
                    MobKind.DESERT_CAMEL -> {
                        val hump = x in 4..11 && y in 2..8
                        col = if (hump) acc else if ((x + y) % 5 == 0) dark else base
                    }
                    MobKind.FOREST_BEAR -> {
                        val chest = x in 4..11 && y in 4..10
                        col = if (chest) dark else if ((x + y) % 4 == 0) light else base
                    }
                    else -> {
                        if (x in 5..10 && y in 10..14) col = acc
                    }
                }
                setPx(tileId, x, y, col)
            }
        }
    }
}
