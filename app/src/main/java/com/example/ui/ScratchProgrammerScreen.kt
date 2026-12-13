package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ActionType
import com.example.model.ConditionType
import com.example.model.ScriptActionNode
import com.example.model.ScriptProgram
import com.example.model.TriggerType
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintSunshine
import com.example.ui.theme.PaintViolet
import java.util.UUID

@Composable
fun ScratchProgrammerScreen(
    vm: PaintCraftViewModel,
    onBack: () -> Unit
) {
    val scripts by vm.scriptsState.collectAsStateWithLifecycle()
    val inWorld by vm.activeSimulation.collectAsStateWithLifecycle()
    val isLanActive = vm.isLanHosting.collectAsStateWithLifecycle().value || vm.isLanClient.collectAsStateWithLifecycle().value

    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("Jump Boost Script") }
    var commandTag by remember { mutableStateOf("boost") }
    var trigger by remember { mutableStateOf(TriggerType.ON_BLOCK_PLACED) }
    var condition by remember { mutableStateOf(ConditionType.ALWAYS) }
    val actions = remember {
        mutableStateListOf(
            ScriptActionNode(ActionType.LAUNCH_UP, paramNumber = 12),
            ScriptActionNode(ActionType.PARTICLE_BURST)
        )
    }
    var enabled by remember { mutableStateOf(true) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("scratch_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Scratch Block Lab", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Snap Trigger → Condition → Action blocks",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SketchButton(
                text = "Save",
                onClick = {
                    val prog = ScriptProgram(
                        id = editingId ?: UUID.randomUUID().toString(),
                        name = name.ifBlank { "My Script" },
                        commandTag = commandTag.ifBlank { "magic" },
                        trigger = trigger,
                        condition = condition,
                        actions = actions.toList(),
                        enabled = enabled
                    )
                    vm.saveScript(prog, shareToLan = isLanActive)
                    editingId = prog.id
                    feedback = "Saved script '${prog.name}'!"
                },
                tag = "scratch_save_button",
                containerColor = PaintLeaf,
                leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        feedback?.let { msg ->
            SketchCard(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentPadding = PaddingValues(12.dp)) {
                Text(msg, fontWeight = FontWeight.SemiBold)
            }
        }

        SketchCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Program Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Active", style = MaterialTheme.typography.labelSmall)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
            if (trigger == TriggerType.ON_COMMAND) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = commandTag,
                    onValueChange = { commandTag = it },
                    label = { Text("Command Tag (type /run <tag>)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // GOLD HAT BLOCK: WHEN TRIGGER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(PaintSunshine)
                .border(2.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("WHEN (Trigger Block)", style = MaterialTheme.typography.titleMedium, color = Color(0xFF1E2229))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TriggerType.entries.forEach { t ->
                        SketchChip(
                            text = t.label,
                            selected = trigger == t,
                            onClick = { trigger = t },
                            selectedColor = Color(0xFFB45309)
                        )
                    }
                }
            }
        }

        // GREEN BLOCK: IF CONDITION
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PaintLeaf)
                .border(2.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("IF (Condition Block)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConditionType.entries.forEach { c ->
                        SketchChip(
                            text = c.label,
                            selected = condition == c,
                            onClick = { condition = c },
                            selectedColor = Color(0xFF14532D)
                        )
                    }
                }
            }
        }

        // BLUE / VIOLET STACK BLOCKS: DO ACTIONS
        SketchCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DO (Action Stack)", style = MaterialTheme.typography.titleMedium)
                if (inWorld != null) {
                    SketchButton(
                        text = "Test Run",
                        onClick = {
                            vm.testRunScriptNow(
                                ScriptProgram(
                                    id = "test",
                                    name = name,
                                    commandTag = commandTag,
                                    trigger = trigger,
                                    condition = condition,
                                    actions = actions.toList(),
                                    enabled = true
                                )
                            )
                        },
                        containerColor = PaintViolet,
                        leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            actions.forEachIndexed { idx, node ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PaintCobalt)
                        .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${idx + 1}. ${node.action.label}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { if (actions.size > 1) actions.removeAt(idx) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove action", tint = Color.White)
                            }
                        }
                        if (node.action == ActionType.SPAWN_CREATURE ||
                            node.action == ActionType.GIVE_ITEM ||
                            node.action == ActionType.SEND_MESSAGE ||
                            node.action == ActionType.PLACE_BLOCK_ABOVE ||
                            node.action == ActionType.SUMMON_BOSS
                        ) {
                            OutlinedTextField(
                                value = node.paramText,
                                onValueChange = { txt -> actions[idx] = node.copy(paramText = txt) },
                                label = {
                                    Text(
                                        when (node.action) {
                                            ActionType.SPAWN_CREATURE -> "Creature (e.g. Paint Pup, Slime)"
                                            ActionType.GIVE_ITEM -> "Item name (e.g. Prismite)"
                                            ActionType.SEND_MESSAGE -> "Banner text"
                                            ActionType.SUMMON_BOSS -> "titan or void"
                                            else -> "Block name"
                                        },
                                        color = Color.White
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Tap an action block to snap it onto the stack:", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionType.entries.forEach { act ->
                    SketchChip(
                        text = "+ ${act.label}",
                        selected = false,
                        onClick = {
                            if (actions.size < 10) {
                                actions.add(
                                    ScriptActionNode(
                                        action = act,
                                        paramText = when (act) {
                                            ActionType.SPAWN_CREATURE -> "Paint Pup"
                                            ActionType.GIVE_ITEM -> "Prismite"
                                            ActionType.SEND_MESSAGE -> "Hello PaintCraft!"
                                            ActionType.SUMMON_BOSS -> "titan"
                                            else -> ""
                                        },
                                        paramNumber = 4
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }

        // Saved Scripts Library
        Text("Saved Scratch Programs (${scripts.size})", style = MaterialTheme.typography.titleLarge)
        scripts.forEach { s ->
            SketchCard(contentPadding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${s.trigger.label} → ${s.actions.size} actions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isLanActive) {
                        IconButton(onClick = { vm.lanManager.shareScript(s); feedback = "Shared '${s.name}' on LAN!" }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Script")
                        }
                    }
                    SketchButton(
                        text = "Edit",
                        onClick = {
                            editingId = s.id
                            name = s.name
                            commandTag = s.commandTag
                            trigger = s.trigger
                            condition = s.condition
                            enabled = s.enabled
                            actions.clear()
                            actions.addAll(s.actions)
                        }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = { vm.deleteScript(s.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = PaintCrimson)
                    }
                }
            }
        }
    }
}
