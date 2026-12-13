package com.example.engine

import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.BlockOrItemDef
import com.example.model.BlockShape
import kotlin.math.cos
import kotlin.math.sin

data class ChunkMeshData(
    val opaqueVertices: FloatArray,
    val opaqueVertexCount: Int,
    val translucentVertices: FloatArray,
    val translucentVertexCount: Int
)

object ChunkMesher {
    // Vertex layout: x, y, z, u, v, skyShade, blockGlow (7 floats per vertex)
    const val FLOATS_PER_VERTEX = 7

    private val faceNormals = arrayOf(
        intArrayOf(0, 1, 0),   // 0: TOP (+Y)
        intArrayOf(0, -1, 0),  // 1: BOTTOM (-Y)
        intArrayOf(1, 0, 0),   // 2: EAST (+X)
        intArrayOf(-1, 0, 0),  // 3: WEST (-X)
        intArrayOf(0, 0, 1),   // 4: SOUTH (+Z)
        intArrayOf(0, 0, -1)   // 5: NORTH (-Z)
    )

    private val faceShades = floatArrayOf(1.0f, 0.56f, 0.84f, 0.78f, 0.90f, 0.72f)

    fun buildMesh(
        chunk: ChunkData,
        getWorldBlock: (wx: Int, wy: Int, wz: Int) -> Int,
        getFacing: (wx: Int, wy: Int, wz: Int) -> Int = { _, _, _ -> 2 },
        getPower: (wx: Int, wy: Int, wz: Int) -> Int = { _, _, _ -> 0 }
    ): ChunkMeshData {
        val opaque = FloatListBuffer(4096)
        val trans = FloatListBuffer(1024)

        val baseX = chunk.cx * ChunkData.SIZE_X
        val baseZ = chunk.cz * ChunkData.SIZE_Z
        val blockLight = computeBlockLightGrid(chunk, baseX, baseZ, getWorldBlock)

        for (y in 0 until ChunkData.SIZE_Y) {
            for (lz in 0 until ChunkData.SIZE_Z) {
                for (lx in 0 until ChunkData.SIZE_X) {
                    val blockId = chunk.get(lx, y, lz)
                    if (blockId == BlockIds.AIR) continue
                    val def = BlockCatalog.get(blockId) ?: continue
                    val target = if (def.translucent) trans else opaque

                    val wx = baseX + lx
                    val wz = baseZ + lz
                    val localGlow = sampleMaxNeighborGlow(blockLight, lx, y, lz)
                    val selfEmissive = if (def.lightLevel > 0) (def.lightLevel / 15f).coerceIn(0.2f, 1.25f) else 0f
                    val glow = maxOf(localGlow, selfEmissive)

                    when (def.shape) {
                        BlockShape.CUBE -> buildCubeBlock(
                            target, blockId, def, wx, y, wz, lx, lz,
                            blockLight, selfEmissive, getWorldBlock
                        )
                        BlockShape.SLAB -> buildSlabBlock(
                            target, def, wx, y, wz, glow, getWorldBlock
                        )
                        BlockShape.TORCH -> buildTorchBlock(
                            target, blockId, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.CROSS_PLANT -> buildCrossPlant(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.WIRE_FLAT -> buildWireBlock(
                            target, blockId, def, wx, y, wz, glow, getWorldBlock, getPower
                        )
                        BlockShape.PLATE -> buildPlateBlock(
                            target, blockId, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.CIRCUIT_NODE -> buildCircuitNodeBlock(
                            target, blockId, def, wx.toFloat(), y.toFloat(), wz.toFloat(),
                            getFacing(wx, y, wz), glow
                        )
                        BlockShape.LEVER -> buildLeverBlock(
                            target, blockId, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.BUTTON -> buildButtonBlock(
                            target, blockId, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.DOOR -> buildDoorBlock(
                            target, blockId, def, wx.toFloat(), y.toFloat(), wz.toFloat(),
                            getFacing(wx, y, wz), glow
                        )
                        BlockShape.LANTERN -> buildLanternBlock(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.BARS -> buildBarsBlock(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.PISTON_HEAD -> buildPistonHeadBlock(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(),
                            getFacing(wx, y, wz), glow
                        )
                        BlockShape.CHAIR -> buildChairBlock(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.TABLE -> buildTableBlock(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                        BlockShape.BED -> buildBedBlock(
                            target, def, wx.toFloat(), y.toFloat(), wz.toFloat(), glow
                        )
                    }
                }
            }
        }

        chunk.isDirty = false
        return ChunkMeshData(
            opaqueVertices = opaque.toFloatArray(),
            opaqueVertexCount = opaque.size / FLOATS_PER_VERTEX,
            translucentVertices = trans.toFloatArray(),
            translucentVertexCount = trans.size / FLOATS_PER_VERTEX
        )
    }

    private fun computeBlockLightGrid(
        chunk: ChunkData,
        baseX: Int,
        baseZ: Int,
        getWorldBlock: (Int, Int, Int) -> Int
    ): IntArray {
        // Padded 18x64x18 grid so lights right across chunk seams illuminate smoothly
        val strideX = 18
        val strideZ = 18
        val grid = IntArray(strideX * ChunkData.SIZE_Y * strideZ)
        val queue = IntArray(18 * 64 * 18)
        var head = 0
        var tail = 0

        fun idx(px: Int, y: Int, pz: Int): Int = (y * strideZ + pz) * strideX + px

        for (y in 0 until ChunkData.SIZE_Y) {
            for (pz in 0 until 18) {
                for (px in 0 until 18) {
                    val lx = px - 1
                    val lz = pz - 1
                    val id = if (lx in 0 until ChunkData.SIZE_X && lz in 0 until ChunkData.SIZE_Z) {
                        chunk.get(lx, y, lz)
                    } else {
                        getWorldBlock(baseX + lx, y, baseZ + lz)
                    }
                    if (id == BlockIds.AIR) continue
                    val ll = BlockCatalog.get(id)?.lightLevel ?: 0
                    if (ll > 0) {
                        val i = idx(px, y, pz)
                        if (ll > grid[i]) {
                            grid[i] = ll
                            queue[tail++] = i
                        }
                    }
                }
            }
        }

        while (head < tail) {
            val cur = queue[head++]
            val level = grid[cur]
            if (level <= 2) continue
            val nextLvl = level - 2

            val y = cur / (strideX * strideZ)
            val rem = cur % (strideX * strideZ)
            val pz = rem / strideX
            val px = rem % strideX

            for (d in faceNormals) {
                val nx = px + d[0]
                val ny = y + d[1]
                val nz = pz + d[2]
                if (nx !in 0..17 || ny !in 0 until ChunkData.SIZE_Y || nz !in 0..17) continue
                val nIdx = idx(nx, ny, nz)
                if (grid[nIdx] >= nextLvl) continue

                val lx = nx - 1
                val lz = nz - 1
                val nId = if (lx in 0 until ChunkData.SIZE_X && lz in 0 until ChunkData.SIZE_Z) {
                    chunk.get(lx, ny, lz)
                } else {
                    getWorldBlock(baseX + lx, ny, baseZ + lz)
                }
                val nDef = BlockCatalog.get(nId)
                val blocksLight = nId != BlockIds.AIR && nDef != null && !nDef.translucent && nDef.shape == BlockShape.CUBE
                if (!blocksLight) {
                    grid[nIdx] = nextLvl
                    if (tail < queue.size) queue[tail++] = nIdx
                }
            }
        }
        return grid
    }

    private fun sampleBlockLight(grid: IntArray, lx: Int, y: Int, lz: Int): Float {
        if (y !in 0 until ChunkData.SIZE_Y || lx !in -1..16 || lz !in -1..16) return 0f
        val px = lx + 1
        val pz = lz + 1
        return (grid[(y * 18 + pz) * 18 + px] / 15f).coerceIn(0f, 1f)
    }

    private fun sampleMaxNeighborGlow(grid: IntArray, lx: Int, y: Int, lz: Int): Float {
        var best = sampleBlockLight(grid, lx, y, lz)
        for (d in faceNormals) {
            val v = sampleBlockLight(grid, lx + d[0], y + d[1], lz + d[2])
            if (v > best) best = v
        }
        return best
    }

    private fun isNeighborFullOpaqueCube(neighborId: Int): Boolean {
        if (neighborId == BlockIds.AIR) return false
        val def = BlockCatalog.get(neighborId) ?: return false
        return !def.translucent && def.shape == BlockShape.CUBE
    }

    private fun buildCubeBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        wx: Int,
        y: Int,
        wz: Int,
        lx: Int,
        lz: Int,
        blockLight: IntArray,
        selfEmissive: Float,
        getWorldBlock: (Int, Int, Int) -> Int
    ) {
        val isWaterSurface = blockId == BlockIds.WATER && getWorldBlock(wx, y + 1, wz) == BlockIds.AIR
        if (isWaterSurface) {
            val h = 0.86f
            val topGlow = maxOf(selfEmissive, sampleBlockLight(blockLight, lx, y + 1, lz))
            emitBoxFace(
                target, wx.toFloat(), y.toFloat(), wz.toFloat(),
                1f, h, 1f, 0, def.topTile, 0.96f, topGlow
            )
            for (face in 2..5) {
                val nId = getWorldBlock(wx + faceNormals[face][0], y, wz + faceNormals[face][2])
                if (nId != BlockIds.WATER && !isNeighborFullOpaqueCube(nId)) {
                    emitBoxFace(
                        target, wx.toFloat(), y.toFloat(), wz.toFloat(),
                        1f, h, 1f, face, def.sideTile, faceShades[face], topGlow
                    )
                }
            }
            return
        }

        for (face in 0 until 6) {
            val nx = wx + faceNormals[face][0]
            val ny = y + faceNormals[face][1]
            val nz = wz + faceNormals[face][2]
            val neighborId = getWorldBlock(nx, ny, nz)
            if (neighborId == blockId && def.translucent) continue
            if (isNeighborFullOpaqueCube(neighborId)) continue

            val tile = when (face) {
                0 -> def.topTile
                1 -> def.bottomTile
                else -> def.sideTile
            }
            val uv = PaintTextureAtlas.tileUvBounds(tile)
            val faceGlow = maxOf(
                selfEmissive,
                sampleBlockLight(blockLight, lx + faceNormals[face][0], ny, lz + faceNormals[face][2])
            )
            if (face == 0 && selfEmissive < 0.2f && !def.translucent) {
                // Smooth 4-corner voxel ambient occlusion for crisp sculpted terrain & cliff depth
                fun occ(dx: Int, dz: Int): Int = if (isNeighborFullOpaqueCube(getWorldBlock(wx + dx, y + 1, wz + dz))) 1 else 0
                val nXNeg = occ(-1, 0)
                val nXPos = occ(1, 0)
                val nZNeg = occ(0, -1)
                val nZPos = occ(0, 1)
                fun cornerShade(s1: Int, s2: Int, diag: Int): Float {
                    val level = if (s1 == 1 && s2 == 1) 3 else (s1 + s2 + diag)
                    return faceShades[0] * (1.0f - level * 0.085f)
                }
                val s00 = cornerShade(nXNeg, nZNeg, occ(-1, -1))
                val s01 = cornerShade(nXNeg, nZPos, occ(-1, 1))
                val s11 = cornerShade(nXPos, nZPos, occ(1, 1))
                val s10 = cornerShade(nXPos, nZNeg, occ(1, -1))
                val fx = wx.toFloat()
                val fy = y.toFloat() + 1f
                val fz = wz.toFloat()
                // Flip diagonal when needed to avoid AO anisotropy artifacts
                if (s00 + s11 > s01 + s10) {
                    v(target, fx, fy, fz, uv[0], uv[1], s00, faceGlow)
                    v(target, fx, fy, fz + 1f, uv[0], uv[3], s01, faceGlow)
                    v(target, fx + 1f, fy, fz + 1f, uv[2], uv[3], s11, faceGlow)
                    v(target, fx, fy, fz, uv[0], uv[1], s00, faceGlow)
                    v(target, fx + 1f, fy, fz + 1f, uv[2], uv[3], s11, faceGlow)
                    v(target, fx + 1f, fy, fz, uv[2], uv[1], s10, faceGlow)
                } else {
                    v(target, fx, fy, fz + 1f, uv[0], uv[3], s01, faceGlow)
                    v(target, fx + 1f, fy, fz + 1f, uv[2], uv[3], s11, faceGlow)
                    v(target, fx + 1f, fy, fz, uv[2], uv[1], s10, faceGlow)
                    v(target, fx, fy, fz + 1f, uv[0], uv[3], s01, faceGlow)
                    v(target, fx + 1f, fy, fz, uv[2], uv[1], s10, faceGlow)
                    v(target, fx, fy, fz, uv[0], uv[1], s00, faceGlow)
                }
            } else {
                val shade = if (selfEmissive > 0.5f) 1.0f else faceShades[face]
                appendFace(
                    buf = target,
                    x = wx.toFloat(), y = y.toFloat(), z = wz.toFloat(),
                    face = face,
                    u0 = uv[0], v0 = uv[1], u1 = uv[2], v1 = uv[3],
                    shade = shade, glow = faceGlow
                )
            }
        }
    }

    private fun buildSlabBlock(
        target: FloatListBuffer,
        def: BlockOrItemDef,
        wx: Int,
        y: Int,
        wz: Int,
        glow: Float,
        getWorldBlock: (Int, Int, Int) -> Int
    ) {
        val fx = wx.toFloat(); val fy = y.toFloat(); val fz = wz.toFloat()
        if (!isNeighborFullOpaqueCube(getWorldBlock(wx, y - 1, wz))) {
            emitBoxFace(target, fx, fy, fz, 1f, 0.5f, 1f, 1, def.bottomTile, faceShades[1], glow)
        }
        // Top of slab at y+0.5 is always visible
        emitBoxFace(target, fx, fy, fz, 1f, 0.5f, 1f, 0, def.topTile, faceShades[0], glow)
        for (face in 2..5) {
            val nId = getWorldBlock(wx + faceNormals[face][0], y, wz + faceNormals[face][2])
            if (!isNeighborFullOpaqueCube(nId) && BlockCatalog.get(nId)?.shape != BlockShape.SLAB) {
                emitBoxFace(target, fx, fy, fz, 1f, 0.5f, 1f, face, def.sideTile, faceShades[face], glow)
            }
        }
    }

    private fun buildTorchBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        // Wooden handle post
        val postTile = if (blockId == BlockIds.TORCH) BlockIds.OAK_PLANKS else BlockIds.IRON_BLOCK
        emitFullBox(target, x + 0.43f, y, z + 0.43f, 0.14f, 0.58f, 0.14f, postTile, glow * 0.7f)
        // Bright glowing flame / signal bulb head
        val headTile = def.topTile
        val headGlow = if (def.lightLevel > 0) 1.25f else 0.1f
        emitFullBox(target, x + 0.38f, y + 0.56f, z + 0.38f, 0.24f, 0.24f, 0.24f, headTile, headGlow)
    }

    private fun buildCrossPlant(
        target: FloatListBuffer,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        val uv = PaintTextureAtlas.tileUvBounds(def.sideTile)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        val y0 = y
        val y1 = y + 0.92f
        val a0 = 0.14f
        val a1 = 0.86f
        // Diagonal 1 (both front and back windings so visible from all angles)
        emitQuadDoubleSided(
            target,
            x + a0, y1, z + a0,
            x + a0, y0, z + a0,
            x + a1, y0, z + a1,
            x + a1, y1, z + a1,
            u0, v0, u1, v1, 0.94f, glow
        )
        // Diagonal 2
        emitQuadDoubleSided(
            target,
            x + a0, y1, z + a1,
            x + a0, y0, z + a1,
            x + a1, y0, z + a0,
            x + a1, y1, z + a0,
            u0, v0, u1, v1, 0.88f, glow
        )
    }

    private fun buildWireBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        wx: Int,
        y: Int,
        wz: Int,
        glow: Float,
        getWorldBlock: (Int, Int, Int) -> Int,
        getPower: (Int, Int, Int) -> Int
    ) {
        val fx = wx.toFloat(); val fy = y.toFloat(); val fz = wz.toFloat()
        val pwr = getPower(wx, y, wz)
        val wireGlow = when {
            blockId == BlockIds.WIRE_CABLE_ON || pwr > 0 -> (0.72f + (pwr / 15f) * 0.50f)
            else -> glow
        }

        if (blockId == BlockIds.WIRE_CROSSOVER) {
            // Insulated crossover bridge: X trace low, Z trace elevated arch!
            emitFullBox(target, fx + 0.02f, fy + 0.005f, fz + 0.42f, 0.96f, 0.06f, 0.16f, BlockIds.WIRE_CABLE_ON, glow)
            emitFullBox(target, fx + 0.36f, fy + 0.06f, fz + 0.36f, 0.28f, 0.08f, 0.28f, BlockIds.SLATE, glow)
            emitFullBox(target, fx + 0.42f, fy + 0.14f, fz + 0.02f, 0.16f, 0.06f, 0.96f, BlockIds.WIRE_CABLE, glow)
            return
        }

        val tile = if (pwr > 0 || blockId == BlockIds.WIRE_CABLE_ON) BlockIds.WIRE_CABLE_ON else def.topTile
        // Center junction node
        emitFullBox(target, fx + 0.36f, fy + 0.005f, fz + 0.36f, 0.28f, 0.06f, 0.28f, tile, wireGlow)

        // Auto-connect arms to neighbors (same Y or 1 block step up/down!)
        val east = CircuitEngine.isWireConnectable(getWorldBlock(wx + 1, y, wz)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx + 1, y + 1, wz)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx + 1, y - 1, wz))
        val west = CircuitEngine.isWireConnectable(getWorldBlock(wx - 1, y, wz)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx - 1, y + 1, wz)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx - 1, y - 1, wz))
        val south = CircuitEngine.isWireConnectable(getWorldBlock(wx, y, wz + 1)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx, y + 1, wz + 1)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx, y - 1, wz + 1))
        val north = CircuitEngine.isWireConnectable(getWorldBlock(wx, y, wz - 1)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx, y + 1, wz - 1)) ||
            CircuitEngine.isWireConnectable(getWorldBlock(wx, y - 1, wz - 1))

