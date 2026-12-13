package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BlockCatalog
import com.example.model.Difficulty
import com.example.model.GameMode
import com.example.model.MobKind
import com.example.model.WorldType
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintOrange
import com.example.ui.theme.PaintSunshine
import com.example.ui.theme.PaintViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TitleScreen(
    vm: PaintCraftViewModel,
    onOpenWorlds: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSkinStudio: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenScripts: () -> Unit,
    onOpenLan: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val worlds by vm.worldsState.collectAsStateWithLifecycle()
    val assets by vm.customAssetsState.collectAsStateWithLifecycle()
    val scripts by vm.scriptsState.collectAsStateWithLifecycle()
    val opts by vm.optionsState.collectAsStateWithLifecycle()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
    ) {
        val isWide = maxWidth > 620.dp

        val heroAndPlay: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SketchCard(contentPadding = PaddingValues(0.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isWide) 180.dp else 205.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_paintcraft),
                            contentDescription = "Hand-painted 3D voxel landscape",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xCC1E2229))
                                    )
                                )
                        )
                        // Active Player Skin Quick Badge (Top Right)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xCC1E2229))
                                .border(2.dp, Color.White, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSkinStudio)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("title_skin_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PixelGridPreview(pixels = opts.playerSkinPixels, modifier = Modifier.size(30.dp))
                            Text("Draw Skin", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "PaintCraft",
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${BlockCatalog.builtInBlockCount()}+ Blocks • 16 Biomes • ${MobKind.entries.size} Creatures • Armor & Tombs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }

                SketchButton(
                    text = "Play Worlds (${worlds.size} Saved)",
                    onClick = onOpenWorlds,
                    tag = "title_play_button",
                    containerColor = PaintLeaf,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) }
                )

                SketchCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text("World & V2 Highlights", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "• Unlimited blocks in Creative, full Armor tiers, Bows/Staffs/Battle Axes & Death Gravestones.\n" +
                            "• Draw your own 3D Player Skin (starts White + Black Eyes), blocks & mobs, and share or like in the Creation Store!\n" +
                            "• Play Vertically or Horizontally with multi-touch controls & Wi-Fi LAN.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        val hubTiles: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTileCard(
                        title = "Paint Studio",
                        subtitle = "${assets.size} custom + Skin",
                        icon = Icons.Filled.Brush,
                        accent = PaintCobalt,
                        tag = "title_studio_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStudio
                    )
                    HubTileCard(
                        title = "Creation Store",
                        subtitle = "Download & Like",
                        icon = Icons.Filled.Storefront,
                        accent = PaintCrimson,
                        tag = "title_store_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStore
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HubTileCard(
                        title = "Scratch Blocks",
                        subtitle = "${scripts.size} programs",
                        icon = Icons.Filled.Code,
                        accent = PaintSunshine,
                        tag = "title_scripts_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenScripts
                    )
                    HubTileCard(
                        title = "Wi-Fi LAN",
                        subtitle = "Play & share locally",
                        icon = Icons.Filled.Wifi,
                        accent = PaintViolet,
                        tag = "title_lan_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLan
                    )
                }
                HubTileCard(
                    title = "Options & Orientation",
                    subtitle = "Horizontal/Vertical, camera, controls & HUD",
                    icon = Icons.Filled.Settings,
                    accent = PaintOrange,
                    tag = "title_options_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenOptions
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    heroAndPlay(Modifier.weight(1.1f))
                    hubTiles(Modifier.weight(1f))
                }
            } else {
                heroAndPlay(Modifier.fillMaxWidth())
                hubTiles(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun HubTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SketchCard(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        contentPadding = PaddingValues(14.dp)
    ) {
        SwatchBox(color = accent, size = 40.dp) {
            Icon(icon, contentDescription = title, tint = Color.White)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WorldsScreen(
    vm: PaintCraftViewModel,
    onBack: () -> Unit,
    onEnterWorld: () -> Unit
) {
    val worlds by vm.worldsState.collectAsStateWithLifecycle()
    val isLoading by vm.isLoadingWorld.collectAsStateWithLifecycle()

    var showCreate by remember { mutableStateOf(worlds.isEmpty()) }
    var worldName by remember { mutableStateOf("Sketch Realm") }
    var seedText by remember { mutableStateOf("4242") }
    var worldType by remember { mutableStateOf(WorldType.NORMAL) }
    var gameMode by remember { mutableStateOf(GameMode.SURVIVAL) }
    var difficulty by remember { mutableStateOf(Difficulty.NORMAL) }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("worlds_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Saved Worlds", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            SketchButton(
                text = if (showCreate) "Close" else "New World",
                onClick = { showCreate = !showCreate },
                tag = "worlds_toggle_create_button",
                containerColor = PaintCobalt,
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        if (isLoading) {
            SketchCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text("Painting 3D chunks & spawning creatures...", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        if (showCreate) {
            SketchCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text("Create New 3D World", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = worldName,
                        onValueChange = { worldName = it },
                        label = { Text("World Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("create_world_name_input")
                    )
                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { seedText = it },
                        label = { Text("Seed") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("World Type", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorldType.entries.forEach { wt ->
                        SketchChip(
                            text = wt.label,
                            selected = worldType == wt,
                            onClick = { worldType = wt },
                            tag = "world_type_${wt.name.lowercase()}",
                            selectedColor = PaintCobalt
                        )
                    }
                }
                Text(
                    worldType.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Game Mode", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameMode.entries.forEach { gm ->
                        SketchChip(
                            text = gm.label,
                            selected = gameMode == gm,
                            onClick = { gameMode = gm },
                            tag = "game_mode_${gm.name.lowercase()}",
                            selectedColor = PaintLeaf
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Difficulty", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { diff ->
                        SketchChip(
                            text = diff.label,
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            tag = "difficulty_${diff.name.lowercase()}",
                            selectedColor = if (diff == Difficulty.NIGHTMARE) PaintCrimson else PaintCobalt
                        )
                    }
                }
                Text(
                    difficulty.description,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))
                SketchButton(
                    text = "Generate & Enter 3D World",
                    onClick = {
                        vm.createAndLaunchWorld(worldName, seedText, worldType, gameMode, difficulty, onEnterWorld)
                    },
                    tag = "create_world_launch_button",
                    containerColor = PaintLeaf,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Filled.Explore, contentDescription = null) }
                )
            }
        }

        if (worlds.isEmpty() && !showCreate) {
            SketchCard {
                Text("No saved worlds yet. Tap 'New World' above to start building!", style = MaterialTheme.typography.bodyLarge)
            }
        }

        val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
        worlds.forEach { w ->
            SketchCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(w.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${w.worldType} • ${w.gameMode} • ${w.difficulty}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (w.difficulty == Difficulty.NIGHTMARE.name) PaintCrimson else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Seed ${w.seed} • Last played ${fmt.format(Date(w.lastPlayedAt))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SketchButton(
                        text = "Play",
                        onClick = { vm.openSavedWorld(w.id, onEnterWorld) },
                        tag = "play_world_${w.id}",
                        containerColor = PaintLeaf
                    )
                    IconButton(onClick = { vm.deleteWorld(w.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete world", tint = PaintCrimson)
                    }
                }
            }
        }
    }
}
