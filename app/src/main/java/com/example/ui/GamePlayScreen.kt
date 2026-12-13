package com.example.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.GameSimulation
import com.example.engine.PaintGLRenderer
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.CameraMode
import com.example.model.ControlScheme
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.GameOptions
import com.example.model.ScreenOrientationPref
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintSunshine
import com.example.ui.theme.PaintViolet
import kotlinx.coroutines.delay
import kotlin.math.sqrt

@Composable
fun GamePlayScreen(
    vm: PaintCraftViewModel,
    onOpenOptions: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenScripts: () -> Unit,
    onExitToWorlds: () -> Unit
) {
    val sim by vm.activeSimulation.collectAsStateWithLifecycle()
    val opts by vm.optionsState.collectAsStateWithLifecycle()
    val customAssets by vm.customAssetsState.collectAsStateWithLifecycle()
    val cmdOutput by vm.commandOutput.collectAsStateWithLifecycle()
    val isLanHosting by vm.isLanHosting.collectAsStateWithLifecycle()

    val currentSim = sim
    if (currentSim == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Loading 3D World...", style = MaterialTheme.typography.titleLarge)
        }
        return
    }

    var isPaused by remember { mutableStateOf(false) }
    var showInventory by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(false) }

    var hudTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(currentSim) {
        while (true) {
            delay(65L)
            hudTick++
        }
    }

    BackHandler {
        when {
            currentSim.isPlayerDead -> { /* wait for Respawn or Exit */ }
            showConsole -> showConsole = false
            showInventory -> showInventory = false
            isPaused -> isPaused = false
            else -> isPaused = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight

        // 1. 3D OpenGL ES Voxel Viewport
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(
                        PaintGLRenderer(
                            simulationProvider = { vm.activeSimulation.value },
                            optionsProvider = { vm.optionsState.value }
                        )
                    )
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Full-Screen Touch Look-Drag Surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(opts.lookSensitivity, opts.invertYAxis) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val sens = 0.22f * opts.lookSensitivity
                        currentSim.playerYaw = (currentSim.playerYaw + dragAmount.x * sens) % 360f
                        val ySign = if (opts.invertYAxis) 1f else -1f
                        currentSim.playerPitch = (currentSim.playerPitch + dragAmount.y * sens * ySign).coerceIn(-85f, 85f)
                    }
                }
        )

        // 3. Dynamic Crosshair + Mining Progress Ring + Hurt Vignette
        val tickVal = hudTick
        @Suppress("UNUSED_EXPRESSION")
        tickVal
        val haptics = LocalHapticFeedback.current
        if (currentSim.playerHurtTimer > 0f && !currentSim.isPlayerDead) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PaintCrimson.copy(alpha = (currentSim.playerHurtTimer * 0.7f).coerceIn(0f, 0.28f)))
            )
        }
        val aimedMob = currentSim.targetedMob
        val targetBlockId = currentSim.currentTargetHit?.blockId ?: BlockIds.AIR
        val isInteractiveTarget = targetBlockId in setOf(
            BlockIds.WIRE_LEVER, BlockIds.WIRE_LEVER_ON,
            BlockIds.WIRE_BUTTON, BlockIds.WIRE_BUTTON_ON,
            BlockIds.WIRE_REPEATER, BlockIds.WIRE_REPEATER_ON,
            BlockIds.SIGNAL_DOOR, BlockIds.SIGNAL_DOOR_OPEN,
            BlockIds.GRAVESTONE, BlockIds.BOSS_ALTAR
        )
        val crosshairSize = if (currentSim.swingAnim > 0.1f) 18.dp else 14.dp
        val crosshairRing = when {
            aimedMob != null -> PaintCrimson
            isInteractiveTarget -> Color(0xFF22D3EE)
            else -> Color.White
        }
        Box(
            modifier = Modifier.align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            if (currentSim.isMiningHeld && currentSim.miningProgress > 0.02f) {
                CircularProgressIndicator(
                    progress = { currentSim.miningProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(32.dp),
                    color = PaintSunshine,
                    strokeWidth = 3.dp
                )
            }
            Box(
                modifier = Modifier
                    .size(crosshairSize)
                    .border(2.dp, crosshairRing, CircleShape)
                    .background(Color(0x661E2229), CircleShape)
            )
        }

        // 4. Adaptive Portrait/Landscape HUD Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .alpha(opts.hudOpacity)
                .padding(if (isLandscape) 8.dp else 10.dp)
        ) {
            // Top Status Strip
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Visual Vitals Badge (Visual HP / Food / O2 Bars, Armor DEF, Day/Night, Coords, Biome)
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xCC151922))
                            .border(2.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val defPoints = currentSim.totalDefense().toInt()
                        val phaseLabel = currentSim.currentDayPhaseLabel()
                        val phaseBadge = when (phaseLabel) {
                            "Night" -> "☾ Night"
                            "Dawn" -> "☼ Dawn"
                            "Sunset" -> "☼ Sunset"
                            "Storm" -> "⚡ Storm"
                            else -> "☀ Day"
                        }
                        if (currentSim.gameMode == GameMode.SURVIVAL) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Heart HP Bar
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.Favorite, contentDescription = "Health", tint = PaintCrimson, modifier = Modifier.size(14.dp))
                                    LinearProgressIndicator(
                                        progress = { (currentSim.health / 20f).coerceIn(0f, 1f) },
                                        color = PaintCrimson,
                                        trackColor = Color(0xFF2D161E),
                                        modifier = Modifier
                                            .size(width = 58.dp, height = 7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Text("${currentSim.health.toInt()}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                // Food Bar
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.LocalDining, contentDescription = "Food", tint = Color(0xFFFB923C), modifier = Modifier.size(14.dp))
                                    LinearProgressIndicator(
                                        progress = { (currentSim.hunger / 20f).coerceIn(0f, 1f) },
                                        color = Color(0xFFFB923C),
                                        trackColor = Color(0xFF2D2016),
                                        modifier = Modifier
                                            .size(width = 50.dp, height = 7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Text("${currentSim.hunger.toInt()}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                if (defPoints > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Filled.Shield, contentDescription = "Defense", tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                        Text("$defPoints", color = Color(0xFF38BDF8), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (currentSim.oxygen < 19.5f) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.WaterDrop, contentDescription = "Oxygen", tint = Color(0xFF22D3EE), modifier = Modifier.size(13.dp))
                                    LinearProgressIndicator(
                                        progress = { (currentSim.oxygen / 20f).coerceIn(0f, 1f) },
                                        color = Color(0xFF22D3EE),
                                        trackColor = Color(0xFF0F2936),
                                        modifier = Modifier
                                            .size(width = 76.dp, height = 6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "CREATIVE ∞ • ${if (currentSim.isFlying) "FLYING" else "WALKING"}",
                                    color = PaintSunshine,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (defPoints > 0) {
                                    Text("DEF $defPoints", color = Color(0xFF38BDF8), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (opts.showCoordinates) {
                            val activeTombs = currentSim.tombsSnapshot()
                            val tombInfo = activeTombs.lastOrNull()?.let {
                                " • Tomb (${it.x},${it.y},${it.z})"
                            } ?: ""
                            Text(
                                "$phaseBadge • ${currentSim.currentBiomeLabel()} (${currentSim.playerX.toInt()}, ${currentSim.playerY.toInt()}, ${currentSim.playerZ.toInt()})" +
                                    tombInfo,
                                color = if (activeTombs.isNotEmpty()) Color(0xFF67E8F9)
                                else if (currentSim.difficulty == Difficulty.NIGHTMARE) Color(0xFFFCA5A5)
                                else Color(0xFFCBD5E1),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    // Top Right Quick Action Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudIconCircle(
                            icon = Icons.Filled.ScreenRotation,
                            desc = "Rotate Horizontal/Vertical",
                            tag = "hud_rotate_toggle",
                            bg = Color(0xFF0F766E)
                        ) {
                            val next = when (opts.orientationPref) {
                                ScreenOrientationPref.LANDSCAPE -> ScreenOrientationPref.PORTRAIT
                                ScreenOrientationPref.PORTRAIT, ScreenOrientationPref.AUTO -> ScreenOrientationPref.LANDSCAPE
                            }
                            vm.updateOptions { it.copy(orientationPref = next) }
                            currentSim.postBanner("Orientation: ${next.label}")
                        }
                        HudIconCircle(
                            icon = Icons.Filled.CameraAlt,
                            desc = "Switch Camera",
                            tag = "hud_camera_toggle",
                            bg = PaintCobalt
                        ) {
                            val modes = CameraMode.entries
                            val next = modes[(modes.indexOf(opts.cameraMode) + 1) % modes.size]
                            vm.updateOptions { it.copy(cameraMode = next) }
                            currentSim.postBanner("Camera: ${next.label}")
                        }
                        HudIconCircle(
                            icon = Icons.Filled.Terminal,
                            desc = "Commands",
                            tag = "hud_console_button",
                            bg = PaintViolet
                        ) {
                            showConsole = true
                        }
                        HudIconCircle(
                            icon = Icons.Filled.Pause,
                            desc = "Pause",
                            tag = "hud_pause_button",
                            bg = Color(0xFF1E2229)
                        ) {
                            isPaused = true
                        }
                    }
                }

                // Active Boss Health Bar
                currentSim.activeBoss()?.let { boss ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(if (isLandscape) 0.58f else 1f)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC31102F))
                            .border(2.dp, PaintCrimson, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "${boss.kind.displayName}${if (boss.phase2Active) " [PHASE 2]" else ""} — ${boss.hp.toInt()}/${boss.maxHp.toInt()} HP",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (boss.hp / boss.maxHp).coerceIn(0f, 1f) },
                            color = PaintCrimson,
                            trackColor = Color(0xFF1E2229),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                // Targeted Non-Boss Creature Nameplate Pill
                if (aimedMob != null && !aimedMob.kind.isBoss && currentSim.activeBoss() == null) {
                    val mobTitle = aimedMob.customName ?: aimedMob.kind.displayName
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC151922))
                            .border(1.5.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(mobTitle, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { (aimedMob.hp / aimedMob.maxHp).coerceIn(0f, 1f) },
                            color = if (aimedMob.isTamed) PaintLeaf else PaintCrimson,
                            trackColor = Color(0xFF1E2229),
                            modifier = Modifier
                                .size(width = 64.dp, height = 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Text("${aimedMob.hp.toInt()}/${aimedMob.maxHp.toInt()}", color = Color(0xFFE2E8F0), style = MaterialTheme.typography.labelSmall)
                    }
                }

                AnimatedVisibility(
                    visible = currentSim.bannerMessage != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    currentSim.bannerMessage?.let { msg ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xDD1E2229))
                                .border(2.dp, PaintSunshine, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(msg, color = PaintSunshine, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Target Block Inspector + Held Item Label
            val targetHit = currentSim.currentTargetHit
            val targetDef = targetHit?.let { BlockCatalog.get(it.blockId) }
            val targetPower = if (targetHit != null && targetDef?.isCircuitPart == true) {
                currentSim.circuitEngine.getPowerAt(targetHit.bx, targetHit.by, targetHit.bz)
            } else 0
            val heldItemDef = BlockCatalog.get(currentSim.selectedItemId)

            // Bottom Controls + Hotbar
            if (isLandscape) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.align(
                            if (!opts.leftHandedControls) Alignment.BottomStart else Alignment.BottomEnd
                        )
                    ) {
                        MovementControlsCluster(opts, currentSim, compact = true)
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (targetDef != null && targetHit != null) {
                            TargetInfoPill(targetDef.name, currentSim.currentTargetBreakTimeSec(), targetDef.isCircuitPart, targetPower)
                        } else if (heldItemDef != null) {
                            Text(
                                heldItemDef.name,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x990F172A))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        HotbarStrip(
                            sim = currentSim,
                            compact = true,
                            onOpenInventory = { showInventory = true }
                        )
                    }
                    Box(
                        modifier = Modifier.align(
                            if (!opts.leftHandedControls) Alignment.BottomEnd else Alignment.BottomStart
                        )
                    ) {
                        ActionButtonsCluster(currentSim, compact = true, hapticEnabled = opts.hapticsEnabled, haptics = haptics)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (!opts.leftHandedControls) {
                            MovementControlsCluster(opts, currentSim, compact = false)
                            ActionButtonsCluster(currentSim, compact = false, hapticEnabled = opts.hapticsEnabled, haptics = haptics)
                        } else {
                            ActionButtonsCluster(currentSim, compact = false, hapticEnabled = opts.hapticsEnabled, haptics = haptics)
                            MovementControlsCluster(opts, currentSim, compact = false)
                        }
                    }

                    if (targetDef != null && targetHit != null) {
                        TargetInfoPill(
                            name = targetDef.name,
                            breakSec = currentSim.currentTargetBreakTimeSec(),
                            isCircuit = targetDef.isCircuitPart,
                            power = targetPower,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else if (heldItemDef != null) {
                        Text(
                            heldItemDef.name,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x990F172A))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    HotbarStrip(
                        sim = currentSim,
                        compact = false,
                        onOpenInventory = { showInventory = true },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        // 5. Animated Modals
        AnimatedVisibility(visible = showInventory, enter = fadeIn() + scaleIn(initialScale = 0.95f), exit = fadeOut()) {
            InventoryAndCraftingSheet(
                sim = currentSim,
                customCreatures = customAssets.filter { it.kind == com.example.model.AssetKind.CREATURE },
                onCraft = { recipe -> vm.craftRecipe(recipe) },
                onSpawnCustomCreature = { asset -> vm.spawnCustomCreatureInWorld(asset) },
                onClose = { showInventory = false }
            )
        }

        AnimatedVisibility(visible = showConsole, enter = fadeIn(), exit = fadeOut()) {
            CommandConsoleOverlay(
                lastOutput = cmdOutput,
                onRunCommand = { cmd -> vm.executeCommand(cmd) },
                onClose = { showConsole = false }
            )
        }

        AnimatedVisibility(visible = isPaused && !currentSim.isPlayerDead, enter = fadeIn() + scaleIn(initialScale = 0.95f), exit = fadeOut()) {
            PauseOverlay(
                sim = currentSim,
                isLanHosting = isLanHosting,
                onResume = { isPaused = false },
                onSave = { vm.saveCurrentWorldInBackground() },
                onHostLan = { vm.hostCurrentWorldOnLan() },
                onOpenOptions = onOpenOptions,
                onOpenStudio = onOpenStudio,
                onOpenScripts = onOpenScripts,
                onSaveAndExit = { vm.saveAndExitWorld(onExitToWorlds) }
            )
        }

        // 6. Real Survival Death Overlay (Freezes game, shows cause & tomb coords, Respawn or Exit)
        AnimatedVisibility(
            visible = currentSim.isPlayerDead,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            SurvivalDeathOverlay(
                cause = currentSim.lastDeathCause,
                tombCoords = currentSim.lastDeathTombCoords,
                onRespawn = { currentSim.respawnFromDeath() },
                onSaveAndExit = { vm.saveAndExitWorld(onExitToWorlds) }
            )
        }
    }
}

@Composable
private fun SurvivalDeathOverlay(
    cause: String,
    tombCoords: String,
    onRespawn: () -> Unit,
    onSaveAndExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB3B0A14))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF01E2229))
                .border(3.dp, PaintCrimson, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "¡HAS MUERTO!",
                color = PaintCrimson,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            if (cause.isNotBlank()) {
                Text(
                    cause,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            if (tombCoords.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A))
                        .border(1.5.dp, Color(0xFF22D3EE), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        "Tumba con tus items en $tombCoords",
                        color = Color(0xFF67E8F9),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onRespawn,
                colors = ButtonDefaults.buttonColors(containerColor = PaintLeaf),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("death_respawn_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Respawn", tint = Color.White)
                Spacer(modifier = Modifier.size(8.dp))
                Text("Reaparecer", color = Color.White, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onSaveAndExit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("death_exit_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Exit to menu", tint = Color.White)
                Spacer(modifier = Modifier.size(8.dp))
                Text("Guardar y Salir al Menú", color = Color.White)
            }
        }
    }
}

@Composable
private fun TargetInfoPill(
    name: String,
    breakSec: Float,
    isCircuit: Boolean,
    power: Int,
    modifier: Modifier = Modifier
) {
    val info = buildString {
        append(name)
        if (breakSec >= 90f) {
            append(" • Unbreakable")
        } else {
            append(" • Break ${String.format("%.1fs", breakSec)}")
        }
        if (isCircuit) {
            append(" • PWR $power/15")
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xAA0F172A))
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            info,
            color = if (power > 0) Color(0xFFFCA5A5) else Color(0xFFE2E8F0),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun HotbarStrip(
    sim: GameSimulation,
    compact: Boolean,
    onOpenInventory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotSize = if (compact) 32.dp else 36.dp
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xCC1E2229))
            .border(2.5.dp, Color.White, RoundedCornerShape(14.dp))
            .padding(if (compact) 5.dp else 6.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 9) {
            val slot = sim.inventory[i]
            val def = BlockCatalog.get(slot.itemId)
            val isSel = i == sim.selectedHotbarIndex
            Box(
                modifier = Modifier
                    .size(slotSize)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSel) PaintSunshine.copy(alpha = 0.35f)
                        else Color(0xFF2B3142)
                    )
                    .border(
                        if (isSel) 2.5.dp else 1.dp,
                        if (isSel) PaintSunshine else Color.White.copy(alpha = 0.5f),
                        RoundedCornerShape(8.dp)
                    )
                    .clickable {
                        sim.selectedHotbarIndex = i
                        sim.creativeQuickItemId = slot.itemId
                    }
                    .testTag("hotbar_slot_$i"),
                contentAlignment = Alignment.Center
            ) {
                if (def != null && slot.itemId != BlockIds.AIR) {
                    BlockTileIcon(
                        itemId = def.id,
                        size = if (compact) 23.dp else 26.dp,
                        borderColor = Color.Transparent
                    )
                    if (sim.gameMode == GameMode.CREATIVE) {
                        Text(
                            "∞",
                            color = PaintSunshine,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(1.dp)
                        )
                    } else if (slot.count > 1) {
                        Text(
                            "${slot.count}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(1.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(if (compact) 34.dp else 38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PaintCobalt)
                .border(2.dp, Color.White, RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenInventory)
                .testTag("hud_inventory_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Backpack, contentDescription = "Inventory & Craft", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HudIconCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tag: String,
    bg: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, Color.White, CircleShape)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = desc, tint = Color.White)
    }
}

@Composable
private fun MovementControlsCluster(opts: GameOptions, sim: GameSimulation, compact: Boolean) {
    when (opts.controlScheme) {
        ControlScheme.JOYSTICK -> {
            var knobX by remember { mutableFloatStateOf(0f) }
            var knobY by remember { mutableFloatStateOf(0f) }
            val radiusPx = if (compact) 95f else 110f
            Box(
                modifier = Modifier
                    .size(if (compact) 110.dp else 124.dp)
                    .clip(CircleShape)
                    .background(Color(0x661E2229))
                    .border(2.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                knobX = 0f; knobY = 0f
                                sim.inputForward = 0f; sim.inputStrafe = 0f
                            },
                            onDragCancel = {
                                knobX = 0f; knobY = 0f
                                sim.inputForward = 0f; sim.inputStrafe = 0f
                            }
                        ) { change, drag ->
                            change.consume()
                            knobX += drag.x
                            knobY += drag.y
                            val dist = sqrt(knobX * knobX + knobY * knobY)
                            if (dist > radiusPx) {
                                knobX = knobX / dist * radiusPx
                                knobY = knobY / dist * radiusPx
                            }
                            sim.inputStrafe = (knobX / radiusPx).coerceIn(-1f, 1f)
                            sim.inputForward = (-knobY / radiusPx).coerceIn(-1f, 1f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.88f),
                        radius = (if (compact) 18.dp else 22.dp).toPx(),
                        center = Offset(size.width / 2f + knobX * 0.45f, size.height / 2f + knobY * 0.45f)
                    )
                }
            }
        }
        ControlScheme.DPAD -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HoldMoveButton("▲", onPress = { sim.inputForward = 1f }, onRelease = { sim.inputForward = 0f })
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HoldMoveButton("◀", onPress = { sim.inputStrafe = -1f }, onRelease = { sim.inputStrafe = 0f })
                    HoldMoveButton("▼", onPress = { sim.inputForward = -1f }, onRelease = { sim.inputForward = 0f })
                    HoldMoveButton("▶", onPress = { sim.inputStrafe = 1f }, onRelease = { sim.inputStrafe = 0f })
                }
            }
        }
        ControlScheme.TAP_SWIPE -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HoldMoveButton("Walk", onPress = { sim.inputForward = 1f }, onRelease = { sim.inputForward = 0f })
                HoldMoveButton("Back", onPress = { sim.inputForward = -1f }, onRelease = { sim.inputForward = 0f })
            }
        }
    }
}

