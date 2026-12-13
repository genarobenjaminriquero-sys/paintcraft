package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CameraMode
import com.example.model.ControlScheme
import com.example.model.ScreenOrientationPref
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintViolet

@Composable
fun LanMultiplayerScreen(
    vm: PaintCraftViewModel,
    onBack: () -> Unit,
    onJoinedWorld: () -> Unit
) {
    val hosts by vm.discoveredLanWorlds.collectAsStateWithLifecycle()
    val status by vm.lanStatus.collectAsStateWithLifecycle()
    val isHosting by vm.isLanHosting.collectAsStateWithLifecycle()
    val isClient by vm.isLanClient.collectAsStateWithLifecycle()
    val peerCount by vm.lanPeerCount.collectAsStateWithLifecycle()
    val chatFeed by vm.lanChatFeed.collectAsStateWithLifecycle()
    val activeSim by vm.activeSimulation.collectAsStateWithLifecycle()

    var manualIp by remember { mutableStateOf("192.168.1.") }
    var manualPort by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        vm.startLanDiscovery()
        onDispose { vm.stopLanDiscovery() }
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("lan_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Wi-Fi LAN Multiplayer", style = MaterialTheme.typography.headlineMedium)
                Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { vm.startLanDiscovery() }, modifier = Modifier.testTag("lan_refresh_button")) {
                Icon(Icons.Filled.Refresh, contentDescription = "Rescan Wi-Fi")
            }
        }

        // Hosting Card
        SketchCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Text("Host Your World on Same Wi-Fi", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            if (activeSim == null) {
                Text(
                    "Open any Saved World first, then tap 'Host on Wi-Fi LAN' from the Pause Menu or right here to let friends auto-discover your world and custom painted assets!",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    "Active World: ${activeSim!!.worldName} • Connected Peers: $peerCount",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isHosting) {
                        SketchButton(
                            text = "Start Hosting LAN",
                            onClick = { vm.hostCurrentWorldOnLan() },
                            tag = "lan_host_button",
                            containerColor = PaintLeaf,
                            leadingIcon = { Icon(Icons.Filled.Wifi, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    } else {
                        SketchButton(
                            text = "Stop Hosting",
                            onClick = { vm.lanManager.stopAll() },
                            containerColor = PaintCrimson
                        )
                    }
                }
            }
        }

        // Discovered Worlds List (NsdManager)
        Text("Discovered Nearby Worlds (${hosts.size})", style = MaterialTheme.typography.titleLarge)
        if (hosts.isEmpty()) {
            SketchCard {
                Text(
                    "Searching same Wi-Fi network via NSD... Make sure another device is hosting a PaintCraft world on this Wi-Fi.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            hosts.forEach { host ->
                SketchCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(host.displayTitle, style = MaterialTheme.typography.titleMedium)
                            Text("${host.hostAddress}:${host.port}", style = MaterialTheme.typography.labelSmall)
                        }
                        SketchButton(
                            text = "Join",
                            onClick = { vm.joinLanWorld(host.hostAddress, host.port, onJoinedWorld) },
                            containerColor = PaintViolet
                        )
                    }
                }
            }
        }

        // Direct IP Fallback
        SketchCard {
            Text("Direct IP Join (Fallback)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = manualIp,
                    onValueChange = { manualIp = it },
                    label = { Text("Host IP") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = manualPort,
                    onValueChange = { manualPort = it },
                    label = { Text("Port") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                SketchButton(
                    text = "Connect",
                    onClick = {
                        val p = manualPort.toIntOrNull()
                        if (p != null && manualIp.isNotBlank()) {
                            vm.joinLanWorld(manualIp.trim(), p, onJoinedWorld)
                        }
                    },
                    containerColor = PaintCobalt
                )
            }
        }

        // LAN Chat & Custom Content Sync Feed
        if (isHosting || isClient) {
            SketchCard {
                Text("LAN Chat & Shared Content", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                chatFeed.takeLast(6).forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        label = { Text("Message players...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (chatInput.isNotBlank()) {
                            vm.lanManager.sendChat(chatInput.trim())
                            chatInput = ""
                        }
                    }) {
                        Icon(Icons.Filled.Send, contentDescription = "Send chat")
                    }
                }
            }
        }
    }
}

