package com.example.engine

import com.example.model.BlockIds
import com.example.model.EntityState
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.floor

/**
 * Complex Redstone-style Redwire signal & logic simulation engine.
 * Supports power levels 0..15, directional Repeaters (1..4 tick delay),
 * Comparators, AND/OR/XOR/NAND/Memory-Latch gates, Crossover Bridges,
 * Levers, Buttons, Pressure Plates, Daylight Sensors, Motion Detectors,
 * Pulse Clocks, Pistons & Sticky Pistons, Signal Doors, Lamps, Conveyors,
 * Launch Pads, Synth Note Blocks, Bolt Turrets, and TNT detonation.
 */
class CircuitEngine {
    // Facing: 0=+X (East), 1=-X (West), 2=+Z (South), 3=-Z (North)
    val facingMap = ConcurrentHashMap<Long, Int>()
    val wirePowerMap = ConcurrentHashMap<Long, Int>()
    val repeaterDelayMap = ConcurrentHashMap<Long, Int>() // 1..4 ticks
    val pulseTimerMap = ConcurrentHashMap<Long, Float>()
    val latchStateMap = ConcurrentHashMap<Long, Boolean>()
    private val repeaterQueueMap = ConcurrentHashMap<Long, ArrayDeque<Boolean>>()
    private val clockTimerMap = ConcurrentHashMap<Long, Float>()
    private val pistonCooldownMap = ConcurrentHashMap<Long, Float>()
    private val turretCooldownMap = ConcurrentHashMap<Long, Float>()
    private val trackedCircuitNodes = ConcurrentHashMap.newKeySet<Long>()

    private var circuitTickAccum = 0f
    private var solveRequested = true

    fun pack(x: Int, y: Int, z: Int): Long =
        (((x.toLong() + 0x1000000L) and 0xFFFFFFFL) shl 36) or
            ((y.toLong() and 0xFFL) shl 28) or
            ((z.toLong() + 0x1000000L) and 0xFFFFFFFL)

    fun unpackX(key: Long): Int = ((key ushr 36) and 0xFFFFFFFL).toInt() - 0x1000000
    fun unpackY(key: Long): Int = ((key ushr 28) and 0xFFL).toInt()
    fun unpackZ(key: Long): Int = (key and 0xFFFFFFFL).toInt() - 0x1000000

    fun getFacing(x: Int, y: Int, z: Int): Int = facingMap[pack(x, y, z)] ?: 2

    fun getPowerAt(x: Int, y: Int, z: Int): Int = wirePowerMap[pack(x, y, z)] ?: 0

    fun yawToFacing(yawDeg: Float): Int {
        val norm = ((yawDeg % 360f) + 360f) % 360f
        return when {
            norm in 45f..135f -> 0   // +X East
            norm in 135f..225f -> 2  // +Z South
            norm in 225f..315f -> 1  // -X West
            else -> 3                // -Z North
        }
    }

    fun facingOffset(facing: Int): IntArray = when (facing and 3) {
        0 -> intArrayOf(1, 0, 0)
        1 -> intArrayOf(-1, 0, 0)
        2 -> intArrayOf(0, 0, 1)
        else -> intArrayOf(0, 0, -1)
    }

    fun onBlockPlaced(x: Int, y: Int, z: Int, blockId: Int, playerYaw: Float) {
        val k = pack(x, y, z)
        facingMap[k] = yawToFacing(playerYaw)
        registerNodeFromWorld(x, y, z, blockId)
    }

    fun registerNodeFromWorld(x: Int, y: Int, z: Int, blockId: Int) {
        val k = pack(x, y, z)
        if (isTrackedCircuitBlock(blockId)) {
            trackedCircuitNodes.add(k)
        }
        if (blockId == BlockIds.WIRE_REPEATER || blockId == BlockIds.WIRE_REPEATER_ON) {
            repeaterDelayMap.putIfAbsent(k, 1)
        }
        if (blockId == BlockIds.TIMER_CLOCK || blockId == BlockIds.TIMER_CLOCK_ON) {
            clockTimerMap.putIfAbsent(k, 0.8f)
        }
        solveRequested = true
    }