        if (east) emitFullBox(target, fx + 0.64f, fy + 0.005f, fz + 0.43f, 0.36f, 0.055f, 0.14f, tile, wireGlow)
        if (west) emitFullBox(target, fx + 0.00f, fy + 0.005f, fz + 0.43f, 0.36f, 0.055f, 0.14f, tile, wireGlow)
        if (south) emitFullBox(target, fx + 0.43f, fy + 0.005f, fz + 0.64f, 0.14f, 0.055f, 0.36f, tile, wireGlow)
        if (north) emitFullBox(target, fx + 0.43f, fy + 0.005f, fz + 0.00f, 0.14f, 0.055f, 0.36f, tile, wireGlow)
    }

    private fun buildPlateBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        val h = when (blockId) {
            BlockIds.PRESSURE_PLATE_ON -> 0.04f
            BlockIds.PRESSURE_PLATE -> 0.085f
            BlockIds.DAYLIGHT_SENSOR, BlockIds.DAYLIGHT_SENSOR_ON -> 0.22f
            else -> 0.075f
        }
        val pad = if (blockId == BlockIds.MOSS_CARPET || blockId == BlockIds.CHERRY_PETALS) 0.01f else 0.08f
        emitFullBox(target, x + pad, y + 0.004f, z + pad, 1f - pad * 2f, h, 1f - pad * 2f, def.topTile, glow)
    }

    private fun buildCircuitNodeBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        facing: Int,
        glow: Float
    ) {
        // Logic chip base board
        emitFullBox(target, x + 0.05f, y + 0.004f, z + 0.05f, 0.90f, 0.15f, 0.90f, def.topTile, glow)
        // Raised glowing diodes oriented by facing
        val fo = when (facing and 3) {
            0 -> floatArrayOf(0.24f, 0f)
            1 -> floatArrayOf(-0.24f, 0f)
            2 -> floatArrayOf(0f, 0.24f)
            else -> floatArrayOf(0f, -0.24f)
        }
        val isOn = blockId == BlockIds.WIRE_REPEATER_ON || blockId == BlockIds.WIRE_COMPARATOR_ON ||
            blockId == BlockIds.GATE_AND_ON || blockId == BlockIds.GATE_OR_ON ||
            blockId == BlockIds.GATE_XOR_ON || blockId == BlockIds.GATE_NAND ||
            blockId == BlockIds.GATE_LATCH_ON || blockId == BlockIds.TIMER_CLOCK_ON
        val diodeTile = if (isOn) BlockIds.WIRE_CABLE_ON else BlockIds.SLATE
        val dGlow = if (isOn) 1.2f else 0.2f
        emitFullBox(target, x + 0.43f + fo[0], y + 0.15f, z + 0.43f + fo[1], 0.14f, 0.16f, 0.14f, diodeTile, dGlow)
        emitFullBox(target, x + 0.43f - fo[0], y + 0.15f, z + 0.43f - fo[1], 0.14f, 0.12f, 0.14f, diodeTile, dGlow)
    }

    private fun buildLeverBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        val isOn = blockId == BlockIds.WIRE_LEVER_ON
        // Stone plinth
        emitFullBox(target, x + 0.28f, y + 0.004f, z + 0.28f, 0.44f, 0.18f, 0.44f, BlockIds.COBBLESTONE, glow)
        // Angled handle post (offset right when ON, left when OFF)
        val dx = if (isOn) 0.14f else -0.14f
        emitFullBox(target, x + 0.43f + dx * 0.5f, y + 0.18f, z + 0.43f, 0.14f, 0.34f, 0.14f, BlockIds.OAK_PLANKS, glow)
        emitFullBox(
            target,
            x + 0.40f + dx,
            y + 0.46f,
            z + 0.40f,
            0.20f,
            0.16f,
            0.20f,
            if (isOn) BlockIds.WIRE_CABLE_ON else def.topTile,
            if (isOn) 1.15f else glow
        )
    }

    private fun buildButtonBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        val pressed = blockId == BlockIds.WIRE_BUTTON_ON
        emitFullBox(
            target,
            x + 0.32f, y + 0.004f, z + 0.32f,
            0.36f, if (pressed) 0.08f else 0.18f, 0.36f,
            def.topTile,
            if (pressed) 1.15f else glow
        )
    }

    private fun buildDoorBlock(
        target: FloatListBuffer,
        blockId: Int,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        facing: Int,
        glow: Float
    ) {
        val isOpen = blockId == BlockIds.SIGNAL_DOOR_OPEN
        val rot = (facing and 1) == 0 // true -> faces X, false -> faces Z
        val alignZ = if (isOpen) !rot else rot
        if (alignZ) {
            val zOff = if (isOpen) 0.04f else 0.42f
            emitFullBox(target, x + 0.02f, y, z + zOff, 0.96f, 0.99f, 0.16f, def.sideTile, glow)
        } else {
            val xOff = if (isOpen) 0.04f else 0.42f
            emitFullBox(target, x + xOff, y, z + 0.02f, 0.16f, 0.99f, 0.96f, def.sideTile, glow)
        }
    }

    private fun buildLanternBlock(
        target: FloatListBuffer,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        emitFullBox(target, x + 0.34f, y, z + 0.34f, 0.32f, 0.10f, 0.32f, BlockIds.SLATE, glow * 0.6f)
        emitFullBox(target, x + 0.22f, y + 0.10f, z + 0.22f, 0.56f, 0.68f, 0.56f, def.sideTile, 1.2f)
        emitFullBox(target, x + 0.32f, y + 0.78f, z + 0.32f, 0.36f, 0.14f, 0.36f, BlockIds.SLATE, glow * 0.6f)
    }

    private fun buildBarsBlock(
        target: FloatListBuffer,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        glow: Float
    ) {
        val uv = PaintTextureAtlas.tileUvBounds(def.sideTile)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        emitQuadDoubleSided(target, x, y + 1f, z + 0.5f, x, y, z + 0.5f, x + 1f, y, z + 0.5f, x + 1f, y + 1f, z + 0.5f, u0, v0, u1, v1, 0.90f, glow)
        emitQuadDoubleSided(target, x + 0.5f, y + 1f, z, x + 0.5f, y, z, x + 0.5f, y, z + 1f, x + 0.5f, y + 1f, z + 1f, u0, v0, u1, v1, 0.84f, glow)
    }

    private fun buildPistonHeadBlock(
        target: FloatListBuffer,
        def: BlockOrItemDef,
        x: Float,
        y: Float,
        z: Float,
        facing: Int,
        glow: Float
    ) {
        when (facing and 3) {
            0 -> { // +X
                emitFullBox(target, x, y + 0.36f, z + 0.36f, 0.72f, 0.28f, 0.28f, BlockIds.OAK_PLANKS, glow)
                emitFullBox(target, x + 0.72f, y + 0.04f, z + 0.04f, 0.26f, 0.92f, 0.92f, def.topTile, glow)
            }
            1 -> { // -X
                emitFullBox(target, x + 0.28f, y + 0.36f, z + 0.36f, 0.72f, 0.28f, 0.28f, BlockIds.OAK_PLANKS, glow)
                emitFullBox(target, x + 0.02f, y + 0.04f, z + 0.04f, 0.26f, 0.92f, 0.92f, def.topTile, glow)
            }
            2 -> { // +Z
                emitFullBox(target, x + 0.36f, y + 0.36f, z, 0.28f, 0.28f, 0.72f, BlockIds.OAK_PLANKS, glow)
                emitFullBox(target, x + 0.04f, y + 0.04f, z + 0.72f, 0.92f, 0.92f, 0.26f, def.topTile, glow)
            }
            else -> { // -Z
                emitFullBox(target, x + 0.36f, y + 0.36f, z + 0.28f, 0.28f, 0.28f, 0.72f, BlockIds.OAK_PLANKS, glow)
                emitFullBox(target, x + 0.04f, y + 0.04f, z + 0.02f, 0.92f, 0.92f, 0.26f, def.topTile, glow)
            }
        }
    }

    private fun emitFullBox(
        buf: FloatListBuffer,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        tileId: Int,
        glow: Float
    ) {
        for (face in 0 until 6) {
            emitBoxFace(buf, x, y, z, sx, sy, sz, face, tileId, faceShades[face], glow)
        }
    }

    private fun emitBoxFace(
        buf: FloatListBuffer,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        face: Int,
        tileId: Int,
        shade: Float,
        glow: Float
    ) {
        val uv = PaintTextureAtlas.tileUvBounds(tileId)
        val u0 = uv[0]; val v0 = uv[1]; val u1 = uv[2]; val v1 = uv[3]
        when (face) {
            0 -> { // +Y
                v(buf, x, y + sy, z, u0, v0, shade, glow)
                v(buf, x, y + sy, z + sz, u0, v1, shade, glow)
                v(buf, x + sx, y + sy, z + sz, u1, v1, shade, glow)
                v(buf, x, y + sy, z, u0, v0, shade, glow)
                v(buf, x + sx, y + sy, z + sz, u1, v1, shade, glow)
                v(buf, x + sx, y + sy, z, u1, v0, shade, glow)
            }
            1 -> { // -Y
                v(buf, x, y, z + sz, u0, v0, shade, glow)
                v(buf, x, y, z, u0, v1, shade, glow)
                v(buf, x + sx, y, z, u1, v1, shade, glow)
                v(buf, x, y, z + sz, u0, v0, shade, glow)
                v(buf, x + sx, y, z, u1, v1, shade, glow)
                v(buf, x + sx, y, z + sz, u1, v0, shade, glow)
            }
            2 -> { // +X
                v(buf, x + sx, y + sy, z + sz, u0, v0, shade, glow)
                v(buf, x + sx, y, z + sz, u0, v1, shade, glow)
                v(buf, x + sx, y, z, u1, v1, shade, glow)
                v(buf, x + sx, y + sy, z + sz, u0, v0, shade, glow)
                v(buf, x + sx, y, z, u1, v1, shade, glow)
                v(buf, x + sx, y + sy, z, u1, v0, shade, glow)
            }
            3 -> { // -X
                v(buf, x, y + sy, z, u0, v0, shade, glow)
                v(buf, x, y, z, u0, v1, shade, glow)
                v(buf, x, y, z + sz, u1, v1, shade, glow)
                v(buf, x, y + sy, z, u0, v0, shade, glow)
                v(buf, x, y, z + sz, u1, v1, shade, glow)
                v(buf, x, y + sy, z + sz, u1, v0, shade, glow)
            }
            4 -> { // +Z
                v(buf, x, y + sy, z + sz, u0, v0, shade, glow)
                v(buf, x, y, z + sz, u0, v1, shade, glow)
                v(buf, x + sx, y, z + sz, u1, v1, shade, glow)
                v(buf, x, y + sy, z + sz, u0, v0, shade, glow)
                v(buf, x + sx, y, z + sz, u1, v1, shade, glow)
                v(buf, x + sx, y + sy, z + sz, u1, v0, shade, glow)
            }
            5 -> { // -Z
                v(buf, x + sx, y + sy, z, u0, v0, shade, glow)
                v(buf, x + sx, y, z, u0, v1, shade, glow)
                v(buf, x, y, z, u1, v1, shade, glow)
                v(buf, x + sx, y + sy, z, u0, v0, shade, glow)
                v(buf, x, y, z, u1, v1, shade, glow)
                v(buf, x, y + sy, z, u1, v0, shade, glow)
            }
        }
    }

    private fun emitQuadDoubleSided(
        buf: FloatListBuffer,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        u0: Float, v0: Float, u1: Float, v1: Float,
        shade: Float, glow: Float
    ) {
        // Front winding
        v(buf, x0, y0, z0, u0, v0, shade, glow)
        v(buf, x1, y1, z1, u0, v1, shade, glow)
        v(buf, x2, y2, z2, u1, v1, shade, glow)
        v(buf, x0, y0, z0, u0, v0, shade, glow)
        v(buf, x2, y2, z2, u1, v1, shade, glow)
        v(buf, x3, y3, z3, u1, v0, shade, glow)
        // Back winding
        v(buf, x3, y3, z3, u1, v0, shade, glow)
        v(buf, x2, y2, z2, u1, v1, shade, glow)
        v(buf, x1, y1, z1, u0, v1, shade, glow)
        v(buf, x3, y3, z3, u1, v0, shade, glow)
        v(buf, x1, y1, z1, u0, v1, shade, glow)
        v(buf, x0, y0, z0, u0, v0, shade, glow)
    }

    private fun appendFace(
        buf: FloatListBuffer,
        x: Float,
        y: Float,
        z: Float,
        face: Int,
        u0: Float,
        v0: Float,
        u1: Float,
        v1: Float,
        shade: Float,
        glow: Float
    ) {
        when (face) {
            0 -> { // +Y TOP
                v(buf, x, y + 1f, z, u0, v0, shade, glow)
                v(buf, x, y + 1f, z + 1f, u0, v1, shade, glow)
                v(buf, x + 1f, y + 1f, z + 1f, u1, v1, shade, glow)
                v(buf, x, y + 1f, z, u0, v0, shade, glow)
                v(buf, x + 1f, y + 1f, z + 1f, u1, v1, shade, glow)
                v(buf, x + 1f, y + 1f, z, u1, v0, shade, glow)
            }
            1 -> { // -Y BOTTOM
                v(buf, x, y, z + 1f, u0, v0, shade, glow)
                v(buf, x, y, z, u0, v1, shade, glow)
                v(buf, x + 1f, y, z, u1, v1, shade, glow)
                v(buf, x, y, z + 1f, u0, v0, shade, glow)
                v(buf, x + 1f, y, z, u1, v1, shade, glow)
                v(buf, x + 1f, y, z + 1f, u1, v0, shade, glow)
            }
            2 -> { // +X EAST
                v(buf, x + 1f, y + 1f, z + 1f, u0, v0, shade, glow)
                v(buf, x + 1f, y, z + 1f, u0, v1, shade, glow)
                v(buf, x + 1f, y, z, u1, v1, shade, glow)
                v(buf, x + 1f, y + 1f, z + 1f, u0, v0, shade, glow)
                v(buf, x + 1f, y, z, u1, v1, shade, glow)
                v(buf, x + 1f, y + 1f, z, u1, v0, shade, glow)
            }
            3 -> { // -X WEST
                v(buf, x, y + 1f, z, u0, v0, shade, glow)
                v(buf, x, y, z, u0, v1, shade, glow)
                v(buf, x, y, z + 1f, u1, v1, shade, glow)
                v(buf, x, y + 1f, z, u0, v0, shade, glow)
                v(buf, x, y, z + 1f, u1, v1, shade, glow)
                v(buf, x, y + 1f, z + 1f, u1, v0, shade, glow)
            }
            4 -> { // +Z SOUTH
                v(buf, x, y + 1f, z + 1f, u0, v0, shade, glow)
                v(buf, x, y, z + 1f, u0, v1, shade, glow)
                v(buf, x + 1f, y, z + 1f, u1, v1, shade, glow)
                v(buf, x, y + 1f, z + 1f, u0, v0, shade, glow)
                v(buf, x + 1f, y, z + 1f, u1, v1, shade, glow)
                v(buf, x + 1f, y + 1f, z + 1f, u1, v0, shade, glow)
            }
            5 -> { // -Z NORTH
                v(buf, x + 1f, y + 1f, z, u0, v0, shade, glow)
                v(buf, x + 1f, y, z, u0, v1, shade, glow)
                v(buf, x, y, z, u1, v1, shade, glow)
                v(buf, x + 1f, y + 1f, z, u0, v0, shade, glow)
                v(buf, x, y, z, u1, v1, shade, glow)
                v(buf, x, y + 1f, z, u1, v0, shade, glow)
            }
        }
    }

    private fun v(
        buf: FloatListBuffer,
        x: Float,
        y: Float,
        z: Float,
        u: Float,
        v: Float,
        shade: Float,
        glow: Float
    ) {
        buf.add(x)
        buf.add(y)
        buf.add(z)
        buf.add(u)
        buf.add(v)
        buf.add(shade)
        buf.add(glow)
    }

    private fun buildChairBlock(target: FloatListBuffer, def: BlockOrItemDef, x: Float, y: Float, z: Float, glow: Float) {
        val legTile = def.sideTile
        emitFullBox(target, x + 0.12f, y, z + 0.12f, 0.12f, 0.44f, 0.12f, legTile, glow)
        emitFullBox(target, x + 0.76f, y, z + 0.12f, 0.12f, 0.44f, 0.12f, legTile, glow)
        emitFullBox(target, x + 0.12f, y, z + 0.76f, 0.12f, 0.44f, 0.12f, legTile, glow)
        emitFullBox(target, x + 0.76f, y, z + 0.76f, 0.12f, 0.44f, 0.12f, legTile, glow)
        emitFullBox(target, x + 0.08f, y + 0.44f, z + 0.08f, 0.84f, 0.12f, 0.84f, def.topTile, glow)
        emitFullBox(target, x + 0.08f, y + 0.56f, z + 0.76f, 0.84f, 0.42f, 0.14f, legTile, glow)
    }

    private fun buildTableBlock(target: FloatListBuffer, def: BlockOrItemDef, x: Float, y: Float, z: Float, glow: Float) {
        val legTile = def.sideTile
        emitFullBox(target, x + 0.08f, y, z + 0.08f, 0.14f, 0.84f, 0.14f, legTile, glow)
        emitFullBox(target, x + 0.78f, y, z + 0.08f, 0.14f, 0.84f, 0.14f, legTile, glow)
        emitFullBox(target, x + 0.08f, y, z + 0.78f, 0.14f, 0.84f, 0.14f, legTile, glow)
        emitFullBox(target, x + 0.78f, y, z + 0.78f, 0.14f, 0.84f, 0.14f, legTile, glow)
        emitFullBox(target, x + 0.02f, y + 0.84f, z + 0.02f, 0.96f, 0.16f, 0.96f, def.topTile, glow)
    }

    private fun buildBedBlock(target: FloatListBuffer, def: BlockOrItemDef, x: Float, y: Float, z: Float, glow: Float) {
        emitFullBox(target, x + 0.04f, y, z + 0.04f, 0.92f, 0.22f, 0.92f, BlockIds.OAK_PLANKS, glow)
        emitFullBox(target, x + 0.04f, y + 0.22f, z + 0.04f, 0.92f, 0.28f, 0.92f, def.topTile, glow)
        emitFullBox(target, x + 0.12f, y + 0.44f, z + 0.60f, 0.76f, 0.12f, 0.32f, BlockIds.WOOL_WHITE, glow)
    }
}

private class FloatListBuffer(initialCapacity: Int) {
    private var data = FloatArray(initialCapacity)
    var size: Int = 0
        private set

    fun add(value: Float) {
        if (size >= data.size) {
            data = data.copyOf(data.size * 2)
        }
        data[size++] = value
    }

    fun toFloatArray(): FloatArray = data.copyOf(size)
}
