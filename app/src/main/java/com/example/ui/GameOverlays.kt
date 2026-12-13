package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.GameSimulation
import com.example.model.ArmorSlot
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.CraftingRecipes
import com.example.model.CustomAsset
import com.example.model.GameMode
import com.example.model.InventorySlot
import com.example.model.ItemCategory
import com.example.model.ToolKind
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintSunshine
import com.example.ui.theme.PaintViolet

@Composable
fun PauseOverlay(
    sim: GameSimulation,
    isLanHosting: Boolean,
    onResume: () -> Unit,
    onSave: () -> Unit,
    onHostLan: () -> Unit,
    onOpenOptions: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenScripts: () -> Unit,
    onSaveAndExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA0F172A))
            .clickable(enabled = false) {}
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        SketchCard(modifier = Modifier.fillMaxWidth()) {
            Text("Paused — ${sim.worldName}", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${sim.worldType.label} • ${sim.gameMode.label} • ${sim.difficulty.label} • ${sim.currentDayPhaseLabel()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SketchButton(
                    text = "Resume Game",
                    onClick = onResume,
                    tag = "pause_resume_button",
                    containerColor = PaintLeaf,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SketchButton(
                        text = "Save World",
                        onClick = onSave,
                        containerColor = PaintCobalt,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    SketchButton(
                        text = if (isLanHosting) "LAN Active" else "Host Wi-Fi",
                        onClick = onHostLan,
                        containerColor = PaintViolet,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SketchButton(
                        text = "Paint Studio",
                        onClick = {
                            if (sim.gameMode == GameMode.CREATIVE) {
                                onOpenStudio()
                            } else {
                                sim.postBanner("Paint Studio is only available in Creative mode!")
                            }
                        },
                        containerColor = PaintCobalt,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    SketchButton(
                        text = "Scratch Lab",
                        onClick = onOpenScripts,
                        containerColor = PaintSunshine,
                        contentColor = Color(0xFF1E2229),
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
                SketchButton(
                    text = "Switch to ${if (sim.gameMode == GameMode.CREATIVE) "Survival" else "Creative"} Mode",
                    onClick = { sim.toggleGameMode() },
                    containerColor = PaintLeaf,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) }
                )
                SketchButton(
                    text = "Options & Camera/Controls",
                    onClick = onOpenOptions,
                    tag = "pause_options_button",
                    containerColor = PaintCobalt,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) }
                )
                SketchButton(
                    text = "Save & Exit to Worlds",
                    onClick = onSaveAndExit,
                    tag = "pause_exit_button",
                    containerColor = PaintCrimson,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun InventoryAndCraftingSheet(
    sim: GameSimulation,
    customCreatures: List<CustomAsset>,
    onCraft: (com.example.model.CraftingRecipe) -> Unit,
    onSpawnCustomCreature: (CustomAsset) -> Unit,
    onClose: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Owned Backpack / Creative Catalog, 1 = Craft & Smelt, 2 = Custom Mobs
    var selectedCategory by remember { mutableStateOf<ItemCategory?>(null) }
    var craftFilter by remember { mutableStateOf("All") }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    @Suppress("UNUSED_EXPRESSION")
    refreshTrigger

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA0F172A))
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        SketchCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (sim.gameMode == GameMode.CREATIVE) "Creative Catalog (∞)" else "My Backpack & Gear",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("inv_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val ownedCount = sim.inventory.count { it.itemId != BlockIds.AIR && it.count > 0 }
                SketchChip(
                    text = if (sim.gameMode == GameMode.CREATIVE) "All Blocks & Circuits (∞)" else "Owned Items ($ownedCount)",
                    selected = tab == 0,
                    onClick = { tab = 0 }
                )
                SketchChip(
                    text = "Craft & Smelt",
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    selectedColor = PaintLeaf
                )
                SketchChip(
                    text = "Custom Mobs (${customCreatures.size})",
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    selectedColor = PaintViolet
                )
            }

            when (tab) {
                0 -> {
                    // 4 Armor Equipment Slots Bar + Active Tombs Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArmorSlot.entries.forEachIndexed { aIdx, slotKind ->
                            val equipped = sim.armorSlots[aIdx]
                            val eqDef = BlockCatalog.get(equipped.itemId)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(2.dp, if (eqDef != null) PaintCobalt else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (eqDef != null) {
                                            sim.unequipArmor(aIdx)
                                            refreshTrigger++
                                        }
                                    }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (eqDef != null) {
                                    BlockTileIcon(itemId = eqDef.id, size = 24.dp)
                                } else {
                                    SwatchBox(color = Color(0xFFE2E8F0), size = 24.dp) {
                                        Icon(Icons.Filled.Shield, contentDescription = slotKind.label, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text(
                                    eqDef?.name?.take(10) ?: slotKind.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("DEF", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "+${sim.totalDefense().toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = PaintCobalt,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val activeTombs = sim.tombsSnapshot()
                    if (activeTombs.isNotEmpty()) {
                        val t = activeTombs.last()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x2206B6D4))
                                .border(1.5.dp, Color(0xFF0891B2), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Tumba activa (${activeTombs.size}): (${t.x}, ${t.y}, ${t.z}) — ${t.items.size + t.armor.size} stacks guardados",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (sim.gameMode == GameMode.CREATIVE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SketchChip(text = "All", selected = selectedCategory == null, onClick = { selectedCategory = null })
                            ItemCategory.entries.forEach { cat ->
                                SketchChip(
                                    text = cat.label,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }
                        val items = BlockCatalog.allCatalogItems().filter { selectedCategory == null || it.category == selectedCategory }
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(80.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 265.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(items, key = { it.id }) { def ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.background)
                                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (def.armorSlot != null) {
                                                sim.armorSlots[def.armorSlot.ordinal] = InventorySlot(def.id, 1)
                                                sim.postBanner("Equipped ${def.name} (+${def.defensePoints.toInt()} DEF)")
                                                refreshTrigger++
                                            } else {
                                                sim.inventory[sim.selectedHotbarIndex] = InventorySlot(def.id, 64)
                                                sim.creativeQuickItemId = def.id
                                                sim.postBanner("Selected ∞ ${def.name}")
                                                onClose()
                                            }
                                        }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    BlockTileIcon(itemId = def.id, size = 30.dp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        def.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        // SURVIVAL BACKPACK: ONLY shows items you actually own (zero "Empty" boxes!)
                        val ownedSlots = sim.inventory.mapIndexedNotNull { idx, slot ->
                            if (slot.itemId != BlockIds.AIR && slot.count > 0) idx to slot else null
                        }
                        if (ownedSlots.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Your backpack is empty — mine blocks, gather plants, or craft gear to carry items here!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 265.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(ownedSlots, key = { (idx, s) -> "${idx}_${s.itemId}" }) { (idx, slot) ->
                                    val def = BlockCatalog.get(slot.itemId) ?: return@items
                                    val isInHotbar = idx in 0..8
                                    val isEquipped = idx == sim.selectedHotbarIndex
                                    val statLine = when {
                                        def.armorSlot != null -> "Armor (+${def.defensePoints.toInt()} DEF)"
                                        def.foodRestore > 0 -> "Food (+${def.foodRestore} Hunger)"
                                        def.toolKind != ToolKind.NONE -> "${def.toolKind.name.lowercase().replaceFirstChar { it.uppercase() }} • ${def.attackDamage.toInt()} DMG"
                                        def.isCircuitPart -> "Redwire Circuit Component"
                                        def.isBlock -> "Block • Break ${String.format("%.1fs", def.hardness)}"
                                        else -> def.category.label
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isEquipped) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.background
                                            )
                                            .border(
                                                2.dp,
                                                if (isEquipped) PaintCobalt else MaterialTheme.colorScheme.outline,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                sim.moveInventoryToHotbar(idx)
                                                refreshTrigger++
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BlockTileIcon(itemId = def.id, size = 36.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    def.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "x${slot.count}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = PaintCobalt,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                (if (isInHotbar) "[Hotbar #${idx + 1}] " else "") + statLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (def.armorSlot != null) {
                                            SketchChip(
                                                text = "Equip",
                                                selected = true,
                                                selectedColor = PaintCobalt,
                                                onClick = {
                                                    sim.equipArmorFromInventory(idx)
                                                    refreshTrigger++
                                                }
                                            )
                                        } else {
                                            SketchChip(
                                                text = if (isEquipped) "Held" else "Hold",
                                                selected = isEquipped,
                                                selectedColor = PaintLeaf,
                                                onClick = {
                                                    sim.moveInventoryToHotbar(idx)
                                                    refreshTrigger++
                                                }
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                sim.dropInventorySlot(idx)
                                                refreshTrigger++
                                            },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Drop ${def.name}",
                                                tint = PaintCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val filterCats = listOf("All", "Circuits", "Tools", "Weapons", "Ranged", "Armor", "Smelt", "Food", "Light", "Basics")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filterCats.forEach { f ->
                            SketchChip(
                                text = f,
                                selected = craftFilter == f,
                                onClick = { craftFilter = f },
                                selectedColor = PaintLeaf
                            )
                        }
                    }
                    val recipes = CraftingRecipes.all.filter {
                        craftFilter == "All" || it.categoryLabel.equals(craftFilter, ignoreCase = true)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (sim.nearbyFurnace) "Furnace Ready! You can smelt ores & cook food."
                            else "Stand near a Paint Furnace to smelt ores/food.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sim.nearbyFurnace) PaintLeaf else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        recipes.forEach { recipe ->
                            val outDef = BlockCatalog.get(recipe.outputId) ?: return@forEach
                            val ingText = recipe.ingredients.joinToString(" + ") {
                                "${it.count}x ${BlockCatalog.get(it.itemId)?.name ?: ""}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BlockTileIcon(itemId = outDef.id, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${recipe.outputCount}x ${outDef.name}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        (if (recipe.requiresFurnace) "[Furnace] " else "") + ingText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SketchButton(
                                    text = if (recipe.requiresFurnace) "Smelt" else "Craft",
                                    onClick = { onCraft(recipe) },
                                    containerColor = if (recipe.requiresFurnace) PaintCobalt else PaintLeaf
                                )
                            }
                        }
                    }
                }
                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (customCreatures.isEmpty()) {
                            Text("No custom creatures created yet! Visit Paint Studio to draw one.")
                        } else {
                            customCreatures.forEach { asset ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.background)
                                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BlockTileIcon(itemId = 1, customPixels = asset.pixelsArgb, size = 34.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(asset.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${asset.creatureShape.label} • ${asset.creatureBehavior.label}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    SketchButton(
                                        text = "Spawn",
                                        onClick = { onSpawnCustomCreature(asset); onClose() },
                                        containerColor = PaintViolet
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommandConsoleOverlay(
    lastOutput: String,
    onRunCommand: (String) -> Unit,
    onClose: () -> Unit
) {
    var cmd by remember { mutableStateOf("/") }
    val presets = listOf(
        "/help",
        "/fly",
        "/gamemode creative",
        "/difficulty nightmare",
        "/time night",
        "/time day",
        "/weather storm",
        "/summon titan",
        "/summon void",
        "/give StarsteelPickaxe 1",
        "/heal"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x990F172A))
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        SketchCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Terminal, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Command Console", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Console")
                }
            }

            if (lastOutput.isNotBlank()) {
                Text(
                    lastOutput,
                    style = MaterialTheme.typography.labelSmall,
                    color = PaintCobalt,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = cmd,
                    onValueChange = { cmd = it },
                    label = { Text("Enter /command") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("console_command_input")
                )
                SketchButton(
                    text = "Run",
                    onClick = {
                        onRunCommand(cmd)
                        cmd = "/"
                    },
                    tag = "console_run_button",
                    containerColor = PaintLeaf
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { p ->
                    SketchChip(
                        text = p,
                        selected = false,
                        onClick = { cmd = p }
                    )
                }
            }
        }
    }
}