    fun onBlockRemoved(x: Int, y: Int, z: Int) {
        val k = pack(x, y, z)
        trackedCircuitNodes.remove(k)
        wirePowerMap.remove(k)
        repeaterDelayMap.remove(k)
        pulseTimerMap.remove(k)
        latchStateMap.remove(k)
        repeaterQueueMap.remove(k)
        clockTimerMap.remove(k)
        pistonCooldownMap.remove(k)
        turretCooldownMap.remove(k)
        facingMap.remove(k)
        solveRequested = true
    }

    fun requestSolve() {
        solveRequested = true
    }

    fun discoverChunkCircuits(chunk: ChunkData) {
        val bx = chunk.cx * ChunkData.SIZE_X
        val bz = chunk.cz * ChunkData.SIZE_Z
        var found = false
        for (y in 1 until ChunkData.SIZE_Y) {
            for (lz in 0 until ChunkData.SIZE_Z) {
                for (lx in 0 until ChunkData.SIZE_X) {
                    val id = chunk.get(lx, y, lz)
                    if (isTrackedCircuitBlock(id)) {
                        trackedCircuitNodes.add(pack(bx + lx, y, bz + lz))
                        found = true
                    }
                }
            }
        }
        if (found) solveRequested = true
    }

    /**
     * Handles right-click / Place-Use interaction on circuit switches, repeaters, and doors.
     * Returns a user feedback string if interacted, or null if normal placement should proceed.
     */
    fun tryInteractBlock(
        x: Int,
        y: Int,
        z: Int,
        blockId: Int,
        setBlock: (Int, Int, Int, Int) -> Unit
    ): String? {
        val k = pack(x, y, z)
        return when (blockId) {
            BlockIds.WIRE_LEVER -> {
                setBlock(x, y, z, BlockIds.WIRE_LEVER_ON)
                trackedCircuitNodes.add(k)
                solveRequested = true
                "Signal Lever: ON"
            }
            BlockIds.WIRE_LEVER_ON -> {
                setBlock(x, y, z, BlockIds.WIRE_LEVER)
                trackedCircuitNodes.add(k)
                solveRequested = true
                "Signal Lever: OFF"
            }
            BlockIds.WIRE_BUTTON, BlockIds.WIRE_BUTTON_ON -> {
                setBlock(x, y, z, BlockIds.WIRE_BUTTON_ON)
                pulseTimerMap[k] = 0.85f
                trackedCircuitNodes.add(k)
                solveRequested = true
                "Pulse Button pressed (0.85s)"
            }
            BlockIds.WIRE_REPEATER, BlockIds.WIRE_REPEATER_ON -> {
                val nextDelay = ((repeaterDelayMap[k] ?: 1) % 4) + 1
                repeaterDelayMap[k] = nextDelay
                solveRequested = true
                "Repeater delay set to ${nextDelay}x (${nextDelay * 12}0ms)"
            }
            BlockIds.SIGNAL_DOOR -> {
                setBlock(x, y, z, BlockIds.SIGNAL_DOOR_OPEN)
                "Circuit Door opened"
            }
            BlockIds.SIGNAL_DOOR_OPEN -> {
                setBlock(x, y, z, BlockIds.SIGNAL_DOOR)
                "Circuit Door closed"
            }
            else -> null
        }
    }

