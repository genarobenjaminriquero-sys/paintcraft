package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.BlockIds
import com.example.model.CustomAsset
import kotlin.math.abs

object PaintTextureAtlas {
    const val GRID_TILES = 32
    const val TILE_PX = 16
    const val ATLAS_PX = GRID_TILES * TILE_PX // 512x512

    val bitmap: Bitmap = Bitmap.createBitmap(ATLAS_PX, ATLAS_PX, Bitmap.Config.ARGB_8888)

    @Volatile
    var version: Int = 1
        private set

    init {
        generateBuiltInTiles()
    }

    fun tileUvBounds(tileId: Int): FloatArray {
        val safeTile = tileId.coerceIn(0, GRID_TILES * GRID_TILES - 1)
        val tx = safeTile % GRID_TILES
        val ty = safeTile / GRID_TILES
        val eps = 0.0012f
        val u0 = tx.toFloat() / GRID_TILES + eps
        val u1 = (tx + 1).toFloat() / GRID_TILES - eps
        val v0 = ty.toFloat() / GRID_TILES + eps
        val v1 = (ty + 1).toFloat() / GRID_TILES - eps
        return floatArrayOf(u0, v0, u1, v1)
    }

    fun uploadCustomAssetTile(asset: CustomAsset) {
        if (asset.pixelsArgb.size != 256) return
        val tile = asset.runtimeId
        if (tile !in 0 until (GRID_TILES * GRID_TILES)) return
        val tx = (tile % GRID_TILES) * TILE_PX
        val ty = (tile / GRID_TILES) * TILE_PX
        for (py in 0 until TILE_PX) {
            for (px in 0 until TILE_PX) {
                bitmap.setPixel(tx + px, ty + py, asset.pixelsArgb[py * TILE_PX + px])
            }
        }
        version++
    }

