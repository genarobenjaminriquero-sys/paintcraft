package com.example.engine

import kotlin.math.floor

class NoiseGen(private val seed: Long) {

    private fun hash2(x: Int, z: Int, salt: Long): Int {
        var h = seed xor (x.toLong() * 374761393L) xor (z.toLong() * 668265263L) xor (salt * 1442695041L)
        h = (h xor (h ushr 13)) * 1274126177L
        return ((h xor (h ushr 16)) and 0x7fffffffL).toInt()
    }

    private fun hash3(x: Int, y: Int, z: Int, salt: Long): Int {
        var h = seed xor (x.toLong() * 374761393L) xor (y.toLong() * 2654435761L) xor (z.toLong() * 668265263L) xor (salt * 1442695041L)
        h = (h xor (h ushr 13)) * 1274126177L
        return ((h xor (h ushr 16)) and 0x7fffffffL).toInt()
    }

    private fun smooth(t: Float): Float = t * t * (3f - 2f * t)
    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun value2D(x: Float, z: Float, salt: Long = 0L): Float {
        val x0 = floor(x).toInt()
        val z0 = floor(z).toInt()
        val fx = smooth(x - x0)
        val fz = smooth(z - z0)

        val v00 = (hash2(x0, z0, salt) % 10000) / 10000f
        val v10 = (hash2(x0 + 1, z0, salt) % 10000) / 10000f
        val v01 = (hash2(x0, z0 + 1, salt) % 10000) / 10000f
        val v11 = (hash2(x0 + 1, z0 + 1, salt) % 10000) / 10000f

        return lerp(lerp(v00, v10, fx), lerp(v01, v11, fx), fz)
    }

    fun fbm2D(x: Float, z: Float, octaves: Int = 4, salt: Long = 0L): Float {
        var total = 0f
        var amp = 1f
        var freq = 1f
        var norm = 0f
        for (i in 0 until octaves) {
            total += value2D(x * freq, z * freq, salt + i * 31L) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2.02f
        }
        return total / norm
    }

    fun value3D(x: Float, y: Float, z: Float, salt: Long = 99L): Float {
        val x0 = floor(x).toInt()
        val y0 = floor(y).toInt()
        val z0 = floor(z).toInt()
        val fx = smooth(x - x0)
        val fy = smooth(y - y0)
        val fz = smooth(z - z0)

        fun v(dx: Int, dy: Int, dz: Int) = (hash3(x0 + dx, y0 + dy, z0 + dz, salt) % 10000) / 10000f

        val c00 = lerp(v(0, 0, 0), v(1, 0, 0), fx)
        val c10 = lerp(v(0, 1, 0), v(1, 1, 0), fx)
        val c01 = lerp(v(0, 0, 1), v(1, 0, 1), fx)
        val c11 = lerp(v(0, 1, 1), v(1, 1, 1), fx)

        val c0 = lerp(c00, c10, fy)
        val c1 = lerp(c01, c11, fy)
        return lerp(c0, c1, fz)
    }

    fun randInt(x: Int, y: Int, z: Int, bound: Int, salt: Long = 7L): Int {
        return hash3(x, y, z, salt) % bound
    }
}