    fun step(
        dt: Float,
        worldTime: Float,
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        entities: List<EntityState>,
        getBlock: (Int, Int, Int) -> Int,
        setBlock: (Int, Int, Int, Int) -> Unit,
        onDetonateTnt: (Int, Int, Int) -> Unit,
        onNotePlayed: (Int, Int, Int) -> Unit,
        onFireTurret: (Int, Int, Int, Int) -> Unit
    ) {
        if (trackedCircuitNodes.isEmpty()) return

        // Update continuous timers (buttons, pressure plates, clocks, cooldowns)
        val pulseIter = pulseTimerMap.entries.iterator()
        while (pulseIter.hasNext()) {
            val e = pulseIter.next()
            val rem = e.value - dt
            if (rem <= 0f) {
                val x = unpackX(e.key); val y = unpackY(e.key); val z = unpackZ(e.key)
                val b = getBlock(x, y, z)
                if (b == BlockIds.WIRE_BUTTON_ON) setBlock(x, y, z, BlockIds.WIRE_BUTTON)
                if (b == BlockIds.PRESSURE_PLATE_ON) setBlock(x, y, z, BlockIds.PRESSURE_PLATE)
                if (b == BlockIds.NOTE_SYNTH_ON) setBlock(x, y, z, BlockIds.NOTE_SYNTH)
                pulseIter.remove()
                solveRequested = true
            } else {
                e.setValue(rem)
            }
        }

        val pIter = pistonCooldownMap.entries.iterator()
        while (pIter.hasNext()) {
            val e = pIter.next()
            val rem = e.value - dt
            if (rem <= 0f) pIter.remove() else e.setValue(rem)
        }
        val tIter = turretCooldownMap.entries.iterator()
        while (tIter.hasNext()) {
            val e = tIter.next()
            val rem = e.value - dt
            if (rem <= 0f) tIter.remove() else e.setValue(rem)
        }

        // Check pressure plates underfoot
        val px = floor(playerX).toInt()
        val py = floor(playerY + 0.1f).toInt()
        val pz = floor(playerZ).toInt()
        for (checkY in py..(py + 1)) {
            val b = getBlock(px, checkY, pz)
            if (b == BlockIds.PRESSURE_PLATE || b == BlockIds.PRESSURE_PLATE_ON) {
                val k = pack(px, checkY, pz)
                trackedCircuitNodes.add(k)
                if (b == BlockIds.PRESSURE_PLATE) {
                    setBlock(px, checkY, pz, BlockIds.PRESSURE_PLATE_ON)
                    solveRequested = true
                }
                pulseTimerMap[k] = 0.4f
            }
        }

        circuitTickAccum += dt
        if (circuitTickAccum >= 0.12f) {
            circuitTickAccum = 0f
            updateSensorsAndClocks(worldTime, playerX, playerY, playerZ, entities, getBlock, setBlock)
            solveCircuitGraph(getBlock, setBlock, onDetonateTnt, onNotePlayed, onFireTurret)
        } else if (solveRequested) {
            solveCircuitGraph(getBlock, setBlock, onDetonateTnt, onNotePlayed, onFireTurret)
        }
    }

    private fun updateSensorsAndClocks(
        worldTime: Float,
        playerX: Float,
        playerY: Float,
        playerZ: Float,
        entities: List<EntityState>,
        getBlock: (Int, Int, Int) -> Int,
        setBlock: (Int, Int, Int, Int) -> Unit
    ) {
        val isDay = worldTime in 0.05f..0.52f
        val toRemove = ArrayList<Long>()

        for (k in trackedCircuitNodes) {
            val x = unpackX(k); val y = unpackY(k); val z = unpackZ(k)
            val id = getBlock(x, y, z)
            if (!isTrackedCircuitBlock(id)) {
                toRemove.add(k)
                continue
            }
            when (id) {
                BlockIds.DAYLIGHT_SENSOR -> if (isDay) {
                    setBlock(x, y, z, BlockIds.DAYLIGHT_SENSOR_ON)
                    solveRequested = true
                }
                BlockIds.DAYLIGHT_SENSOR_ON -> if (!isDay) {
                    setBlock(x, y, z, BlockIds.DAYLIGHT_SENSOR)
                    solveRequested = true
                }
                BlockIds.DETECTOR_BLOCK, BlockIds.DETECTOR_BLOCK_ON -> {
                    val pDistSq = (playerX - (x + 0.5f)) * (playerX - (x + 0.5f)) +
                        (playerY - y) * (playerY - y) +
                        (playerZ - (z + 0.5f)) * (playerZ - (z + 0.5f))
                    val entityNear = pDistSq < 14f || entities.any { e ->
                        val dx = e.x - (x + 0.5f); val dz = e.z - (z + 0.5f)
                        abs(e.y - y) < 3.5f && (dx * dx + dz * dz) < 14f
                    }
                    if (entityNear && id == BlockIds.DETECTOR_BLOCK) {
                        setBlock(x, y, z, BlockIds.DETECTOR_BLOCK_ON)
                        solveRequested = true
                    } else if (!entityNear && id == BlockIds.DETECTOR_BLOCK_ON) {
                        setBlock(x, y, z, BlockIds.DETECTOR_BLOCK)
                        solveRequested = true
                    }
                }
                BlockIds.TIMER_CLOCK, BlockIds.TIMER_CLOCK_ON -> {
                    val rem = (clockTimerMap[k] ?: 0.8f) - 0.12f
                    if (rem <= 0f) {
                        clockTimerMap[k] = 0.72f
                        setBlock(
                            x, y, z,
                            if (id == BlockIds.TIMER_CLOCK) BlockIds.TIMER_CLOCK_ON else BlockIds.TIMER_CLOCK
                        )
                        solveRequested = true
                    } else {
                        clockTimerMap[k] = rem
                    }
                }
                BlockIds.PRESSURE_PLATE -> {
                    val stepped = entities.any { e ->
                        floor(e.x).toInt() == x && floor(e.z).toInt() == z && abs(e.y - y) < 1.2f
                    }
                    if (stepped) {
                        setBlock(x, y, z, BlockIds.PRESSURE_PLATE_ON)
                        pulseTimerMap[k] = 0.4f
                        solveRequested = true
                    }
                }
            }
        }
        if (toRemove.isNotEmpty()) trackedCircuitNodes.removeAll(toRemove.toSet())
    }