    private fun generateBuiltInTiles() {
        // Softer, balanced painterly terrain palettes (no harsh black grid outlines on natural ground!)
        paintSolidBrush(BlockIds.GRASS, 0xFF74B46C.toInt(), 0xFF5E9E56.toInt(), 0xFF91C986.toInt(), inkBorder = false)
        paintGrassSide(90, 0xFF74B46C.toInt(), 0xFF558B4F.toInt())
        paintSolidBrush(BlockIds.DIRT, 0xFF92400E.toInt(), 0xFF78350F.toInt(), 0xFFB45309.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.COARSE_DIRT, 0xFF78350F.toInt(), 0xFF57534E.toInt(), 0xFF92400E.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.SAND, 0xFFF3D27A.toInt(), 0xFFE3BD5E.toInt(), 0xFFFAE6A6.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.RED_SAND, 0xFFEA580C.toInt(), 0xFFC2410C.toInt(), 0xFFFB923C.toInt(), inkBorder = false)
        paintPlanks(BlockIds.SANDSTONE, 0xFFF59E0B.toInt(), 0xFFD97706.toInt(), horizontalLines = 3)
        paintSolidBrush(BlockIds.CLAY, 0xFF94A3B8.toInt(), 0xFFCBD5E1.toInt(), 0xFF64748B.toInt(), inkBorder = false)
        paintStone(BlockIds.STONE, 0xFF788496.toInt(), 0xFF5D6878.toInt(), 0xFF94A3B8.toInt())
        paintBrick(BlockIds.COBBLESTONE, 0xFF64748B.toInt(), 0xFF334155.toInt(), 0xFF94A3B8.toInt())
        paintBrick(BlockIds.MOSSY_STONE, 0xFF64748B.toInt(), 0xFF4A7C59.toInt(), 0xFF6B8E67.toInt())
        paintStone(BlockIds.GRANITE, 0xFFB45309.toInt(), 0xFF92400E.toInt(), 0xFFD97706.toInt())
        paintStone(BlockIds.SLATE, 0xFF334155.toInt(), 0xFF1E293B.toInt(), 0xFF475569.toInt())
        paintStone(BlockIds.BEDROCK, 0xFF1E293B.toInt(), 0xFF020617.toInt(), 0xFF475569.toInt())

        // Wood & Leaves
        paintLogBark(BlockIds.OAK_LOG, 0xFF713F12.toInt(), 0xFF451A03.toInt())
        paintLogTop(91, 0xFFD97706.toInt(), 0xFF713F12.toInt())
        paintPlanks(BlockIds.OAK_PLANKS, 0xFFD97706.toInt(), 0xFF78350F.toInt())
        paintLeaves(BlockIds.OAK_LEAVES, 0xFF4D8C57.toInt(), 0xFF74B46C.toInt(), 0xFF2D5E38.toInt())

        paintLogBark(BlockIds.BIRCH_LOG, 0xFFF8FAFC.toInt(), 0xFF334155.toInt(), birchSpots = true)
        paintLogTop(92, 0xFFFEF3C7.toInt(), 0xFF475569.toInt())
        paintPlanks(BlockIds.BIRCH_PLANKS, 0xFFFEF3C7.toInt(), 0xFFB45309.toInt())
        paintLeaves(BlockIds.BIRCH_LEAVES, 0xFF9AC962.toInt(), 0xFFD9ED92.toInt(), 0xFF5D8A38.toInt())

        paintLogBark(BlockIds.PINE_LOG, 0xFF451A03.toInt(), 0xFF271103.toInt())
        paintPlanks(BlockIds.PINE_PLANKS, 0xFF9A3412.toInt(), 0xFF431407.toInt())
        paintLeaves(BlockIds.PINE_LEAVES, 0xFF2D6A4F.toInt(), 0xFF52B788.toInt(), 0xFF1B4332.toInt())

        paintLogBark(BlockIds.PALM_LOG, 0xFFA16207.toInt(), 0xFF713F12.toInt())
        paintPlanks(BlockIds.PALM_PLANKS, 0xFFFBBF24.toInt(), 0xFFB45309.toInt())
        paintLeaves(BlockIds.PALM_LEAVES, 0xFF52B788.toInt(), 0xFF95D5B2.toInt(), 0xFF2D6A4F.toInt())

        // Liquids, Snow, Ice, Glass
        paintLiquid(BlockIds.WATER, 0xCC2563EB.toInt(), 0xDD60A5FA.toInt(), 0xCC93C5FD.toInt())
        paintLiquid(BlockIds.LAVA, 0xFFEF4444.toInt(), 0xFFFACC15.toInt(), 0xFFF97316.toInt())
        paintSolidBrush(BlockIds.SNOW, 0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt(), inkBorder = false)
        paintGlass(BlockIds.ICE, 0xCC7DD3FC.toInt(), 0xFFE0F2FE.toInt())
        paintSolidBrush(BlockIds.PACKED_ICE, 0xFF38BDF8.toInt(), 0xFF0284C7.toInt(), 0xFFBAE6FD.toInt(), inkBorder = false)
        paintGlass(BlockIds.GLASS, 0x44E0F2FE, 0xFF1E2229.toInt())
        paintBrick(BlockIds.BRICK, 0xFFDC2626.toInt(), 0xFFF1F5F9.toInt(), 0xFFB91C1C.toInt())
        paintFrame(BlockIds.TIMBER_FRAME, 0xFFFDF6E3.toInt(), 0xFF78350F.toInt())
        paintStone(BlockIds.OBSIDIAN, 0xFF312E81.toInt(), 0xFF0F172A.toInt(), 0xFF6366F1.toInt())

        // 8 Minerals
        paintOre(BlockIds.COAL_ORE, 0xFF1E293B.toInt(), 0xFF020617.toInt())
        paintOre(BlockIds.COPPER_ORE, 0xFFEA580C.toInt(), 0xFF2DD4BF.toInt())
        paintOre(BlockIds.IRON_ORE, 0xFFE2E8F0.toInt(), 0xFFCBD5E1.toInt())
        paintOre(BlockIds.GOLD_ORE, 0xFFFACC15.toInt(), 0xFFFEF08A.toInt())
        paintOre(BlockIds.COBALT_ORE, 0xFF2563EB.toInt(), 0xFF60A5FA.toInt())
        paintOre(BlockIds.PRISMITE_ORE, 0xFFEC4899.toInt(), 0xFF22D3EE.toInt())
        paintOre(BlockIds.EMBERSTONE_ORE, 0xFFF97316.toInt(), 0xFFFACC15.toInt())
        paintOre(BlockIds.STARSTEEL_ORE, 0xFF06B6D4.toInt(), 0xFFF8FAFC.toInt())

        paintMetalBlock(BlockIds.COPPER_BLOCK, 0xFFEA580C.toInt(), 0xFFFDBA74.toInt())
        paintMetalBlock(BlockIds.IRON_BLOCK, 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt())
        paintMetalBlock(BlockIds.GOLD_BLOCK, 0xFFFACC15.toInt(), 0xFFFEF9C3.toInt())
        paintMetalBlock(BlockIds.COBALT_BLOCK, 0xFF2563EB.toInt(), 0xFF93C5FD.toInt())
        paintMetalBlock(BlockIds.PRISMITE_BLOCK, 0xFFD946EF.toInt(), 0xFF67E8F9.toInt())
        paintMetalBlock(BlockIds.EMBERSTONE_BLOCK, 0xFFEA580C.toInt(), 0xFFFDE047.toInt())
        paintMetalBlock(BlockIds.STARSTEEL_BLOCK, 0xFF06B6D4.toInt(), 0xFFE0F2FE.toInt())

        // Wool & Painted Blocks
        paintSolidBrush(BlockIds.WOOL_WHITE, 0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_RED, 0xFFEF4444.toInt(), 0xFFDC2626.toInt(), 0xFFFCA5A5.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_BLUE, 0xFF3B82F6.toInt(), 0xFF2563EB.toInt(), 0xFF93C5FD.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_YELLOW, 0xFFFACC15.toInt(), 0xFFEAB308.toInt(), 0xFFFEF08A.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_GREEN, 0xFF22C55E.toInt(), 0xFF16A34A.toInt(), 0xFF86EFAC.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_PURPLE, 0xFFA855F7.toInt(), 0xFF7C3AED.toInt(), 0xFFD8B4FE.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_ORANGE, 0xFFF97316.toInt(), 0xFFEA580C.toInt(), 0xFFFDBA74.toInt(), inkBorder = true)
        paintGlass(BlockIds.STAINED_GLASS_CYAN, 0x8822D3EE.toInt(), 0xFF164E63.toInt())
        paintCoralCross(BlockIds.CORAL_PINK, 0xFFF472B6.toInt(), 0xFFFBCFE8.toInt())
        paintPlantCross(BlockIds.KELP_BLOCK, 0xFF059669.toInt(), 0xFF34D399.toInt(), blossom = null)

        // Functional & Special
        paintTorch(BlockIds.TORCH, flameHi = 0xFFFEF08A.toInt(), flameMid = 0xFFF97316.toInt())
        paintFrame(BlockIds.GLOW_LAMP, 0xFF7DD3FC.toInt(), 0xFF1E293B.toInt(), centerGlow = 0xFFFFFFFF.toInt())
        paintCraftingBench(BlockIds.CRAFTING_BENCH)
        paintFurnace(BlockIds.FURNACE)
        paintFrame(BlockIds.CHEST, 0xFFD97706.toInt(), 0xFF451A03.toInt(), centerGlow = 0xFFFACC15.toInt())
        paintBookshelf(BlockIds.BOOKSHELF)
        paintTnt(BlockIds.TNT)
        paintFrame(BlockIds.SCRIPT_BLOCK, 0xFFFACC15.toInt(), 0xFF1E2229.toInt(), centerGlow = 0xFF2563EB.toInt())
        paintFrame(BlockIds.BOSS_ALTAR, 0xFF7C3AED.toInt(), 0xFF0F172A.toInt(), centerGlow = 0xFF22D3EE.toInt())
        paintLiquid(BlockIds.INK_SLUDGE, 0xFF1E1B4B.toInt(), 0xFF7C3AED.toInt(), 0xFF020617.toInt())
        paintFrame(BlockIds.HEALING_TOTEM, 0xFF10B981.toInt(), 0xFF064E3B.toInt(), centerGlow = 0xFFFEF08A.toInt())
        paintLogBark(BlockIds.CACTUS, 0xFF2D6A4F.toInt(), 0xFF1B4332.toInt())
        paintPlantCross(BlockIds.WHEAT_CROP, 0xFFD97706.toInt(), 0xFFFACC15.toInt(), blossom = 0xFFFEF08A.toInt())
        paintMetalBlock(BlockIds.TITAN_CORE_BLOCK, 0xFF14B8A6.toInt(), 0xFF99F6E4.toInt())

        // V2 Expanded
        paintFrame(BlockIds.GRAVESTONE, 0xFF475569.toInt(), 0xFF0F172A.toInt(), centerGlow = 0xFF22D3EE.toInt())
        paintLogBark(BlockIds.SAKURA_LOG, 0xFF6B1D45.toInt(), 0xFF3B0726.toInt())
        paintLogTop(93, 0xFFF9A8D4.toInt(), 0xFF831843.toInt())
        paintPlanks(BlockIds.SAKURA_PLANKS, 0xFFFBCFE8.toInt(), 0xFFBE185D.toInt())
        paintLeaves(BlockIds.SAKURA_LEAVES, 0xFFF472B6.toInt(), 0xFFFCE7F3.toInt(), 0xFFDB2777.toInt())
        paintLeaves(BlockIds.AUTUMN_LEAVES, 0xFFF97316.toInt(), 0xFFFACC15.toInt(), 0xFFB91C1C.toInt())
        paintMetalBlock(BlockIds.AMETHYST_BLOCK, 0xFF9333EA.toInt(), 0xFFF0ABFC.toInt())
        paintCrystalSpire(BlockIds.AMETHYST_CLUSTER, 0xFFE879F9.toInt(), 0xFF9333EA.toInt())
        paintStone(BlockIds.BASALT, 0xFF1E293B.toInt(), 0xFF020617.toInt(), 0xFF475569.toInt())
        paintOre(BlockIds.MAGMA_ROCK, 0xFFF97316.toInt(), 0xFFFEF08A.toInt())
        paintSolidBrush(BlockIds.MARBLE, 0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt(), inkBorder = true)
        paintLogBark(BlockIds.MARBLE_PILLAR, 0xFFF1F5F9.toInt(), 0xFF94A3B8.toInt())
        paintLogTop(95, 0xFFFFFFFF.toInt(), 0xFF94A3B8.toInt())
        paintSolidBrush(BlockIds.TERRACOTTA_RED, 0xFFB91C1C.toInt(), 0xFF7F1D1D.toInt(), 0xFFEF4444.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.TERRACOTTA_TEAL, 0xFF0D9488.toInt(), 0xFF115E59.toInt(), 0xFF2DD4BF.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.TERRACOTTA_GOLD, 0xFFD97706.toInt(), 0xFF92400E.toInt(), 0xFFFBBF24.toInt(), inkBorder = true)
        paintFrame(BlockIds.GLAZED_MOSAIC, 0xFF2563EB.toInt(), 0xFFFACC15.toInt(), centerGlow = 0xFFEC4899.toInt())
        paintSolidBrush(BlockIds.MOSS_CARPET, 0xFF4A7C59.toInt(), 0xFF345E41.toInt(), 0xFF74A882.toInt(), inkBorder = false)

        paintBrick(BlockIds.MUD_BRICK, 0xFF78350F.toInt(), 0xFF451A03.toInt(), 0xFF92400E.toInt())
        paintSolidBrush(BlockIds.MUSHROOM_RED, 0xFFDC2626.toInt(), 0xFF991B1B.toInt(), 0xFFF8FAFC.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.MUSHROOM_PURPLE, 0xFF9333EA.toInt(), 0xFF581C87.toInt(), 0xFF67E8F9.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.MUSHROOM_STEM, 0xFFFDE68A.toInt(), 0xFFD97706.toInt(), 0xFFFFFBEB.toInt(), inkBorder = false)
        paintBrick(BlockIds.PRISMARINE, 0xFF0EA5E9.toInt(), 0xFF0369A1.toInt(), 0xFF67E8F9.toInt())
        paintFrame(BlockIds.SEA_LANTERN, 0xFF67E8F9.toInt(), 0xFF0E7490.toInt(), centerGlow = 0xFFFFFFFF.toInt())
        paintFrame(BlockIds.PAPER_LANTERN, 0xFFFDA4AF.toInt(), 0xFF9F1239.toInt(), centerGlow = 0xFFFEF08A.toInt())
        paintGlass(BlockIds.BOUNCE_SLIME, 0xCC4ADE80.toInt(), 0xFF15803D.toInt())
        paintBrick(BlockIds.HONEYCOMB_BLOCK, 0xFFF59E0B.toInt(), 0xFFB45309.toInt(), 0xFFFEF08A.toInt())
        paintGrate(BlockIds.GOLDEN_BARS, 0xFFFACC15.toInt(), 0xFFB45309.toInt())
        paintSolidBrush(BlockIds.WOOL_BLACK, 0xFF1E2229.toInt(), 0xFF0F172A.toInt(), 0xFF334155.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_PINK, 0xFFF472B6.toInt(), 0xFFDB2777.toInt(), 0xFFFCE7F3.toInt(), inkBorder = true)
        paintSolidBrush(BlockIds.WOOL_CYAN, 0xFF06B6D4.toInt(), 0xFF0E7490.toInt(), 0xFF67E8F9.toInt(), inkBorder = true)
        paintGlass(BlockIds.STAINED_GLASS_MAGENTA, 0x88E879F9.toInt(), 0xFF701A75.toInt())
        paintGlass(BlockIds.STAINED_GLASS_GOLD, 0x88FBBF24.toInt(), 0xFF92400E.toInt())
        paintMetalBlock(BlockIds.QUARTZ_BLOCK, 0xFFF1F5F9.toInt(), 0xFFFFFFFF.toInt())
        paintBrick(BlockIds.CRYSTAL_BRICK, 0xFFC084FC.toInt(), 0xFF6B21A8.toInt(), 0xFF22D3EE.toInt())
        paintStone(BlockIds.VOLCANIC_ASH, 0xFF475569.toInt(), 0xFF283548.toInt(), 0xFF64748B.toInt())
        paintSolidBrush(BlockIds.SAVANNA_GRASS, 0xFFE2A83B.toInt(), 0xFFC58B22.toInt(), 0xFFF3C668.toInt(), inkBorder = false)
        paintGrassSide(94, 0xFFE2A83B.toInt(), 0xFFC58B22.toInt())
        paintLogBark(BlockIds.BAMBOO_BLOCK, 0xFF84CC16.toInt(), 0xFF3F6212.toInt())
        paintPlanks(BlockIds.BARREL, 0xFF92400E.toInt(), 0xFF1E2229.toInt())
        paintLogTop(96, 0xFFD97706.toInt(), 0xFF1E2229.toInt())

        // V3 Biome Grass Sides (97=Lavender, 98=Autumn, 99=Sage)
        paintGrassSide(97, 0xFFA78BFA.toInt(), 0xFF7C3AED.toInt())
        paintGrassSide(98, 0xFFEA580C.toInt(), 0xFFC2410C.toInt())
        paintGrassSide(99, 0xFF84A98C.toInt(), 0xFF52796F.toInt())

        // V3 Redstone & Logic Circuit Tiles (121..149, 380..397)
        paintWireTile(BlockIds.WIRE_CABLE, 0xFF7F1D1D.toInt(), 0xFF991B1B.toInt())
        paintWireTile(BlockIds.WIRE_CABLE_ON, 0xFFEF4444.toInt(), 0xFFFEF08A.toInt())
        paintFrame(BlockIds.WIRE_CROSSOVER, 0xFF475569.toInt(), 0xFF1E293B.toInt(), centerGlow = 0xFFF59E0B.toInt())
        paintMetalBlock(BlockIds.POWER_BLOCK, 0xFFDC2626.toInt(), 0xFFFCA5A5.toInt())
        paintFrame(BlockIds.WIRE_LEVER, 0xFF64748B.toInt(), 0xFF1E293B.toInt(), centerGlow = 0xFF94A3B8.toInt())
        paintFrame(BlockIds.WIRE_LEVER_ON, 0xFF22C55E.toInt(), 0xFF14532D.toInt(), centerGlow = 0xFFFEF08A.toInt())
        paintMetalBlock(BlockIds.WIRE_BUTTON, 0xFF94A3B8.toInt(), 0xFFE2E8F0.toInt())
        paintMetalBlock(BlockIds.WIRE_BUTTON_ON, 0xFFFACC15.toInt(), 0xFFFEF9C3.toInt())
        paintFrame(BlockIds.PRESSURE_PLATE, 0xFFCBD5E1.toInt(), 0xFF475569.toInt(), centerGlow = 0xFF94A3B8.toInt())
        paintFrame(BlockIds.PRESSURE_PLATE_ON, 0xFF38BDF8.toInt(), 0xFF0369A1.toInt(), centerGlow = 0xFFE0F2FE.toInt())
        paintFrame(BlockIds.DAYLIGHT_SENSOR, 0xFF1E3A8A.toInt(), 0xFF0F172A.toInt(), centerGlow = 0xFF64748B.toInt())
        paintFrame(BlockIds.DAYLIGHT_SENSOR_ON, 0xFF0284C7.toInt(), 0xFF0F172A.toInt(), centerGlow = 0xFFFDE047.toInt())
        paintFrame(BlockIds.DETECTOR_BLOCK, 0xFF475569.toInt(), 0xFF0F172A.toInt(), centerGlow = 0xFF94A3B8.toInt())
        paintFrame(BlockIds.DETECTOR_BLOCK_ON, 0xFF7F1D1D.toInt(), 0xFF0F172A.toInt(), centerGlow = 0xFFEF4444.toInt())
        paintFrame(BlockIds.TIMER_CLOCK, 0xFF5B21B6.toInt(), 0xFF1E1B4B.toInt(), centerGlow = 0xFFA855F7.toInt())
        paintFrame(BlockIds.TIMER_CLOCK_ON, 0xFF7C3AED.toInt(), 0xFF1E1B4B.toInt(), centerGlow = 0xFFF0ABFC.toInt())
        paintTorch(BlockIds.SIGNAL_TORCH, flameHi = 0xFFFCA5A5.toInt(), flameMid = 0xFFEF4444.toInt())
        paintTorch(BlockIds.SIGNAL_TORCH_OFF, flameHi = 0xFF7F1D1D.toInt(), flameMid = 0xFF450A0A.toInt())
        paintCircuitChip(BlockIds.WIRE_REPEATER, 0xFF64748B.toInt(), 0xFF991B1B.toInt(), active = false)
        paintCircuitChip(BlockIds.WIRE_REPEATER_ON, 0xFF64748B.toInt(), 0xFFF97316.toInt(), active = true)
        paintCircuitChip(BlockIds.WIRE_COMPARATOR, 0xFF0F766E.toInt(), 0xFF134E4A.toInt(), active = false)
        paintCircuitChip(BlockIds.WIRE_COMPARATOR_ON, 0xFF0F766E.toInt(), 0xFF2DD4BF.toInt(), active = true)
        paintCircuitChip(BlockIds.GATE_AND, 0xFF1E40AF.toInt(), 0xFF93C5FD.toInt(), active = false)
        paintCircuitChip(BlockIds.GATE_AND_ON, 0xFF2563EB.toInt(), 0xFFFEF08A.toInt(), active = true)
        paintCircuitChip(BlockIds.GATE_OR, 0xFF166534.toInt(), 0xFF86EFAC.toInt(), active = false)
        paintCircuitChip(BlockIds.GATE_OR_ON, 0xFF16A34A.toInt(), 0xFFFEF08A.toInt(), active = true)
        paintCircuitChip(BlockIds.GATE_XOR, 0xFF854D0E.toInt(), 0xFFFDE047.toInt(), active = false)
        paintCircuitChip(BlockIds.GATE_XOR_ON, 0xFFCA8A04.toInt(), 0xFFFFFFFF.toInt(), active = true)
        paintCircuitChip(BlockIds.GATE_NAND, 0xFFBE185D.toInt(), 0xFFFCE7F3.toInt(), active = true)
        paintCircuitChip(BlockIds.GATE_NAND_OFF, 0xFF831843.toInt(), 0xFF9D174D.toInt(), active = false)
        paintCircuitChip(BlockIds.GATE_LATCH, 0xFF4C1D95.toInt(), 0xFFA78BFA.toInt(), active = false)
        paintCircuitChip(BlockIds.GATE_LATCH_ON, 0xFF6D28D9.toInt(), 0xFFF0ABFC.toInt(), active = true)
        paintFrame(BlockIds.WIRE_LAMP, 0xFF78350F.toInt(), 0xFF1E2229.toInt(), centerGlow = 0xFF92400E.toInt())
        paintFrame(BlockIds.WIRE_LAMP_ON, 0xFFFACC15.toInt(), 0xFF78350F.toInt(), centerGlow = 0xFFFEF9C3.toInt())
        paintFrame(BlockIds.PISTON_BLOCK, 0xFF94A3B8.toInt(), 0xFF334155.toInt(), centerGlow = 0xFFD97706.toInt())
        paintFrame(BlockIds.PISTON_EXTENDED, 0xFF64748B.toInt(), 0xFF1E293B.toInt(), centerGlow = 0xFFB45309.toInt())
        paintFrame(BlockIds.STICKY_PISTON, 0xFF4ADE80.toInt(), 0xFF15803D.toInt(), centerGlow = 0xFF86EFAC.toInt())
        paintFrame(BlockIds.STICKY_PISTON_EXTENDED, 0xFF22C55E.toInt(), 0xFF14532D.toInt(), centerGlow = 0xFF16A34A.toInt())
        paintPlanks(BlockIds.PISTON_HEAD, 0xFFD97706.toInt(), 0xFF451A03.toInt())
        paintPlanks(BlockIds.SIGNAL_DOOR, 0xFF92400E.toInt(), 0xFF1E2229.toInt())
        paintPlanks(BlockIds.SIGNAL_DOOR_OPEN, 0xFFD97706.toInt(), 0xFF451A03.toInt())
        paintFrame(BlockIds.NOTE_SYNTH, 0xFFBE185D.toInt(), 0xFF500724.toInt(), centerGlow = 0xFFF472B6.toInt())
        paintFrame(BlockIds.NOTE_SYNTH_ON, 0xFFEC4899.toInt(), 0xFF831843.toInt(), centerGlow = 0xFFFEF08A.toInt())
        paintFrame(BlockIds.LAUNCH_PAD, 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt(), centerGlow = 0xFF38BDF8.toInt())
        paintFrame(BlockIds.LAUNCH_PAD_ON, 0xFF06B6D4.toInt(), 0xFF0E7490.toInt(), centerGlow = 0xFFE0F2FE.toInt())
        paintBrick(BlockIds.CONVEYOR_BELT, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 0xFFFACC15.toInt())
        paintFurnace(BlockIds.DISPENSER_TURRET)

        // V3 Flora, Slabs & Architecture (398..416)
        paintPlantCross(BlockIds.WILDFLOWER_RED, 0xFF4D8C57.toInt(), 0xFF74B46C.toInt(), blossom = 0xFFEF4444.toInt())
        paintPlantCross(BlockIds.WILDFLOWER_BLUE, 0xFF4D8C57.toInt(), 0xFF74B46C.toInt(), blossom = 0xFF38BDF8.toInt())
        paintPlantCross(BlockIds.WILDFLOWER_GOLD, 0xFF52796F.toInt(), 0xFF84A98C.toInt(), blossom = 0xFFFACC15.toInt())
        paintPlantCross(BlockIds.TALL_MEADOW_GRASS, 0xFF5E9E56.toInt(), 0xFF84A98C.toInt(), blossom = null)
        paintPlantCross(BlockIds.GLOW_SHROOM_SMALL, 0xFFFDE68A.toInt(), 0xFFE2E8F0.toInt(), blossom = 0xFFC084FC.toInt())
        paintPlantCross(BlockIds.AUTUMN_SHRUB, 0xFFD97706.toInt(), 0xFFF97316.toInt(), blossom = 0xFFFACC15.toInt())
        paintStone(BlockIds.LIMESTONE, 0xFFE7E0D0.toInt(), 0xFFB8AF9E.toInt(), 0xFFF5F1E6.toInt())
        paintBrick(BlockIds.LIMESTONE_BRICK, 0xFFD6CEBE.toInt(), 0xFFA39A88.toInt(), 0xFFEDE7DA.toInt())
        paintSolidBrush(BlockIds.CHALK_SLAB, 0xFFFDF2F8.toInt(), 0xFFFCE7F3.toInt(), 0xFFFFFFFF.toInt(), inkBorder = true)
        paintPlanks(BlockIds.OAK_SLAB, 0xFFD97706.toInt(), 0xFF78350F.toInt())
        paintLogBark(BlockIds.SANDSTONE_PILLAR, 0xFFFBBF24.toInt(), 0xFFB45309.toInt())
        paintGrate(BlockIds.COPPER_GRATE, 0xFFEA580C.toInt(), 0xFF7C2D12.toInt())
        paintCoralCross(BlockIds.TURQUOISE_CORAL, 0xFF14B8A6.toInt(), 0xFF99F6E4.toInt())
        paintSolidBrush(BlockIds.LAVENDER_GRASS, 0xFFA78BFA.toInt(), 0xFF8B5CF6.toInt(), 0xFFC4B5FD.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.AUTUMN_GRASS, 0xFFEA580C.toInt(), 0xFFC2410C.toInt(), 0xFFFDBA74.toInt(), inkBorder = false)
        paintSolidBrush(BlockIds.SAGE_GRASS, 0xFF84A98C.toInt(), 0xFF52796F.toInt(), 0xFFA3C4AB.toInt(), inkBorder = false)
        paintBrick(BlockIds.PEBBLE_PATH, 0xFFCBD5E1.toInt(), 0xFF64748B.toInt(), 0xFFF1F5F9.toInt())
        paintBrick(BlockIds.ROOF_SHINGLES, 0xFF475569.toInt(), 0xFF1E293B.toInt(), 0xFF64748B.toInt())
        paintLeaves(BlockIds.CHERRY_PETALS, 0xFFF9A8D4.toInt(), 0xFFFCE7F3.toInt(), 0xFFF472B6.toInt())

        // Non-block Item Sprite Tiles (260..372) for Inventory & Hotbar Pixel Icons!
        paintItemIcons()
    }

