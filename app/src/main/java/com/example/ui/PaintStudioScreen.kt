package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AssetKind
import com.example.model.CreatureBehavior
import com.example.model.CreatureShape
import com.example.model.CustomAsset
import com.example.model.PlayerSkinPresets
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintSunshine
import com.example.ui.theme.PaintViolet
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private enum class PaintTool(val label: String) {
    BRUSH("Brush"),
    BUCKET("Fill"),
    ERASER("Erase"),
    EYEDROPPER("Pick"),
    MIRROR("Mirror")
}

private val msPaintPalette = listOf(
    0xFF111827.toInt(), 0xFFFFFFFF.toInt(), 0xFF94A3B8.toInt(), 0xFFEF4444.toInt(),
    0xFFEA580C.toInt(), 0xFFFACC15.toInt(), 0xFF22C55E.toInt(), 0xFF15803D.toInt(),
    0xFF06B6D4.toInt(), 0xFF2563EB.toInt(), 0xFF1E3A8A.toInt(), 0xFF7C3AED.toInt(),
    0xFFF472B6.toInt(), 0xFF92400E.toInt(), 0xFFFDE047.toInt(), 0xFFBAE6FD.toInt()
)

private val skinBodyColors = listOf(
    "White" to 0xFFFFFFFF.toInt(),
    "Sky" to 0xFF38BDF8.toInt(),
    "Crimson" to 0xFFEF4444.toInt(),
    "Leaf" to 0xFF22C55E.toInt(),
    "Gold" to 0xFFFACC15.toInt(),
    "Sakura" to 0xFFF472B6.toInt(),
    "Violet" to 0xFF7C3AED.toInt(),
    "Orange" to 0xFFEA580C.toInt(),
    "Ink" to 0xFF334155.toInt()
)