    private fun solveCircuitGraph(
        getBlock: (Int, Int, Int) -> Int,
        setBlock: (Int, Int, Int, Int) -> Unit,
        onDetonateTnt: (Int, Int, Int) -> Unit,
        onNotePlayed: (Int, Int, Int) -> Unit,
        onFireTurret: (Int, Int, Int, Int) -> Unit
    ) {
        solveRequested = false
        val newPower = HashMap<Long, Int>()
        val bfsQueue = ArrayDeque<Pair<Long, Int>>()

        // 1. Seed all active power emitters (sources + active gates + repeaters)
        for (k in trackedCircuitNodes) {
            val x = unpackX(k); val y = unpackY(k); val z = unpackZ(k)
            val id = getBlock(x, y, z)
            if (isPowerEmitter(id)) {
                newPower[k] = 15
                emitIntoAdjacentWires(x, y, z, id, getBlock, newPower, bfsQueue)
            }
        }

        // 2. Propagate 15..1 across wires & crossover bridges
        val dirs = arrayOf(
            intArrayOf(1, 0, 0), intArrayOf(-1, 0, 0),
            intArrayOf(0, 0, 1), intArrayOf(0, 0, -1),
            intArrayOf(0, 1, 0), intArrayOf(0, -1, 0)
        )
        while (bfsQueue.isNotEmpty()) {
            val (curKey, pwr) = bfsQueue.removeFirst()
            if (pwr <= 1) continue
            val cx = unpackX(curKey); val cy = unpackY(curKey); val cz = unpackZ(curKey)
            for (d in dirs) {
                val nx = cx + d[0]; val ny = cy + d[1]; val nz = cz + d[2]
                val nid = getBlock(nx, ny, nz)
                if (nid == BlockIds.WIRE_CABLE || nid == BlockIds.WIRE_CABLE_ON) {
                    val nk = pack(nx, ny, nz)
                    val np = pwr - 1
                    if ((newPower[nk] ?: 0) < np) {
                        newPower[nk] = np
                        bfsQueue.add(nk to np)
                    }
                } else if (nid == BlockIds.WIRE_CROSSOVER && d[1] == 0) {
                    // Crossover bridge carries signal straight across without short-circuiting perpendicular wires!
                    val jx = nx + d[0]; val jz = nz + d[2]
                    val jid = getBlock(jx, ny, jz)
                    if (jid == BlockIds.WIRE_CABLE || jid == BlockIds.WIRE_CABLE_ON) {
                        val jk = pack(jx, ny, jz)
                        val np = pwr - 1
                        if ((newPower[jk] ?: 0) < np) {
                            newPower[jk] = np
                            bfsQueue.add(jk to np)
                        }
                    }
                }
            }
        }

        // 3. Update Wires & Evaluate Logic Gates / Repeaters / Actuators
        wirePowerMap.clear()
        wirePowerMap.putAll(newPower)

        val horiz = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        for (k in trackedCircuitNodes.toList()) {
            val x = unpackX(k); val y = unpackY(k); val z = unpackZ(k)
            val id = getBlock(x, y, z)
            val selfPwr = newPower[k] ?: 0

            // Count horizontal powered inputs
            var activeInputs = 0
            var maxInputPower = 0
            for (h in horiz) {
                val nx = x + h[0]; val nz = z + h[1]
                val nid = getBlock(nx, y, nz)
                val np = newPower[pack(nx, y, nz)] ?: 0
                if (np > 0 && (nid == BlockIds.WIRE_CABLE || nid == BlockIds.WIRE_CABLE_ON || isPowerEmitter(nid))) {
                    activeInputs++
                    if (np > maxInputPower) maxInputPower = np
                }
            }
            val belowPwr = newPower[pack(x, y - 1, z)] ?: 0
            if (belowPwr > 0) {
                activeInputs++
                if (belowPwr > maxInputPower) maxInputPower = belowPwr
            }

            when (id) {
                BlockIds.WIRE_CABLE -> if (selfPwr > 0) setBlock(x, y, z, BlockIds.WIRE_CABLE_ON)
                BlockIds.WIRE_CABLE_ON -> if (selfPwr == 0) setBlock(x, y, z, BlockIds.WIRE_CABLE)

                // Inverter Torch (NOT)
                BlockIds.SIGNAL_TORCH -> if (activeInputs > 0) {
                    setBlock(x, y, z, BlockIds.SIGNAL_TORCH_OFF); solveRequested = true
                }
                BlockIds.SIGNAL_TORCH_OFF -> if (activeInputs == 0) {
                    setBlock(x, y, z, BlockIds.SIGNAL_TORCH); solveRequested = true
                }

                // Repeater with 1..4 tick delay queue
                BlockIds.WIRE_REPEATER, BlockIds.WIRE_REPEATER_ON -> {
                    val f = getFacing(x, y, z)
                    val fo = facingOffset(f)
                    val backPwr = newPower[pack(x - fo[0], y, z - fo[2])] ?: maxInputPower
                    val delay = (repeaterDelayMap[k] ?: 1).coerceIn(1, 4)
                    val q = repeaterQueueMap.getOrPut(k) { ArrayDeque() }
                    q.addLast(backPwr > 0)
                    while (q.size > delay) {
                        val outState = q.removeFirst()
                        if (outState && id == BlockIds.WIRE_REPEATER) {
                            setBlock(x, y, z, BlockIds.WIRE_REPEATER_ON); solveRequested = true
                        } else if (!outState && id == BlockIds.WIRE_REPEATER_ON) {
                            setBlock(x, y, z, BlockIds.WIRE_REPEATER); solveRequested = true
                        }
                    }
                    if (q.size == delay && q.first() && id == BlockIds.WIRE_REPEATER) {
                        setBlock(x, y, z, BlockIds.WIRE_REPEATER_ON); solveRequested = true
                    } else if (q.size == delay && !q.first() && id == BlockIds.WIRE_REPEATER_ON) {
                        setBlock(x, y, z, BlockIds.WIRE_REPEATER); solveRequested = true
                    }
                }

                // Comparator (active if back input >= side max, or adjacent chest exists)
                BlockIds.WIRE_COMPARATOR, BlockIds.WIRE_COMPARATOR_ON -> {
                    val f = getFacing(x, y, z)
                    val fo = facingOffset(f)
                    val backPwr = newPower[pack(x - fo[0], y, z - fo[2])] ?: 0
                    val side1 = newPower[pack(x + fo[2], y, z - fo[0])] ?: 0
                    val side2 = newPower[pack(x - fo[2], y, z + fo[0])] ?: 0
                    val hasChest = getBlock(x - fo[0], y, z - fo[2]) == BlockIds.CHEST || getBlock(x - fo[0], y, z - fo[2]) == BlockIds.BARREL
                    val out = hasChest || (backPwr > 0 && backPwr >= maxOf(side1, side2))
                    if (out && id == BlockIds.WIRE_COMPARATOR) { setBlock(x, y, z, BlockIds.WIRE_COMPARATOR_ON); solveRequested = true }
                    if (!out && id == BlockIds.WIRE_COMPARATOR_ON) { setBlock(x, y, z, BlockIds.WIRE_COMPARATOR); solveRequested = true }
                }

                // AND, OR, XOR, NAND, SR-Latch Logic Gates
                BlockIds.GATE_AND, BlockIds.GATE_AND_ON -> {
                    val out = activeInputs >= 2
                    if (out && id == BlockIds.GATE_AND) { setBlock(x, y, z, BlockIds.GATE_AND_ON); solveRequested = true }
                    if (!out && id == BlockIds.GATE_AND_ON) { setBlock(x, y, z, BlockIds.GATE_AND); solveRequested = true }
                }
                BlockIds.GATE_OR, BlockIds.GATE_OR_ON -> {
                    val out = activeInputs >= 1
                    if (out && id == BlockIds.GATE_OR) { setBlock(x, y, z, BlockIds.GATE_OR_ON); solveRequested = true }
                    if (!out && id == BlockIds.GATE_OR_ON) { setBlock(x, y, z, BlockIds.GATE_OR); solveRequested = true }
                }
                BlockIds.GATE_XOR, BlockIds.GATE_XOR_ON -> {
                    val out = (activeInputs % 2) == 1
                    if (out && id == BlockIds.GATE_XOR) { setBlock(x, y, z, BlockIds.GATE_XOR_ON); solveRequested = true }
                    if (!out && id == BlockIds.GATE_XOR_ON) { setBlock(x, y, z, BlockIds.GATE_XOR); solveRequested = true }
                }
                BlockIds.GATE_NAND, BlockIds.GATE_NAND_OFF -> {
                    val out = activeInputs < 2
                    if (out && id == BlockIds.GATE_NAND_OFF) { setBlock(x, y, z, BlockIds.GATE_NAND); solveRequested = true }
                    if (!out && id == BlockIds.GATE_NAND) { setBlock(x, y, z, BlockIds.GATE_NAND_OFF); solveRequested = true }
                }
                BlockIds.GATE_LATCH, BlockIds.GATE_LATCH_ON -> {
                    val setSig = (newPower[pack(x + 1, y, z)] ?: 0) > 0 || (newPower[pack(x, y, z + 1)] ?: 0) > 0
                    val resetSig = (newPower[pack(x - 1, y, z)] ?: 0) > 0 || (newPower[pack(x, y, z - 1)] ?: 0) > 0
                    val cur = latchStateMap[k] ?: (id == BlockIds.GATE_LATCH_ON)
                    val next = when {
                        resetSig && !setSig -> false
                        setSig -> true
                        else -> cur
                    }
                    latchStateMap[k] = next
                    if (next && id == BlockIds.GATE_LATCH) { setBlock(x, y, z, BlockIds.GATE_LATCH_ON); solveRequested = true }
                    if (!next && id == BlockIds.GATE_LATCH_ON) { setBlock(x, y, z, BlockIds.GATE_LATCH); solveRequested = true }
                }

                // Actuators
                BlockIds.WIRE_LAMP -> if (activeInputs > 0) setBlock(x, y, z, BlockIds.WIRE_LAMP_ON)
                BlockIds.WIRE_LAMP_ON -> if (activeInputs == 0) setBlock(x, y, z, BlockIds.WIRE_LAMP)

                BlockIds.SIGNAL_DOOR -> if (activeInputs > 0) setBlock(x, y, z, BlockIds.SIGNAL_DOOR_OPEN)
                BlockIds.SIGNAL_DOOR_OPEN -> if (activeInputs == 0) setBlock(x, y, z, BlockIds.SIGNAL_DOOR)

                BlockIds.LAUNCH_PAD -> if (activeInputs > 0) setBlock(x, y, z, BlockIds.LAUNCH_PAD_ON)
                BlockIds.LAUNCH_PAD_ON -> if (activeInputs == 0) setBlock(x, y, z, BlockIds.LAUNCH_PAD)

                BlockIds.NOTE_SYNTH -> if (activeInputs > 0) {
                    setBlock(x, y, z, BlockIds.NOTE_SYNTH_ON)
                    pulseTimerMap[k] = 0.25f
                    onNotePlayed(x, y, z)
                }

                BlockIds.DISPENSER_TURRET -> if (activeInputs > 0 && !turretCooldownMap.containsKey(k)) {
                    turretCooldownMap[k] = 0.7f
                    onFireTurret(x, y, z, getFacing(x, y, z))
                }

                BlockIds.PISTON_BLOCK, BlockIds.STICKY_PISTON -> {
                    if (activeInputs > 0 && !pistonCooldownMap.containsKey(k)) {
                        val f = getFacing(x, y, z)
                        if (tryExtendPiston(x, y, z, f, id == BlockIds.STICKY_PISTON, getBlock, setBlock)) {
                            pistonCooldownMap[k] = 0.25f
                        }
                    }
                }
                BlockIds.PISTON_EXTENDED, BlockIds.STICKY_PISTON_EXTENDED -> {
                    if (activeInputs == 0 && !pistonCooldownMap.containsKey(k)) {
                        val f = getFacing(x, y, z)
                        retractPiston(x, y, z, f, id == BlockIds.STICKY_PISTON_EXTENDED, getBlock, setBlock)
                        pistonCooldownMap[k] = 0.25f
                    }
                }
            }

            // Trigger any TNT adjacent to active power
            if (selfPwr > 0 || isPowerEmitter(id)) {
                for (h in horiz) {
                    if (getBlock(x + h[0], y, z + h[1]) == BlockIds.TNT) {
                        onDetonateTnt(x + h[0], y, z + h[1])
                    }
                }
                if (getBlock(x, y + 1, z) == BlockIds.TNT) onDetonateTnt(x, y + 1, z)
            }
        }
    }

