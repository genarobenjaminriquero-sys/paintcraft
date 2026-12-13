package com.example.model

enum class ItemCategory(val label: String) {
    TERRAIN("Terrain"),
    WOOD_NATURE("Nature"),
    BUILDING_PAINT("Building"),
    MINERALS_ORES("Minerals"),
    FUNCTIONAL("Stations"),
    CIRCUITS_LOGIC("Circuits & Wires"),
    TOOLS_WEAPONS("Tools & Combat"),
    ARMOR_GEAR("Armor"),
    FOOD_MATERIALS("Food & Drops"),
    CUSTOM("Custom")
}

enum class ToolKind {
    NONE,
    PICKAXE,
    AXE,
    SHOVEL,
    SWORD,
    BOW,
    STAFF,
    SPEAR,
    PAINTBRUSH,
    ARMOR
}

enum class PreferredTool {
    ANY,
    PICKAXE,
    AXE,
    SHOVEL,
    SWORD
}

enum class BlockShape {
    CUBE,
    TORCH,
    CROSS_PLANT,
    WIRE_FLAT,
    PLATE,
    CIRCUIT_NODE,
    LEVER,
    BUTTON,
    DOOR,
    SLAB,
    LANTERN,
    BARS,
    PISTON_HEAD,
    CHAIR,
    TABLE,
    BED
}

data class BlockOrItemDef(
    val id: Int,
    val name: String,
    val isBlock: Boolean,
    val category: ItemCategory,
    val solid: Boolean = true,
    val translucent: Boolean = false,
    val lightLevel: Int = 0,
    val hardness: Float = 1.2f,
    val requiredTier: Int = 0,
    val preferredTool: PreferredTool = PreferredTool.ANY,
    val shape: BlockShape = BlockShape.CUBE,
    val isCircuitPart: Boolean = false,
    val circuitHiddenVariant: Boolean = false,
    val toolKind: ToolKind = ToolKind.NONE,
    val toolTier: Int = 0,
    val attackDamage: Float = 2f,
    val isRanged: Boolean = false,
    val projectileColorHex: Long = 0xFFFACC15,
    val armorSlot: ArmorSlot? = null,
    val defensePoints: Float = 0f,
    val foodRestore: Int = 0,
    val isRawFood: Boolean = false,
    val primaryColorHex: Long = 0xFF60A5FA,
    val topTile: Int = id,
    val sideTile: Int = id,
    val bottomTile: Int = id
)

object BlockIds {
    const val AIR = 0
    const val GRASS = 1
    const val DIRT = 2
    const val COARSE_DIRT = 3
    const val SAND = 4
    const val RED_SAND = 5
    const val SANDSTONE = 6
    const val CLAY = 7
    const val STONE = 8
    const val COBBLESTONE = 9
    const val MOSSY_STONE = 10
    const val GRANITE = 11
    const val SLATE = 12
    const val BEDROCK = 13
    const val OAK_LOG = 14
    const val OAK_PLANKS = 15
    const val OAK_LEAVES = 16
    const val BIRCH_LOG = 17
    const val BIRCH_PLANKS = 18
    const val BIRCH_LEAVES = 19
    const val PINE_LOG = 20
    const val PINE_PLANKS = 21
    const val PINE_LEAVES = 22
    const val PALM_LOG = 23
    const val PALM_PLANKS = 24
    const val PALM_LEAVES = 25
    const val WATER = 26
    const val LAVA = 27
    const val SNOW = 28
    const val ICE = 29
    const val PACKED_ICE = 30
    const val GLASS = 31
    const val BRICK = 32
    const val TIMBER_FRAME = 33
    const val OBSIDIAN = 34

    // 8 Distinct Minerals (Ores + Refined Blocks)
    const val COAL_ORE = 35
    const val COPPER_ORE = 36
    const val IRON_ORE = 37
    const val GOLD_ORE = 38
    const val COBALT_ORE = 39
    const val PRISMITE_ORE = 40
    const val EMBERSTONE_ORE = 41
    const val STARSTEEL_ORE = 42
    const val COPPER_BLOCK = 43
    const val IRON_BLOCK = 44
    const val GOLD_BLOCK = 45
    const val COBALT_BLOCK = 46
    const val PRISMITE_BLOCK = 47
    const val EMBERSTONE_BLOCK = 48
    const val STARSTEEL_BLOCK = 49

    // Painted Building & Nature Blocks (50..89 & 100..120)
    const val WOOL_WHITE = 50
    const val WOOL_RED = 51
    const val WOOL_BLUE = 52
    const val WOOL_YELLOW = 53
    const val WOOL_GREEN = 54
    const val WOOL_PURPLE = 55
    const val WOOL_ORANGE = 56
    const val STAINED_GLASS_CYAN = 57
    const val CORAL_PINK = 58
    const val KELP_BLOCK = 59
    const val TORCH = 60
    const val GLOW_LAMP = 61
    const val CRAFTING_BENCH = 62
    const val FURNACE = 63
    const val CHEST = 64
    const val BOOKSHELF = 65
    const val TNT = 66
    const val SCRIPT_BLOCK = 67
    const val BOSS_ALTAR = 68
    const val INK_SLUDGE = 69
    const val HEALING_TOTEM = 70
    const val CACTUS = 71
    const val WHEAT_CROP = 72
    const val TITAN_CORE_BLOCK = 73

    // V2 Expanded Blocks (74..89, avoiding 90..99 reserved special face tiles)
    const val GRAVESTONE = 74
    const val SAKURA_LOG = 75
    const val SAKURA_PLANKS = 76
    const val SAKURA_LEAVES = 77
    const val AUTUMN_LEAVES = 78
    const val AMETHYST_BLOCK = 79
    const val AMETHYST_CLUSTER = 80
    const val BASALT = 81
    const val MAGMA_ROCK = 82
    const val MARBLE = 83
    const val MARBLE_PILLAR = 84
    const val TERRACOTTA_RED = 85
    const val TERRACOTTA_TEAL = 86
    const val TERRACOTTA_GOLD = 87
    const val GLAZED_MOSAIC = 88
    const val MOSS_CARPET = 89

    // 100..120
    const val MUD_BRICK = 100
    const val MUSHROOM_RED = 101
    const val MUSHROOM_PURPLE = 102
    const val MUSHROOM_STEM = 103
    const val PRISMARINE = 104
    const val SEA_LANTERN = 105
    const val PAPER_LANTERN = 106
    const val BOUNCE_SLIME = 107
    const val HONEYCOMB_BLOCK = 108
    const val GOLDEN_BARS = 109
    const val WOOL_BLACK = 110
    const val WOOL_PINK = 111
    const val WOOL_CYAN = 112
    const val STAINED_GLASS_MAGENTA = 113
    const val STAINED_GLASS_GOLD = 114
    const val QUARTZ_BLOCK = 115
    const val CRYSTAL_BRICK = 116
    const val VOLCANIC_ASH = 117
    const val SAVANNA_GRASS = 118
    const val BAMBOO_BLOCK = 119
    const val BARREL = 120

    // V3 Redstone / Circuit System (121..149 & 380..397)
    const val WIRE_CABLE = 121
    const val WIRE_CABLE_ON = 122
    const val WIRE_CROSSOVER = 123
    const val POWER_BLOCK = 124
    const val WIRE_LEVER = 125
    const val WIRE_LEVER_ON = 126
    const val WIRE_BUTTON = 127
    const val WIRE_BUTTON_ON = 128
    const val PRESSURE_PLATE = 129
    const val PRESSURE_PLATE_ON = 130
    const val DAYLIGHT_SENSOR = 131
    const val DAYLIGHT_SENSOR_ON = 132
    const val DETECTOR_BLOCK = 133
    const val DETECTOR_BLOCK_ON = 134
    const val TIMER_CLOCK = 135
    const val TIMER_CLOCK_ON = 136
    const val SIGNAL_TORCH = 137
    const val SIGNAL_TORCH_OFF = 138
    const val WIRE_REPEATER = 139
    const val WIRE_REPEATER_ON = 140
    const val WIRE_COMPARATOR = 141
    const val WIRE_COMPARATOR_ON = 142
    const val GATE_AND = 143
    const val GATE_AND_ON = 144
    const val GATE_OR = 145
    const val GATE_OR_ON = 146
    const val GATE_XOR = 147
    const val GATE_XOR_ON = 148
    const val GATE_NAND = 149

    // Custom Blocks (150..249)
    const val CUSTOM_BLOCK_START = 150
    const val CUSTOM_BLOCK_END = 249

