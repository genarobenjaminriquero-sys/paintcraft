package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.engine.PaintTextureAtlas
import com.example.model.BlockCatalog
import com.example.model.BlockIds

@Composable
fun SketchCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    cornerRadius: Dp = 16.dp,
    shadowOffset: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(borderColor.copy(alpha = 0.85f))
        )
        Surface(
            modifier = Modifier.border(2.5.dp, borderColor, shape),
            shape = shape,
            color = containerColor
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SketchButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val baseMod = if (tag != null) modifier.testTag(tag) else modifier
    Button(
        onClick = onClick,
        modifier = baseMod.defaultMinSize(minHeight = 48.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SketchChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String? = null,
    selectedColor: Color = MaterialTheme.colorScheme.primary
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (selected) selectedColor else MaterialTheme.colorScheme.surface
    val fg = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    val mod = (if (tag != null) modifier.testTag(tag) else modifier)
        .defaultMinSize(minHeight = 48.dp)
        .clip(shape)
        .background(bg)
        .border(2.dp, MaterialTheme.colorScheme.outline, shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp)

    Box(modifier = mod, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun SwatchBox(
    color: Color,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Renders the crisp 16x16 painted pixel-art icon for any block, circuit, tool, food, armor,
 * or custom creature right out of the PaintTextureAtlas!
 */
@Composable
fun BlockTileIcon(
    itemId: Int,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
    customPixels: List<Int>? = null,
    borderColor: Color = Color(0xFF1E2229)
) {
    val atlasVer = PaintTextureAtlas.version
    val def = BlockCatalog.get(itemId)
    val tileId = when {
        customPixels != null -> -1
        def != null -> if (def.isBlock) def.sideTile else def.id
        else -> itemId
    }

    val imageBmp = remember(tileId, atlasVer, customPixels) {
        if (customPixels != null && customPixels.size == 256) {
            val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            for (y in 0 until 16) for (x in 0 until 16) bmp.setPixel(x, y, customPixels[y * 16 + x])
            bmp.asImageBitmap()
        } else if (tileId > 0 && tileId < PaintTextureAtlas.GRID_TILES * PaintTextureAtlas.GRID_TILES) {
            val ox = (tileId % PaintTextureAtlas.GRID_TILES) * PaintTextureAtlas.TILE_PX
            val oy = (tileId / PaintTextureAtlas.GRID_TILES) * PaintTextureAtlas.TILE_PX
            Bitmap.createBitmap(
                PaintTextureAtlas.bitmap,
                ox, oy,
                PaintTextureAtlas.TILE_PX,
                PaintTextureAtlas.TILE_PX
            ).asImageBitmap()
        } else {
            null
        }
    }

    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF334155))
            .border(1.5.dp, borderColor, shape)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (imageBmp != null && itemId != BlockIds.AIR) {
            Image(
                painter = BitmapPainter(imageBmp, filterQuality = FilterQuality.None),
                contentDescription = def?.name ?: "Item",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