@Composable
fun PaintStudioScreen(
    vm: PaintCraftViewModel,
    onBack: () -> Unit,
    initialKind: AssetKind = AssetKind.BLOCK,
    onOpenStore: (() -> Unit)? = null
) {
    val savedAssets by vm.customAssetsState.collectAsStateWithLifecycle()
    val opts by vm.optionsState.collectAsStateWithLifecycle()
    val isInWorld by vm.activeSimulation.collectAsStateWithLifecycle()
    val isLanActive = vm.isLanHosting.collectAsStateWithLifecycle().value || vm.isLanClient.collectAsStateWithLifecycle().value
    val scope = rememberCoroutineScope()

    var editingId by remember { mutableStateOf<String?>(null) }
    var editingRuntimeId by remember { mutableIntStateOf(0) }
    var selectedKind by remember { mutableStateOf(initialKind) }
    var assetName by remember {
        mutableStateOf(if (initialKind == AssetKind.SKIN) "My Painted Skin" else "My Painted Block")
    }
    var activeTool by remember { mutableStateOf(PaintTool.BRUSH) }
    var activeColor by remember { mutableIntStateOf(0xFF2563EB.toInt()) }

    // Asset properties
    var emitsLight by remember { mutableStateOf(false) }
    var hardness by remember { mutableFloatStateOf(1.4f) }
    var attackDamage by remember { mutableFloatStateOf(10f) }
    var creatureShape by remember { mutableStateOf(CreatureShape.QUADRUPED) }
    var creatureBehavior by remember { mutableStateOf(CreatureBehavior.TAMEABLE) }

    // Skin quick-preset states (default: all white with two black eyes)
    var skinBodyColor by remember { mutableIntStateOf(0xFFFFFFFF.toInt()) }
    var skinUseWhiteEyes by remember { mutableStateOf(false) }

    val pixels = remember {
        mutableStateListOf<Int>().apply {
            if (initialKind == AssetKind.SKIN && opts.playerSkinPixels.size == 256) {
                addAll(opts.playerSkinPixels)
            } else {
                repeat(256) { idx ->
                    val x = idx % 16
                    val y = idx / 16
                    add(if (x == 0 || y == 0 || x == 15 || y == 15) 0xFF1E2229.toInt() else 0xFF60A5FA.toInt())
                }
            }
        }
    }
    val undoStack = remember { mutableStateListOf<List<Int>>() }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedKind) {
        if (selectedKind == AssetKind.SKIN && editingId == null) {
            val base = if (opts.playerSkinPixels.size == 256) opts.playerSkinPixels else PlayerSkinPresets.defaultWhiteBlackEyes()
            for (i in 0 until 256) pixels[i] = base[i]
            if (assetName == "My Painted Block") assetName = "My Painted Skin"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "preview_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "bob"
    )

    fun pushUndo() {
        if (undoStack.size > 20) undoStack.removeAt(0)
        undoStack.add(pixels.toList())
    }

    fun floodFill(startX: Int, startY: Int, targetColor: Int, replaceColor: Int) {
        if (targetColor == replaceColor) return
        val q = ArrayDeque<Pair<Int, Int>>()
        q.add(startX to startY)
        val seen = HashSet<Int>()
        while (q.isNotEmpty()) {
            val (cx, cy) = q.removeFirst()
            val idx = cy * 16 + cx
            if (cx !in 0..15 || cy !in 0..15 || idx in seen) continue
            seen.add(idx)
            if (pixels[idx] != targetColor) continue
            pixels[idx] = replaceColor
            q.add(cx + 1 to cy)
            q.add(cx - 1 to cy)
            q.add(cx to cy + 1)
            q.add(cx to cy - 1)
        }
    }

    fun applyPaintAt(gx: Int, gy: Int, pushHistory: Boolean) {
        if (gx !in 0..15 || gy !in 0..15) return
        if (pushHistory) pushUndo()
        val idx = gy * 16 + gx
        when (activeTool) {
            PaintTool.BRUSH -> pixels[idx] = activeColor
            PaintTool.ERASER -> pixels[idx] = if (selectedKind == AssetKind.SKIN) 0xFFFFFFFF.toInt() else 0x00000000
            PaintTool.EYEDROPPER -> {
                val picked = pixels[idx]
                if ((picked ushr 24) > 0) activeColor = picked
            }
            PaintTool.BUCKET -> floodFill(gx, gy, pixels[idx], activeColor)
            PaintTool.MIRROR -> {
                pixels[idx] = activeColor
                pixels[gy * 16 + (15 - gx)] = activeColor
            }
        }
    }

    fun saveCurrentAsset(alsoPublish: Boolean = false) {
        scope.launch {
            val rid = if (editingRuntimeId > 0) editingRuntimeId else vm.allocateCustomRuntimeId(selectedKind)
            val asset = CustomAsset(
                id = editingId ?: UUID.randomUUID().toString(),
                runtimeId = rid,
                name = assetName.ifBlank { "Custom ${selectedKind.label}" },
                kind = selectedKind,
                pixelsArgb = pixels.toList(),
                accentColorHex = (activeColor.toLong() and 0xFFFFFFFFL),
                hardness = hardness,
                emitsLight = emitsLight,
                powerTier = (attackDamage / 3f).toInt().coerceIn(1, 9),
                attackDamage = attackDamage,
                creatureShape = creatureShape,
                creatureBehavior = creatureBehavior
            )
            vm.saveCustomAsset(asset, shareToLan = isLanActive)
            editingId = asset.id
            editingRuntimeId = asset.runtimeId
            if (alsoPublish) {
                if (onOpenStore != null) {
                    statusBanner = "Saved '${asset.name}'! Opening Creation Store..."
                    onOpenStore()
                } else {
                    statusBanner = "Saved '${asset.name}'! Visit Creation Store on the title screen to publish."
                }
            } else {
                statusBanner = if (selectedKind == AssetKind.SKIN) {
                    "Skin '${asset.name}' saved & equipped in 3D!"
                } else {
                    "Saved '${asset.name}'! Ready in Creative & World."
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
    ) {
        val isLandscape = maxWidth > 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Paint Studio & Skin Lab", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Draw 16x16 textures, skins, blocks & creatures",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onOpenStore != null) {
                    SketchButton(
                        text = "Store",
                        onClick = { saveCurrentAsset(alsoPublish = true) },
                        tag = "studio_publish_store_button",
                        containerColor = PaintViolet,
                        leadingIcon = { Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
                SketchButton(
                    text = "Save",
                    onClick = { saveCurrentAsset(alsoPublish = false) },
                    tag = "studio_save_button",
                    containerColor = PaintLeaf,
                    leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            statusBanner?.let { msg ->
                SketchCard(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentPadding = PaddingValues(12.dp)) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            // Asset Kind Selector (includes Skin!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssetKind.entries.forEach { kind ->
                    SketchChip(
                        text = kind.label,
                        selected = selectedKind == kind,
                        onClick = {
                            selectedKind = kind
                            editingId = null
                            editingRuntimeId = 0
                            if (kind != AssetKind.SKIN && assetName == "My Painted Skin") {
                                assetName = "My Painted ${kind.label}"
                            }
                        },
                        tag = "studio_kind_${kind.name.lowercase()}",
                        selectedColor = if (kind == AssetKind.SKIN) PaintViolet else PaintCobalt
                    )
                }
            }

            val canvasCard: @Composable (Modifier) -> Unit = { mod ->
                SketchCard(modifier = mod) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaintTool.entries.forEach { tool ->
                            SketchChip(
                                text = tool.label,
                                selected = activeTool == tool,
                                onClick = { activeTool = tool },
                                tag = "studio_tool_${tool.name.lowercase()}",
                                selectedColor = PaintViolet
                            )
                        }
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    for (i in 0 until 256) pixels[i] = prev[i]
                                }
                            },
                            modifier = Modifier.testTag("studio_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .aspectRatio(1f)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(12.dp))
                            .border(3.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .pointerInput(activeTool, activeColor, selectedKind) {
                                detectTapGestures { offset ->
                                    val gx = floor((offset.x / size.width) * 16f).toInt().coerceIn(0, 15)
                                    val gy = floor((offset.y / size.height) * 16f).toInt().coerceIn(0, 15)
                                    applyPaintAt(gx, gy, pushHistory = true)
                                }
                            }
                            .pointerInput(activeTool, activeColor, selectedKind) {
                                detectDragGestures(
                                    onDragStart = { pushUndo() }
                                ) { change, _ ->
                                    val gx = floor((change.position.x / size.width) * 16f).toInt().coerceIn(0, 15)
                                    val gy = floor((change.position.y / size.height) * 16f).toInt().coerceIn(0, 15)
                                    applyPaintAt(gx, gy, pushHistory = false)
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cw = size.width / 16f
                            val ch = size.height / 16f
                            for (y in 0 until 16) {
                                for (x in 0 until 16) {
                                    val checker = if ((x + y) % 2 == 0) Color(0xFFF1F5F9) else Color(0xFFE2E8F0)
                                    drawRect(checker, Offset(x * cw, y * ch), Size(cw, ch))
                                    val argb = pixels[y * 16 + x]
                                    if ((argb ushr 24) > 0) {
                                        drawRect(Color(argb), Offset(x * cw, y * ch), Size(cw, ch))
                                    }
                                    drawRect(
                                        Color(0x331E2229),
                                        Offset(x * cw, y * ch),
                                        Size(cw, ch),
                                        style = Stroke(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        msPaintPalette.forEachIndexed { idx, col ->
                            val isSel = activeColor == col
                            Box(
                                modifier = Modifier
                                    .size(if (isSel) 40.dp else 34.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(
                                        if (isSel) 3.5.dp else 2.dp,
                                        if (isSel) PaintSunshine else MaterialTheme.colorScheme.outline,
                                        CircleShape
                                    )
                                    .clickable { activeColor = col }
                                    .testTag("studio_color_$idx")
                            )
                        }
                    }
                }
            }

            val detailsAndPropsColumn: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Name + Live Animated 3D Preview
                    SketchCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = assetName,
                                    onValueChange = { assetName = it },
                                    label = { Text("Creation Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_name_input")
                                )
                                Text(
                                    "Live 3D Preview (${selectedKind.label})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Canvas(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            ) {
                                val pxList = pixels
                                val bob = sin(animPhase) * 4f
                                val tilt = cos(animPhase) * 3f
                                when (selectedKind) {
                                    AssetKind.BLOCK -> {
                                        val cx = size.width * 0.5f + tilt
                                        val cy = size.height * 0.52f + bob
                                        val r = size.width * 0.34f
                                        val top = Path().apply {
                                            moveTo(cx, cy - r * 0.9f)
                                            lineTo(cx + r * 0.85f, cy - r * 0.4f)
                                            lineTo(cx, cy + r * 0.08f)
                                            lineTo(cx - r * 0.85f, cy - r * 0.4f)
                                            close()
                                        }
                                        val left = Path().apply {
                                            moveTo(cx - r * 0.85f, cy - r * 0.4f)
                                            lineTo(cx, cy + r * 0.08f)
                                            lineTo(cx, cy + r * 0.95f)
                                            lineTo(cx - r * 0.85f, cy + r * 0.45f)
                                            close()
                                        }
                                        val right = Path().apply {
                                            moveTo(cx, cy + r * 0.08f)
                                            lineTo(cx + r * 0.85f, cy - r * 0.4f)
                                            lineTo(cx + r * 0.85f, cy + r * 0.45f)
                                            lineTo(cx, cy + r * 0.95f)
                                            close()
                                        }
                                        val centerCol = Color(pxList[136])
                                        val altCol = Color(pxList[85])
                                        drawPath(top, if (centerCol.alpha > 0.1f) centerCol else Color(activeColor))
                                        drawPath(left, altCol.copy(alpha = 0.85f))
                                        drawPath(right, altCol.copy(alpha = 0.7f))
                                        drawPath(top, Color(0xFF1E2229), style = Stroke(3f))
                                        drawPath(left, Color(0xFF1E2229), style = Stroke(3f))
                                        drawPath(right, Color(0xFF1E2229), style = Stroke(3f))
                                    }
                                    AssetKind.SKIN -> {
                                        // 3D Avatar Preview (Head with painted face + shoulders)
                                        val headSize = size.width * 0.48f
                                        val hx = (size.width - headSize) / 2f + tilt
                                        val hy = size.height * 0.14f + bob
                                        val cw = headSize / 16f
                                        // Shoulders in dominant color
                                        val torsoCol = Color(pxList[0]).let { if (it.alpha < 0.1f) Color.White else it }
                                        drawRect(
                                            color = torsoCol.copy(alpha = 0.88f),
                                            topLeft = Offset(hx - headSize * 0.18f, hy + headSize + 3f),
                                            size = Size(headSize * 1.36f, size.height * 0.28f)
                                        )
                                        drawRect(
                                            color = Color(0xFF1E2229),
                                            topLeft = Offset(hx - headSize * 0.18f, hy + headSize + 3f),
                                            size = Size(headSize * 1.36f, size.height * 0.28f),
                                            style = Stroke(2.5f)
                                        )
                                        // Face pixels
                                        for (y in 0 until 16) {
                                            for (x in 0 until 16) {
                                                val c = pxList[y * 16 + x]
                                                drawRect(
                                                    color = Color(c),
                                                    topLeft = Offset(hx + x * cw, hy + y * cw),
                                                    size = Size(cw + 0.5f, cw + 0.5f)
                                                )
                                            }
                                        }
                                        drawRect(
                                            color = Color(0xFF1E2229),
                                            topLeft = Offset(hx, hy),
                                            size = Size(headSize, headSize),
                                            style = Stroke(3f)
                                        )
                                    }
                                    AssetKind.TOOL, AssetKind.CREATURE -> {
                                        val cell = size.width / 18f
                                        val pad = cell + tilt * 0.5f
                                        val topPad = cell + bob * 0.6f
                                        for (y in 0 until 16) {
                                            for (x in 0 until 16) {
                                                val c = pxList[y * 16 + x]
                                                if ((c ushr 24) > 10) {
                                                    drawRect(
                                                        color = Color(0xFF1E2229),
                                                        topLeft = Offset(pad + x * cell + 3f, topPad + y * cell + 3f),
                                                        size = Size(cell, cell)
                                                    )
                                                    drawRect(
                                                        color = Color(c),
                                                        topLeft = Offset(pad + x * cell, topPad + y * cell),
                                                        size = Size(cell, cell)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Properties / Skin Preset Card
                    SketchCard {
                        when (selectedKind) {
                            AssetKind.SKIN -> {
                                Text("Player Skin Quick Designer", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Default skin: Pure White with two Black Eyes — or pick any color with Black or White eyes!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Body Color", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    skinBodyColors.forEach { (label, argb) ->
                                        SketchChip(
                                            text = label,
                                            selected = skinBodyColor == argb,
                                            onClick = {
                                                pushUndo()
                                                skinBodyColor = argb
                                                val eye = if (skinUseWhiteEyes) 0xFFFFFFFF.toInt() else 0xFF111827.toInt()
                                                val generated = PlayerSkinPresets.generateSkin(argb, eye)
                                                for (i in 0 until 256) pixels[i] = generated[i]
                                            },
                                            selectedColor = PaintCobalt
                                        )
                                    }
                                }
                                Text("Eye Style", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(vertical = 6.dp)
                                ) {
                                    SketchChip(
                                        text = "Black Eyes",
                                        selected = !skinUseWhiteEyes,
                                        onClick = {
                                            pushUndo()
                                            skinUseWhiteEyes = false
                                            val generated = PlayerSkinPresets.generateSkin(skinBodyColor, 0xFF111827.toInt())
                                            for (i in 0 until 256) pixels[i] = generated[i]
                                        },
                                        tag = "studio_skin_black_eyes",
                                        selectedColor = Color(0xFF1E2229)
                                    )
                                    SketchChip(
                                        text = "White Eyes",
                                        selected = skinUseWhiteEyes,
                                        onClick = {
                                            pushUndo()
                                            skinUseWhiteEyes = true
                                            val generated = PlayerSkinPresets.generateSkin(skinBodyColor, 0xFFFFFFFF.toInt())
                                            for (i in 0 until 256) pixels[i] = generated[i]
                                        },
                                        tag = "studio_skin_white_eyes",
                                        selectedColor = PaintCobalt
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    SketchButton(
                                        text = "White + Black Eyes",
                                        onClick = {
                                            pushUndo()
                                            skinBodyColor = 0xFFFFFFFF.toInt()
                                            skinUseWhiteEyes = false
                                            val def = PlayerSkinPresets.defaultWhiteBlackEyes()
                                            for (i in 0 until 256) pixels[i] = def[i]
                                        },
                                        containerColor = PaintCobalt,
                                        modifier = Modifier.weight(1f),
                                        leadingIcon = { Icon(Icons.Filled.Face, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                    )
                                    SketchButton(
                                        text = "Equip Skin",
                                        onClick = {
                                            vm.savePlayerSkinPixels(pixels.toList())
                                            statusBanner = "Equipped skin on your 3D character!"
                                        },
                                        tag = "studio_equip_skin_button",
                                        containerColor = PaintLeaf,
                                        modifier = Modifier.weight(1f),
                                        leadingIcon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                    )
                                }
                            }
                            AssetKind.BLOCK -> {
                                Text("3D Block Properties", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Glows in the Dark (Light Block)", style = MaterialTheme.typography.bodyLarge)
                                    Switch(checked = emitsLight, onCheckedChange = { emitsLight = it })
                                }
                                Text("Custom Destruction Time: ${String.format("%.1fs", hardness)}", style = MaterialTheme.typography.bodyMedium)
                                Slider(value = hardness, onValueChange = { hardness = it }, valueRange = 0.1f..8.0f)
                            }
                            AssetKind.TOOL -> {
                                Text("Weapon / Tool Stats", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Attack Damage: ${attackDamage.toInt()} HP", style = MaterialTheme.typography.bodyLarge)
                                Slider(value = attackDamage, onValueChange = { attackDamage = it }, valueRange = 4f..32f)
                            }
                            AssetKind.CREATURE -> {
                                Text("3D Creature Shape & AI", style = MaterialTheme.typography.titleLarge)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("3D Model Shape", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CreatureShape.entries.forEach { shape ->
                                        SketchChip(
                                            text = shape.label,
                                            selected = creatureShape == shape,
                                            onClick = { creatureShape = shape },
                                            selectedColor = PaintCobalt
                                        )
                                    }
                                }
                                Text("Creature AI Behavior", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CreatureBehavior.entries.forEach { beh ->
                                        SketchChip(
                                            text = beh.label,
                                            selected = creatureBehavior == beh,
                                            onClick = { creatureBehavior = beh },
                                            selectedColor = PaintLeaf
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    canvasCard(Modifier.weight(1f))
                    detailsAndPropsColumn(Modifier.weight(1f))
                }
            } else {
                detailsAndPropsColumn(Modifier.fillMaxWidth())
                canvasCard(Modifier.fillMaxWidth())
            }

            // Saved Custom Assets Library
            Text("Saved Creations (${savedAssets.size})", style = MaterialTheme.typography.titleLarge)
            if (savedAssets.isEmpty()) {
                SketchCard {
                    Text(
                        "No custom creations saved yet. Paint a Skin, Block, Weapon, or Creature above and tap Save!",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                savedAssets.forEach { asset ->
                    SketchCard(contentPadding = PaddingValues(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PixelGridPreview(pixels = asset.pixelsArgb, modifier = Modifier.size(44.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${asset.kind.label} • ID #${asset.runtimeId}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (asset.kind == AssetKind.SKIN) {
                                SketchButton(
                                    text = "Equip",
                                    onClick = {
                                        vm.savePlayerSkinPixels(asset.pixelsArgb)
                                        statusBanner = "Equipped skin '${asset.name}'!"
                                    },
                                    containerColor = PaintViolet
                                )
                            } else if (isInWorld != null) {
                                SketchButton(
                                    text = if (asset.kind == AssetKind.CREATURE) "Spawn" else "Use",
                                    onClick = { vm.giveCustomAssetInWorld(asset) },
                                    containerColor = PaintCobalt
                                )
                            }
                            if (isLanActive) {
                                IconButton(onClick = { vm.lanManager.shareCustomAsset(asset); statusBanner = "Shared '${asset.name}' on Wi-Fi LAN!" }) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share over LAN")
                                }
                            }
                            IconButton(onClick = {
                                editingId = asset.id
                                editingRuntimeId = asset.runtimeId
                                assetName = asset.name
                                selectedKind = asset.kind
                                emitsLight = asset.emitsLight
                                hardness = asset.hardness
                                attackDamage = asset.attackDamage
                                creatureShape = asset.creatureShape
                                creatureBehavior = asset.creatureBehavior
                                if (asset.pixelsArgb.size == 256) {
                                    for (i in 0 until 256) pixels[i] = asset.pixelsArgb[i]
                                }
                            }) {
                                Icon(Icons.Filled.Colorize, contentDescription = "Load into editor")
                            }
                            IconButton(onClick = { vm.deleteCustomAsset(asset.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete asset", tint = PaintCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