    // Non-block items & materials (260..289)
    const val STICK = 260
    const val COAL_CHUNK = 261
    const val COPPER_INGOT = 262
    const val IRON_INGOT = 263
    const val GOLD_INGOT = 264
    const val COBALT_GEM = 265
    const val PRISMITE_SHARD = 266
    const val EMBERSTONE_GEM = 267
    const val STARSTEEL_INGOT = 268
    const val AMETHYST_SHARD = 269
    const val RAW_MEAT = 270
    const val COOKED_MEAT = 271
    const val PAINT_APPLE = 272
    const val BREAD = 273
    const val SAKURA_MOCHI = 274
    const val GLOW_BERRY = 275
    const val BONE_TREAT = 276
    const val INK_DROP = 277
    const val REDWIRE_DUST = 278

    // Pickaxes (290..298)
    const val WOOD_PICKAXE = 290
    const val STONE_PICKAXE = 291
    const val COPPER_PICKAXE = 292
    const val IRON_PICKAXE = 293
    const val GOLD_PICKAXE = 294
    const val COBALT_PICKAXE = 295
    const val PRISMITE_PICKAXE = 296
    const val EMBERSTONE_PICKAXE = 297
    const val STARSTEEL_PICKAXE = 298

    // Swords (300..308)
    const val WOOD_SWORD = 300
    const val STONE_SWORD = 301
    const val COPPER_SWORD = 302
    const val IRON_SWORD = 303
    const val GOLD_SWORD = 304
    const val COBALT_SWORD = 305
    const val PRISMITE_SWORD = 306
    const val EMBERSTONE_SWORD = 307
    const val STARSTEEL_SWORD = 308

    // Axes, Spears, Bows, Magic Staffs & Shovels (310..329)
    const val COPPER_AXE = 310
    const val IRON_AXE = 311
    const val COBALT_AXE = 312
    const val EMBERSTONE_AXE = 313
    const val STARSTEEL_AXE = 314
    const val COBALT_SPEAR = 316
    const val OAK_BOW = 318
    const val PRISM_CROSSBOW = 319
    const val STARSTEEL_LONGBOW = 320
    const val AMETHYST_STAFF = 321
    const val EMBER_STAFF = 322
    const val WOOD_SHOVEL = 325
    const val IRON_SHOVEL = 326
    const val COBALT_SHOVEL = 327
    const val STARSTEEL_SHOVEL = 328

    // Armor Pieces (340..363: 6 tiers x 4 slots)
    const val CANVAS_HELMET = 340
    const val CANVAS_CHEST = 341
    const val CANVAS_LEGS = 342
    const val CANVAS_BOOTS = 343
    const val COPPER_HELMET = 344
    const val COPPER_CHEST = 345
    const val COPPER_LEGS = 346
    const val COPPER_BOOTS = 347
    const val IRON_HELMET = 348
    const val IRON_CHEST = 349
    const val IRON_LEGS = 350
    const val IRON_BOOTS = 351
    const val COBALT_HELMET = 352
    const val COBALT_CHEST = 353
    const val COBALT_LEGS = 354
    const val COBALT_BOOTS = 355
    const val PRISMITE_HELMET = 356
    const val PRISMITE_CHEST = 357
    const val PRISMITE_LEGS = 358
    const val PRISMITE_BOOTS = 359
    const val STARSTEEL_HELMET = 360
    const val STARSTEEL_CHEST = 361
    const val STARSTEEL_LEGS = 362
    const val STARSTEEL_BOOTS = 363

    const val TITAN_SUMMON_SIGIL = 370
    const val VOID_SUMMON_SIGIL = 371
    const val PAINT_BRUSH_WAND = 372

    // V3 Advanced Circuit Actuators (380..397)
    const val GATE_NAND_OFF = 380
    const val GATE_LATCH = 381
    const val GATE_LATCH_ON = 382
    const val WIRE_LAMP = 383
    const val WIRE_LAMP_ON = 384
    const val PISTON_BLOCK = 385
    const val PISTON_EXTENDED = 386
    const val STICKY_PISTON = 387
    const val STICKY_PISTON_EXTENDED = 388
    const val PISTON_HEAD = 389
    const val SIGNAL_DOOR = 390
    const val SIGNAL_DOOR_OPEN = 391
    const val NOTE_SYNTH = 392
    const val NOTE_SYNTH_ON = 393
    const val LAUNCH_PAD = 394
    const val LAUNCH_PAD_ON = 395
    const val CONVEYOR_BELT = 396
    const val DISPENSER_TURRET = 397

    // V3 Non-Green Flora, Slabs & Architecture (398..416)
    const val WILDFLOWER_RED = 398
    const val WILDFLOWER_BLUE = 399
    const val WILDFLOWER_GOLD = 400
    const val TALL_MEADOW_GRASS = 401
    const val GLOW_SHROOM_SMALL = 402
    const val AUTUMN_SHRUB = 403
    const val LIMESTONE = 404
    const val LIMESTONE_BRICK = 405
    const val CHALK_SLAB = 406
    const val OAK_SLAB = 407
    const val SANDSTONE_PILLAR = 408
    const val COPPER_GRATE = 409
    const val TURQUOISE_CORAL = 410
    const val LAVENDER_GRASS = 411
    const val AUTUMN_GRASS = 412
    const val SAGE_GRASS = 413
    const val PEBBLE_PATH = 414
    const val ROOF_SHINGLES = 415
    const val CHERRY_PETALS = 416

    // Furniture (420..425)
    const val CHAIR_OAK = 420
    const val TABLE_OAK = 421
    const val SHELF_CABINET = 422
    const val COZY_BED = 423
    const val GOLDEN_CHANDELIER = 424
    const val FLOWER_POT = 425

    // Marine Vegetation (426..429)
    const val SEA_KELP_STEM = 426
    const val SEA_ANEMONE = 427
    const val GLOW_CORAL_BLUE = 428
    const val GLOW_CORAL_ORANGE = 429

    const val ARMORY_TABLE = 435
    const val VEHICLE_TABLE = 436

    const val DUNGEON_BRICK = 430
    const val DUNGEON_BARS = 431
    const val SUNKEN_PRISMARINE = 432

    // Elemental Weapons & Equipment (440..446)
    const val FLAME_BLADE = 440
    const val FROST_RAPIER = 441
    const val THUNDER_SCYTHE = 442
    const val STARSTEEL_WARHAMMER = 443
    const val CROSSBOW = 444
    const val FIRE_STAFF = 445
    const val ICE_WAND = 446

    // Firearms & Vehicles (450..461)
    const val REVOLVER = 450
    const val SHOTGUN = 451
    const val ASSAULT_RIFLE = 452
    const val PAINT_CAR = 460
    const val MOTORBIKE = 461

    const val SPAWN_EGG_START = 600
    const val SPAWN_EGG_END = 674

    const val CUSTOM_TOOL_START = 700
    const val CUSTOM_TOOL_END = 799
}

object BlockCatalog {
    private val builtIn = LinkedHashMap<Int, BlockOrItemDef>()
    private val customItems = LinkedHashMap<Int, BlockOrItemDef>()