    private fun emitIntoAdjacentWires(
        x: Int,
        y: Int,
        z: Int,
        emitterId: Int,
        getBlock: (Int, Int, Int) -> Int,
        newPower: HashMap<Long, Int>,
        bfsQueue: ArrayDeque<Pair<Long, Int>>
    ) {
        val dirs = arrayOf(
            intArrayOf(1, 0, 0), intArrayOf(-1, 0, 0),
            intArrayOf(0, 0, 1), intArrayOf(0, 0, -1),
            intArrayOf(0, 1, 0), intArrayOf(0, -1, 0)
        )
        // Directional emitters (Repeaters, Comparators, Logic Gates) push primarily forward + wires at output
        val isDirectional = emitterId in setOf(
            BlockIds.WIRE_REPEATER_ON, BlockIds.WIRE_COMPARATOR_ON,
            BlockIds.GATE_AND_ON, BlockIds.GATE_OR_ON, BlockIds.GATE_XOR_ON,
            BlockIds.GATE_NAND, BlockIds.GATE_LATCH_ON
        )
        if (isDirectional) {
            val fo = facingOffset(getFacing(x, y, z))
            val ox = x + fo[0]; val oz = z + fo[2]
            val oid = getBlock(ox, y, oz)
            val ok = pack(ox, y, oz)
            if (oid == BlockIds.WIRE_CABLE || oid == BlockIds.WIRE_CABLE_ON) {
                newPower[ok] = 15
                bfsQueue.add(ok to 15)
            } else if (oid != BlockIds.AIR) {
                newPower[ok] = 15
            }
            return
        }

        for (d in dirs) {
            val nx = x + d[0]; val ny = y + d[1]; val nz = z + d[2]
            val nid = getBlock(nx, ny, nz)
            if (nid == BlockIds.WIRE_CABLE || nid == BlockIds.WIRE_CABLE_ON) {
                val nk = pack(nx, ny, nz)
                if ((newPower[nk] ?: 0) < 15) {
                    newPower[nk] = 15
                    bfsQueue.add(nk to 15)
                }
            }
        }
    }

