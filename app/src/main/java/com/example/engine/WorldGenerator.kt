package com.example.engine

import com.example.model.BlockIds
import com.example.model.WorldType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class BiomeKind {
    PAINTED_PLAINS,
    BIRCH_OAK_FOREST,
    RED_DESERT,
    FROST_PEAKS,
    EMERALD_JUNGLE,
    SAKURA_GROVE,
    AMETHYST_CANYON,
    VOLCANIC_WASTES,
    MUSHROOM_BOG,
    GOLDEN_SAVANNA,
    AUTUMN_WOODS,
    CRYSTAL_GLACIER,
    CRIMSON_BADLANDS,
    BAMBOO_HIGHLANDS,
    LAVENDER_MEADOW,
    CORAL_SHORES
}

class WorldGenerator(
    private val seed: Long,
    private val worldType: WorldType
) {
    private val noise = NoiseGen(seed)

    private fun stretch01(v: Float): Float = ((v - 0.5f) * 2.6f + 0.5f).coerceIn(0f, 1f)

    fun sampleBiomeAt(wx: Int, wz: Int): BiomeKind {
        if (worldType == WorldType.FLAT) return BiomeKind.PAINTED_PLAINS
        if (worldType == WorldType.INFINITE_SEA) return BiomeKind.CORAL_SHORES

        val temp = stretch01(noise.fbm2D(wx * 0.017f, wz * 0.017f, octaves = 2, salt = 901L))
        val moist = stretch01(noise.fbm2D(wx * 0.017f, wz * 0.017f, octaves = 2, salt = 902L))
        val magic = stretch01(noise.fbm2D(wx * 0.014f, wz * 0.014f, octaves = 2, salt = 903L))

        // Special magical / extreme biomes take top/bottom magic bands cleanly
        if (magic > 0.78f) {
            return when {
                temp > 0.55f -> BiomeKind.VOLCANIC_WASTES
                temp < 0.35f -> BiomeKind.CRYSTAL_GLACIER
                moist > 0.52f -> BiomeKind.SAKURA_GROVE
                else -> BiomeKind.AMETHYST_CANYON
            }
        }
        if (magic < 0.22f) {
            return when {
                moist > 0.58f -> BiomeKind.MUSHROOM_BOG
                temp > 0.58f -> BiomeKind.CRIMSON_BADLANDS
                temp < 0.38f -> BiomeKind.LAVENDER_MEADOW
                else -> BiomeKind.BAMBOO_HIGHLANDS
            }
        }

        // Standard climate matrix (temp x moist -> balanced across remaining 8 biomes)
        return when {
            temp < 0.28f -> if (moist > 0.55f) BiomeKind.CRYSTAL_GLACIER else BiomeKind.FROST_PEAKS
            temp > 0.72f -> when {
                moist < 0.35f -> BiomeKind.RED_DESERT
                moist < 0.62f -> BiomeKind.GOLDEN_SAVANNA
                else -> BiomeKind.EMERALD_JUNGLE
            }
            moist < 0.32f -> BiomeKind.AUTUMN_WOODS
            moist > 0.72f -> if (temp > 0.50f) BiomeKind.CORAL_SHORES else BiomeKind.EMERALD_JUNGLE
            moist > 0.52f -> if (temp > 0.48f) BiomeKind.BIRCH_OAK_FOREST else BiomeKind.LAVENDER_MEADOW
            else -> if (temp > 0.56f) BiomeKind.GOLDEN_SAVANNA else BiomeKind.PAINTED_PLAINS
        }
    }

    fun generateChunk(cx: Int, cz: Int): ChunkData {
        val chunk = ChunkData(cx, cz)
        when (worldType) {
            WorldType.FLAT -> generateFlat(chunk)
            WorldType.INFINITE_SEA -> generateInfiniteSea(chunk, cx, cz)
            WorldType.NORMAL -> generateNormal(chunk, cx, cz)
        }
        chunk.isDirty = true
        return chunk
    }

    private fun generateFlat(chunk: ChunkData) {
        for (lx in 0 until ChunkData.SIZE_X) {
            for (lz in 0 until ChunkData.SIZE_Z) {
                chunk.set(lx, 0, lz, BlockIds.BEDROCK)
                for (y in 1..12) chunk.set(lx, y, lz, BlockIds.STONE)
                for (y in 13..15) chunk.set(lx, y, lz, BlockIds.DIRT)
                chunk.set(lx, 16, lz, BlockIds.SAGE_GRASS)
            }
        }
    }

    private fun generateInfiniteSea(chunk: ChunkData, cx: Int, cz: Int) {
        val seaLevel = 22
        val baseX = cx * ChunkData.SIZE_X
        val baseZ = cz * ChunkData.SIZE_Z

        for (lx in 0 until ChunkData.SIZE_X) {
            for (lz in 0 until ChunkData.SIZE_Z) {
                val wx = baseX + lx
                val wz = baseZ + lz

                val islandFactor = noise.fbm2D(wx * 0.024f, wz * 0.024f, octaves = 4, salt = 505L)
                val detail = noise.fbm2D(wx * 0.07f, wz * 0.07f, octaves = 2, salt = 606L)
                val rawH = (islandFactor * 36f + detail * 6f).toInt()
                val distZero = abs(wx) + abs(wz)
                val height = if (distZero < 14) {
                    max(rawH, seaLevel + 2 - distZero / 6)
                } else {
                    (rawH - 3).coerceIn(4, 32)
                }

                chunk.set(lx, 0, lz, BlockIds.BEDROCK)
                for (y in 1 until height) {
                    val blk = when {
                        y < height - 3 -> pickSeaOreOrStone(wx, y, wz)
                        height <= seaLevel + 1 -> BlockIds.SAND
                        else -> BlockIds.DIRT
                    }
                    chunk.set(lx, y, lz, blk)
                }

                val topBlock = if (height <= seaLevel + 1) BlockIds.SAND else BlockIds.SAGE_GRASS
                chunk.set(lx, height, lz, topBlock)

                if (height < seaLevel) {
                    for (y in (height + 1)..seaLevel) {
                        chunk.set(lx, y, lz, BlockIds.WATER)
                    }
                    val deco = noise.randInt(wx, height, wz, 100, salt = 88L)
                    if (deco < 3 && height + 2 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.CORAL_PINK)
                    } else if (deco in 3..4 && height + 2 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.TURQUOISE_CORAL)
                    } else if (deco in 5..6 && height + 2 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.GLOW_CORAL_BLUE)
                    } else if (deco in 7..8 && height + 2 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.GLOW_CORAL_ORANGE)
                    } else if (deco in 9..10 && height + 2 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.SEA_ANEMONE)
                    } else if (deco in 11..16 && height + 4 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.SEA_KELP_STEM)
                        chunk.set(lx, height + 2, lz, BlockIds.SEA_KELP_STEM)
                        chunk.set(lx, height + 3, lz, BlockIds.KELP_BLOCK)
                    } else if (deco == 17 && height + 2 < seaLevel) {
                        chunk.set(lx, height + 1, lz, BlockIds.SEA_LANTERN)
                    }
                } else if (lx in 2..13 && lz in 2..13 && noise.randInt(wx, height, wz, 100, salt = 313L) < 3) {
                    placeTree(chunk, lx, height + 1, lz, palm = true)
                }
            }
        }

        val h = abs(cx * 31 + cz * 17)
        if ((h % 13) == 0 && (cx != 0 || cz != 0)) {
            placePirateGalleon(chunk, seaLevel)
        } else if ((h % 9) == 0 && (cx != 0 || cz != 0)) {
            placeSunkenRuin(chunk)
        }
    }

    private fun generateNormal(chunk: ChunkData, cx: Int, cz: Int) {
        val seaLevel = 20
        val baseX = cx * ChunkData.SIZE_X
        val baseZ = cz * ChunkData.SIZE_Z
        val heights = IntArray(ChunkData.SIZE_X * ChunkData.SIZE_Z)
        val biomes = Array(ChunkData.SIZE_X * ChunkData.SIZE_Z) { BiomeKind.PAINTED_PLAINS }

        for (lx in 0 until ChunkData.SIZE_X) {
            for (lz in 0 until ChunkData.SIZE_Z) {
                val wx = baseX + lx
                val wz = baseZ + lz
                val biome = sampleBiomeAt(wx, wz)
                biomes[lz * 16 + lx] = biome

                val baseNoise = noise.fbm2D(wx * 0.018f, wz * 0.018f, octaves = 4, salt = 11L)
                val ridge = noise.fbm2D(wx * 0.05f, wz * 0.05f, octaves = 2, salt = 22L)
                val biomeBoost = when (biome) {
                    BiomeKind.FROST_PEAKS -> 11
                    BiomeKind.CRYSTAL_GLACIER -> 8
                    BiomeKind.AMETHYST_CANYON, BiomeKind.CRIMSON_BADLANDS -> 7
                    BiomeKind.BAMBOO_HIGHLANDS -> 6
                    BiomeKind.VOLCANIC_WASTES -> 5
                    BiomeKind.EMERALD_JUNGLE -> 4
                    BiomeKind.BIRCH_OAK_FOREST, BiomeKind.SAKURA_GROVE, BiomeKind.AUTUMN_WOODS -> 2
                    BiomeKind.RED_DESERT, BiomeKind.GOLDEN_SAVANNA -> 1
                    BiomeKind.LAVENDER_MEADOW, BiomeKind.PAINTED_PLAINS -> 0
                    BiomeKind.MUSHROOM_BOG -> -1
                    BiomeKind.CORAL_SHORES -> -3
                }
                val h = (17 + baseNoise * 16f + ridge * 5f + biomeBoost).toInt().coerceIn(8, 46)
                heights[lz * 16 + lx] = h

                chunk.set(lx, 0, lz, BlockIds.BEDROCK)
                for (y in 1 until h) {
                    val caveVal = noise.value3D(wx * 0.09f, y * 0.11f, wz * 0.09f, salt = 404L)
                    if (y in 3..(h - 3) && caveVal > 0.72f) {
                        if (y <= 5) chunk.set(lx, y, lz, BlockIds.LAVA)
                        continue
                    }
                    val blk = when {
                        y < h - 4 -> pickMineralOrStone(wx, y, wz, biome)
                        biome == BiomeKind.RED_DESERT || biome == BiomeKind.CORAL_SHORES -> BlockIds.SANDSTONE
                        biome == BiomeKind.AMETHYST_CANYON || biome == BiomeKind.CRIMSON_BADLANDS -> when ((y + h) % 3) {
                            0 -> BlockIds.TERRACOTTA_RED
                            1 -> BlockIds.TERRACOTTA_GOLD
                            else -> BlockIds.SANDSTONE
                        }
                        biome == BiomeKind.VOLCANIC_WASTES -> BlockIds.BASALT
                        biome == BiomeKind.FROST_PEAKS -> BlockIds.LIMESTONE
                        biome == BiomeKind.CRYSTAL_GLACIER -> BlockIds.PACKED_ICE
                        else -> BlockIds.DIRT
                    }
                    chunk.set(lx, y, lz, blk)
                }

                val patchNoise = noise.randInt(wx, h, wz, 12, salt = 141L)
                val surfaceBlock = when {
                    h < seaLevel -> when (biome) {
                        BiomeKind.VOLCANIC_WASTES -> BlockIds.MAGMA_ROCK
                        BiomeKind.CRYSTAL_GLACIER -> BlockIds.PACKED_ICE
                        else -> BlockIds.SAND
                    }
                    biome == BiomeKind.RED_DESERT -> if (patchNoise < 3) BlockIds.TERRACOTTA_RED else BlockIds.RED_SAND
                    biome == BiomeKind.CRIMSON_BADLANDS -> when {
                        h % 3 == 0 -> BlockIds.TERRACOTTA_RED
                        patchNoise < 4 -> BlockIds.TERRACOTTA_GOLD
                        else -> BlockIds.RED_SAND
                    }
                    biome == BiomeKind.FROST_PEAKS -> if (h > 24) BlockIds.SNOW else BlockIds.LIMESTONE
                    biome == BiomeKind.CRYSTAL_GLACIER -> if (patchNoise < 5) BlockIds.PACKED_ICE else BlockIds.SNOW
                    biome == BiomeKind.AMETHYST_CANYON -> when {
                        patchNoise < 4 -> BlockIds.LAVENDER_GRASS
                        h % 3 == 0 -> BlockIds.TERRACOTTA_RED
                        else -> BlockIds.TERRACOTTA_GOLD
                    }
                    biome == BiomeKind.VOLCANIC_WASTES -> if (h % 4 == 0) BlockIds.MAGMA_ROCK else BlockIds.VOLCANIC_ASH
                    biome == BiomeKind.MUSHROOM_BOG -> if (patchNoise < 3) BlockIds.MUD_BRICK else BlockIds.MOSS_CARPET
                    biome == BiomeKind.GOLDEN_SAVANNA -> if (patchNoise == 0) BlockIds.SAND else BlockIds.SAVANNA_GRASS
                    biome == BiomeKind.AUTUMN_WOODS -> if (patchNoise < 2) BlockIds.COARSE_DIRT else BlockIds.AUTUMN_GRASS
                    biome == BiomeKind.SAKURA_GROVE -> if (patchNoise < 3) BlockIds.CHERRY_PETALS else BlockIds.SAGE_GRASS
                    biome == BiomeKind.BAMBOO_HIGHLANDS -> if (patchNoise < 3) BlockIds.MOSS_CARPET else BlockIds.SAGE_GRASS
                    biome == BiomeKind.LAVENDER_MEADOW -> if (patchNoise < 2) BlockIds.LIMESTONE else BlockIds.LAVENDER_GRASS
                    biome == BiomeKind.CORAL_SHORES -> if (h <= seaLevel + 2) BlockIds.SAND else BlockIds.SAGE_GRASS
                    biome == BiomeKind.PAINTED_PLAINS -> when {
                        patchNoise < 4 -> BlockIds.SAGE_GRASS
                        patchNoise == 4 -> BlockIds.PEBBLE_PATH
                        else -> BlockIds.GRASS
                    }
                    else -> if (patchNoise < 3) BlockIds.SAGE_GRASS else BlockIds.GRASS
                }
                chunk.set(lx, h, lz, surfaceBlock)

                if (h < seaLevel) {
                    for (y in (h + 1)..seaLevel) {
                        val fluid = when (biome) {
                            BiomeKind.FROST_PEAKS, BiomeKind.CRYSTAL_GLACIER -> if (y == seaLevel) BlockIds.ICE else BlockIds.WATER
                            BiomeKind.VOLCANIC_WASTES -> BlockIds.LAVA
                            else -> BlockIds.WATER
                        }
                        chunk.set(lx, y, lz, fluid)
                    }
                    if (biome == BiomeKind.CORAL_SHORES && h + 2 < seaLevel) {
                        val cRoll = noise.randInt(wx, h, wz, 24, salt = 812L)
                        if (cRoll == 0) chunk.set(lx, h + 1, lz, BlockIds.CORAL_PINK)
                        else if (cRoll == 1) chunk.set(lx, h + 1, lz, BlockIds.TURQUOISE_CORAL)
                        else if (cRoll == 2) chunk.set(lx, h + 1, lz, BlockIds.SEA_LANTERN)
                    }
                }
            }
        }

        // Biome Vegetation, Wildflowers, Bamboo & Landmarks
        for (lx in 2..13) {
            for (lz in 2..13) {
                val wx = baseX + lx
                val wz = baseZ + lz
                val h = heights[lz * 16 + lx]
                if (h <= seaLevel) continue
                val biome = biomes[lz * 16 + lx]
                val roll = noise.randInt(wx, h, wz, 100, salt = 707L)
                when (biome) {
                    BiomeKind.BIRCH_OAK_FOREST -> {
                        if (roll < 5) placeTree(chunk, lx, h + 1, lz, birch = (roll % 2 == 0))
                        else if (roll in 6..10) {
                            val flower = when (roll % 3) {
                                0 -> BlockIds.WILDFLOWER_RED
                                1 -> BlockIds.WILDFLOWER_BLUE
                                else -> BlockIds.TALL_MEADOW_GRASS
                            }
                            chunk.set(lx, h + 1, lz, flower)
                        }
                    }
                    BiomeKind.AUTUMN_WOODS -> {
                        if (roll < 4) placeTree(chunk, lx, h + 1, lz, autumn = true)
                        else if (roll in 5..12) chunk.set(lx, h + 1, lz, BlockIds.AUTUMN_SHRUB)
                    }
                    BiomeKind.EMERALD_JUNGLE -> if (roll < 6) {
                        if (roll == 5) {
                            chunk.set(lx, h + 1, lz, BlockIds.BAMBOO_BLOCK)
                            chunk.set(lx, h + 2, lz, BlockIds.BAMBOO_BLOCK)
                            chunk.set(lx, h + 3, lz, BlockIds.BAMBOO_BLOCK)
                        } else {
                            placeTree(chunk, lx, h + 1, lz, palm = (roll % 2 == 0))
                        }
                    }
                    BiomeKind.BAMBOO_HIGHLANDS -> {
                        if (roll < 12) {
                            val bh = 3 + (roll % 4)
                            for (by in 1..bh) {
                                if (h + by < ChunkData.SIZE_Y - 1) chunk.set(lx, h + by, lz, BlockIds.BAMBOO_BLOCK)
                            }
                        } else if (roll in 13..18) {
                            chunk.set(lx, h + 1, lz, BlockIds.TALL_MEADOW_GRASS)
                        }
                    }
                    BiomeKind.FROST_PEAKS -> if (roll < 3) placeTree(chunk, lx, h + 1, lz, pine = true)
                    BiomeKind.CRYSTAL_GLACIER -> {
                        if (roll < 2) {
                            for (by in 1..4) chunk.set(lx, h + by, lz, BlockIds.PACKED_ICE)
                            chunk.set(lx, h + 5, lz, BlockIds.SEA_LANTERN)
                        } else if (roll == 3) {
                            placeTree(chunk, lx, h + 1, lz, pine = true)
                        }
                    }
                    BiomeKind.SAKURA_GROVE -> {
                        if (roll < 5) placeTree(chunk, lx, h + 1, lz, sakura = true)
                        else if (roll == 6) chunk.set(lx, h + 1, lz, BlockIds.PAPER_LANTERN)
                        else if (roll in 7..12) chunk.set(lx, h + 1, lz, BlockIds.WILDFLOWER_BLUE)
                    }
                    BiomeKind.LAVENDER_MEADOW -> {
                        if (roll == 0) placeTree(chunk, lx, h + 1, lz, birch = true)
                        else if (roll == 1) placeTree(chunk, lx, h + 1, lz, sakura = true)
                        else if (roll in 2..11) {
                            chunk.set(lx, h + 1, lz, if (roll % 2 == 0) BlockIds.WILDFLOWER_BLUE else BlockIds.WILDFLOWER_GOLD)
                        }
                    }
                    BiomeKind.AMETHYST_CANYON -> {
                        if (roll < 3) {
                            chunk.set(lx, h + 1, lz, BlockIds.AMETHYST_BLOCK)
                            chunk.set(lx, h + 2, lz, BlockIds.AMETHYST_CLUSTER)
                        } else if (roll in 4..8) {
                            chunk.set(lx, h + 1, lz, BlockIds.GLOW_SHROOM_SMALL)
                        }
                    }
                    BiomeKind.VOLCANIC_WASTES -> {
                        if (roll < 2) {
                            chunk.set(lx, h + 1, lz, BlockIds.OBSIDIAN)
                            chunk.set(lx, h + 2, lz, BlockIds.MAGMA_ROCK)
                        }
                    }
                    BiomeKind.MUSHROOM_BOG -> {
                        if (roll < 4) placeGiantMushroom(chunk, lx, h + 1, lz, purple = (roll % 2 == 0))
                        else if (roll in 5..12) chunk.set(lx, h + 1, lz, BlockIds.GLOW_SHROOM_SMALL)
                    }
                    BiomeKind.GOLDEN_SAVANNA -> {
                        if (roll < 2) placeTree(chunk, lx, h + 1, lz, autumn = true)
                        else if (roll == 3) chunk.set(lx, h + 1, lz, BlockIds.HONEYCOMB_BLOCK)
                        else if (roll in 4..10) chunk.set(lx, h + 1, lz, BlockIds.WILDFLOWER_GOLD)
                    }
                    BiomeKind.CORAL_SHORES -> {
                        if (roll < 3) placeTree(chunk, lx, h + 1, lz, palm = true)
                        else if (roll in 4..7) chunk.set(lx, h + 1, lz, BlockIds.WILDFLOWER_GOLD)
                    }
                    BiomeKind.PAINTED_PLAINS -> {
                        if (roll < 1) placeTree(chunk, lx, h + 1, lz)
                        else if (roll in 2..4) chunk.set(lx, h + 1, lz, BlockIds.WHEAT_CROP)
                        else if (roll in 5..11) chunk.set(lx, h + 1, lz, when (roll % 4) {
                            0 -> BlockIds.WILDFLOWER_RED
                            1 -> BlockIds.WILDFLOWER_BLUE
                            2 -> BlockIds.WILDFLOWER_GOLD
                            else -> BlockIds.TALL_MEADOW_GRASS
                        })
                    }
                    BiomeKind.RED_DESERT, BiomeKind.CRIMSON_BADLANDS -> if (roll < 2) {
                        chunk.set(lx, h + 1, lz, BlockIds.CACTUS)
                        chunk.set(lx, h + 2, lz, BlockIds.CACTUS)
                    } else if (roll in 3..5 && biome == BiomeKind.CRIMSON_BADLANDS) {
                        chunk.set(lx, h + 1, lz, BlockIds.AUTUMN_SHRUB)
                    }
                }
            }
        }

        // Structures (plus Boss Sanctum at (1,1) and Starter Circuit Workshop at (-1,0))
        val structHash = abs((cx * 73856093) xor (cz * 19349663) xor seed.toInt())
        if (cx == 1 && cz == 1) {
            placeBossSanctum(chunk, heights[8 * 16 + 8])
        } else if (cx == -1 && cz == 0) {
            placeCircuitWorkshop(chunk, heights[8 * 16 + 8])
        } else if ((structHash % 13) == 0 && (cx != 0 || cz != 0)) {
            val centerH = heights[8 * 16 + 8]
            if (centerH > seaLevel + 1) {
                when (biomes[8 * 16 + 8]) {
                    BiomeKind.RED_DESERT, BiomeKind.CRIMSON_BADLANDS -> placeDesertPyramid(chunk, centerH)
                    BiomeKind.FROST_PEAKS, BiomeKind.CRYSTAL_GLACIER -> placeWatchtower(chunk, centerH)
                    BiomeKind.SAKURA_GROVE, BiomeKind.LAVENDER_MEADOW, BiomeKind.BAMBOO_HIGHLANDS -> placeSakuraShrine(chunk, centerH)
                    BiomeKind.AMETHYST_CANYON -> placeWizardTower(chunk, centerH)
                    BiomeKind.VOLCANIC_WASTES -> placeVolcanicFortress(chunk, centerH)
                    BiomeKind.GOLDEN_SAVANNA, BiomeKind.PAINTED_PLAINS, BiomeKind.AUTUMN_WOODS -> {
                        if ((structHash % 26) == 0) placeVillagerMarket(chunk, centerH)
                        else placeOakCottage(chunk, centerH)
                    }
                    else -> if ((structHash % 39) == 0) placeBossSanctum(chunk, centerH) else placeOakCottage(chunk, centerH)
                }
            }
        } else if ((structHash % 17) == 0 && (cx != 0 || cz != 0)) {
            placeUndergroundDungeon(chunk)
        } else if ((structHash % 19) == 0) {
            if ((structHash % 38) == 0) placeCrystalGeode(chunk) else placeMineShaft(chunk)
        }
    }

    private fun placeCircuitWorkshop(chunk: ChunkData, baseY: Int) {
        if (baseY + 6 >= ChunkData.SIZE_Y) return
        for (x in 5..10) for (z in 5..10) {
            chunk.set(x, baseY, z, BlockIds.LIMESTONE_BRICK)
            for (dy in 1..3) chunk.set(x, baseY + dy, z, BlockIds.AIR)
        }
        chunk.set(5, baseY + 1, 7, BlockIds.WIRE_LEVER)
        chunk.set(6, baseY + 1, 7, BlockIds.WIRE_CABLE)
        chunk.set(7, baseY + 1, 7, BlockIds.WIRE_REPEATER)
        chunk.set(8, baseY + 1, 7, BlockIds.WIRE_CABLE)
        chunk.set(9, baseY + 1, 7, BlockIds.WIRE_LAMP)
        chunk.set(9, baseY + 1, 8, BlockIds.SIGNAL_DOOR)
        chunk.set(6, baseY + 1, 9, BlockIds.CRAFTING_BENCH)
    }

    private fun pickMineralOrStone(wx: Int, y: Int, wz: Int, biome: BiomeKind): Int {
        val r = noise.randInt(wx, y, wz, 1000, salt = 555L)
        return when {
            y <= 8 && r < 14 -> BlockIds.STARSTEEL_ORE
            y <= 12 && r in 14..32 -> BlockIds.EMBERSTONE_ORE
            y <= 16 && r in 33..56 -> BlockIds.PRISMITE_ORE
            y <= 20 && r in 57..84 -> BlockIds.COBALT_ORE
            y <= 24 && r in 85..108 -> BlockIds.GOLD_ORE
            y <= 32 && r in 109..145 -> BlockIds.IRON_ORE
            y <= 38 && r in 146..185 -> BlockIds.COPPER_ORE
            r in 186..230 -> BlockIds.COAL_ORE
            (biome == BiomeKind.AMETHYST_CANYON || biome == BiomeKind.CRYSTAL_GLACIER) && r in 231..260 -> BlockIds.AMETHYST_BLOCK
            y <= 10 -> BlockIds.SLATE
            (r % 29 == 0) -> BlockIds.GRANITE
            else -> BlockIds.STONE
        }
    }

    private fun pickSeaOreOrStone(wx: Int, y: Int, wz: Int): Int {
        val r = noise.randInt(wx, y, wz, 1000, salt = 559L)
        return when {
            y <= 5 && r < 12 -> BlockIds.COBALT_ORE
            y <= 8 && r in 12..30 -> BlockIds.IRON_ORE
            y <= 12 && r in 31..55 -> BlockIds.COPPER_ORE
            r in 56..85 -> BlockIds.COAL_ORE
            else -> BlockIds.STONE
        }
    }

    private fun placeTree(
        chunk: ChunkData,
        lx: Int,
        baseY: Int,
        lz: Int,
        birch: Boolean = false,
        pine: Boolean = false,
        palm: Boolean = false,
        sakura: Boolean = false,
        autumn: Boolean = false
    ) {
        if (baseY + 7 >= ChunkData.SIZE_Y) return
        val logId = when {
            birch -> BlockIds.BIRCH_LOG
            pine -> BlockIds.PINE_LOG
            palm -> BlockIds.PALM_LOG
            sakura -> BlockIds.SAKURA_LOG
            else -> BlockIds.OAK_LOG
        }
        val leafId = when {
            birch -> BlockIds.BIRCH_LEAVES
            pine -> BlockIds.PINE_LEAVES
            palm -> BlockIds.PALM_LEAVES
            sakura -> BlockIds.SAKURA_LEAVES
            autumn -> BlockIds.AUTUMN_LEAVES
            else -> BlockIds.OAK_LEAVES
        }
        val height = when {
            palm -> 5 + ((lx + lz) % 2)
            pine -> 5
            else -> 4 + ((lx + lz) % 2)
        }
        for (dy in 0 until height) {
            chunk.set(lx, baseY + dy, lz, logId)
        }
        val top = baseY + height
        fun putLeaf(tx: Int, ty: Int, tz: Int) {
            if (tx in 0..15 && tz in 0..15 && ty in 0 until ChunkData.SIZE_Y && chunk.get(tx, ty, tz) == BlockIds.AIR) {
                chunk.set(tx, ty, tz, leafId)
            }
        }
        when {
            pine -> {
                // Conifer tiered cone
                for (dx in -2..2) for (dz in -2..2) if (abs(dx) + abs(dz) <= 3) putLeaf(lx + dx, top - 2, lz + dz)
                for (dx in -1..1) for (dz in -1..1) putLeaf(lx + dx, top - 1, lz + dz)
                for (dx in -1..1) for (dz in -1..1) if (abs(dx) + abs(dz) <= 1) putLeaf(lx + dx, top, lz + dz)
                putLeaf(lx, top + 1, lz)
            }
            palm -> {
                // Wide arching palm fronds
                for (dx in -2..2) for (dz in -2..2) if (abs(dx) + abs(dz) <= 2) putLeaf(lx + dx, top, lz + dz)
                putLeaf(lx - 3, top - 1, lz); putLeaf(lx + 3, top - 1, lz)
                putLeaf(lx, top - 1, lz - 3); putLeaf(lx, top - 1, lz + 3)
            }
            else -> {
                // Rounded lush canopy with top crown
                for (dx in -2..2) for (dz in -2..2) {
                    val m = abs(dx) + abs(dz)
                    if (m <= 3) putLeaf(lx + dx, top - 1, lz + dz)
                    if (m <= 2) putLeaf(lx + dx, top, lz + dz)
                    if (m <= 1) putLeaf(lx + dx, top + 1, lz + dz)
                }
            }
        }
    }

    private fun placeGiantMushroom(chunk: ChunkData, lx: Int, baseY: Int, lz: Int, purple: Boolean) {
        if (baseY + 6 >= ChunkData.SIZE_Y) return
        for (dy in 0..3) chunk.set(lx, baseY + dy, lz, BlockIds.MUSHROOM_STEM)
        val cap = if (purple) BlockIds.MUSHROOM_PURPLE else BlockIds.MUSHROOM_RED
        for (dx in -2..2) {
            for (dz in -2..2) {
                if (abs(dx) + abs(dz) <= 3) {
                    val tx = lx + dx
                    val tz = lz + dz
                    if (tx in 0..15 && tz in 0..15) {
                        chunk.set(tx, baseY + 4, tz, cap)
                    }
                }
            }
        }
    }

    private fun placeOakCottage(chunk: ChunkData, baseY: Int) {
        if (baseY + 7 >= ChunkData.SIZE_Y) return
        for (dx in 5..10) {
            for (dz in 5..10) {
                chunk.set(dx, baseY, dz, BlockIds.COBBLESTONE)
                for (dy in 1..3) {
                    val isWall = dx == 5 || dx == 10 || dz == 5 || dz == 10
                    if (isWall) {
                        val isDoor = dx == 7 && dz == 5 && dy <= 2
                        val isWindow = (dx == 5 || dx == 10) && dz == 7 && dy == 2
                        chunk.set(dx, baseY + dy, dz, when {
                            isDoor -> BlockIds.AIR
                            isWindow -> BlockIds.GLASS
                            else -> BlockIds.OAK_PLANKS
                        })
                    } else {
                        chunk.set(dx, baseY + dy, dz, BlockIds.AIR)
                    }
                }
                chunk.set(dx, baseY + 4, dz, BlockIds.BRICK)
            }
        }
        chunk.set(6, baseY + 1, 9, BlockIds.CRAFTING_BENCH)
        chunk.set(9, baseY + 1, 9, BlockIds.CHEST)
        chunk.set(8, baseY + 2, 6, BlockIds.TORCH)
    }

    private fun placeSakuraShrine(chunk: ChunkData, baseY: Int) {
        if (baseY + 8 >= ChunkData.SIZE_Y) return
        for (x in 5..10) for (z in 5..10) {
            chunk.set(x, baseY, z, BlockIds.MARBLE)
            for (dy in 1..3) chunk.set(x, baseY + dy, z, BlockIds.AIR)
        }
        for ((px, pz) in listOf(5 to 5, 10 to 5, 5 to 10, 10 to 10)) {
            for (dy in 1..3) chunk.set(px, baseY + dy, pz, BlockIds.SAKURA_LOG)
            chunk.set(px, baseY + 4, pz, BlockIds.PAPER_LANTERN)
        }
        for (x in 4..11) for (z in 4..11) {
            chunk.set(x, baseY + 5, z, BlockIds.SAKURA_PLANKS)
        }
        chunk.set(7, baseY + 1, 8, BlockIds.CHEST)
    }

    private fun placeWizardTower(chunk: ChunkData, baseY: Int) {
        if (baseY + 11 >= ChunkData.SIZE_Y) return
        for (dy in 0..8) {
            for (x in 6..10) for (z in 6..10) {
                val edge = x == 6 || x == 10 || z == 6 || z == 10
                if (edge || dy == 0 || dy == 4 || dy == 8) {
                    chunk.set(x, baseY + dy, z, if (dy % 2 == 0) BlockIds.CRYSTAL_BRICK else BlockIds.MARBLE)
                } else {
                    chunk.set(x, baseY + dy, z, BlockIds.AIR)
                }
            }
        }
        chunk.set(8, baseY + 9, 8, BlockIds.AMETHYST_CLUSTER)
        chunk.set(7, baseY + 1, 6, BlockIds.AIR)
        chunk.set(7, baseY + 2, 6, BlockIds.AIR)
        chunk.set(8, baseY + 1, 8, BlockIds.CHEST)
        chunk.set(8, baseY + 5, 8, BlockIds.GLOW_LAMP)
    }

    private fun placeVolcanicFortress(chunk: ChunkData, baseY: Int) {
        if (baseY + 8 >= ChunkData.SIZE_Y) return
        for (x in 4..11) for (z in 4..11) {
            chunk.set(x, baseY, z, BlockIds.BASALT)
            val edge = x == 4 || x == 11 || z == 4 || z == 11
            for (dy in 1..4) {
                chunk.set(x, baseY + dy, z, if (edge) BlockIds.OBSIDIAN else BlockIds.AIR)
            }
        }
        chunk.set(7, baseY + 1, 4, BlockIds.AIR)
        chunk.set(7, baseY + 2, 4, BlockIds.AIR)
        chunk.set(7, baseY + 1, 8, BlockIds.EMBERSTONE_BLOCK)
        chunk.set(8, baseY + 1, 8, BlockIds.CHEST)
    }

    private fun placeVillagerMarket(chunk: ChunkData, baseY: Int) {
        if (baseY + 6 >= ChunkData.SIZE_Y) return
        for (x in 4..11) for (z in 5..10) {
            chunk.set(x, baseY, z, BlockIds.QUARTZ_BLOCK)
            for (dy in 1..4) chunk.set(x, baseY + dy, z, BlockIds.AIR)
            val stripe = if (x % 2 == 0) BlockIds.WOOL_RED else BlockIds.WOOL_WHITE
            chunk.set(x, baseY + 4, z, stripe)
        }
        chunk.set(4, baseY + 1, 5, BlockIds.OAK_LOG)
        chunk.set(4, baseY + 2, 5, BlockIds.OAK_LOG)
        chunk.set(4, baseY + 3, 5, BlockIds.OAK_LOG)
        chunk.set(11, baseY + 1, 5, BlockIds.OAK_LOG)
        chunk.set(11, baseY + 2, 5, BlockIds.OAK_LOG)
        chunk.set(11, baseY + 3, 5, BlockIds.OAK_LOG)
        chunk.set(6, baseY + 1, 7, BlockIds.BARREL)
        chunk.set(8, baseY + 1, 7, BlockIds.CRAFTING_BENCH)
        chunk.set(9, baseY + 1, 7, BlockIds.FURNACE)
    }

    private fun placeCrystalGeode(chunk: ChunkData) {
        val cy = 11
        for (dx in -3..3) for (dy in -3..3) for (dz in -3..3) {
            val d2 = dx * dx + dy * dy + dz * dz
            val wx = 8 + dx; val wy = cy + dy; val wz = 8 + dz
            if (d2 in 6..10) chunk.set(wx, wy, wz, BlockIds.BASALT)
            else if (d2 in 3..5) chunk.set(wx, wy, wz, BlockIds.AMETHYST_BLOCK)
            else if (d2 <= 2) chunk.set(wx, wy, wz, if (dx == 0 && dz == 0) BlockIds.AMETHYST_CLUSTER else BlockIds.AIR)
        }
    }

    private fun placeDesertPyramid(chunk: ChunkData, baseY: Int) {
        for (layer in 0..4) {
            val min = 3 + layer
            val max = 12 - layer
            for (x in min..max) {
                for (z in min..max) {
                    val edge = x == min || x == max || z == min || z == max
                    chunk.set(x, baseY + layer, z, if (edge || layer == 4) BlockIds.SANDSTONE else BlockIds.AIR)
                }
            }
        }
        chunk.set(7, baseY + 1, 7, BlockIds.GOLD_BLOCK)
        chunk.set(8, baseY + 1, 7, BlockIds.CHEST)
        chunk.set(7, baseY + 1, 3, BlockIds.AIR)
        chunk.set(7, baseY + 2, 3, BlockIds.AIR)
    }

    private fun placeWatchtower(chunk: ChunkData, baseY: Int) {
        for (dy in 0..7) {
            for (x in 6..9) for (z in 6..9) {
                val edge = x == 6 || x == 9 || z == 6 || z == 9
                chunk.set(x, baseY + dy, z, if (edge || dy == 0 || dy == 7) BlockIds.MOSSY_STONE else BlockIds.AIR)
            }
        }
        chunk.set(7, baseY + 8, 7, BlockIds.GLOW_LAMP)
        chunk.set(7, baseY + 1, 6, BlockIds.AIR)
        chunk.set(7, baseY + 2, 6, BlockIds.AIR)
    }

    private fun placeBossSanctum(chunk: ChunkData, baseY: Int) {
        val y0 = min(baseY, ChunkData.SIZE_Y - 10)
        for (x in 4..11) for (z in 4..11) {
            chunk.set(x, y0, z, BlockIds.OBSIDIAN)
            for (dy in 1..4) chunk.set(x, y0 + dy, z, BlockIds.AIR)
        }
        for ((px, pz) in listOf(4 to 4, 11 to 4, 4 to 11, 11 to 11)) {
            for (dy in 1..4) chunk.set(px, y0 + dy, pz, BlockIds.MARBLE_PILLAR)
            chunk.set(px, y0 + 5, pz, BlockIds.GLOW_LAMP)
        }
        chunk.set(7, y0 + 1, 7, BlockIds.BOSS_ALTAR)
        chunk.set(8, y0 + 1, 7, BlockIds.PRISMITE_BLOCK)
    }

    private fun placeMineShaft(chunk: ChunkData) {
        val y0 = 10
        for (x in 2..13) {
            for (z in 6..9) {
                chunk.set(x, y0, z, BlockIds.OAK_PLANKS)
                chunk.set(x, y0 + 1, z, BlockIds.AIR)
                chunk.set(x, y0 + 2, z, BlockIds.AIR)
            }
            if (x % 4 == 0) {
                chunk.set(x, y0 + 1, 6, BlockIds.OAK_LOG)
                chunk.set(x, y0 + 2, 6, BlockIds.OAK_LOG)
                chunk.set(x, y0 + 1, 9, BlockIds.OAK_LOG)
                chunk.set(x, y0 + 2, 9, BlockIds.OAK_LOG)
                chunk.set(x, y0 + 2, 7, BlockIds.TORCH)
            }
        }
    }

    private fun placePirateGalleon(chunk: ChunkData, seaLevel: Int) {
        val deckY = seaLevel + 1
        for (x in 3..12) for (z in 5..10) {
            chunk.set(x, deckY - 1, z, BlockIds.PINE_PLANKS)
            chunk.set(x, deckY, z, BlockIds.OAK_PLANKS)
        }
        for (dy in 1..7) chunk.set(7, deckY + dy, 7, BlockIds.OAK_LOG)
        for (z in 5..9) for (dy in 4..6) chunk.set(8, deckY + dy, z, BlockIds.WOOL_WHITE)
        chunk.set(8, deckY + 5, 7, BlockIds.WOOL_BLACK)
        chunk.set(4, deckY + 1, 7, BlockIds.BARREL)
        chunk.set(5, deckY + 1, 7, BlockIds.CHEST)
    }

    private fun placeSunkenRuin(chunk: ChunkData) {
        val y0 = 11
        for (x in 4..11) for (z in 4..11) {
            val edge = x == 4 || x == 11 || z == 4 || z == 11
            val floorTile = if ((x + z) % 2 == 0) BlockIds.SUNKEN_PRISMARINE else BlockIds.PRISMARINE
            chunk.set(x, y0, z, floorTile)
            if (edge) {
                chunk.set(x, y0 + 1, z, BlockIds.SUNKEN_PRISMARINE)
                if ((x + z) % 3 == 0) {
                    chunk.set(x, y0 + 2, z, BlockIds.SUNKEN_PRISMARINE)
                    chunk.set(x, y0 + 3, z, BlockIds.SEA_LANTERN)
                } else {
                    chunk.set(x, y0 + 2, z, BlockIds.MOSSY_STONE)
                }
            }
        }
        chunk.set(7, y0 + 1, 7, BlockIds.GLOW_CORAL_BLUE)
        chunk.set(8, y0 + 1, 7, BlockIds.CHEST)
        chunk.set(5, y0 + 1, 5, BlockIds.SEA_ANEMONE)
        chunk.set(10, y0 + 1, 10, BlockIds.GLOW_CORAL_ORANGE)
    }

    private fun placeUndergroundDungeon(chunk: ChunkData) {
        val y0 = 9
        for (x in 3..11) for (z in 3..11) {
            val edge = x == 3 || x == 11 || z == 3 || z == 11
            val floorTile = if ((x + z) % 3 == 0) BlockIds.MOSSY_STONE else BlockIds.DUNGEON_BRICK
            chunk.set(x, y0, z, floorTile)
            for (dy in 1..4) {
                if (edge) {
                    val isBarGate = (x == 7 || z == 7) && dy in 1..3
                    val wallTile = if (isBarGate) BlockIds.DUNGEON_BARS else BlockIds.DUNGEON_BRICK
                    chunk.set(x, y0 + dy, z, wallTile)
                } else {
                    chunk.set(x, y0 + dy, z, BlockIds.AIR)
                }
            }
            chunk.set(x, y0 + 5, z, BlockIds.DUNGEON_BRICK)
        }
        // Spawner / Monster cage in center
        chunk.set(7, y0 + 1, 7, BlockIds.DUNGEON_BARS)
        chunk.set(7, y0 + 2, 7, BlockIds.DUNGEON_BARS)
        chunk.set(7, y0 + 3, 7, BlockIds.GOLDEN_CHANDELIER)
        // Corner loot chests & furniture
        chunk.set(4, y0 + 1, 4, BlockIds.CHEST)
        chunk.set(10, y0 + 1, 4, BlockIds.BARREL)
        chunk.set(4, y0 + 1, 10, BlockIds.FLOWER_POT)
        chunk.set(10, y0 + 1, 10, BlockIds.CHEST)
        // Wall sconces
        chunk.set(4, y0 + 3, 5, BlockIds.TORCH)
        chunk.set(10, y0 + 3, 9, BlockIds.TORCH)
    }
}
