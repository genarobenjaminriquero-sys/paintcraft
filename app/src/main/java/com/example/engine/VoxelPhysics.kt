package com.example.engine

import com.example.model.BlockCatalog
import com.example.model.BlockIds
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

data class RaycastHit(
    val bx: Int,
    val by: Int,
    val bz: Int,
    val nx: Int,
    val ny: Int,
    val nz: Int,
    val blockId: Int
)

object VoxelPhysics {

    fun isSolidAt(x: Int, y: Int, z: Int, getBlock: (Int, Int, Int) -> Int): Boolean {
        val id = getBlock(x, y, z)
        if (id == BlockIds.AIR) return false
        return BlockCatalog.get(id)?.solid ?: false
    }

    fun isWaterAt(x: Float, y: Float, z: Float, getBlock: (Int, Int, Int) -> Int): Boolean {
        val id = getBlock(floor(x).toInt(), floor(y).toInt(), floor(z).toInt())
        return id == BlockIds.WATER
    }

    fun collidesPlayer(
        px: Float,
        py: Float,
        pz: Float,
        halfW: Float = 0.28f,
        height: Float = 1.72f,
        getBlock: (Int, Int, Int) -> Int
    ): Boolean {
        val minX = floor(px - halfW).toInt()
        val maxX = floor(px + halfW).toInt()
        val minY = floor(py).toInt()
        val maxY = floor(py + height).toInt()
        val minZ = floor(pz - halfW).toInt()
        val maxZ = floor(pz + halfW).toInt()

        for (y in minY..maxY) {
            for (z in minZ..maxZ) {
                for (x in minX..maxX) {
                    if (isSolidAt(x, y, z, getBlock)) return true
                }
            }
        }
        return false
    }

    fun lookVector(yawDeg: Float, pitchDeg: Float): FloatArray {
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val cosP = cos(pitchRad)
        val dx = (sin(yawRad) * cosP).toFloat()
        val dy = sin(pitchRad).toFloat()
        val dz = (-cos(yawRad) * cosP).toFloat()
        return floatArrayOf(dx, dy, dz)
    }

    fun raycastBlock(
        ox: Float,
        oy: Float,
        oz: Float,
        yawDeg: Float,
        pitchDeg: Float,
        maxDist: Float = 5.5f,
        getBlock: (Int, Int, Int) -> Int
    ): RaycastHit? {
        val dir = lookVector(yawDeg, pitchDeg)
        val step = 0.05f
        var prevX = floor(ox).toInt()
        var prevY = floor(oy).toInt()
        var prevZ = floor(oz).toInt()

        var t = 0.1f
        while (t <= maxDist) {
            val sx = ox + dir[0] * t
            val sy = oy + dir[1] * t
            val sz = oz + dir[2] * t
            val bx = floor(sx).toInt()
            val by = floor(sy).toInt()
            val bz = floor(sz).toInt()
            val id = getBlock(bx, by, bz)
            if (id != BlockIds.AIR && id != BlockIds.WATER) {
                val nx = (prevX - bx).coerceIn(-1, 1)
                val ny = (prevY - by).coerceIn(-1, 1)
                val nz = (prevZ - bz).coerceIn(-1, 1)
                return RaycastHit(bx, by, bz, nx, ny, nz, id)
            }
            prevX = bx
            prevY = by
            prevZ = bz
            t += step
        }
        return null
    }
}