    private fun paintItemIcons() {
        paintStickIcon(BlockIds.STICK, 0xFF92400E.toInt())
        paintGemIcon(BlockIds.COAL_CHUNK, 0xFF1E293B.toInt(), 0xFF475569.toInt())
        paintIngotIcon(BlockIds.COPPER_INGOT, 0xFFEA580C.toInt(), 0xFFFDBA74.toInt())
        paintIngotIcon(BlockIds.IRON_INGOT, 0xFFE2E8F0.toInt(), 0xFFFFFFFF.toInt())
        paintIngotIcon(BlockIds.GOLD_INGOT, 0xFFFACC15.toInt(), 0xFFFEF9C3.toInt())
        paintGemIcon(BlockIds.COBALT_GEM, 0xFF2563EB.toInt(), 0xFF93C5FD.toInt())
        paintGemIcon(BlockIds.PRISMITE_SHARD, 0xFFEC4899.toInt(), 0xFF67E8F9.toInt())
        paintGemIcon(BlockIds.EMBERSTONE_GEM, 0xFFF97316.toInt(), 0xFFFDE047.toInt())
        paintIngotIcon(BlockIds.STARSTEEL_INGOT, 0xFF06B6D4.toInt(), 0xFFE0F2FE.toInt())
        paintGemIcon(BlockIds.AMETHYST_SHARD, 0xFFA855F7.toInt(), 0xFFF0ABFC.toInt())

        paintFoodIcon(BlockIds.RAW_MEAT, 0xFFF87171.toInt(), 0xFFFEE2E2.toInt())
        paintFoodIcon(BlockIds.COOKED_MEAT, 0xFFB45309.toInt(), 0xFFFDE68A.toInt())
        paintFoodIcon(BlockIds.PAINT_APPLE, 0xFFEF4444.toInt(), 0xFF4ADE80.toInt())
        paintFoodIcon(BlockIds.BREAD, 0xFFF59E0B.toInt(), 0xFFFEF3C7.toInt())
        paintFoodIcon(BlockIds.SAKURA_MOCHI, 0xFFF472B6.toInt(), 0xFFFCE7F3.toInt())
        paintFoodIcon(BlockIds.GLOW_BERRY, 0xFF22D3EE.toInt(), 0xFFE0F2FE.toInt())
        paintIngotIcon(BlockIds.BONE_TREAT, 0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt())
        paintGemIcon(BlockIds.INK_DROP, 0xFF312E81.toInt(), 0xFF7C3AED.toInt())
        paintDustIcon(BlockIds.REDWIRE_DUST, 0xFFEF4444.toInt(), 0xFFFCA5A5.toInt())

        val tierCols = listOf(0xFFB45309, 0xFF64748B, 0xFFEA580C, 0xFFCBD5E1, 0xFFFACC15, 0xFF2563EB, 0xFFEC4899, 0xFFF97316, 0xFF22D3EE)
        tierCols.forEachIndexed { idx, col ->
            paintPickaxeIcon(BlockIds.WOOD_PICKAXE + idx, col.toInt())
            paintSwordIcon(BlockIds.WOOD_SWORD + idx, col.toInt())
        }
        paintAxeIcon(BlockIds.COPPER_AXE, 0xFFEA580C.toInt())
        paintAxeIcon(BlockIds.IRON_AXE, 0xFFCBD5E1.toInt())
        paintAxeIcon(BlockIds.COBALT_AXE, 0xFF2563EB.toInt())
        paintAxeIcon(BlockIds.EMBERSTONE_AXE, 0xFFF97316.toInt())
        paintAxeIcon(BlockIds.STARSTEEL_AXE, 0xFF22D3EE.toInt())

        paintShovelIcon(BlockIds.WOOD_SHOVEL, 0xFFB45309.toInt())
        paintShovelIcon(BlockIds.IRON_SHOVEL, 0xFFCBD5E1.toInt())
        paintShovelIcon(BlockIds.COBALT_SHOVEL, 0xFF2563EB.toInt())
        paintShovelIcon(BlockIds.STARSTEEL_SHOVEL, 0xFF22D3EE.toInt())

        paintSwordIcon(BlockIds.COBALT_SPEAR, 0xFF3B82F6.toInt())
        paintBowIcon(BlockIds.OAK_BOW, 0xFFD97706.toInt())
        paintBowIcon(BlockIds.PRISM_CROSSBOW, 0xFFD946EF.toInt())
        paintBowIcon(BlockIds.STARSTEEL_LONGBOW, 0xFF06B6D4.toInt())
        paintStaffIcon(BlockIds.AMETHYST_STAFF, 0xFFA855F7.toInt())
        paintStaffIcon(BlockIds.EMBER_STAFF, 0xFFF97316.toInt())

        val armorCols = listOf(0xFFFDE68A, 0xFFEA580C, 0xFFCBD5E1, 0xFF2563EB, 0xFFEC4899, 0xFF22D3EE)
        armorCols.forEachIndexed { tIdx, col ->
            val base = BlockIds.CANVAS_HELMET + tIdx * 4
            paintArmorIcon(base, col.toInt(), 0)
            paintArmorIcon(base + 1, col.toInt(), 1)
            paintArmorIcon(base + 2, col.toInt(), 2)
            paintArmorIcon(base + 3, col.toInt(), 3)
        }
        paintGemIcon(BlockIds.TITAN_SUMMON_SIGIL, 0xFF14B8A6.toInt(), 0xFFFEF08A.toInt())
        paintGemIcon(BlockIds.VOID_SUMMON_SIGIL, 0xFF7C3AED.toInt(), 0xFFE879F9.toInt())
        paintStaffIcon(BlockIds.PAINT_BRUSH_WAND, 0xFF38BDF8.toInt())

        // V4 Furniture & Decorations
        paintPlanks(BlockIds.CHAIR_OAK, 0xFFB45309.toInt(), 0xFF78350F.toInt())
        paintPlanks(BlockIds.TABLE_OAK, 0xFF92400E.toInt(), 0xFF713F12.toInt())
        paintFrame(BlockIds.SHELF_CABINET, 0xFF78350F.toInt(), 0xFF451A03.toInt(), centerGlow = 0xFFFDE68A.toInt())
        paintSolidBrush(BlockIds.COZY_BED, 0xFFEF4444.toInt(), 0xFFB91C1C.toInt(), 0xFFF87171.toInt(), inkBorder = true)
        paintTorch(BlockIds.GOLDEN_CHANDELIER, 0xFFFEF08A.toInt(), 0xFFFACC15.toInt())
        paintFrame(BlockIds.FLOWER_POT, 0xFFEA580C.toInt(), 0xFFC2410C.toInt(), centerGlow = 0xFF22C55E.toInt())

        // V4 Marine Vegetation
        paintPlantCross(BlockIds.SEA_KELP_STEM, 0xFF065F46.toInt(), 0xFF059669.toInt(), blossom = 0xFF34D399.toInt())
        paintCoralCross(BlockIds.SEA_ANEMONE, 0xFFEC4899.toInt(), 0xFFF472B6.toInt())
        paintCoralCross(BlockIds.GLOW_CORAL_BLUE, 0xFF0284C7.toInt(), 0xFF38BDF8.toInt())
        paintCoralCross(BlockIds.GLOW_CORAL_ORANGE, 0xFFF97316.toInt(), 0xFFFDBA74.toInt())

        // V4 Dungeon & Sunken Ruins Blocks
        paintBrick(BlockIds.DUNGEON_BRICK, 0xFF334155.toInt(), 0xFF0F172A.toInt(), 0xFF64748B.toInt())
        paintGrate(BlockIds.DUNGEON_BARS, 0xFF475569.toInt(), 0xFF1E293B.toInt())
        paintBrick(BlockIds.SUNKEN_PRISMARINE, 0xFF0D9488.toInt(), 0xFF115E59.toInt(), 0xFF2DD4BF.toInt())

        // V4 Elemental Weapons
        paintSwordIcon(BlockIds.FLAME_BLADE, 0xFFEF4444.toInt())
        paintSwordIcon(BlockIds.FROST_RAPIER, 0xFF38BDF8.toInt())
        paintSwordIcon(BlockIds.THUNDER_SCYTHE, 0xFFFACC15.toInt())
        paintAxeIcon(BlockIds.STARSTEEL_WARHAMMER, 0xFF22D3EE.toInt())
        paintBowIcon(BlockIds.CROSSBOW, 0xFFB45309.toInt())
        paintStaffIcon(BlockIds.FIRE_STAFF, 0xFFEF4444.toInt())
        paintStaffIcon(BlockIds.ICE_WAND, 0xFF7DD3FC.toInt())
    }