@Composable
private fun HoldMoveButton(
    label: String,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x991E2229))
            .border(2.dp, Color.White, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ActionButtonsCluster(
    sim: GameSimulation,
    compact: Boolean,
    hapticEnabled: Boolean,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val mainBtnSize = if (compact) 52.dp else 58.dp
    val targetId = sim.currentTargetHit?.blockId ?: BlockIds.AIR
    val heldDef = BlockCatalog.get(sim.selectedItemId)
    val placeLabel = when {
        targetId == BlockIds.WIRE_LEVER || targetId == BlockIds.WIRE_LEVER_ON ||
            targetId == BlockIds.WIRE_BUTTON || targetId == BlockIds.WIRE_BUTTON_ON -> "Flip"
        targetId == BlockIds.WIRE_REPEATER || targetId == BlockIds.WIRE_REPEATER_ON -> "Tune"
        targetId == BlockIds.SIGNAL_DOOR -> "Open"
        targetId == BlockIds.SIGNAL_DOOR_OPEN -> "Close"
        targetId == BlockIds.GRAVESTONE -> "Tomb"
        heldDef?.foodRestore ?: 0 > 0 -> "Eat"
        heldDef?.isRanged == true -> "Fire"
        else -> "Place"
    }

    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (sim.isSprinting) PaintLeaf else Color(0x991E2229))
                    .border(2.dp, Color.White, CircleShape)
                    .clickable {
                        sim.isSprinting = !sim.isSprinting
                        if (sim.isSprinting) sim.isCrouching = false
                        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .testTag("hud_sprint_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = "Sprint", tint = Color.White)
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (sim.isCrouching) PaintViolet else Color(0x991E2229))
                    .border(2.dp, Color.White, CircleShape)
                    .clickable {
                        sim.isCrouching = !sim.isCrouching
                        if (sim.isCrouching) sim.isSprinting = false
                        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .testTag("hud_crouch_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Crouch", tint = Color.White)
            }

            if (sim.gameMode == GameMode.CREATIVE) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (sim.isFlying) PaintSunshine else Color(0x991E2229))
                        .border(2.dp, Color.White, CircleShape)
                        .clickable {
                            sim.toggleFly()
                            if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .testTag("hud_fly_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Flight, contentDescription = "Toggle Flight", tint = if (sim.isFlying) Color.Black else Color.White)
                }
                if (sim.isFlying) {
                    HoldMoveButton("↑", onPress = { sim.inputFlyAscend = 1f }, onRelease = { sim.inputFlyAscend = 0f })
                    HoldMoveButton("↓", onPress = { sim.inputFlyAscend = -1f }, onRelease = { sim.inputFlyAscend = 0f })
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(mainBtnSize)
                    .clip(CircleShape)
                    .background(PaintCrimson.copy(alpha = 0.90f))
                    .border(2.5.dp, Color.White, CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                sim.tapBreakOrAttack()
                                if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onPress = {
                                sim.isMiningHeld = true
                                tryAwaitRelease()
                                sim.isMiningHeld = false
                            }
                        )
                    }
                    .testTag("hud_mine_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (sim.targetedMob != null) "Hit!" else "Destroy",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .size(mainBtnSize)
                    .clip(CircleShape)
                    .background(PaintLeaf.copy(alpha = 0.90f))
                    .border(2.5.dp, Color.White, CircleShape)
                    .clickable {
                        sim.placeOrUseSelected()
                        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .testTag("hud_place_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(placeLabel, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }

            Box(
                modifier = Modifier
                    .size(mainBtnSize)
                    .clip(CircleShape)
                    .background(PaintCobalt.copy(alpha = 0.90f))
                    .border(2.5.dp, Color.White, CircleShape)
                    .clickable {
                        sim.jump()
                        if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .testTag("hud_jump_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Jump", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
    }
}
