package com.example.engine

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class ChunkCoord(val cx: Int, val cz: Int)

class ChunkData(
    val cx: Int,
    val cz: Int,
    val blocks: ShortArray = ShortArray(SIZE_X * SIZE_Y * SIZE_Z)
) {
    @Volatile
    var isDirty: Boolean = true

    @Volatile
    var isModifiedByPlayer: Boolean = false

    fun get(lx: Int, y: Int, lz: Int): Int {
        if (lx !in 0 until SIZE_X || y !in 0 until SIZE_Y || lz !in 0 until SIZE_Z) return 0
        return blocks[index(lx, y, lz)].toInt() and 0xFFFF
    }

    fun set(lx: Int, y: Int, lz: Int, blockId: Int, markModified: Boolean = false) {
        if (lx !in 0 until SIZE_X || y !in 0 until SIZE_Y || lz !in 0 until SIZE_Z) return
        val idx = index(lx, y, lz)
        val sVal = blockId.toShort()
        if (blocks[idx] != sVal) {
            blocks[idx] = sVal
            isDirty = true
            if (markModified) isModifiedByPlayer = true
        }
    }

    fun toCompressedBytes(): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { gz ->
            DataOutputStream(gz).use { out ->
                for (b in blocks) {
                    out.writeShort(b.toInt())
                }
            }
        }
        return baos.toByteArray()
    }

    companion object {
        const val SIZE_X = 16
        const val SIZE_Y = 64
        const val SIZE_Z = 16

        fun index(lx: Int, y: Int, lz: Int): Int = (y * SIZE_Z + lz) * SIZE_X + lx

        fun fromCompressedBytes(cx: Int, cz: Int, bytes: ByteArray): ChunkData {
            val arr = ShortArray(SIZE_X * SIZE_Y * SIZE_Z)
            DataInputStream(GZIPInputStream(ByteArrayInputStream(bytes))).use { inp ->
                for (i in arr.indices) {
                    arr[i] = inp.readShort()
                }
            }
            return ChunkData(cx, cz, arr).apply { isModifiedByPlayer = true }
        }
    }
}