    init {
        fun add(def: BlockOrItemDef) {
            builtIn[def.id] = def
        }

        // Terrain (Tailored custom destruction times + Preferred tools!)
        add(BlockOrItemDef(BlockIds.GRASS, "Painted Grass", true, ItemCategory.TERRAIN, hardness = 0.75f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF74B46C, topTile = 1, sideTile = 90, bottomTile = 2))
        add(BlockOrItemDef(BlockIds.DIRT, "Sketch Dirt", true, ItemCategory.TERRAIN, hardness = 0.6f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF92400E))
        add(BlockOrItemDef(BlockIds.COARSE_DIRT, "Coarse Dirt", true, ItemCategory.TERRAIN, hardness = 0.8f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF78350F))
        add(BlockOrItemDef(BlockIds.SAND, "Warm Sand", true, ItemCategory.TERRAIN, hardness = 0.45f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFFF3D27A))
        add(BlockOrItemDef(BlockIds.RED_SAND, "Terracotta Sand", true, ItemCategory.TERRAIN, hardness = 0.5f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.SANDSTONE, "Sandstone", true, ItemCategory.TERRAIN, hardness = 1.9f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFF59E0B))
        add(BlockOrItemDef(BlockIds.CLAY, "Painter Clay", true, ItemCategory.TERRAIN, hardness = 0.7f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF94A3B8))
        add(BlockOrItemDef(BlockIds.STONE, "Stone", true, ItemCategory.TERRAIN, hardness = 2.4f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF788496))
        add(BlockOrItemDef(BlockIds.COBBLESTONE, "Cobblestone", true, ItemCategory.TERRAIN, hardness = 2.6f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF475569))
        add(BlockOrItemDef(BlockIds.MOSSY_STONE, "Mossy Stone", true, ItemCategory.TERRAIN, hardness = 2.5f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF5D7A4C))
        add(BlockOrItemDef(BlockIds.GRANITE, "Rose Granite", true, ItemCategory.TERRAIN, hardness = 2.8f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFB45309))
        add(BlockOrItemDef(BlockIds.SLATE, "Deep Slate", true, ItemCategory.TERRAIN, hardness = 3.4f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF334155))
        add(BlockOrItemDef(BlockIds.BEDROCK, "Bedrock", true, ItemCategory.TERRAIN, hardness = 999f, requiredTier = 99, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF0F172A))

        // Wood & Nature
        add(BlockOrItemDef(BlockIds.OAK_LOG, "Oak Log", true, ItemCategory.WOOD_NATURE, hardness = 1.6f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF713F12, topTile = 91, sideTile = 14, bottomTile = 91))
        add(BlockOrItemDef(BlockIds.OAK_PLANKS, "Oak Planks", true, ItemCategory.WOOD_NATURE, hardness = 1.1f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.OAK_LEAVES, "Oak Leaves", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.3f, primaryColorHex = 0xFF4D8C57))
        add(BlockOrItemDef(BlockIds.BIRCH_LOG, "Birch Log", true, ItemCategory.WOOD_NATURE, hardness = 1.5f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFF1F5F9, topTile = 92, sideTile = 17, bottomTile = 92))
        add(BlockOrItemDef(BlockIds.BIRCH_PLANKS, "Birch Planks", true, ItemCategory.WOOD_NATURE, hardness = 1.0f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFFEF3C7))
        add(BlockOrItemDef(BlockIds.BIRCH_LEAVES, "Birch Leaves", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.3f, primaryColorHex = 0xFF9AC962))
        add(BlockOrItemDef(BlockIds.PINE_LOG, "Pine Log", true, ItemCategory.WOOD_NATURE, hardness = 1.7f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF451A03, topTile = 91, sideTile = 20, bottomTile = 91))
        add(BlockOrItemDef(BlockIds.PINE_PLANKS, "Pine Planks", true, ItemCategory.WOOD_NATURE, hardness = 1.1f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF9A3412))
        add(BlockOrItemDef(BlockIds.PINE_LEAVES, "Pine Leaves", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.3f, primaryColorHex = 0xFF2D6A4F))
        add(BlockOrItemDef(BlockIds.PALM_LOG, "Palm Log", true, ItemCategory.WOOD_NATURE, hardness = 1.4f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFA16207, topTile = 91, sideTile = 23, bottomTile = 91))
        add(BlockOrItemDef(BlockIds.PALM_PLANKS, "Palm Planks", true, ItemCategory.WOOD_NATURE, hardness = 1.0f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFFBBF24))
        add(BlockOrItemDef(BlockIds.PALM_LEAVES, "Palm Fronds", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.25f, primaryColorHex = 0xFF52B788))
        add(BlockOrItemDef(BlockIds.WATER, "Painted Water", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, hardness = 999f, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.LAVA, "Painted Lava", true, ItemCategory.WOOD_NATURE, solid = false, lightLevel = 13, hardness = 999f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.SNOW, "Snow Block", true, ItemCategory.WOOD_NATURE, hardness = 0.35f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFFF8FAFC))
        add(BlockOrItemDef(BlockIds.ICE, "Painted Ice", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.65f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF7DD3FC))
        add(BlockOrItemDef(BlockIds.PACKED_ICE, "Packed Ice", true, ItemCategory.WOOD_NATURE, hardness = 1.3f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF38BDF8))

        // Building & Paint
        add(BlockOrItemDef(BlockIds.GLASS, "Clear Glass", true, ItemCategory.BUILDING_PAINT, translucent = true, hardness = 0.35f, primaryColorHex = 0xFFE0F2FE))
        add(BlockOrItemDef(BlockIds.BRICK, "Painted Brick", true, ItemCategory.BUILDING_PAINT, hardness = 2.4f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFDC2626))
        add(BlockOrItemDef(BlockIds.TIMBER_FRAME, "Timber Frame", true, ItemCategory.BUILDING_PAINT, hardness = 1.3f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFFDE68A))
        add(BlockOrItemDef(BlockIds.OBSIDIAN, "Ink Obsidian", true, ItemCategory.BUILDING_PAINT, hardness = 8.5f, requiredTier = 5, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF312E81))

        // 8 Minerals (Ores + Blocks)
        add(BlockOrItemDef(BlockIds.COAL_ORE, "Coal Ore", true, ItemCategory.MINERALS_ORES, hardness = 2.6f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF1E293B))
        add(BlockOrItemDef(BlockIds.COPPER_ORE, "Copper Ore", true, ItemCategory.MINERALS_ORES, hardness = 2.9f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.IRON_ORE, "Iron Ore", true, ItemCategory.MINERALS_ORES, hardness = 3.4f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFCBD5E1))
        add(BlockOrItemDef(BlockIds.GOLD_ORE, "Gold Ore", true, ItemCategory.MINERALS_ORES, hardness = 3.6f, requiredTier = 3, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.COBALT_ORE, "Cobalt Ore", true, ItemCategory.MINERALS_ORES, hardness = 4.2f, requiredTier = 3, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.PRISMITE_ORE, "Prismite Ore", true, ItemCategory.MINERALS_ORES, lightLevel = 6, hardness = 4.8f, requiredTier = 4, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFEC4899))
        add(BlockOrItemDef(BlockIds.EMBERSTONE_ORE, "Emberstone Ore", true, ItemCategory.MINERALS_ORES, lightLevel = 7, hardness = 5.4f, requiredTier = 5, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.STARSTEEL_ORE, "Starsteel Ore", true, ItemCategory.MINERALS_ORES, lightLevel = 8, hardness = 6.2f, requiredTier = 6, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF22D3EE))

        add(BlockOrItemDef(BlockIds.COPPER_BLOCK, "Copper Block", true, ItemCategory.MINERALS_ORES, hardness = 3.0f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFC2410C))
        add(BlockOrItemDef(BlockIds.IRON_BLOCK, "Iron Block", true, ItemCategory.MINERALS_ORES, hardness = 3.6f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFE2E8F0))
        add(BlockOrItemDef(BlockIds.GOLD_BLOCK, "Gold Block", true, ItemCategory.MINERALS_ORES, hardness = 3.5f, requiredTier = 3, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFEAB308))
        add(BlockOrItemDef(BlockIds.COBALT_BLOCK, "Cobalt Block", true, ItemCategory.MINERALS_ORES, hardness = 4.4f, requiredTier = 3, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF1D4ED8))
        add(BlockOrItemDef(BlockIds.PRISMITE_BLOCK, "Prismite Block", true, ItemCategory.MINERALS_ORES, lightLevel = 10, hardness = 4.8f, requiredTier = 4, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFD946EF))
        add(BlockOrItemDef(BlockIds.EMBERSTONE_BLOCK, "Emberstone Block", true, ItemCategory.MINERALS_ORES, lightLevel = 11, hardness = 5.5f, requiredTier = 5, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.STARSTEEL_BLOCK, "Starsteel Block", true, ItemCategory.MINERALS_ORES, lightLevel = 12, hardness = 6.5f, requiredTier = 6, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF06B6D4))

        // Wool, Coral & Distinct-Shape Nature/Functional Blocks
        add(BlockOrItemDef(BlockIds.WOOL_WHITE, "White Canvas Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFFF8FAFC))
        add(BlockOrItemDef(BlockIds.WOOL_RED, "Red Paint Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.WOOL_BLUE, "Blue Paint Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFF3B82F6))
        add(BlockOrItemDef(BlockIds.WOOL_YELLOW, "Yellow Paint Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.WOOL_GREEN, "Green Paint Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFF22C55E))
        add(BlockOrItemDef(BlockIds.WOOL_PURPLE, "Purple Paint Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFFA855F7))
        add(BlockOrItemDef(BlockIds.WOOL_ORANGE, "Orange Paint Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.STAINED_GLASS_CYAN, "Cyan Stained Glass", true, ItemCategory.BUILDING_PAINT, translucent = true, hardness = 0.4f, primaryColorHex = 0xFF22D3EE))
        add(BlockOrItemDef(BlockIds.CORAL_PINK, "Painted Coral", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.25f, primaryColorHex = 0xFFF472B6))
        add(BlockOrItemDef(BlockIds.KELP_BLOCK, "Sea Kelp", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.2f, primaryColorHex = 0xFF059669))

        add(BlockOrItemDef(BlockIds.TORCH, "Sketch Torch", true, ItemCategory.FUNCTIONAL, solid = false, translucent = true, shape = BlockShape.TORCH, lightLevel = 14, hardness = 0.15f, primaryColorHex = 0xFFFBBF24))
        add(BlockOrItemDef(BlockIds.GLOW_LAMP, "Prismite Lamp", true, ItemCategory.FUNCTIONAL, lightLevel = 15, hardness = 0.85f, primaryColorHex = 0xFF38BDF8))
        add(BlockOrItemDef(BlockIds.CRAFTING_BENCH, "Crafting Bench", true, ItemCategory.FUNCTIONAL, hardness = 1.3f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFB45309))
        add(BlockOrItemDef(BlockIds.FURNACE, "Paint Furnace", true, ItemCategory.FUNCTIONAL, lightLevel = 5, hardness = 2.2f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF64748B))
        add(BlockOrItemDef(BlockIds.CHEST, "Supply Chest", true, ItemCategory.FUNCTIONAL, hardness = 1.4f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.BOOKSHELF, "Sketchbook Shelf", true, ItemCategory.BUILDING_PAINT, hardness = 1.1f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF92400E))
        add(BlockOrItemDef(BlockIds.TNT, "Paint Bomb TNT", true, ItemCategory.FUNCTIONAL, hardness = 0.25f, primaryColorHex = 0xFFDC2626))
        add(BlockOrItemDef(BlockIds.SCRIPT_BLOCK, "Scratch Script Block", true, ItemCategory.FUNCTIONAL, lightLevel = 6, hardness = 1.1f, primaryColorHex = 0xFFEAB308))
        add(BlockOrItemDef(BlockIds.BOSS_ALTAR, "Boss Summon Altar", true, ItemCategory.FUNCTIONAL, lightLevel = 10, hardness = 4.5f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF7C3AED))
        add(BlockOrItemDef(BlockIds.INK_SLUDGE, "Void Ink Sludge", true, ItemCategory.TERRAIN, hardness = 1.0f, primaryColorHex = 0xFF1E1B4B))
        add(BlockOrItemDef(BlockIds.HEALING_TOTEM, "Titan Healing Totem", true, ItemCategory.FUNCTIONAL, lightLevel = 10, hardness = 1.6f, primaryColorHex = 0xFF10B981))
        add(BlockOrItemDef(BlockIds.CACTUS, "Desert Cactus", true, ItemCategory.WOOD_NATURE, hardness = 0.55f, primaryColorHex = 0xFF2D6A4F))
        add(BlockOrItemDef(BlockIds.WHEAT_CROP, "Golden Wheat", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.15f, primaryColorHex = 0xFFEAB308))
        add(BlockOrItemDef(BlockIds.TITAN_CORE_BLOCK, "Titan Core Trophy", true, ItemCategory.FUNCTIONAL, lightLevel = 14, hardness = 3.5f, primaryColorHex = 0xFF14B8A6))

        // V2 Expanded Blocks (74..89, 100..120)
        add(BlockOrItemDef(BlockIds.GRAVESTONE, "Soul Tomb", true, ItemCategory.FUNCTIONAL, lightLevel = 10, hardness = 0.45f, primaryColorHex = 0xFF475569))
        add(BlockOrItemDef(BlockIds.SAKURA_LOG, "Sakura Log", true, ItemCategory.WOOD_NATURE, hardness = 1.4f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF831843, topTile = 93, sideTile = 75, bottomTile = 93))
        add(BlockOrItemDef(BlockIds.SAKURA_PLANKS, "Sakura Planks", true, ItemCategory.WOOD_NATURE, hardness = 1.0f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFFBCFE8))
        add(BlockOrItemDef(BlockIds.SAKURA_LEAVES, "Sakura Blossoms", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.25f, primaryColorHex = 0xFFF472B6))
        add(BlockOrItemDef(BlockIds.AUTUMN_LEAVES, "Autumn Leaves", true, ItemCategory.WOOD_NATURE, translucent = true, hardness = 0.25f, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.AMETHYST_BLOCK, "Amethyst Crystal", true, ItemCategory.MINERALS_ORES, lightLevel = 7, hardness = 2.8f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFA855F7))
        add(BlockOrItemDef(BlockIds.AMETHYST_CLUSTER, "Amethyst Spire", true, ItemCategory.MINERALS_ORES, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, lightLevel = 12, hardness = 1.1f, primaryColorHex = 0xFFE879F9))
        add(BlockOrItemDef(BlockIds.BASALT, "Volcanic Basalt", true, ItemCategory.TERRAIN, hardness = 2.8f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF1E293B))
        add(BlockOrItemDef(BlockIds.MAGMA_ROCK, "Magma Rock", true, ItemCategory.TERRAIN, lightLevel = 9, hardness = 2.3f, requiredTier = 2, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.MARBLE, "White Marble", true, ItemCategory.BUILDING_PAINT, hardness = 2.1f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFF8FAFC))
        add(BlockOrItemDef(BlockIds.MARBLE_PILLAR, "Marble Pillar", true, ItemCategory.BUILDING_PAINT, hardness = 2.1f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFE2E8F0, topTile = 95, sideTile = 84, bottomTile = 95))
        add(BlockOrItemDef(BlockIds.TERRACOTTA_RED, "Red Terracotta", true, ItemCategory.BUILDING_PAINT, hardness = 1.6f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFB91C1C))
        add(BlockOrItemDef(BlockIds.TERRACOTTA_TEAL, "Teal Terracotta", true, ItemCategory.BUILDING_PAINT, hardness = 1.6f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF0D9488))
        add(BlockOrItemDef(BlockIds.TERRACOTTA_GOLD, "Gold Terracotta", true, ItemCategory.BUILDING_PAINT, hardness = 1.6f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.GLAZED_MOSAIC, "Painted Mosaic", true, ItemCategory.BUILDING_PAINT, hardness = 1.7f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.MOSS_CARPET, "Lush Moss Turf", true, ItemCategory.WOOD_NATURE, hardness = 0.5f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF4A7C59))

        add(BlockOrItemDef(BlockIds.MUD_BRICK, "Mud Bricks", true, ItemCategory.BUILDING_PAINT, hardness = 1.6f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF78350F))
        add(BlockOrItemDef(BlockIds.MUSHROOM_RED, "Toadstool Cap", true, ItemCategory.WOOD_NATURE, hardness = 0.5f, primaryColorHex = 0xFFDC2626))
        add(BlockOrItemDef(BlockIds.MUSHROOM_PURPLE, "Glow Shroom Cap", true, ItemCategory.WOOD_NATURE, lightLevel = 9, hardness = 0.5f, primaryColorHex = 0xFF9333EA))
        add(BlockOrItemDef(BlockIds.MUSHROOM_STEM, "Shroom Stem", true, ItemCategory.WOOD_NATURE, hardness = 0.6f, primaryColorHex = 0xFFFDE68A))
        add(BlockOrItemDef(BlockIds.PRISMARINE, "Ocean Prismarine", true, ItemCategory.BUILDING_PAINT, hardness = 2.0f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF0EA5E9))
        add(BlockOrItemDef(BlockIds.SEA_LANTERN, "Sea Lantern", true, ItemCategory.FUNCTIONAL, translucent = true, shape = BlockShape.LANTERN, lightLevel = 15, hardness = 0.8f, primaryColorHex = 0xFF67E8F9))
        add(BlockOrItemDef(BlockIds.PAPER_LANTERN, "Sakura Lantern", true, ItemCategory.FUNCTIONAL, translucent = true, shape = BlockShape.LANTERN, lightLevel = 14, hardness = 0.4f, primaryColorHex = 0xFFFDA4AF))
        add(BlockOrItemDef(BlockIds.BOUNCE_SLIME, "Bouncy Slime Pad", true, ItemCategory.FUNCTIONAL, translucent = true, hardness = 0.35f, primaryColorHex = 0xFF4ADE80))
        add(BlockOrItemDef(BlockIds.HONEYCOMB_BLOCK, "Golden Honeycomb", true, ItemCategory.WOOD_NATURE, hardness = 0.7f, primaryColorHex = 0xFFF59E0B))
        add(BlockOrItemDef(BlockIds.GOLDEN_BARS, "Gilded Grate", true, ItemCategory.BUILDING_PAINT, translucent = true, shape = BlockShape.BARS, hardness = 1.6f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.WOOL_BLACK, "Ink Black Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFF1E2229))
        add(BlockOrItemDef(BlockIds.WOOL_PINK, "Sakura Pink Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFFF472B6))
        add(BlockOrItemDef(BlockIds.WOOL_CYAN, "Sky Cyan Wool", true, ItemCategory.BUILDING_PAINT, hardness = 0.55f, primaryColorHex = 0xFF06B6D4))
        add(BlockOrItemDef(BlockIds.STAINED_GLASS_MAGENTA, "Magenta Glass", true, ItemCategory.BUILDING_PAINT, translucent = true, hardness = 0.4f, primaryColorHex = 0xFFE879F9))
        add(BlockOrItemDef(BlockIds.STAINED_GLASS_GOLD, "Amber Glass", true, ItemCategory.BUILDING_PAINT, translucent = true, hardness = 0.4f, primaryColorHex = 0xFFFBBF24))
        add(BlockOrItemDef(BlockIds.QUARTZ_BLOCK, "Polished Quartz", true, ItemCategory.BUILDING_PAINT, hardness = 1.9f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFF1F5F9))
        add(BlockOrItemDef(BlockIds.CRYSTAL_BRICK, "Prismite Bricks", true, ItemCategory.BUILDING_PAINT, lightLevel = 6, hardness = 2.5f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFC084FC))
        add(BlockOrItemDef(BlockIds.VOLCANIC_ASH, "Volcanic Ash", true, ItemCategory.TERRAIN, hardness = 0.55f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF475569))
        add(BlockOrItemDef(BlockIds.SAVANNA_GRASS, "Golden Savanna Turf", true, ItemCategory.TERRAIN, hardness = 0.7f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFFE2A83B, topTile = 118, sideTile = 94, bottomTile = 2))
        add(BlockOrItemDef(BlockIds.BAMBOO_BLOCK, "Painted Bamboo", true, ItemCategory.WOOD_NATURE, hardness = 0.75f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF84CC16))
        add(BlockOrItemDef(BlockIds.BARREL, "Pirate Barrel", true, ItemCategory.FUNCTIONAL, hardness = 1.2f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF92400E, topTile = 96, sideTile = 120, bottomTile = 96))

        // V3 Redstone & Complex Circuit Blocks (121..149, 380..397)
        add(BlockOrItemDef(BlockIds.WIRE_CABLE, "Copper Redwire", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.WIRE_FLAT, isCircuitPart = true, hardness = 0.15f, primaryColorHex = 0xFF991B1B))
        add(BlockOrItemDef(BlockIds.WIRE_CABLE_ON, "Powered Redwire", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.WIRE_FLAT, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 9, hardness = 0.15f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.WIRE_CROSSOVER, "Wire Crossover Bridge", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.35f, primaryColorHex = 0xFFF59E0B))
        add(BlockOrItemDef(BlockIds.POWER_BLOCK, "Redstone Power Core", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, lightLevel = 10, hardness = 2.0f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFDC2626))
        add(BlockOrItemDef(BlockIds.WIRE_LEVER, "Signal Lever", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.LEVER, isCircuitPart = true, hardness = 0.25f, primaryColorHex = 0xFF64748B))
        add(BlockOrItemDef(BlockIds.WIRE_LEVER_ON, "Signal Lever [ON]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.LEVER, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 7, hardness = 0.25f, primaryColorHex = 0xFF22C55E))
        add(BlockOrItemDef(BlockIds.WIRE_BUTTON, "Pulse Button", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.BUTTON, isCircuitPart = true, hardness = 0.25f, primaryColorHex = 0xFF94A3B8))
        add(BlockOrItemDef(BlockIds.WIRE_BUTTON_ON, "Pulse Button [Active]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.BUTTON, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 6, hardness = 0.25f, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.PRESSURE_PLATE, "Pressure Plate", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.PLATE, isCircuitPart = true, hardness = 0.3f, primaryColorHex = 0xFFCBD5E1))
        add(BlockOrItemDef(BlockIds.PRESSURE_PLATE_ON, "Pressure Plate [Active]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.PLATE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 6, hardness = 0.3f, primaryColorHex = 0xFF38BDF8))
        add(BlockOrItemDef(BlockIds.DAYLIGHT_SENSOR, "Daylight Sensor", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.PLATE, isCircuitPart = true, hardness = 0.5f, primaryColorHex = 0xFF1E3A8A))
        add(BlockOrItemDef(BlockIds.DAYLIGHT_SENSOR_ON, "Daylight Sensor [Lit]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.PLATE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 7, hardness = 0.5f, primaryColorHex = 0xFF38BDF8))
        add(BlockOrItemDef(BlockIds.DETECTOR_BLOCK, "Motion Detector", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, hardness = 1.4f, primaryColorHex = 0xFF475569))
        add(BlockOrItemDef(BlockIds.DETECTOR_BLOCK_ON, "Motion Detector [Alert]", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 9, hardness = 1.4f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.TIMER_CLOCK, "Pulse Clock Timer", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.45f, primaryColorHex = 0xFF7C3AED))
        add(BlockOrItemDef(BlockIds.TIMER_CLOCK_ON, "Pulse Clock [Tick]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 8, hardness = 0.45f, primaryColorHex = 0xFFE879F9))
        add(BlockOrItemDef(BlockIds.SIGNAL_TORCH, "Inverter Torch (NOT)", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.TORCH, isCircuitPart = true, lightLevel = 10, hardness = 0.2f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.SIGNAL_TORCH_OFF, "Inverter Torch [OFF]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.TORCH, isCircuitPart = true, circuitHiddenVariant = true, hardness = 0.2f, primaryColorHex = 0xFF450A0A))
        add(BlockOrItemDef(BlockIds.WIRE_REPEATER, "Signal Repeater", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.35f, primaryColorHex = 0xFF64748B))
        add(BlockOrItemDef(BlockIds.WIRE_REPEATER_ON, "Signal Repeater [ON]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 8, hardness = 0.35f, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.WIRE_COMPARATOR, "Signal Comparator", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.35f, primaryColorHex = 0xFF0F766E))
        add(BlockOrItemDef(BlockIds.WIRE_COMPARATOR_ON, "Comparator [Active]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 8, hardness = 0.35f, primaryColorHex = 0xFF2DD4BF))
        add(BlockOrItemDef(BlockIds.GATE_AND, "AND Logic Gate", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.4f, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.GATE_AND_ON, "AND Gate [TRUE]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 9, hardness = 0.4f, primaryColorHex = 0xFF60A5FA))
        add(BlockOrItemDef(BlockIds.GATE_OR, "OR Logic Gate", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.4f, primaryColorHex = 0xFF16A34A))
        add(BlockOrItemDef(BlockIds.GATE_OR_ON, "OR Gate [TRUE]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 9, hardness = 0.4f, primaryColorHex = 0xFF4ADE80))
        add(BlockOrItemDef(BlockIds.GATE_XOR, "XOR Logic Gate", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.4f, primaryColorHex = 0xFFCA8A04))
        add(BlockOrItemDef(BlockIds.GATE_XOR_ON, "XOR Gate [TRUE]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 9, hardness = 0.4f, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.GATE_NAND, "NAND Logic Gate", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, lightLevel = 8, hardness = 0.4f, primaryColorHex = 0xFFDB2777))
        add(BlockOrItemDef(BlockIds.GATE_NAND_OFF, "NAND Gate [FALSE]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, hardness = 0.4f, primaryColorHex = 0xFF831843))
        add(BlockOrItemDef(BlockIds.GATE_LATCH, "Memory SR-Latch", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, hardness = 0.45f, primaryColorHex = 0xFF6D28D9))
        add(BlockOrItemDef(BlockIds.GATE_LATCH_ON, "Memory Latch [SET]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.CIRCUIT_NODE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 9, hardness = 0.45f, primaryColorHex = 0xFFC084FC))
        add(BlockOrItemDef(BlockIds.WIRE_LAMP, "Circuit Lamp", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, hardness = 0.9f, primaryColorHex = 0xFF78350F))
        add(BlockOrItemDef(BlockIds.WIRE_LAMP_ON, "Circuit Lamp [LIT]", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 15, hardness = 0.9f, primaryColorHex = 0xFFFEF08A))
        add(BlockOrItemDef(BlockIds.PISTON_BLOCK, "Mechanical Piston", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, hardness = 1.8f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF94A3B8, topTile = BlockIds.OAK_PLANKS))
        add(BlockOrItemDef(BlockIds.PISTON_EXTENDED, "Piston [Extended]", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, circuitHiddenVariant = true, hardness = 1.8f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF64748B))
        add(BlockOrItemDef(BlockIds.STICKY_PISTON, "Sticky Piston", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, hardness = 1.9f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF22C55E))
        add(BlockOrItemDef(BlockIds.STICKY_PISTON_EXTENDED, "Sticky Piston [Extended]", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, circuitHiddenVariant = true, hardness = 1.9f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF15803D))
        add(BlockOrItemDef(BlockIds.PISTON_HEAD, "Piston Pusher Head", true, ItemCategory.CIRCUITS_LOGIC, translucent = true, shape = BlockShape.PISTON_HEAD, isCircuitPart = true, circuitHiddenVariant = true, hardness = 1.5f, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.SIGNAL_DOOR, "Circuit Door", true, ItemCategory.CIRCUITS_LOGIC, translucent = true, shape = BlockShape.DOOR, isCircuitPart = true, hardness = 1.4f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF92400E))
        add(BlockOrItemDef(BlockIds.SIGNAL_DOOR_OPEN, "Circuit Door [Open]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.DOOR, isCircuitPart = true, circuitHiddenVariant = true, hardness = 1.4f, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.NOTE_SYNTH, "Synth Note Block", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, hardness = 1.0f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFEC4899))
        add(BlockOrItemDef(BlockIds.NOTE_SYNTH_ON, "Synth Note [Ring]", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 10, hardness = 1.0f, primaryColorHex = 0xFFF472B6))
        add(BlockOrItemDef(BlockIds.LAUNCH_PAD, "Wired Launch Pad", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.PLATE, isCircuitPart = true, hardness = 0.8f, primaryColorHex = 0xFF0284C7))
        add(BlockOrItemDef(BlockIds.LAUNCH_PAD_ON, "Launch Pad [Armed]", true, ItemCategory.CIRCUITS_LOGIC, solid = false, translucent = true, shape = BlockShape.PLATE, isCircuitPart = true, circuitHiddenVariant = true, lightLevel = 10, hardness = 0.8f, primaryColorHex = 0xFF22D3EE))
        add(BlockOrItemDef(BlockIds.CONVEYOR_BELT, "Circuit Conveyor Belt", true, ItemCategory.CIRCUITS_LOGIC, translucent = true, shape = BlockShape.SLAB, isCircuitPart = true, hardness = 1.1f, primaryColorHex = 0xFF334155))
        add(BlockOrItemDef(BlockIds.DISPENSER_TURRET, "Circuit Bolt Turret", true, ItemCategory.CIRCUITS_LOGIC, isCircuitPart = true, hardness = 2.0f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF1E293B))

        // V3 Non-Green Flora, Slabs & Architecture (398..416)
        add(BlockOrItemDef(BlockIds.WILDFLOWER_RED, "Crimson Tulip", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.1f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.WILDFLOWER_BLUE, "Sky Bluebell", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.1f, primaryColorHex = 0xFF38BDF8))
        add(BlockOrItemDef(BlockIds.WILDFLOWER_GOLD, "Sun Marigold", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.1f, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.TALL_MEADOW_GRASS, "Meadow Tuft", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.1f, primaryColorHex = 0xFF84A98C))
        add(BlockOrItemDef(BlockIds.GLOW_SHROOM_SMALL, "Spore Sprout", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, lightLevel = 8, hardness = 0.15f, primaryColorHex = 0xFFC084FC))
        add(BlockOrItemDef(BlockIds.AUTUMN_SHRUB, "Amber Fern", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.12f, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.LIMESTONE, "Cream Limestone", true, ItemCategory.TERRAIN, hardness = 2.0f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFE7E0D0))
        add(BlockOrItemDef(BlockIds.LIMESTONE_BRICK, "Limestone Bricks", true, ItemCategory.BUILDING_PAINT, hardness = 2.2f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFD6CEBE))
        add(BlockOrItemDef(BlockIds.CHALK_SLAB, "Pastel Chalk Slab", true, ItemCategory.BUILDING_PAINT, translucent = true, shape = BlockShape.SLAB, hardness = 1.0f, primaryColorHex = 0xFFFDF2F8))
        add(BlockOrItemDef(BlockIds.OAK_SLAB, "Oak Wood Slab", true, ItemCategory.BUILDING_PAINT, translucent = true, shape = BlockShape.SLAB, hardness = 0.85f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.SANDSTONE_PILLAR, "Sandstone Pillar", true, ItemCategory.BUILDING_PAINT, hardness = 1.8f, requiredTier = 1, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFFBBF24))
        add(BlockOrItemDef(BlockIds.COPPER_GRATE, "Copper Grate", true, ItemCategory.BUILDING_PAINT, translucent = true, shape = BlockShape.BARS, hardness = 1.7f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.TURQUOISE_CORAL, "Turquoise Coral", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.2f, primaryColorHex = 0xFF14B8A6))
        add(BlockOrItemDef(BlockIds.LAVENDER_GRASS, "Lavender Turf", true, ItemCategory.TERRAIN, hardness = 0.7f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFFA78BFA, topTile = BlockIds.LAVENDER_GRASS, sideTile = 97, bottomTile = BlockIds.DIRT))
        add(BlockOrItemDef(BlockIds.AUTUMN_GRASS, "Amber Autumn Turf", true, ItemCategory.TERRAIN, hardness = 0.7f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFFEA580C, topTile = BlockIds.AUTUMN_GRASS, sideTile = 98, bottomTile = BlockIds.DIRT))
        add(BlockOrItemDef(BlockIds.SAGE_GRASS, "Sage Meadow Turf", true, ItemCategory.TERRAIN, hardness = 0.7f, preferredTool = PreferredTool.SHOVEL, primaryColorHex = 0xFF84A98C, topTile = BlockIds.SAGE_GRASS, sideTile = 99, bottomTile = BlockIds.DIRT))
        add(BlockOrItemDef(BlockIds.PEBBLE_PATH, "Garden Pebble Path", true, ItemCategory.BUILDING_PAINT, hardness = 1.1f, primaryColorHex = 0xFFCBD5E1))
        add(BlockOrItemDef(BlockIds.ROOF_SHINGLES, "Slate Roof Shingles", true, ItemCategory.BUILDING_PAINT, hardness = 1.8f, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF475569))
        add(BlockOrItemDef(BlockIds.CHERRY_PETALS, "Sakura Petal Carpet", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.PLATE, hardness = 0.1f, primaryColorHex = 0xFFF9A8D4))

        // Materials & Foods
        add(BlockOrItemDef(BlockIds.STICK, "Wooden Stick", false, ItemCategory.FOOD_MATERIALS, primaryColorHex = 0xFF92400E))
        add(BlockOrItemDef(BlockIds.COAL_CHUNK, "Coal Lump", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFF1E293B))
        add(BlockOrItemDef(BlockIds.COPPER_INGOT, "Copper Ingot", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.IRON_INGOT, "Iron Ingot", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFFE2E8F0))
        add(BlockOrItemDef(BlockIds.GOLD_INGOT, "Gold Ingot", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.COBALT_GEM, "Cobalt Crystal", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.PRISMITE_SHARD, "Prismite Shard", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFFEC4899))
        add(BlockOrItemDef(BlockIds.EMBERSTONE_GEM, "Emberstone Gem", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.STARSTEEL_INGOT, "Starsteel Ingot", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFF22D3EE))
        add(BlockOrItemDef(BlockIds.AMETHYST_SHARD, "Amethyst Shard", false, ItemCategory.MINERALS_ORES, primaryColorHex = 0xFFA855F7))
        add(BlockOrItemDef(BlockIds.RAW_MEAT, "Raw Sketch Meat", false, ItemCategory.FOOD_MATERIALS, foodRestore = 3, isRawFood = true, primaryColorHex = 0xFFF87171))
        add(BlockOrItemDef(BlockIds.COOKED_MEAT, "Roast Meat", false, ItemCategory.FOOD_MATERIALS, foodRestore = 8, primaryColorHex = 0xFFB45309))
        add(BlockOrItemDef(BlockIds.PAINT_APPLE, "Painted Apple", false, ItemCategory.FOOD_MATERIALS, foodRestore = 5, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.BREAD, "Sketch Loaf", false, ItemCategory.FOOD_MATERIALS, foodRestore = 6, primaryColorHex = 0xFFF59E0B))
        add(BlockOrItemDef(BlockIds.SAKURA_MOCHI, "Sakura Mochi", false, ItemCategory.FOOD_MATERIALS, foodRestore = 7, primaryColorHex = 0xFFF472B6))
        add(BlockOrItemDef(BlockIds.GLOW_BERRY, "Glow Berry", false, ItemCategory.FOOD_MATERIALS, foodRestore = 4, primaryColorHex = 0xFF22D3EE))
        add(BlockOrItemDef(BlockIds.BONE_TREAT, "Pup Bone Treat", false, ItemCategory.FOOD_MATERIALS, primaryColorHex = 0xFFF1F5F9))
        add(BlockOrItemDef(BlockIds.INK_DROP, "Void Ink Drop", false, ItemCategory.FOOD_MATERIALS, primaryColorHex = 0xFF312E81))
        add(BlockOrItemDef(BlockIds.REDWIRE_DUST, "Redwire Dust", false, ItemCategory.CIRCUITS_LOGIC, primaryColorHex = 0xFFEF4444))

        // Pickaxes & Swords (Tier 1..9)
        val tierNames = listOf("Wood", "Stone", "Copper", "Iron", "Gold", "Cobalt", "Prismite", "Emberstone", "Starsteel")
        val tierColors = listOf(0xFFB45309, 0xFF64748B, 0xFFEA580C, 0xFFCBD5E1, 0xFFFACC15, 0xFF2563EB, 0xFFEC4899, 0xFFF97316, 0xFF22D3EE)
        tierNames.forEachIndexed { idx, tName ->
            val tier = idx + 1
            add(
                BlockOrItemDef(
                    id = BlockIds.WOOD_PICKAXE + idx,
                    name = "$tName Pickaxe",
                    isBlock = false,
                    category = ItemCategory.TOOLS_WEAPONS,
                    toolKind = ToolKind.PICKAXE,
                    toolTier = tier,
                    attackDamage = 3f + tier * 0.6f,
                    primaryColorHex = tierColors[idx]
                )
            )
            add(
                BlockOrItemDef(
                    id = BlockIds.WOOD_SWORD + idx,
                    name = "$tName Blade",
                    isBlock = false,
                    category = ItemCategory.TOOLS_WEAPONS,
                    toolKind = ToolKind.SWORD,
                    toolTier = tier,
                    attackDamage = 5f + tier * 2.2f,
                    primaryColorHex = tierColors[idx]
                )
            )
        }

        // Battle Axes, Shovels, Spears, Bows, Magic Staffs
        add(BlockOrItemDef(BlockIds.COPPER_AXE, "Copper Battle Axe", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.AXE, toolTier = 3, attackDamage = 11f, primaryColorHex = 0xFFEA580C))
        add(BlockOrItemDef(BlockIds.IRON_AXE, "Iron Battle Axe", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.AXE, toolTier = 4, attackDamage = 14f, primaryColorHex = 0xFFCBD5E1))
        add(BlockOrItemDef(BlockIds.COBALT_AXE, "Cobalt Battle Axe", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.AXE, toolTier = 6, attackDamage = 18f, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.EMBERSTONE_AXE, "Ember Battle Axe", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.AXE, toolTier = 8, attackDamage = 23f, primaryColorHex = 0xFFF97316))
        add(BlockOrItemDef(BlockIds.STARSTEEL_AXE, "Starsteel Greataxe", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.AXE, toolTier = 9, attackDamage = 27f, primaryColorHex = 0xFF22D3EE))

        add(BlockOrItemDef(BlockIds.WOOD_SHOVEL, "Wood Shovel", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SHOVEL, toolTier = 2, attackDamage = 3.5f, primaryColorHex = 0xFFB45309))
        add(BlockOrItemDef(BlockIds.IRON_SHOVEL, "Iron Shovel", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SHOVEL, toolTier = 4, attackDamage = 5f, primaryColorHex = 0xFFCBD5E1))
        add(BlockOrItemDef(BlockIds.COBALT_SHOVEL, "Cobalt Shovel", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SHOVEL, toolTier = 6, attackDamage = 6.5f, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.STARSTEEL_SHOVEL, "Starsteel Shovel", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SHOVEL, toolTier = 9, attackDamage = 8f, primaryColorHex = 0xFF22D3EE))

        add(BlockOrItemDef(BlockIds.COBALT_SPEAR, "Cobalt Trident Spear", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SPEAR, toolTier = 6, attackDamage = 15f, isRanged = true, projectileColorHex = 0xFF3B82F6, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.OAK_BOW, "Sketch Bow", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 2, attackDamage = 8f, isRanged = true, projectileColorHex = 0xFFFDE047, primaryColorHex = 0xFFD97706))
        add(BlockOrItemDef(BlockIds.PRISM_CROSSBOW, "Prismite Crossbow", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 7, attackDamage = 14f, isRanged = true, projectileColorHex = 0xFFEC4899, primaryColorHex = 0xFFD946EF))
        add(BlockOrItemDef(BlockIds.STARSTEEL_LONGBOW, "Starsteel Longbow", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 9, attackDamage = 19f, isRanged = true, projectileColorHex = 0xFF22D3EE, primaryColorHex = 0xFF06B6D4))
        add(BlockOrItemDef(BlockIds.AMETHYST_STAFF, "Amethyst Staff", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.STAFF, toolTier = 5, attackDamage = 13f, isRanged = true, projectileColorHex = 0xFFA855F7, primaryColorHex = 0xFF9333EA))
        add(BlockOrItemDef(BlockIds.EMBER_STAFF, "Emberfire Staff", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.STAFF, toolTier = 8, attackDamage = 18f, isRanged = true, projectileColorHex = 0xFFF97316, primaryColorHex = 0xFFEA580C))

        // Armor Sets (Canvas, Copper, Iron, Cobalt, Prismite, Starsteel)
        val armorTiers = listOf(
            Triple("Canvas", 0xFFFDE68A, 1.0f),
            Triple("Copper", 0xFFEA580C, 1.7f),
            Triple("Iron", 0xFFCBD5E1, 2.4f),
            Triple("Cobalt", 0xFF2563EB, 3.1f),
            Triple("Prismite", 0xFFEC4899, 3.8f),
            Triple("Starsteel", 0xFF22D3EE, 4.6f)
        )
        val slots = listOf(ArmorSlot.HELMET, ArmorSlot.CHESTPLATE, ArmorSlot.LEGGINGS, ArmorSlot.BOOTS)
        val slotWeights = listOf(0.9f, 1.35f, 1.1f, 0.8f)
        armorTiers.forEachIndexed { tIdx, (tName, colorHex, baseDef) ->
            val baseId = BlockIds.CANVAS_HELMET + tIdx * 4
            slots.forEachIndexed { sIdx, slot ->
                add(
                    BlockOrItemDef(
                        id = baseId + sIdx,
                        name = "$tName ${slot.label}",
                        isBlock = false,
                        category = ItemCategory.ARMOR_GEAR,
                        toolKind = ToolKind.ARMOR,
                        toolTier = tIdx + 1,
                        armorSlot = slot,
                        defensePoints = baseDef * slotWeights[sIdx],
                        primaryColorHex = colorHex
                    )
                )
            }
        }

        add(BlockOrItemDef(BlockIds.TITAN_SUMMON_SIGIL, "Titan Sigil", false, ItemCategory.FUNCTIONAL, primaryColorHex = 0xFF14B8A6))
        add(BlockOrItemDef(BlockIds.VOID_SUMMON_SIGIL, "Void Sigil", false, ItemCategory.FUNCTIONAL, primaryColorHex = 0xFF7C3AED))
        add(BlockOrItemDef(BlockIds.PAINT_BRUSH_WAND, "Creator Brush", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.PAINTBRUSH, toolTier = 9, attackDamage = 12f, isRanged = true, projectileColorHex = 0xFF38BDF8, primaryColorHex = 0xFF2563EB))

        // V4 Furniture (420..425)
        add(BlockOrItemDef(BlockIds.CHAIR_OAK, "Oak Dining Chair", true, ItemCategory.BUILDING_PAINT, shape = BlockShape.CHAIR, hardness = 0.9f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFB45309))
        add(BlockOrItemDef(BlockIds.TABLE_OAK, "Oak Dining Table", true, ItemCategory.BUILDING_PAINT, shape = BlockShape.TABLE, hardness = 1.1f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF92400E))
        add(BlockOrItemDef(BlockIds.SHELF_CABINET, "Kitchen Cabinet", true, ItemCategory.BUILDING_PAINT, shape = BlockShape.CUBE, hardness = 1.2f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF78350F))
        add(BlockOrItemDef(BlockIds.COZY_BED, "Comfort Bed", true, ItemCategory.BUILDING_PAINT, shape = BlockShape.BED, hardness = 1.0f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.GOLDEN_CHANDELIER, "Gilded Chandelier", true, ItemCategory.FUNCTIONAL, shape = BlockShape.LANTERN, lightLevel = 15, hardness = 0.8f, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.FLOWER_POT, "Ceramic Flower Pot", true, ItemCategory.BUILDING_PAINT, shape = BlockShape.LANTERN, hardness = 0.5f, primaryColorHex = 0xFFEA580C))

        // V4 Marine Vegetation (426..429)
        add(BlockOrItemDef(BlockIds.SEA_KELP_STEM, "Sea Kelp Stem", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, hardness = 0.2f, primaryColorHex = 0xFF059669))
        add(BlockOrItemDef(BlockIds.SEA_ANEMONE, "Deep Sea Anemone", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, lightLevel = 7, hardness = 0.3f, primaryColorHex = 0xFFEC4899))
        add(BlockOrItemDef(BlockIds.GLOW_CORAL_BLUE, "Cobalt Glow Coral", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, lightLevel = 9, hardness = 0.3f, primaryColorHex = 0xFF0284C7))
        add(BlockOrItemDef(BlockIds.GLOW_CORAL_ORANGE, "Amber Glow Coral", true, ItemCategory.WOOD_NATURE, solid = false, translucent = true, shape = BlockShape.CROSS_PLANT, lightLevel = 9, hardness = 0.3f, primaryColorHex = 0xFFF97316))

        // V4 Dungeon & Sunken Ruins Blocks (430..432)
        add(BlockOrItemDef(BlockIds.DUNGEON_BRICK, "Ancient Dungeon Brick", true, ItemCategory.BUILDING_PAINT, hardness = 3.6f, requiredTier = 4, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF334155))
        add(BlockOrItemDef(BlockIds.DUNGEON_BARS, "Dungeon Iron Bars", true, ItemCategory.BUILDING_PAINT, translucent = true, shape = BlockShape.BARS, hardness = 3.0f, requiredTier = 3, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF64748B))
        add(BlockOrItemDef(BlockIds.SUNKEN_PRISMARINE, "Sunken Ruins Prismarine", true, ItemCategory.BUILDING_PAINT, hardness = 3.2f, requiredTier = 3, preferredTool = PreferredTool.PICKAXE, primaryColorHex = 0xFF0D9488))

        // Armory & Vehicle Tables
        add(BlockOrItemDef(BlockIds.ARMORY_TABLE, "Armory Table", true, ItemCategory.FUNCTIONAL, hardness = 1.5f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF1E293B))
        add(BlockOrItemDef(BlockIds.VEHICLE_TABLE, "Vehicle Workshop", true, ItemCategory.FUNCTIONAL, hardness = 1.8f, preferredTool = PreferredTool.AXE, primaryColorHex = 0xFF334155))

        // V4 Elemental Weapons & Firearms
        add(BlockOrItemDef(BlockIds.FLAME_BLADE, "Flame Blade", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SWORD, toolTier = 6, attackDamage = 18f, primaryColorHex = 0xFFEF4444))
        add(BlockOrItemDef(BlockIds.FROST_RAPIER, "Frost Rapier", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SWORD, toolTier = 6, attackDamage = 17f, primaryColorHex = 0xFF38BDF8))
        add(BlockOrItemDef(BlockIds.THUNDER_SCYTHE, "Thunder Scythe", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SWORD, toolTier = 7, attackDamage = 22f, primaryColorHex = 0xFFFACC15))
        add(BlockOrItemDef(BlockIds.STARSTEEL_WARHAMMER, "Starsteel Warhammer", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.SWORD, toolTier = 9, attackDamage = 28f, primaryColorHex = 0xFF22D3EE))
        add(BlockOrItemDef(BlockIds.CROSSBOW, "Heavy Crossbow", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 5, attackDamage = 15f, isRanged = true, projectileColorHex = 0xFFEA580C, primaryColorHex = 0xFFB45309))
        add(BlockOrItemDef(BlockIds.FIRE_STAFF, "Pyromancer Staff", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.STAFF, toolTier = 7, attackDamage = 20f, isRanged = true, projectileColorHex = 0xFFEF4444, primaryColorHex = 0xFFDC2626))
        add(BlockOrItemDef(BlockIds.ICE_WAND, "Glacier Wand", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.STAFF, toolTier = 7, attackDamage = 18f, isRanged = true, projectileColorHex = 0xFF7DD3FC, primaryColorHex = 0xFF0284C7))

        add(BlockOrItemDef(BlockIds.REVOLVER, "Tactical Revolver", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 6, attackDamage = 24f, isRanged = true, projectileColorHex = 0xFF94A3B8, primaryColorHex = 0xFF475569))
        add(BlockOrItemDef(BlockIds.SHOTGUN, "Combat Shotgun", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 7, attackDamage = 35f, isRanged = true, projectileColorHex = 0xFFF59E0B, primaryColorHex = 0xFF1E293B))
        add(BlockOrItemDef(BlockIds.ASSAULT_RIFLE, "Assault Rifle", false, ItemCategory.TOOLS_WEAPONS, toolKind = ToolKind.BOW, toolTier = 8, attackDamage = 28f, isRanged = true, projectileColorHex = 0xFF22D3EE, primaryColorHex = 0xFF0F172A))

        add(BlockOrItemDef(BlockIds.PAINT_CAR, "Painted Buggy", false, ItemCategory.TOOLS_WEAPONS, primaryColorHex = 0xFF2563EB))
        add(BlockOrItemDef(BlockIds.MOTORBIKE, "Motorbike", false, ItemCategory.TOOLS_WEAPONS, primaryColorHex = 0xFFDC2626))

        // 75 Spawn Eggs
        MobKind.values().forEachIndexed { idx, mob ->
            val eggId = BlockIds.SPAWN_EGG_START + idx
            add(BlockOrItemDef(eggId, "Spawn ${mob.displayName}", false, ItemCategory.TOOLS_WEAPONS, primaryColorHex = mob.bodyColor.toLong()))
        }
    }

    fun canHarvestDrop(blockId: Int, heldItemId: Int): Boolean {
        val def = get(blockId) ?: return true
        if (def.requiredTier <= 0) return true
        val held = get(heldItemId) ?: return false
        val matchedTool = when (def.preferredTool) {
            PreferredTool.PICKAXE -> held.toolKind == ToolKind.PICKAXE || held.toolKind == ToolKind.PAINTBRUSH
            PreferredTool.AXE -> held.toolKind == ToolKind.AXE || held.toolKind == ToolKind.PAINTBRUSH
            PreferredTool.SHOVEL -> held.toolKind == ToolKind.SHOVEL || held.toolKind == ToolKind.PAINTBRUSH
            PreferredTool.SWORD -> held.toolKind == ToolKind.SWORD || held.toolKind == ToolKind.PAINTBRUSH
            PreferredTool.ANY -> true
        }
        return matchedTool && (held.toolTier >= def.requiredTier)
    }

    fun get(id: Int): BlockOrItemDef? = customItems[id] ?: builtIn[id]

    fun allBuiltIn(): List<BlockOrItemDef> = builtIn.values.toList()

    fun allItems(): List<BlockOrItemDef> = (builtIn.values + customItems.values).toList()

    fun allCatalogItems(): List<BlockOrItemDef> = allItems().filter { !it.circuitHiddenVariant }

    fun allBlocks(): List<BlockOrItemDef> = allItems().filter { it.isBlock }

    fun builtInBlockCount(): Int = builtIn.values.count { it.isBlock && !it.circuitHiddenVariant }

    fun estimateBreakSeconds(blockId: Int, heldItemId: Int): Float {
        val def = get(blockId) ?: return 1f
        if (blockId == BlockIds.BEDROCK || blockId == BlockIds.WATER || blockId == BlockIds.LAVA) return 99f
        val held = get(heldItemId)
        val matched = when (def.preferredTool) {
            PreferredTool.PICKAXE -> held?.toolKind == ToolKind.PICKAXE || held?.toolKind == ToolKind.PAINTBRUSH
            PreferredTool.AXE -> held?.toolKind == ToolKind.AXE
            PreferredTool.SHOVEL -> held?.toolKind == ToolKind.SHOVEL
            PreferredTool.SWORD -> held?.toolKind == ToolKind.SWORD
            PreferredTool.ANY -> held?.toolKind == ToolKind.PAINTBRUSH
        }
        val tier = when {
            held == null -> 0
            held.toolKind == ToolKind.PAINTBRUSH -> held.toolTier
            matched -> held.toolTier
            def.requiredTier == 0 -> 1
            else -> 0
        }
        val speedMult = when {
            def.requiredTier > 0 && tier < def.requiredTier -> 0.30f
            matched -> 1.35f + tier * 0.72f
            held?.toolKind != ToolKind.NONE -> 1.15f + (held?.toolTier ?: 0) * 0.25f
            else -> 1.0f
        }
        return (def.hardness / speedMult).coerceAtLeast(0.08f)
    }

    fun registerCustomAsset(asset: CustomAsset) {
        if (asset.kind == AssetKind.BLOCK && asset.runtimeId in BlockIds.CUSTOM_BLOCK_START..BlockIds.CUSTOM_BLOCK_END) {
            customItems[asset.runtimeId] = BlockOrItemDef(
                id = asset.runtimeId,
                name = asset.name,
                isBlock = true,
                category = ItemCategory.CUSTOM,
                solid = true,
                translucent = false,
                lightLevel = if (asset.emitsLight) 11 else 0,
                hardness = asset.hardness.coerceIn(0.2f, 8f),
                requiredTier = 0,
                primaryColorHex = asset.accentColorHex,
                topTile = asset.runtimeId,
                sideTile = asset.runtimeId,
                bottomTile = asset.runtimeId
            )
        } else if (asset.kind == AssetKind.TOOL && asset.runtimeId in BlockIds.CUSTOM_TOOL_START..BlockIds.CUSTOM_TOOL_END) {
            customItems[asset.runtimeId] = BlockOrItemDef(
                id = asset.runtimeId,
                name = asset.name,
                isBlock = false,
                category = ItemCategory.CUSTOM,
                toolKind = ToolKind.SWORD,
                toolTier = asset.powerTier.coerceIn(1, 9),
                attackDamage = asset.attackDamage.coerceIn(4f, 35f),
                primaryColorHex = asset.accentColorHex
            )
        }
    }

    fun clearCustomAssets() {
        customItems.clear()
    }
}