    private fun tryExtendPiston(
        x: Int,
        y: Int,
        z: Int,
        facing: Int,
        sticky: Boolean,
        getBlock: (Int, Int, Int) -> Int,
        setBlock: (Int, Int, Int, Int) -> Unit
    ): Boolean {
        val d = facingOffset(facing)
        var pushCount = 0
        while (pushCount < 6) {
            val cx = x + d[0] * (pushCount + 1)
            val cy = y
            val cz = z + d[2] * (pushCount + 1)
            val blk = getBlock(cx, cy, cz)
            if (blk == BlockIds.AIR || blk == BlockIds.WATER) break
            if (blk == BlockIds.BEDROCK || blk == BlockIds.OBSIDIAN || blk == BlockIds.GRAVESTONE) return false
            pushCount++
        }
        if (pushCount >= 6) return false
        val endCheck = getBlock(x + d[0] * (pushCount + 1), y, z + d[2] * (pushCount + 1))
        if (endCheck != BlockIds.AIR && endCheck != BlockIds.WATER) return false

        for (i in pushCount downTo 1) {
            val sx = x + d[0] * i; val sz = z + d[2] * i
            val tx = x + d[0] * (i + 1); val tz = z + d[2] * (i + 1)
            setBlock(tx, y, tz, getBlock(sx, y, sz))
        }
        setBlock(x + d[0], y, z + d[2], BlockIds.PISTON_HEAD)
        setBlock(x, y, z, if (sticky) BlockIds.STICKY_PISTON_EXTENDED else BlockIds.PISTON_EXTENDED)
        solveRequested = true
        return true
    }

