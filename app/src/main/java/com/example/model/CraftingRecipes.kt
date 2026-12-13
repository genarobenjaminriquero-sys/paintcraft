package com.example.model

data class InventorySlot(
    val itemId: Int = BlockIds.AIR,
    val count: Int = 0
)

data class RecipeIngredient(
    val itemId: Int,
    val count: Int
)

data class CraftingRecipe(
    val id: String,
    val outputId: Int,
    val outputCount: Int,
    val ingredients: List<RecipeIngredient>,
    val requiresFurnace: Boolean = false,
    val categoryLabel: String = "Gear"
)

object CraftingRecipes {
    val all: List<CraftingRecipe> = listOf(
        // Basics & stations
        CraftingRecipe("planks_oak", BlockIds.OAK_PLANKS, 4, listOf(RecipeIngredient(BlockIds.OAK_LOG, 1)), categoryLabel = "Basics"),
        CraftingRecipe("planks_birch", BlockIds.BIRCH_PLANKS, 4, listOf(RecipeIngredient(BlockIds.BIRCH_LOG, 1)), categoryLabel = "Basics"),
        CraftingRecipe("planks_pine", BlockIds.PINE_PLANKS, 4, listOf(RecipeIngredient(BlockIds.PINE_LOG, 1)), categoryLabel = "Basics"),
        CraftingRecipe("planks_palm", BlockIds.PALM_PLANKS, 4, listOf(RecipeIngredient(BlockIds.PALM_LOG, 1)), categoryLabel = "Basics"),
        CraftingRecipe("planks_sakura", BlockIds.SAKURA_PLANKS, 4, listOf(RecipeIngredient(BlockIds.SAKURA_LOG, 1)), categoryLabel = "Basics"),
        CraftingRecipe("sticks", BlockIds.STICK, 4, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 2)), categoryLabel = "Basics"),
        CraftingRecipe("sticks_birch", BlockIds.STICK, 4, listOf(RecipeIngredient(BlockIds.BIRCH_PLANKS, 2)), categoryLabel = "Basics"),
        CraftingRecipe("sticks_sakura", BlockIds.STICK, 4, listOf(RecipeIngredient(BlockIds.SAKURA_PLANKS, 2)), categoryLabel = "Basics"),
        CraftingRecipe("crafting_bench", BlockIds.CRAFTING_BENCH, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 4)), categoryLabel = "Stations"),
        CraftingRecipe("furnace", BlockIds.FURNACE, 1, listOf(RecipeIngredient(BlockIds.COBBLESTONE, 8)), categoryLabel = "Stations"),
        CraftingRecipe("chest", BlockIds.CHEST, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 6)), categoryLabel = "Stations"),
        CraftingRecipe("torch", BlockIds.TORCH, 4, listOf(RecipeIngredient(BlockIds.STICK, 1), RecipeIngredient(BlockIds.COAL_CHUNK, 1)), categoryLabel = "Light"),
        CraftingRecipe("glow_lamp", BlockIds.GLOW_LAMP, 2, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 1), RecipeIngredient(BlockIds.GLASS, 2)), categoryLabel = "Light"),
        CraftingRecipe("sakura_lantern", BlockIds.PAPER_LANTERN, 2, listOf(RecipeIngredient(BlockIds.SAKURA_PLANKS, 2), RecipeIngredient(BlockIds.TORCH, 1)), categoryLabel = "Light"),
        CraftingRecipe("sea_lantern", BlockIds.SEA_LANTERN, 2, listOf(RecipeIngredient(BlockIds.PRISMARINE, 2), RecipeIngredient(BlockIds.PRISMITE_SHARD, 1)), categoryLabel = "Light"),

        // Smelting (Furnace)
        CraftingRecipe("smelt_copper", BlockIds.COPPER_INGOT, 1, listOf(RecipeIngredient(BlockIds.COPPER_ORE, 1), RecipeIngredient(BlockIds.COAL_CHUNK, 1)), requiresFurnace = true, categoryLabel = "Smelt"),
        CraftingRecipe("smelt_iron", BlockIds.IRON_INGOT, 1, listOf(RecipeIngredient(BlockIds.IRON_ORE, 1), RecipeIngredient(BlockIds.COAL_CHUNK, 1)), requiresFurnace = true, categoryLabel = "Smelt"),
        CraftingRecipe("smelt_gold", BlockIds.GOLD_INGOT, 1, listOf(RecipeIngredient(BlockIds.GOLD_ORE, 1), RecipeIngredient(BlockIds.COAL_CHUNK, 1)), requiresFurnace = true, categoryLabel = "Smelt"),
        CraftingRecipe("smelt_starsteel", BlockIds.STARSTEEL_INGOT, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_ORE, 1), RecipeIngredient(BlockIds.EMBERSTONE_GEM, 1)), requiresFurnace = true, categoryLabel = "Smelt"),
        CraftingRecipe("smelt_glass", BlockIds.GLASS, 2, listOf(RecipeIngredient(BlockIds.SAND, 2), RecipeIngredient(BlockIds.COAL_CHUNK, 1)), requiresFurnace = true, categoryLabel = "Smelt"),
        CraftingRecipe("cook_meat", BlockIds.COOKED_MEAT, 1, listOf(RecipeIngredient(BlockIds.RAW_MEAT, 1), RecipeIngredient(BlockIds.COAL_CHUNK, 1)), requiresFurnace = true, categoryLabel = "Food"),
        CraftingRecipe("bake_bread", BlockIds.BREAD, 2, listOf(RecipeIngredient(BlockIds.WHEAT_CROP, 3)), categoryLabel = "Food"),
        CraftingRecipe("sakura_mochi", BlockIds.SAKURA_MOCHI, 2, listOf(RecipeIngredient(BlockIds.WHEAT_CROP, 2), RecipeIngredient(BlockIds.SAKURA_LEAVES, 1)), categoryLabel = "Food"),
        CraftingRecipe("bone_treat", BlockIds.BONE_TREAT, 2, listOf(RecipeIngredient(BlockIds.RAW_MEAT, 1), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Taming"),

        // Pickaxes
        CraftingRecipe("wood_pick", BlockIds.WOOD_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("stone_pick", BlockIds.STONE_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.COBBLESTONE, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("copper_pick", BlockIds.COPPER_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("iron_pick", BlockIds.IRON_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("gold_pick", BlockIds.GOLD_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.GOLD_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("cobalt_pick", BlockIds.COBALT_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("prismite_pick", BlockIds.PRISMITE_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("ember_pick", BlockIds.EMBERSTONE_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.EMBERSTONE_GEM, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("starsteel_pick", BlockIds.STARSTEEL_PICKAXE, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),

        // Blades, Axes, Bows, Staffs & Spears
        CraftingRecipe("wood_sword", BlockIds.WOOD_SWORD, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("stone_sword", BlockIds.STONE_SWORD, 1, listOf(RecipeIngredient(BlockIds.COBBLESTONE, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("copper_sword", BlockIds.COPPER_SWORD, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("iron_sword", BlockIds.IRON_SWORD, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("gold_sword", BlockIds.GOLD_SWORD, 1, listOf(RecipeIngredient(BlockIds.GOLD_INGOT, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("cobalt_sword", BlockIds.COBALT_SWORD, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("prismite_sword", BlockIds.PRISMITE_SWORD, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("ember_sword", BlockIds.EMBERSTONE_SWORD, 1, listOf(RecipeIngredient(BlockIds.EMBERSTONE_GEM, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("starsteel_sword", BlockIds.STARSTEEL_SWORD, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),

        CraftingRecipe("copper_axe", BlockIds.COPPER_AXE, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),
        CraftingRecipe("iron_axe", BlockIds.IRON_AXE, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),
        CraftingRecipe("cobalt_axe", BlockIds.COBALT_AXE, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),
        CraftingRecipe("ember_axe", BlockIds.EMBERSTONE_AXE, 1, listOf(RecipeIngredient(BlockIds.EMBERSTONE_GEM, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),
        CraftingRecipe("starsteel_axe", BlockIds.STARSTEEL_AXE, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),

        CraftingRecipe("oak_bow", BlockIds.OAK_BOW, 1, listOf(RecipeIngredient(BlockIds.STICK, 3), RecipeIngredient(BlockIds.WOOL_WHITE, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("prism_crossbow", BlockIds.PRISM_CROSSBOW, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.PRISMITE_SHARD, 2), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("starsteel_longbow", BlockIds.STARSTEEL_LONGBOW, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 3), RecipeIngredient(BlockIds.WOOL_CYAN, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("cobalt_spear", BlockIds.COBALT_SPEAR, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 2), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("amethyst_staff", BlockIds.AMETHYST_STAFF, 1, listOf(RecipeIngredient(BlockIds.AMETHYST_SHARD, 3), RecipeIngredient(BlockIds.GOLD_INGOT, 1), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("ember_staff", BlockIds.EMBER_STAFF, 1, listOf(RecipeIngredient(BlockIds.EMBERSTONE_GEM, 3), RecipeIngredient(BlockIds.OBSIDIAN, 1), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),

        // Armor Sets
        CraftingRecipe("canvas_helm", BlockIds.CANVAS_HELMET, 1, listOf(RecipeIngredient(BlockIds.WOOL_WHITE, 5)), categoryLabel = "Armor"),
        CraftingRecipe("canvas_chest", BlockIds.CANVAS_CHEST, 1, listOf(RecipeIngredient(BlockIds.WOOL_WHITE, 8)), categoryLabel = "Armor"),
        CraftingRecipe("canvas_legs", BlockIds.CANVAS_LEGS, 1, listOf(RecipeIngredient(BlockIds.WOOL_WHITE, 7)), categoryLabel = "Armor"),
        CraftingRecipe("canvas_boots", BlockIds.CANVAS_BOOTS, 1, listOf(RecipeIngredient(BlockIds.WOOL_WHITE, 4)), categoryLabel = "Armor"),

        CraftingRecipe("copper_helm", BlockIds.COPPER_HELMET, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 5)), categoryLabel = "Armor"),
        CraftingRecipe("copper_chest", BlockIds.COPPER_CHEST, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 8)), categoryLabel = "Armor"),
        CraftingRecipe("copper_legs", BlockIds.COPPER_LEGS, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 7)), categoryLabel = "Armor"),
        CraftingRecipe("copper_boots", BlockIds.COPPER_BOOTS, 1, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 4)), categoryLabel = "Armor"),

        CraftingRecipe("iron_helm", BlockIds.IRON_HELMET, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 5)), categoryLabel = "Armor"),
        CraftingRecipe("iron_chest", BlockIds.IRON_CHEST, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 8)), categoryLabel = "Armor"),
        CraftingRecipe("iron_legs", BlockIds.IRON_LEGS, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 7)), categoryLabel = "Armor"),
        CraftingRecipe("iron_boots", BlockIds.IRON_BOOTS, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 4)), categoryLabel = "Armor"),

        CraftingRecipe("cobalt_helm", BlockIds.COBALT_HELMET, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 5)), categoryLabel = "Armor"),
        CraftingRecipe("cobalt_chest", BlockIds.COBALT_CHEST, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 8)), categoryLabel = "Armor"),
        CraftingRecipe("cobalt_legs", BlockIds.COBALT_LEGS, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 7)), categoryLabel = "Armor"),
        CraftingRecipe("cobalt_boots", BlockIds.COBALT_BOOTS, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 4)), categoryLabel = "Armor"),

        CraftingRecipe("prismite_helm", BlockIds.PRISMITE_HELMET, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 5)), categoryLabel = "Armor"),
        CraftingRecipe("prismite_chest", BlockIds.PRISMITE_CHEST, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 8)), categoryLabel = "Armor"),
        CraftingRecipe("prismite_legs", BlockIds.PRISMITE_LEGS, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 7)), categoryLabel = "Armor"),
        CraftingRecipe("prismite_boots", BlockIds.PRISMITE_BOOTS, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 4)), categoryLabel = "Armor"),

        CraftingRecipe("starsteel_helm", BlockIds.STARSTEEL_HELMET, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 5)), categoryLabel = "Armor"),
        CraftingRecipe("starsteel_chest", BlockIds.STARSTEEL_CHEST, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 8)), categoryLabel = "Armor"),
        CraftingRecipe("starsteel_legs", BlockIds.STARSTEEL_LEGS, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 7)), categoryLabel = "Armor"),
        CraftingRecipe("starsteel_boots", BlockIds.STARSTEEL_BOOTS, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 4)), categoryLabel = "Armor"),

        // Shovels
        CraftingRecipe("wood_shovel", BlockIds.WOOD_SHOVEL, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 1), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("iron_shovel", BlockIds.IRON_SHOVEL, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 1), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("cobalt_shovel", BlockIds.COBALT_SHOVEL, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 1), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),
        CraftingRecipe("starsteel_shovel", BlockIds.STARSTEEL_SHOVEL, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 1), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Tools"),

        // Complex Redwire & Logic Circuits
        CraftingRecipe("redwire_dust", BlockIds.REDWIRE_DUST, 4, listOf(RecipeIngredient(BlockIds.COPPER_INGOT, 1), RecipeIngredient(BlockIds.EMBERSTONE_GEM, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_cable", BlockIds.WIRE_CABLE, 6, listOf(RecipeIngredient(BlockIds.REDWIRE_DUST, 2), RecipeIngredient(BlockIds.COPPER_INGOT, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_crossover", BlockIds.WIRE_CROSSOVER, 2, listOf(RecipeIngredient(BlockIds.WIRE_CABLE, 2), RecipeIngredient(BlockIds.STONE, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("power_block", BlockIds.POWER_BLOCK, 1, listOf(RecipeIngredient(BlockIds.REDWIRE_DUST, 4), RecipeIngredient(BlockIds.COPPER_INGOT, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_lever", BlockIds.WIRE_LEVER, 2, listOf(RecipeIngredient(BlockIds.STICK, 1), RecipeIngredient(BlockIds.COBBLESTONE, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_button", BlockIds.WIRE_BUTTON, 2, listOf(RecipeIngredient(BlockIds.STONE, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("pressure_plate", BlockIds.PRESSURE_PLATE, 2, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("daylight_sensor", BlockIds.DAYLIGHT_SENSOR, 1, listOf(RecipeIngredient(BlockIds.GLASS, 2), RecipeIngredient(BlockIds.PRISMITE_SHARD, 1), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("detector_block", BlockIds.DETECTOR_BLOCK, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.REDWIRE_DUST, 2), RecipeIngredient(BlockIds.PRISMITE_SHARD, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("timer_clock", BlockIds.TIMER_CLOCK, 1, listOf(RecipeIngredient(BlockIds.GOLD_INGOT, 2), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("signal_torch", BlockIds.SIGNAL_TORCH, 2, listOf(RecipeIngredient(BlockIds.STICK, 1), RecipeIngredient(BlockIds.REDWIRE_DUST, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_repeater", BlockIds.WIRE_REPEATER, 1, listOf(RecipeIngredient(BlockIds.SIGNAL_TORCH, 2), RecipeIngredient(BlockIds.STONE, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_comparator", BlockIds.WIRE_COMPARATOR, 1, listOf(RecipeIngredient(BlockIds.SIGNAL_TORCH, 2), RecipeIngredient(BlockIds.AMETHYST_SHARD, 1), RecipeIngredient(BlockIds.STONE, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("gate_and", BlockIds.GATE_AND, 1, listOf(RecipeIngredient(BlockIds.REDWIRE_DUST, 3), RecipeIngredient(BlockIds.STONE, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("gate_or", BlockIds.GATE_OR, 1, listOf(RecipeIngredient(BlockIds.REDWIRE_DUST, 2), RecipeIngredient(BlockIds.COPPER_INGOT, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("gate_xor", BlockIds.GATE_XOR, 1, listOf(RecipeIngredient(BlockIds.REDWIRE_DUST, 3), RecipeIngredient(BlockIds.GOLD_INGOT, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("gate_nand", BlockIds.GATE_NAND, 1, listOf(RecipeIngredient(BlockIds.SIGNAL_TORCH, 1), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("gate_latch", BlockIds.GATE_LATCH, 1, listOf(RecipeIngredient(BlockIds.SIGNAL_TORCH, 2), RecipeIngredient(BlockIds.COBALT_GEM, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("wire_lamp", BlockIds.WIRE_LAMP, 2, listOf(RecipeIngredient(BlockIds.GLASS, 2), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("piston_block", BlockIds.PISTON_BLOCK, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 3), RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("sticky_piston", BlockIds.STICKY_PISTON, 1, listOf(RecipeIngredient(BlockIds.PISTON_BLOCK, 1), RecipeIngredient(BlockIds.BOUNCE_SLIME, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("signal_door", BlockIds.SIGNAL_DOOR, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 3), RecipeIngredient(BlockIds.REDWIRE_DUST, 1)), categoryLabel = "Circuits"),
        CraftingRecipe("note_synth", BlockIds.NOTE_SYNTH, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 4), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("launch_pad", BlockIds.LAUNCH_PAD, 1, listOf(RecipeIngredient(BlockIds.BOUNCE_SLIME, 1), RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("conveyor_belt", BlockIds.CONVEYOR_BELT, 2, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),
        CraftingRecipe("dispenser_turret", BlockIds.DISPENSER_TURRET, 1, listOf(RecipeIngredient(BlockIds.COBBLESTONE, 4), RecipeIngredient(BlockIds.OAK_BOW, 1), RecipeIngredient(BlockIds.REDWIRE_DUST, 2)), categoryLabel = "Circuits"),

        // Boss Altars & Sigils
        CraftingRecipe("boss_altar", BlockIds.BOSS_ALTAR, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 2), RecipeIngredient(BlockIds.OBSIDIAN, 2), RecipeIngredient(BlockIds.IRON_INGOT, 4)), categoryLabel = "Bosses"),
        CraftingRecipe("titan_sigil", BlockIds.TITAN_SUMMON_SIGIL, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 3), RecipeIngredient(BlockIds.COBALT_GEM, 2)), categoryLabel = "Bosses"),
        CraftingRecipe("void_sigil", BlockIds.VOID_SUMMON_SIGIL, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 3), RecipeIngredient(BlockIds.INK_DROP, 2)), categoryLabel = "Bosses"),

        // V4 Furniture & Housewares
        CraftingRecipe("chair_oak", BlockIds.CHAIR_OAK, 2, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 4), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Furniture"),
        CraftingRecipe("table_oak", BlockIds.TABLE_OAK, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 3), RecipeIngredient(BlockIds.STICK, 4)), categoryLabel = "Furniture"),
        CraftingRecipe("shelf_cabinet", BlockIds.SHELF_CABINET, 1, listOf(RecipeIngredient(BlockIds.OAK_PLANKS, 6)), categoryLabel = "Furniture"),
        CraftingRecipe("cozy_bed", BlockIds.COZY_BED, 1, listOf(RecipeIngredient(BlockIds.WOOL_RED, 3), RecipeIngredient(BlockIds.OAK_PLANKS, 3)), categoryLabel = "Furniture"),
        CraftingRecipe("golden_chandelier", BlockIds.GOLDEN_CHANDELIER, 1, listOf(RecipeIngredient(BlockIds.GOLD_INGOT, 4), RecipeIngredient(BlockIds.TORCH, 4)), categoryLabel = "Furniture"),
        CraftingRecipe("flower_pot", BlockIds.FLOWER_POT, 2, listOf(RecipeIngredient(BlockIds.CLAY, 3)), categoryLabel = "Furniture"),

        // V4 Elemental Weapons
        CraftingRecipe("flame_blade", BlockIds.FLAME_BLADE, 1, listOf(RecipeIngredient(BlockIds.EMBERSTONE_GEM, 2), RecipeIngredient(BlockIds.IRON_INGOT, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("frost_rapier", BlockIds.FROST_RAPIER, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 2), RecipeIngredient(BlockIds.ICE, 2), RecipeIngredient(BlockIds.STICK, 1)), categoryLabel = "Weapons"),
        CraftingRecipe("thunder_scythe", BlockIds.THUNDER_SCYTHE, 1, listOf(RecipeIngredient(BlockIds.COBALT_GEM, 2), RecipeIngredient(BlockIds.GOLD_INGOT, 2), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),
        CraftingRecipe("starsteel_warhammer", BlockIds.STARSTEEL_WARHAMMER, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 4), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Weapons"),
        CraftingRecipe("heavy_crossbow", BlockIds.CROSSBOW, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 3), RecipeIngredient(BlockIds.OAK_PLANKS, 3), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("fire_staff", BlockIds.FIRE_STAFF, 1, listOf(RecipeIngredient(BlockIds.EMBERSTONE_GEM, 3), RecipeIngredient(BlockIds.GOLD_INGOT, 2), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),
        CraftingRecipe("ice_wand", BlockIds.ICE_WAND, 1, listOf(RecipeIngredient(BlockIds.PRISMITE_SHARD, 3), RecipeIngredient(BlockIds.PACKED_ICE, 2), RecipeIngredient(BlockIds.STICK, 2)), categoryLabel = "Ranged"),

        // Armory & Vehicles
        CraftingRecipe("armory_table", BlockIds.ARMORY_TABLE, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 4), RecipeIngredient(BlockIds.OAK_PLANKS, 4)), categoryLabel = "Stations"),
        CraftingRecipe("vehicle_table", BlockIds.VEHICLE_TABLE, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 6), RecipeIngredient(BlockIds.COPPER_INGOT, 2)), categoryLabel = "Stations"),
        CraftingRecipe("revolver", BlockIds.REVOLVER, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 3), RecipeIngredient(BlockIds.COPPER_INGOT, 2)), categoryLabel = "Armory"),
        CraftingRecipe("shotgun", BlockIds.SHOTGUN, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 6), RecipeIngredient(BlockIds.OAK_PLANKS, 2)), categoryLabel = "Armory"),
        CraftingRecipe("assault_rifle", BlockIds.ASSAULT_RIFLE, 1, listOf(RecipeIngredient(BlockIds.STARSTEEL_INGOT, 3), RecipeIngredient(BlockIds.IRON_INGOT, 4)), categoryLabel = "Armory"),
        CraftingRecipe("paint_car", BlockIds.PAINT_CAR, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 8), RecipeIngredient(BlockIds.GLASS, 4), RecipeIngredient(BlockIds.WOOL_RED, 2)), categoryLabel = "Vehicles"),
        CraftingRecipe("motorbike", BlockIds.MOTORBIKE, 1, listOf(RecipeIngredient(BlockIds.IRON_INGOT, 5), RecipeIngredient(BlockIds.COPPER_INGOT, 3)), categoryLabel = "Vehicles")
    )
}