@Composable
fun OptionsScreen(
    vm: PaintCraftViewModel,
    onBack: () -> Unit,
    onOpenSkinStudio: (() -> Unit)? = null
) {
    val opts by vm.optionsState.collectAsStateWithLifecycle()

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("options_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Options & Controls", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Orientation, camera, touch controls, skin & HUD",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Player Name, Skin & Orientation
        SketchCard {
            Text("Profile, Skin & Orientation", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = opts.playerName,
                onValueChange = { name -> vm.updateOptions { it.copy(playerName = name.take(18)) } },
                label = { Text("Player Name (LAN, Store & Chat)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (onOpenSkinStudio != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PixelGridPreview(pixels = opts.playerSkinPixels, modifier = Modifier.size(48.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("3D Player Skin", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Customize head color & eyes (black or white)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SketchButton(
                        text = "Draw Skin",
                        onClick = onOpenSkinStudio,
                        tag = "opt_draw_skin_button",
                        containerColor = PaintViolet,
                        leadingIcon = { Icon(Icons.Filled.Face, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("Screen Orientation", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScreenOrientationPref.entries.forEach { pref ->
                    SketchChip(
                        text = pref.label,
                        selected = opts.orientationPref == pref,
                        onClick = { vm.updateOptions { it.copy(orientationPref = pref) } },
                        tag = "opt_orientation_${pref.name.lowercase()}",
                        selectedColor = PaintViolet
                    )
                }
            }
            OptionSwitchRow("Dark Sketchboard Menus", opts.darkMenuTheme) { v ->
                vm.updateOptions { it.copy(darkMenuTheme = v) }
            }
            OptionSwitchRow("Show Coordinates in HUD", opts.showCoordinates) { v ->
                vm.updateOptions { it.copy(showCoordinates = v) }
            }
        }

        // Camera Options
        SketchCard {
            Text("3D Camera Options", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Perspective Mode", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CameraMode.entries.forEach { cm ->
                    SketchChip(
                        text = cm.label,
                        selected = opts.cameraMode == cm,
                        onClick = { vm.updateOptions { it.copy(cameraMode = cm) } },
                        tag = "opt_camera_${cm.name.lowercase()}",
                        selectedColor = PaintCobalt
                    )
                }
            }

            Text("Field of View (FOV): ${opts.fovDegrees.toInt()}°", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = opts.fovDegrees,
                onValueChange = { v -> vm.updateOptions { it.copy(fovDegrees = v) } },
                valueRange = 55f..105f
            )

            Text("Render Distance: ${opts.renderDistanceChunks} Chunks", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = opts.renderDistanceChunks.toFloat(),
                onValueChange = { v -> vm.updateOptions { it.copy(renderDistanceChunks = v.toInt().coerceIn(2, 5)) } },
                valueRange = 2f..5f,
                steps = 2
            )

            OptionSwitchRow("View Bobbing", opts.viewBobbing) { v ->
                vm.updateOptions { it.copy(viewBobbing = v) }
            }
        }

        // Touch Control Options
        SketchCard {
            Text("Touch Controls & Layout", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Control Scheme", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ControlScheme.entries.forEach { cs ->
                    SketchChip(
                        text = cs.label,
                        selected = opts.controlScheme == cs,
                        onClick = { vm.updateOptions { it.copy(controlScheme = cs) } },
                        tag = "opt_control_${cs.name.lowercase()}",
                        selectedColor = PaintLeaf
                    )
                }
            }

            Text("Look Sensitivity: ${String.format("%.1fx", opts.lookSensitivity)}", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = opts.lookSensitivity,
                onValueChange = { v -> vm.updateOptions { it.copy(lookSensitivity = v) } },
                valueRange = 0.4f..2.4f
            )

            Text("HUD Opacity: ${(opts.hudOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = opts.hudOpacity,
                onValueChange = { v -> vm.updateOptions { it.copy(hudOpacity = v) } },
                valueRange = 0.45f..1.0f
            )

            OptionSwitchRow("Turn Camera When Moving", opts.turnWhenMoving) { v ->
                vm.updateOptions { it.copy(turnWhenMoving = v) }
            }
            OptionSwitchRow("Auto-Jump Ledges", opts.autoJump) { v ->
                vm.updateOptions { it.copy(autoJump = v) }
            }
            OptionSwitchRow("Left-Handed Controls Flip", opts.leftHandedControls) { v ->
                vm.updateOptions { it.copy(leftHandedControls = v) }
            }
            OptionSwitchRow("Invert Look Y-Axis", opts.invertYAxis) { v ->
                vm.updateOptions { it.copy(invertYAxis = v) }
            }
            OptionSwitchRow("Sound & Haptic Feedback", opts.hapticsEnabled) { v ->
                vm.updateOptions { it.copy(hapticsEnabled = v, soundEnabled = v) }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Day/Night Cycle: ${String.format("%.1f min", opts.dayCycleMinutes)}",
                style = MaterialTheme.typography.bodyLarge
            )
            Slider(
                value = opts.dayCycleMinutes,
                onValueChange = { v -> vm.updateOptions { it.copy(dayCycleMinutes = v) } },
                valueRange = 1.0f..10.0f
            )
        }
    }
}

@Composable
private fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