    private fun retractPiston(
        x: Int,
        y: Int,
        z: Int,
        facing: Int,
        sticky: Boolean,
        getBlock: (Int, Int, Int) -> Int,
        setBlock: (Int, Int, Int, Int) -> Unit
    ) {
        val d = facingOffset(facing)
        val hx = x + d[0]; val hz = z + d[2]
        if (getBlock(hx, y, hz) == BlockIds.PISTON_HEAD) {
            if (sticky) {
                val px = x + d[0] * 2; val pz = z + d[2] * 2
                val pulled = getBlock(px, y, pz)
                if (pulled != BlockIds.AIR && pulled != BlockIds.BEDROCK && pulled != BlockIds.OBSIDIAN) {
                    setBlock(hx, y, hz, pulled)
                    setBlock(px, y, pz, BlockIds.AIR)
                } else {
                    setBlock(hx, y, hz, BlockIds.AIR)
                }
            } else {
                setBlock(hx, y, hz, BlockIds.AIR)
            }
        }
        setBlock(x, y, z, if (sticky) BlockIds.STICKY_PISTON else BlockIds.PISTON_BLOCK)
        solveRequested = true
    }

    companion object {
        fun isPowerEmitter(blockId: Int): Boolean = blockId in setOf(
            BlockIds.POWER_BLOCK,
            BlockIds.WIRE_LEVER_ON,
            BlockIds.WIRE_BUTTON_ON,
            BlockIds.PRESSURE_PLATE_ON,
            BlockIds.DAYLIGHT_SENSOR_ON,
            BlockIds.DETECTOR_BLOCK_ON,
            BlockIds.TIMER_CLOCK_ON,
            BlockIds.SIGNAL_TORCH,
            BlockIds.WIRE_REPEATER_ON,
            BlockIds.WIRE_COMPARATOR_ON,
            BlockIds.GATE_AND_ON,
            BlockIds.GATE_OR_ON,
            BlockIds.GATE_XOR_ON,
            BlockIds.GATE_NAND,
            BlockIds.GATE_LATCH_ON
        )

        fun isWireConnectable(blockId: Int): Boolean =
            isTrackedCircuitBlock(blockId) || blockId == BlockIds.TNT

        fun isTrackedCircuitBlock(blockId: Int): Boolean =
            blockId in BlockIds.WIRE_CABLE..BlockIds.GATE_NAND ||
                blockId in BlockIds.GATE_NAND_OFF..BlockIds.DISPENSER_TURRET
    }
}
