package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.MobTextureAtlas
import com.example.engine.PaintTextureAtlas
import com.example.model.BlockIds
import com.example.model.MobKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("PaintCraft", appName)
  }

  @Test
  fun `mob texture atlas assigns separate front face and clean side head tiles`() {
    val totalTiles = MobTextureAtlas.GRID_TILES * MobTextureAtlas.GRID_TILES
    for (mob in MobKind.entries) {
      val face = MobTextureAtlas.faceTileId(mob)
      val side = MobTextureAtlas.headSideTileId(mob)
      val body = MobTextureAtlas.bodyTileId(mob)
      assertTrue(face in 0 until totalTiles)
      assertTrue(side in 0 until totalTiles)
      assertTrue(body in 0 until totalTiles)
      assertNotEquals(face, side)
      assertNotEquals(side, body)
    }

    // Verify Eraser Creeper front face has eyes at (4,5) whereas headSide tile does not
    val creeperFace = MobTextureAtlas.faceTileId(MobKind.ERASER_CREEPER)
    val creeperSide = MobTextureAtlas.headSideTileId(MobKind.ERASER_CREEPER)
    val fx = (creeperFace % MobTextureAtlas.GRID_TILES) * MobTextureAtlas.TILE_PX
    val fy = (creeperFace / MobTextureAtlas.GRID_TILES) * MobTextureAtlas.TILE_PX
    val sx = (creeperSide % MobTextureAtlas.GRID_TILES) * MobTextureAtlas.TILE_PX
    val sy = (creeperSide / MobTextureAtlas.GRID_TILES) * MobTextureAtlas.TILE_PX

    val frontEyePx = MobTextureAtlas.bitmap.getPixel(fx + 4, fy + 5)
    val sideSamePx = MobTextureAtlas.bitmap.getPixel(sx + 4, sy + 5)
    assertEquals(0xFF0F172A.toInt(), frontEyePx)
    assertNotEquals(0xFF0F172A.toInt(), sideSamePx)
  }

  @Test
  fun `natural ground tiles omit harsh dark wireframe border`() {
    val grassTx = (BlockIds.GRASS % PaintTextureAtlas.GRID_TILES) * PaintTextureAtlas.TILE_PX
    val grassTy = (BlockIds.GRASS / PaintTextureAtlas.GRID_TILES) * PaintTextureAtlas.TILE_PX
    val cornerPixel = PaintTextureAtlas.bitmap.getPixel(grassTx, grassTy)
    assertNotEquals(0xFF1E2229.toInt(), cornerPixel)
  }
}