    private fun clearTileTransparent(tileId: Int) {
        for (y in 0 until TILE_PX) for (x in 0 until TILE_PX) setTilePx(tileId, x, y, 0x00000000)
    }

    private fun setTilePx(tileId: Int, px: Int, py: Int, color: Int) {
        val tx = (tileId % GRID_TILES) * TILE_PX
        val ty = (tileId / GRID_TILES) * TILE_PX
        bitmap.setPixel(tx + px, ty + py, color)
    }

    private fun paintSolidBrush(tileId: Int, base: Int, shade: Int, hi: Int, inkBorder: Boolean) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val edge = inkBorder && (x == 0 || y == 0 || x == 15 || y == 15)
                val stroke = ((x * 3 + y * 5) % 7)
                val c = when {
                    edge -> Color.argb(Color.alpha(base), (Color.red(base) * 0.58f).toInt(), (Color.green(base) * 0.58f).toInt(), (Color.blue(base) * 0.58f).toInt())
                    stroke == 0 -> shade
                    stroke == 3 && (x + y) % 2 == 0 -> hi
                    else -> base
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintGrassSide(tileId: Int, topBase: Int, topDark: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val grassDepth = 3 + ((x * 7 + (x % 3)) % 3) + (if (x % 4 == 1) 1 else 0)
                val c = when {
                    y < grassDepth -> if ((x + y) % 4 == 0) topDark else topBase
                    y == grassDepth -> topDark
                    (x * 7 + y * 11) % 13 == 0 -> 0xFF6B3410.toInt()
                    else -> if ((x * 5 + y * 3) % 6 == 0) 0xFF78350F.toInt() else 0xFF92400E.toInt()
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintStone(tileId: Int, base: Int, dark: Int, light: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val crack = (x in 3..6 && y == 5) || (x in 9..13 && y == 10) || (x == 7 && y in 7..9)
                val c = when {
                    crack -> dark
                    (x * 7 + y * 11) % 9 == 0 -> light
                    (x * 3 + y * 5) % 8 == 0 -> dark
                    else -> base
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintBrick(tileId: Int, body: Int, mortar: Int, accent: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val row = y / 4
                val offset = if (row % 2 == 0) 0 else 4
                val isMortar = (y % 4 == 0) || ((x + offset) % 8 == 0)
                val c = when {
                    isMortar -> mortar
                    (x + y) % 5 == 0 -> accent
                    else -> body
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintLogBark(tileId: Int, bark: Int, groove: Int, birchSpots: Boolean = false) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val c = when {
                    (x == 0 || x == 15) && !birchSpots -> groove
                    birchSpots && (y % 4 == 1 && x in 3..7 || y % 5 == 3 && x in 9..13) -> groove
                    !birchSpots && (x % 3 == 0 && (x + y) % 4 != 0) -> groove
                    else -> bark
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintLogTop(tileId: Int, inner: Int, ring: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val d = maxOf(abs(x - 7.5f), abs(y - 7.5f))
                val c = when {
                    d > 6.6f -> ring
                    d in 3.2f..4.2f || d < 1.5f -> ring
                    else -> inner
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintPlanks(tileId: Int, wood: Int, line: Int, horizontalLines: Int = 4) {
        val step = 16 / horizontalLines
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val isLine = y % step == 0 || ((y / step) % 2 == 0 && x == 8) || ((y / step) % 2 == 1 && x == 3)
                setTilePx(tileId, x, y, if (isLine) line else wood)
            }
        }
    }

    private fun paintLeaves(tileId: Int, base: Int, hi: Int, dark: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val c = when {
                    (x + y) % 4 == 0 -> dark
                    (x * 3 + y * 2) % 5 == 0 -> hi
                    else -> base
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintLiquid(tileId: Int, base: Int, ripple: Int, highlight: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val wave = ((x + y * 2) % 6 == 0)
                val c = when {
                    wave -> highlight
                    (x + y) % 4 == 0 -> ripple
                    else -> base
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintGlass(tileId: Int, fill: Int, border: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val edge = x == 0 || y == 0 || x == 15 || y == 15
                val glint = (x in 3..5 && y == 3) || (x == 3 && y in 3..5) || (x in 10..12 && y == 11)
                setTilePx(tileId, x, y, when {
                    edge -> border
                    glint -> 0xDDFFFFFF.toInt()
                    else -> fill
                })
            }
        }
    }

    private fun paintGrate(tileId: Int, bar: Int, shade: Int) {
        clearTileTransparent(tileId)
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                if (x % 4 == 0 || y % 4 == 0 || x == 15 || y == 15) {
                    setTilePx(tileId, x, y, if ((x + y) % 2 == 0) bar else shade)
                }
            }
        }
    }

    private fun paintOre(tileId: Int, oreColor: Int, glint: Int) {
        paintStone(tileId, 0xFF64748B.toInt(), 0xFF334155.toInt(), 0xFF94A3B8.toInt())
        val spots = listOf(3 to 4, 4 to 4, 4 to 5, 10 to 3, 11 to 4, 6 to 10, 7 to 10, 7 to 11, 11 to 11, 12 to 12)
        for ((sx, sy) in spots) {
            setTilePx(tileId, sx, sy, oreColor)
            setTilePx(tileId, sx - 1, sy, 0xFF1E2229.toInt())
        }
        setTilePx(tileId, 4, 4, glint)
        setTilePx(tileId, 11, 4, glint)
        setTilePx(tileId, 7, 10, glint)
    }

    private fun paintMetalBlock(tileId: Int, fill: Int, shine: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val edge = x == 0 || y == 0 || x == 15 || y == 15
                val bevel = x == 1 || y == 1 || (x in 3..6 && y == 3)
                setTilePx(tileId, x, y, when {
                    edge -> 0xFF1E2229.toInt()
                    bevel -> shine
                    else -> fill
                })
            }
        }
    }

    private fun paintFrame(tileId: Int, fill: Int, border: Int, centerGlow: Int? = null) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val outer = x <= 1 || y <= 1 || x >= 14 || y >= 14
                val diag = x == y || x + y == 15
                val center = centerGlow != null && x in 5..10 && y in 5..10
                setTilePx(tileId, x, y, when {
                    outer -> border
                    center -> centerGlow!!
                    diag -> border
                    else -> fill
                })
            }
        }
    }

    private fun paintWireTile(tileId: Int, wire: Int, core: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val center = x in 5..10 || y in 5..10
                val inner = (x in 7..8 && y in 2..13) || (y in 7..8 && x in 2..13)
                val c = when {
                    inner -> core
                    center -> wire
                    else -> 0xFF334155.toInt()
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintCircuitChip(tileId: Int, plate: Int, diode: Int, active: Boolean) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val border = x == 0 || y == 0 || x == 15 || y == 15
                val arrow = (y in 3..12 && (abs(x - 7.5f) <= (y - 2) * 0.45f))
                val pin = (x in 6..9 && y in 4..7) || (x in 6..9 && y in 10..12)
                val c = when {
                    border -> 0xFF0F172A.toInt()
                    pin -> if (active) 0xFFFEF08A.toInt() else diode
                    arrow -> diode
                    else -> plate
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }

    private fun paintTorch(tileId: Int, flameHi: Int, flameMid: Int) {
        clearTileTransparent(tileId)
        for (y in 2..5) for (x in 6..9) {
            if ((x == 6 || x == 9) && y == 2) continue
            setTilePx(tileId, x, y, if (y <= 3 && x in 7..8) flameHi else flameMid)
        }
        for (y in 6..15) for (x in 7..8) {
            setTilePx(tileId, x, y, if (y % 2 == 0) 0xFF78350F.toInt() else 0xFF92400E.toInt())
        }
    }

    private fun paintPlantCross(tileId: Int, stemDark: Int, stemLight: Int, blossom: Int?) {
        clearTileTransparent(tileId)
        val stalks = listOf(4, 8, 12)
        for (sx in stalks) {
            val topY = if (sx == 8) 3 else 5
            for (y in topY..15) {
                val xOff = if ((y + sx) % 4 == 0) 1 else 0
                setTilePx(tileId, (sx + xOff).coerceIn(0, 15), y, if (y % 2 == 0) stemDark else stemLight)
                if (y > 9 && sx - 1 >= 0 && y % 3 == 0) {
                    setTilePx(tileId, sx - 1, y, stemLight)
                }
            }
            if (blossom != null) {
                for (dx in -1..1) for (dy in -1..1) {
                    val bx = (sx + dx).coerceIn(0, 15)
                    val by = (topY + dy).coerceIn(0, 15)
                    setTilePx(tileId, bx, by, if (dx == 0 && dy == 0) 0xFFFEF9C3.toInt() else blossom)
                }
            }
        }
    }

    private fun paintCoralCross(tileId: Int, cMain: Int, cLight: Int) {
        clearTileTransparent(tileId)
        for (y in 4..15) {
            setTilePx(tileId, 7, y, cMain)
            setTilePx(tileId, 8, y, cLight)
            if (y in 5..10) {
                setTilePx(tileId, 5, y, cMain)
                setTilePx(tileId, 11, y, cLight)
            }
            if (y == 10) for (x in 5..11) setTilePx(tileId, x, y, cMain)
        }
    }

    private fun paintCrystalSpire(tileId: Int, bright: Int, dark: Int) {
        clearTileTransparent(tileId)
        for (y in 2..15) {
            val half = ((y - 1) / 3).coerceIn(1, 5)
            for (x in (8 - half)..(7 + half)) {
                setTilePx(tileId, x, y, if (x < 8) bright else dark)
            }
        }
    }

    private fun paintStickIcon(tileId: Int, col: Int) {
        clearTileTransparent(tileId)
        for (i in 2..13) {
            setTilePx(tileId, i, 15 - i, col)
            if (i < 13) setTilePx(tileId, i + 1, 15 - i, 0xFF451A03.toInt())
        }
    }

    private fun paintIngotIcon(tileId: Int, main: Int, shine: Int) {
        clearTileTransparent(tileId)
        for (y in 5..11) for (x in 3..12) {
            val border = y == 5 || y == 11 || x == 3 || x == 12
            setTilePx(tileId, x, y, when {
                border -> 0xFF1E2229.toInt()
                y in 6..7 -> shine
                else -> main
            })
        }
    }

    private fun paintGemIcon(tileId: Int, main: Int, shine: Int) {
        clearTileTransparent(tileId)
        for (y in 2..13) {
            val w = 6 - abs(y - 7)
            for (x in (8 - w)..(7 + w)) {
                val border = x == 8 - w || x == 7 + w || y == 2 || y == 13
                setTilePx(tileId, x, y, when {
                    border -> 0xFF1E2229.toInt()
                    x < 8 && y < 8 -> shine
                    else -> main
                })
            }
        }
    }

    private fun paintDustIcon(tileId: Int, main: Int, shine: Int) {
        clearTileTransparent(tileId)
        val dots = listOf(7 to 4, 9 to 5, 5 to 7, 8 to 7, 10 to 8, 6 to 10, 8 to 11, 11 to 10, 4 to 11)
        for ((dx, dy) in dots) {
            setTilePx(tileId, dx, dy, main)
            setTilePx(tileId, dx + 1, dy, shine)
            setTilePx(tileId, dx, dy + 1, main)
        }
    }

    private fun paintFoodIcon(tileId: Int, main: Int, accent: Int) {
        clearTileTransparent(tileId)
        for (y in 4..12) for (x in 4..11) {
            val edge = x == 4 || x == 11 || y == 4 || y == 12
            setTilePx(tileId, x, y, if (edge) 0xFF1E2229.toInt() else if (y in 5..6) accent else main)
        }
        setTilePx(tileId, 8, 3, accent)
    }

    private fun paintPickaxeIcon(tileId: Int, headCol: Int) {
        clearTileTransparent(tileId)
        for (i in 3..13) setTilePx(tileId, i, 15 - i, 0xFF78350F.toInt())
        for (x in 5..12) {
            setTilePx(tileId, x, 3, headCol)
            setTilePx(tileId, x, 4, headCol)
        }
        setTilePx(tileId, 12, 5, headCol); setTilePx(tileId, 12, 6, headCol); setTilePx(tileId, 12, 7, headCol)
    }

    private fun paintSwordIcon(tileId: Int, bladeCol: Int) {
        clearTileTransparent(tileId)
        for (i in 2..10) {
            setTilePx(tileId, 15 - i, i, bladeCol)
            setTilePx(tileId, 14 - i, i, bladeCol)
        }
        setTilePx(tileId, 4, 10, 0xFF1E2229.toInt()); setTilePx(tileId, 6, 12, 0xFF1E2229.toInt())
        setTilePx(tileId, 5, 11, 0xFF78350F.toInt()); setTilePx(tileId, 3, 13, 0xFF78350F.toInt())
    }

    private fun paintAxeIcon(tileId: Int, headCol: Int) {
        clearTileTransparent(tileId)
        for (i in 3..13) setTilePx(tileId, i, 15 - i, 0xFF78350F.toInt())
        for (y in 3..7) for (x in 8..13) setTilePx(tileId, x, y, headCol)
    }

    private fun paintShovelIcon(tileId: Int, headCol: Int) {
        clearTileTransparent(tileId)
        for (i in 3..11) setTilePx(tileId, i, 15 - i, 0xFF78350F.toInt())
        for (y in 2..6) for (x in 10..13) setTilePx(tileId, x, y, headCol)
    }

    private fun paintBowIcon(tileId: Int, bowCol: Int) {
        clearTileTransparent(tileId)
        for (y in 2..13) {
            val curve = if (y in 5..10) 11 else 9
            setTilePx(tileId, curve, y, bowCol)
            setTilePx(tileId, 5, y, 0xFFE2E8F0.toInt())
        }
    }

    private fun paintStaffIcon(tileId: Int, gemCol: Int) {
        clearTileTransparent(tileId)
        for (i in 3..13) setTilePx(tileId, i, 15 - i, 0xFF78350F.toInt())
        for (y in 2..5) for (x in 10..13) setTilePx(tileId, x, y, gemCol)
    }

    private fun paintArmorIcon(tileId: Int, col: Int, slot: Int) {
        clearTileTransparent(tileId)
        when (slot) {
            0 -> for (y in 4..11) for (x in 4..11) if (!(y > 8 && x in 6..9)) setTilePx(tileId, x, y, col)
            1 -> for (y in 3..12) for (x in 3..12) if (y < 6 || x in 5..10) setTilePx(tileId, x, y, col)
            2 -> for (y in 3..12) for (x in 4..11) if (y < 7 || x in 4..6 || x in 9..11) setTilePx(tileId, x, y, col)
            else -> for (y in 7..13) for (x in 3..12) if (x in 4..6 || x in 9..11 || y > 10) setTilePx(tileId, x, y, col)
        }
    }

    private fun paintCraftingBench(tileId: Int) {
        paintPlanks(tileId, 0xFFD97706.toInt(), 0xFF451A03.toInt())
        for (y in 3..11) {
            for (x in 3..11) {
                if (x % 3 == 0 || y % 3 == 0) setTilePx(tileId, x, y, 0xFF1E2229.toInt())
                else setTilePx(tileId, x, y, 0xFFFEF3C7.toInt())
            }
        }
    }

    private fun paintFurnace(tileId: Int) {
        paintBrick(tileId, 0xFF64748B.toInt(), 0xFF1E293B.toInt(), 0xFF94A3B8.toInt())
        for (y in 8..13) {
            for (x in 4..11) {
                setTilePx(tileId, x, y, if (y >= 11) 0xFFF97316.toInt() else 0xFF0F172A.toInt())
            }
        }
    }

    private fun paintBookshelf(tileId: Int) {
        paintPlanks(tileId, 0xFF92400E.toInt(), 0xFF451A03.toInt(), horizontalLines = 2)
        val bookColors = listOf(0xFFEF4444.toInt(), 0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFFEAB308.toInt())
        for (x in 2..13) {
            val col = bookColors[x % bookColors.size]
            for (y in 2..6) setTilePx(tileId, x, y, if (x % 2 == 0) col else 0xFF1E2229.toInt())
            for (y in 10..14) setTilePx(tileId, x, y, if (x % 2 == 1) col else 0xFF1E2229.toInt())
        }
    }

    private fun paintTnt(tileId: Int) {
        for (y in 0 until TILE_PX) {
            for (x in 0 until TILE_PX) {
                val c = when {
                    x == 0 || x == 15 || y == 0 || y == 15 -> 0xFF1E2229.toInt()
                    y in 5..10 -> 0xFFF8FAFC.toInt()
                    else -> 0xFFDC2626.toInt()
                }
                setTilePx(tileId, x, y, c)
            }
        }
    }
}
