package com.example.engine

import com.example.model.ArmorSlot
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.CreatureBehavior
import com.example.model.CustomAsset
import com.example.model.Difficulty
import com.example.model.EntityState
import com.example.model.GameMode
import com.example.model.GameOptions
import com.example.model.InventorySlot
import com.example.model.MobKind
import com.example.model.PaintedParticle
import com.example.model.ProjectileState
import com.example.model.RemotePlayerState
import com.example.model.ScriptProgram
import com.example.model.TombData
import com.example.model.ToolKind
import com.example.model.TriggerType
import com.example.model.WorldType
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameSimulation(
    val worldId: String,
    val worldName: String,
    val seed: Long,
    val worldType: WorldType,
    initialGameMode: GameMode,
    initialDifficulty: Difficulty
) {
    private val generator = WorldGenerator(seed, worldType)
    val chunks = ConcurrentHashMap<ChunkCoord, ChunkData>()
    private val chunkGenPending = ConcurrentHashMap.newKeySet<ChunkCoord>()
    private val chunkExecutor = Executors.newFixedThreadPool(2)

    @Volatile var gameMode: GameMode = initialGameMode
    @Volatile var difficulty: Difficulty = initialDifficulty

    fun toggleGameMode() {
        gameMode = if (gameMode == GameMode.CREATIVE) GameMode.SURVIVAL else GameMode.CREATIVE
        postBanner("Switched mode to ${gameMode.label}!")
    }

    // Player transform & state
    @Volatile var playerX: Float = 8.5f
    @Volatile var playerY: Float = 26.0f
    @Volatile var playerZ: Float = 8.5f
    @Volatile var playerVx: Float = 0f
    @Volatile var playerVy: Float = 0f
    @Volatile var playerVz: Float = 0f
    @Volatile var playerYaw: Float = 0f
    @Volatile var avatarBodyYaw: Float = 0f
    @Volatile var playerPitch: Float = -10f
    @Volatile var isOnGround: Boolean = false
    @Volatile var isFlying: Boolean = false
    @Volatile var isSprinting: Boolean = false
    @Volatile var isCrouching: Boolean = false
    @Volatile var isMovingOnGround: Boolean = false
    @Volatile var walkPhase: Float = 0f
    @Volatile var swingAnim: Float = 0f
    private var coyoteTimer: Float = 0f
    private var fallPeakY: Float = 26f

    // Survival vitals & death state
    @Volatile var health: Float = 20f
    @Volatile var hunger: Float = 20f
    @Volatile var oxygen: Float = 20f
    @Volatile var illnessTimer: Float = 0f
    @Volatile var playerHurtTimer: Float = 0f
    @Volatile var isPlayerDead: Boolean = false
    @Volatile var lastDeathCause: String = ""
    @Volatile var lastDeathTombCoords: String = ""
    private var hungerDrainAccum: Float = 0f
    private var chillAccum: Float = 0f
    private var tombParticleAccum: Float = 0f

    // Environment & Nightmare mechanics
    @Volatile var worldTime: Float = 0.28f
    @Volatile var isStormActive: Boolean = false
    private var stormCycleTimer: Float = 75f
    private var torchRainTimer: Float = 0f
    private var scriptTickTimer: Float = 0f
    private var mobSpawnTimer: Float = 4f
    private var lastStepScriptBlockPos: String = ""

    // Input vectors set by Compose HUD
    @Volatile var inputForward: Float = 0f
    @Volatile var inputStrafe: Float = 0f
    @Volatile var inputFlyAscend: Float = 0f
    @Volatile var isMiningHeld: Boolean = false
    @Volatile var miningProgress: Float = 0f
    @Volatile var currentTargetHit: RaycastHit? = null
    @Volatile var targetedMob: EntityState? = null
    private var mineTapSoundAccum: Float = 0f
    private var nextProjectileId: Int = 1

    // Inventory: 9 hotbar + 18 backpack = 27 slots, plus 4 Armor slots
    val inventory = Array(27) { InventorySlot() }
    val armorSlots = Array(4) { InventorySlot() } // 0=Helmet, 1=Chest, 2=Legs, 3=Boots

    @Volatile var selectedHotbarIndex: Int = 0
    val selectedItemId: Int
        get() = if (gameMode == GameMode.CREATIVE && creativeQuickItemId != BlockIds.AIR) {
            creativeQuickItemId
        } else {
            inventory[selectedHotbarIndex.coerceIn(0, 8)].itemId
        }

    @Volatile var creativeQuickItemId: Int = BlockIds.GRASS

    // Entities, Projectiles, Particles, Tombs, Remote LAN players, Scripts, Custom Assets
    private val entities = CopyOnWriteArrayList<EntityState>()
    private val projectiles = CopyOnWriteArrayList<ProjectileState>()
    private val particles = CopyOnWriteArrayList<PaintedParticle>()
    private val tombs = CopyOnWriteArrayList<TombData>()
    private val remotePlayers = ConcurrentHashMap<String, RemotePlayerState>()
    private var nextEntityUid = 1
    // Discovery Compendium & Bestiary Tracking
    val discoveredBlocks: MutableSet<Int> = java.util.Collections.synchronizedSet(
        mutableSetOf(
            BlockIds.GRASS, BlockIds.DIRT, BlockIds.STONE, BlockIds.OAK_LOG,
            BlockIds.OAK_PLANKS, BlockIds.OAK_LEAVES, BlockIds.TORCH,
            BlockIds.CRAFTING_BENCH, BlockIds.WATER
        )
    )
    val discoveredMobs: MutableSet<MobKind> = java.util.Collections.synchronizedSet(
        mutableSetOf(
            MobKind.PAINT_PUP, MobKind.BRUSH_SHEEP, MobKind.DOODLE_COW
        )
    )

    fun discoverBlock(id: Int) {
        if (id != BlockIds.AIR) {
            if (discoveredBlocks.add(id)) {
                val def = BlockCatalog.get(id)
                if (def != null && def.isBlock) {
                    postBanner("Descubierto: ${def.name}")
                }
            }
        }
    }

    fun discoverMob(mob: MobKind) {
        if (discoveredMobs.add(mob)) {
            postBanner("Nueva Criatura: ${mob.displayName}")
        }
    }

    val circuitEngine = CircuitEngine()

    @Volatile var activeScripts: List<ScriptProgram> = emptyList()
    @Volatile var customCreatures: List<CustomAsset> = emptyList()

    // HUD notifications & callbacks
    @Volatile var bannerMessage: String? = null
    @Volatile var bannerTimer: Float = 0f
    @Volatile var nearbyBench: Boolean = false
    @Volatile var nearbyFurnace: Boolean = false

    var onBlockChangedListener: ((wx: Int, wy: Int, wz: Int, blockId: Int) -> Unit)? = null

    init {
        giveStarterKit()
    }

    fun initializeSpawn(preloadedChunks: Map<ChunkCoord, ChunkData> = emptyMap()) {
        chunks.putAll(preloadedChunks)
        for (cx in -2..2) {
            for (cz in -2..2) {
                getOrGenerateChunk(cx, cz)
            }
        }
        var sy = ChunkData.SIZE_Y - 2
        while (sy > 2 && getBlock(8, sy, 8) == BlockIds.AIR) {
            sy--
        }
        playerX = 8.5f
        playerY = (sy + 1.5f).coerceAtLeast(18f)
        playerZ = 8.5f
        fallPeakY = playerY

        if (worldType != WorldType.FLAT) {
            spawnMobNearPlayer(MobKind.PAINT_PUP, distance = 5f)
            if (worldType == WorldType.NORMAL) {
                spawnMobNearPlayer(MobKind.BRUSH_SHEEP, distance = 7f)
                spawnMobNearPlayer(MobKind.DOODLE_COW, distance = 9f)
            }
        }
    }

    private fun giveStarterKit() {
        inventory[0] = InventorySlot(BlockIds.WOOD_PICKAXE, 1)
        inventory[1] = InventorySlot(BlockIds.WOOD_SWORD, 1)
        inventory[2] = InventorySlot(BlockIds.TORCH, 12)
        inventory[3] = InventorySlot(BlockIds.PAINT_APPLE, 6)
        inventory[4] = InventorySlot(BlockIds.BONE_TREAT, 4)
        inventory[5] = InventorySlot(BlockIds.OAK_PLANKS, 16)
        inventory[6] = InventorySlot(BlockIds.CRAFTING_BENCH, 1)
        inventory[7] = InventorySlot(BlockIds.GLOW_LAMP, 2)
        inventory[8] = InventorySlot(BlockIds.SCRIPT_BLOCK, 2)
    }

    fun clearInventory() {
        for (i in inventory.indices) inventory[i] = InventorySlot()
        for (i in armorSlots.indices) armorSlots[i] = InventorySlot()
    }

    fun totalDefense(): Float {
        var total = 0f
        for (slot in armorSlots) {
            if (slot.itemId != BlockIds.AIR && slot.count > 0) {
                total += BlockCatalog.get(slot.itemId)?.defensePoints ?: 0f
            }
        }
        return total
    }

    fun equipArmorFromInventory(invIndex: Int): Boolean {
        if (invIndex !in inventory.indices) return false
        val slot = inventory[invIndex]
        val def = BlockCatalog.get(slot.itemId) ?: return false
        val aSlot = def.armorSlot ?: return false
        val aIdx = aSlot.ordinal
        val previous = armorSlots[aIdx]
        armorSlots[aIdx] = InventorySlot(slot.itemId, 1)
        if (gameMode == GameMode.SURVIVAL) {
            inventory[invIndex] = if (slot.count > 1) InventorySlot(slot.itemId, slot.count - 1) else previous
            if (slot.count > 1 && previous.itemId != BlockIds.AIR) {
                giveItemToPlayer(previous.itemId, previous.count)
            }
        }
        postBanner("Equipped ${def.name} (+${def.defensePoints.toInt()} DEF)")
        return true
    }

    fun unequipArmor(armorIdx: Int) {
        if (armorIdx !in armorSlots.indices) return
        val cur = armorSlots[armorIdx]
        if (cur.itemId == BlockIds.AIR) return
        if (giveItemToPlayer(cur.itemId, 1)) {
            armorSlots[armorIdx] = InventorySlot()
        }
    }

    fun currentBiomeLabel(): String {
        val b = generator.sampleBiomeAt(floor(playerX).toInt(), floor(playerZ).toInt())
        return b.name.replace('_', ' ').lowercase().split(' ')
            .joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
    }

    fun getOrGenerateChunk(cx: Int, cz: Int): ChunkData {
        val coord = ChunkCoord(cx, cz)
        return chunks[coord] ?: synchronized(chunks) {
            chunks[coord] ?: generator.generateChunk(cx, cz).also {
                chunks[coord] = it
                circuitEngine.discoverChunkCircuits(it)
            }
        }
    }

    fun prewarmVisibleChunksAsync(radius: Int) {
        val coords = visibleChunkCoords(radius)
        for (coord in coords) {
            if (!chunks.containsKey(coord) && chunkGenPending.add(coord)) {
                chunkExecutor.execute {
                    try {
                        if (!chunks.containsKey(coord)) {
                            val generated = generator.generateChunk(coord.cx, coord.cz)
                            if (chunks.putIfAbsent(coord, generated) == null) {
                                circuitEngine.discoverChunkCircuits(generated)
                            }
                        }
                    } finally {
                        chunkGenPending.remove(coord)
                    }
                }
            }
        }
    }

    fun getBlock(wx: Int, wy: Int, wz: Int): Int {
        if (wy !in 0 until ChunkData.SIZE_Y) return BlockIds.AIR
        val cx = floor(wx / 16.0).toInt()
        val cz = floor(wz / 16.0).toInt()
        val chunk = chunks[ChunkCoord(cx, cz)] ?: return BlockIds.AIR
        val lx = ((wx % 16) + 16) % 16
        val lz = ((wz % 16) + 16) % 16
        return chunk.get(lx, wy, lz)
    }

    fun setBlock(wx: Int, wy: Int, wz: Int, blockId: Int, byPlayer: Boolean = false, fromNetwork: Boolean = false) {
        if (wy !in 1 until ChunkData.SIZE_Y) return
        val cx = floor(wx / 16.0).toInt()
        val cz = floor(wz / 16.0).toInt()
        val chunk = getOrGenerateChunk(cx, cz)
        val lx = ((wx % 16) + 16) % 16
        val lz = ((wz % 16) + 16) % 16
        chunk.set(lx, wy, lz, blockId, markModified = byPlayer || fromNetwork)

        if (lx == 0) chunks[ChunkCoord(cx - 1, cz)]?.isDirty = true
        if (lx == 15) chunks[ChunkCoord(cx + 1, cz)]?.isDirty = true
        if (lz == 0) chunks[ChunkCoord(cx, cz - 1)]?.isDirty = true
        if (lz == 15) chunks[ChunkCoord(cx, cz + 1)]?.isDirty = true
        if (CircuitEngine.isTrackedCircuitBlock(blockId)) {
            circuitEngine.registerNodeFromWorld(wx, wy, wz, blockId)
        } else if (blockId == BlockIds.AIR) {
            circuitEngine.onBlockRemoved(wx, wy, wz)
        } else if (blockId == BlockIds.TNT) {
            circuitEngine.requestSolve()
        }

        if (!fromNetwork) {
            onBlockChangedListener?.invoke(wx, wy, wz, blockId)
        }
    }

    fun visibleChunkCoords(radius: Int): List<ChunkCoord> {
        val pcx = floor(playerX / 16.0).toInt()
        val pcz = floor(playerZ / 16.0).toInt()
        val r = radius.coerceIn(2, 5)
        val list = ArrayList<ChunkCoord>((2 * r + 1) * (2 * r + 1))
        for (dx in -r..r) {
            for (dz in -r..r) {
                list.add(ChunkCoord(pcx + dx, pcz + dz))
            }
        }
        return list.sortedBy { (it.cx - pcx) * (it.cx - pcx) + (it.cz - pcz) * (it.cz - pcz) }
    }

    fun tick(dt: Float, options: GameOptions) {
        PaintSoundEngine.enabled = options.soundEnabled
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerMessage = null
        }
        if (swingAnim > 0f) {
            swingAnim = (swingAnim - dt * 4.5f).coerceAtLeast(0f)
        }
        if (playerHurtTimer > 0f) {
            playerHurtTimer = (playerHurtTimer - dt).coerceAtLeast(0f)
        }

        prewarmVisibleChunksAsync(options.renderDistanceChunks)

        val daySecs = (options.dayCycleMinutes.coerceIn(0.5f, 10f) * 60f)
        worldTime = (worldTime + dt / daySecs) % 1f

        if (difficulty == Difficulty.NIGHTMARE) {
            stormCycleTimer -= dt
            if (stormCycleTimer <= 0f) {
                isStormActive = !isStormActive
                stormCycleTimer = if (isStormActive) 45f else 85f
                postBanner(
                    if (isStormActive) "NIGHTMARE BLOOD-INK STORM! Torches extinguish & monsters surge!"
                    else "The Blood-Ink Storm recedes..."
                )
            }
        } else {
            isStormActive = false
        }

        if (!isPlayerDead) {
            updatePlayerMovement(dt, options)
            updateRaycastAndMining(dt)
            updateSurvivalVitals(dt)
            updateNightmareEnvironment(dt)
        } else {
            inputForward = 0f
            inputStrafe = 0f
            isMiningHeld = false
            miningProgress = 0f
            currentTargetHit = null
        }
        circuitEngine.step(
            dt = dt,
            worldTime = worldTime,
            playerX = playerX,
            playerY = playerY,
            playerZ = playerZ,
            entities = entities,
            getBlock = { x, y, z -> getBlock(x, y, z) },
            setBlock = { x, y, z, id -> setBlock(x, y, z, id, byPlayer = false) },
            onDetonateTnt = { tx, ty, tz -> explodeAt(tx.toFloat(), ty.toFloat(), tz.toFloat(), radius = 3) },
            onNotePlayed = { nx, ny, nz ->
                spawnParticleBurst(nx + 0.5f, ny + 1.1f, nz + 0.5f, 0xFFEC4899.toInt(), 10)
                postBanner("♪ Synth Note Ring!")
            },
            onFireTurret = { tx, ty, tz, facing ->
                val d = circuitEngine.facingOffset(facing)
                projectiles.add(
                    ProjectileState(
                        id = nextProjectileId++,
                        fromPlayer = true,
                        x = tx + 0.5f + d[0] * 0.7f,
                        y = ty + 0.65f,
                        z = tz + 0.5f + d[2] * 0.7f,
                        vx = d[0] * 18f,
                        vy = 2.0f,
                        vz = d[2] * 18f,
                        damage = 9f,
                        colorArgb = 0xFF22D3EE.toInt()
                    )
                )
                spawnParticleBurst(tx + 0.5f + d[0] * 0.6f, ty + 0.65f, tz + 0.5f + d[2] * 0.6f, 0xFF22D3EE.toInt(), 6)
            }
        )
        updateEntities(dt)
        updateProjectiles(dt)
        updateParticles(dt)
        updateTombBeacons(dt)
        updateScriptsAndSpawning(dt)
    }

    private fun updatePlayerMovement(dt: Float, options: GameOptions) {
        val inWater = VoxelPhysics.isWaterAt(playerX, playerY + 0.3f, playerZ) { x, y, z -> getBlock(x, y, z) }

        // Turn smoothly when moving left/right!
        if (options.turnWhenMoving && abs(inputStrafe) > 0.10f) {
            val turnRate = if (abs(inputForward) > 0.1f) 76f else 98f
            playerYaw = (playerYaw + inputStrafe * turnRate * dt + 360f) % 360f
        }

        val yawRad = Math.toRadians(playerYaw.toDouble())
        val fwdX = sin(yawRad).toFloat()
        val fwdZ = -cos(yawRad).toFloat()
        val rightX = cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()

        val sprintMult = if (isSprinting && !isCrouching) 1.42f else if (isCrouching) 0.58f else 1.0f
        val speed = when {
            isFlying -> 11.5f * sprintMult
            inWater -> 3.6f * sprintMult
            else -> 5.8f * sprintMult
        }
        val strafeScale = if (options.turnWhenMoving) 0.55f else 1.0f
        val moveX = (fwdX * inputForward + rightX * (inputStrafe * strafeScale))
        val moveZ = (fwdZ * inputForward + rightZ * (inputStrafe * strafeScale))
        val mag = sqrt(moveX * moveX + moveZ * moveZ)
        if (mag > 0.01f) {
            val norm = minOf(1f, mag) / mag
            val targetVx = moveX * norm * speed
            val targetVz = moveZ * norm * speed
            val accel = (dt * 14f).coerceIn(0f, 1f)
            playerVx += (targetVx - playerVx) * accel
            playerVz += (targetVz - playerVz) * accel

            // Smoothly rotate 3D avatar body yaw toward movement vector!
            val targetBodyYaw = Math.toDegrees(atan2(moveX.toDouble(), (-moveZ).toDouble())).toFloat()
            val deltaAngle = ((((targetBodyYaw - avatarBodyYaw) % 360f) + 540f) % 360f) - 180f
            avatarBodyYaw = (avatarBodyYaw + deltaAngle * (dt * 12f).coerceIn(0f, 1f) + 360f) % 360f

            if (isOnGround) {
                isMovingOnGround = true
                walkPhase += dt * (if (isSprinting) 6.5f else 4.8f)
                if (isSprinting && Random.nextFloat() < dt * 11f) {
                    particles.add(
                        PaintedParticle(
                            x = playerX + (Random.nextFloat() - 0.5f) * 0.35f,
                            y = playerY + 0.08f,
                            z = playerZ + (Random.nextFloat() - 0.5f) * 0.35f,
                            vx = -playerVx * 0.18f,
                            vy = 0.8f + Random.nextFloat() * 0.7f,
                            vz = -playerVz * 0.18f,
                            colorArgb = 0xFFD6D3D1.toInt(),
                            life = 0.32f,
                            maxLife = 0.32f,
                            size = 0.13f
                        )
                    )
                }
            } else {
                isMovingOnGround = false
            }
        } else {
            val decel = (dt * 16f).coerceIn(0f, 1f)
            playerVx *= (1f - decel)
            playerVz *= (1f - decel)
            isMovingOnGround = false
            val deltaIdle = ((((playerYaw - avatarBodyYaw) % 360f) + 540f) % 360f) - 180f
            avatarBodyYaw = (avatarBodyYaw + deltaIdle * (dt * 6f).coerceIn(0f, 1f) + 360f) % 360f
        }

        if (isOnGround) coyoteTimer = 0.14f else coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)

        if (isFlying && gameMode == GameMode.CREATIVE) {
            playerVy = inputFlyAscend * 7.8f
            fallPeakY = playerY
        } else if (inWater) {
            playerVy = (playerVy - 6.0f * dt).coerceAtLeast(-2.5f)
            if (inputFlyAscend > 0.1f) playerVy = 4.6f
            fallPeakY = playerY
        } else {
            playerVy = (playerVy - 22.0f * dt).coerceAtLeast(-24f)
            if (!isOnGround) fallPeakY = maxOf(fallPeakY, playerY)
        }

        val nextX = playerX + playerVx * dt
        if (!VoxelPhysics.collidesPlayer(nextX, playerY, playerZ) { x, y, z -> getBlock(x, y, z) }) {
            playerX = nextX
        } else if (options.autoJump && isOnGround && !isCrouching && !VoxelPhysics.collidesPlayer(nextX, playerY + 1.05f, playerZ) { x, y, z -> getBlock(x, y, z) }) {
            playerY += 1.02f
            playerX = nextX
        }

        val nextZ = playerZ + playerVz * dt
        if (!VoxelPhysics.collidesPlayer(playerX, playerY, nextZ) { x, y, z -> getBlock(x, y, z) }) {
            playerZ = nextZ
        } else if (options.autoJump && isOnGround && !isCrouching && !VoxelPhysics.collidesPlayer(playerX, playerY + 1.05f, nextZ) { x, y, z -> getBlock(x, y, z) }) {
            playerY += 1.02f
            playerZ = nextZ
        }

        val impactVy = playerVy
        val nextY = playerY + playerVy * dt
        if (!VoxelPhysics.collidesPlayer(playerX, nextY, playerZ) { x, y, z -> getBlock(x, y, z) }) {
            playerY = nextY.coerceIn(1f, ChunkData.SIZE_Y + 12f)
            isOnGround = false
        } else {
            if (impactVy < 0f) {
                val pxLand = floor(playerX).toInt()
                val pyLand = floor(playerY).toInt()
                val pzLand = floor(playerZ).toInt()
                val landBlk = getBlock(pxLand, pyLand - 1, pzLand)
                val fallDist = fallPeakY - playerY
                if (gameMode == GameMode.SURVIVAL && !inWater &&
                    landBlk != BlockIds.BOUNCE_SLIME && landBlk != BlockIds.LAUNCH_PAD_ON && landBlk != BlockIds.LAUNCH_PAD &&
                    fallDist > 4.2f && impactVy < -11.5f
                ) {
                    val fallDmg = ((fallDist - 3.5f) * 2.0f).coerceAtLeast(1f)
                    applyDamageToPlayer(fallDmg, cause = "Caída desde gran altura")
                }
                fallPeakY = playerY
                isOnGround = true
            }
            playerVy = 0f
        }

        val px = floor(playerX).toInt()
        val py = floor(playerY).toInt()
        val pz = floor(playerZ).toInt()

        // Bouncy Slime Pad or Wired Launch Pad!
        val belowBlock = getBlock(px, py - 1, pz)
        val atFeetBlock = getBlock(px, py, pz)
        if ((belowBlock == BlockIds.BOUNCE_SLIME || belowBlock == BlockIds.LAUNCH_PAD_ON || atFeetBlock == BlockIds.LAUNCH_PAD_ON) && !isCrouching) {
            playerVy = if (belowBlock == BlockIds.LAUNCH_PAD_ON || atFeetBlock == BlockIds.LAUNCH_PAD_ON) 16.5f else 13.8f
            isOnGround = false
            fallPeakY = playerY
            spawnParticleBurst(playerX, playerY, playerZ, 0xFF22D3EE.toInt(), 10)
        }

        // Conveyor Belt carry when powered!
        if (belowBlock == BlockIds.CONVEYOR_BELT && circuitEngine.getPowerAt(px, py - 1, pz) > 0) {
            val d = circuitEngine.facingOffset(circuitEngine.getFacing(px, py - 1, pz))
            val cx = playerX + d[0] * 3.4f * dt
            val cz = playerZ + d[2] * 3.4f * dt
            if (!VoxelPhysics.collidesPlayer(cx, playerY, cz) { x, y, z -> getBlock(x, y, z) }) {
                playerX = cx; playerZ = cz
            }
        }

        var foundBench = false
        var foundFurnace = false
        for (dx in -3..3) {
            for (dy in -2..2) {
                for (dz in -3..3) {
                    val b = getBlock(px + dx, py + dy, pz + dz)
                    if (b == BlockIds.CRAFTING_BENCH) foundBench = true
                    if (b == BlockIds.FURNACE) foundFurnace = true
                }
            }
        }
        nearbyBench = foundBench
        nearbyFurnace = foundFurnace

        if (belowBlock == BlockIds.SCRIPT_BLOCK) {
            val key = "$px,$py,$pz"
            if (key != lastStepScriptBlockPos) {
                lastStepScriptBlockPos = key
                ScriptEngine.evaluateTrigger(TriggerType.ON_PLAYER_TOUCH, activeScripts, this)
            }
        } else {
            lastStepScriptBlockPos = ""
        }
    }

    fun jump() {
        if (isPlayerDead) return
        val inWater = VoxelPhysics.isWaterAt(playerX, playerY + 0.3f, playerZ) { x, y, z -> getBlock(x, y, z) }
        if (isOnGround || coyoteTimer > 0f || inWater) {
            playerVy = if (inWater) 5.5f else 8.6f
            isOnGround = false
            coyoteTimer = 0f
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.JUMP)
        }
    }

    fun toggleFly() {
        if (isPlayerDead) return
        if (gameMode == GameMode.CREATIVE) {
            isFlying = !isFlying
            if (isFlying) playerVy = 2.5f
        }
    }

    fun currentTargetBreakTimeSec(): Float {
        val hit = currentTargetHit ?: return 0f
        return if (gameMode == GameMode.CREATIVE) 0f else BlockCatalog.estimateBreakSeconds(hit.blockId, selectedItemId)
    }

    private fun updateRaycastAndMining(dt: Float) {
        val eyeOffset = if (isCrouching) 1.28f else 1.52f
        val hit = VoxelPhysics.raycastBlock(
            playerX, playerY + eyeOffset, playerZ,
            playerYaw, playerPitch,
            maxDist = 5.5f
        ) { x, y, z -> getBlock(x, y, z) }
        currentTargetHit = hit

        val dir = VoxelPhysics.lookVector(playerYaw, playerPitch)
        targetedMob = entities.filter { e ->
            val dx = e.x - playerX
            val dy = (e.y + 0.7f) - (playerY + eyeOffset)
            val dz = e.z - playerZ
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            val dot = (dx * dir[0] + dy * dir[1] + dz * dir[2]) / dist.coerceAtLeast(0.01f)
            dist < 4.8f && dot > 0.74f
        }.minByOrNull { e ->
            val dx = e.x - playerX; val dz = e.z - playerZ
            dx * dx + dz * dz
        }

        if (isMiningHeld && hit != null) {
            swingAnim = 1f
            if (gameMode == GameMode.CREATIVE) {
                breakBlockAt(hit.bx, hit.by, hit.bz, hit.blockId)
                isMiningHeld = false
                miningProgress = 0f
            } else {
                if (hit.blockId == BlockIds.BEDROCK) {
                    miningProgress = 0f
                    return
                }
                val duration = BlockCatalog.estimateBreakSeconds(hit.blockId, selectedItemId)
                miningProgress += dt / duration
                mineTapSoundAccum += dt
                if (mineTapSoundAccum >= 0.16f) {
                    mineTapSoundAccum = 0f
                    PaintSoundEngine.play(PaintSoundEngine.SoundFx.MINE_TAP)
                    val tapCol = (BlockCatalog.get(hit.blockId)?.primaryColorHex ?: 0xFF94A3B8).toInt()
                    val px = hit.bx + 0.5f + hit.nx * 0.45f
                    val py = hit.by + 0.5f + hit.ny * 0.45f
                    val pz = hit.bz + 0.5f + hit.nz * 0.45f
                    for (k in 0 until 4) {
                        particles.add(
                            PaintedParticle(
                                x = px, y = py, z = pz,
                                vx = (Random.nextFloat() - 0.5f) * 1.6f + hit.nx * 0.9f,
                                vy = Random.nextFloat() * 1.5f + 0.4f,
                                vz = (Random.nextFloat() - 0.5f) * 1.6f + hit.nz * 0.9f,
                                colorArgb = tapCol,
                                life = 0.32f, maxLife = 0.32f, size = 0.08f
                            )
                        )
                    }
                }
                if (miningProgress >= 1f) {
                    breakBlockAt(hit.bx, hit.by, hit.bz, hit.blockId)
                    miningProgress = 0f
                    mineTapSoundAccum = 0f
                }
            }
        } else {
            miningProgress = 0f
            mineTapSoundAccum = 0f
        }
    }

    fun tapBreakOrAttack() {
        if (isPlayerDead) return
        swingAnim = 1f
        val dir = VoxelPhysics.lookVector(playerYaw, playerPitch)
        val targetMob = entities.minByOrNull { e ->
            val dx = e.x - playerX
            val dy = (e.y + 0.7f) - (playerY + 1.4f)
            val dz = e.z - playerZ
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            val dot = (dx * dir[0] + dy * dir[1] + dz * dir[2]) / dist.coerceAtLeast(0.01f)
            if (dist < 4.5f && dot > 0.62f) dist else 999f
        }
        if (targetMob != null) {
            val dx = targetMob.x - playerX
            val dz = targetMob.z - playerZ
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < 4.5f) {
                if (targetMob.customBehavior == CreatureBehavior.TAMEABLE && !targetMob.isTamed &&
                    (selectedItemId == BlockIds.BONE_TREAT || selectedItemId == BlockIds.RAW_MEAT || selectedItemId == BlockIds.SAKURA_MOCHI)
                ) {
                    targetMob.isTamed = true
                    consumeSelectedItem(1)
                    PaintSoundEngine.play(PaintSoundEngine.SoundFx.TAME_HEART)
                    spawnParticleBurst(targetMob.x, targetMob.y + 0.8f, targetMob.z, 0xFFEF4444.toInt(), 16)
                    postBanner("Tamed ${targetMob.customName ?: targetMob.kind.displayName}! Tap again to Sit/Follow.")
                    return
                }
                val heldDef = BlockCatalog.get(selectedItemId)
                if (targetMob.isTamed && (heldDef == null || heldDef.toolKind == ToolKind.NONE)) {
                    targetMob.isSitting = !targetMob.isSitting
                    PaintSoundEngine.play(PaintSoundEngine.SoundFx.CIRCUIT_CLICK)
                    postBanner("${targetMob.customName ?: targetMob.kind.displayName} is now ${if (targetMob.isSitting) "Sitting" else "Following"}.")
                    return
                }
                val baseDmg = heldDef?.attackDamage ?: 3f
                val isCrit = !isOnGround && playerVy < -0.4f
                val finalDmg = if (isCrit) baseDmg * 1.5f else baseDmg
                damageEntity(targetMob, finalDmg, isCrit = isCrit, applyKnockback = true)
                return
            }
        }

        // Fire ranged projectile if holding a Bow / Staff / Spear / Paintbrush and not targeting a close block
        val heldDef = BlockCatalog.get(selectedItemId)
        val hit = currentTargetHit
        if (heldDef != null && heldDef.isRanged && (hit == null || heldDef.toolKind == ToolKind.BOW || heldDef.toolKind == ToolKind.STAFF)) {
            firePlayerProjectile(heldDef.attackDamage, heldDef.projectileColorHex.toInt())
            return
        }

        if (hit == null) return
        if (gameMode == GameMode.CREATIVE || (BlockCatalog.get(hit.blockId)?.hardness ?: 99f) <= 0.6f) {
            breakBlockAt(hit.bx, hit.by, hit.bz, hit.blockId)
        }
    }

    fun firePlayerProjectile(damage: Float, colorArgb: Int) {
        val dir = VoxelPhysics.lookVector(playerYaw, playerPitch)
        val eyeOffset = if (isCrouching) 1.28f else 1.52f
        val spd = 22f
        projectiles.add(
            ProjectileState(
                id = nextProjectileId++,
                fromPlayer = true,
                x = playerX + dir[0] * 0.6f,
                y = playerY + eyeOffset + dir[1] * 0.6f,
                z = playerZ + dir[2] * 0.6f,
                vx = dir[0] * spd,
                vy = dir[1] * spd + 1.2f,
                vz = dir[2] * spd,
                damage = damage,
                colorArgb = colorArgb
            )
        )
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.SHOOT)
        spawnParticleBurst(playerX + dir[0], playerY + eyeOffset, playerZ + dir[2], colorArgb, 5)
    }

    fun placeOrUseSelected() {
        if (isPlayerDead) return
        swingAnim = 1f
        val itemDef = BlockCatalog.get(selectedItemId)

        // Equip armor directly on Use if holding an armor item
        if (itemDef != null && itemDef.armorSlot != null) {
            val idx = selectedHotbarIndex.coerceIn(0, 8)
            if (gameMode == GameMode.CREATIVE) {
                armorSlots[itemDef.armorSlot.ordinal] = InventorySlot(itemDef.id, 1)
                postBanner("Equipped ${itemDef.name} (+${itemDef.defensePoints.toInt()} DEF)")
            } else {
                equipArmorFromInventory(idx)
            }
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.BLOCK_PLACE)
            return
        }

        // Eat food in Survival
        if (itemDef != null && itemDef.foodRestore > 0 && gameMode == GameMode.SURVIVAL && hunger < 20f) {
            hunger = (hunger + itemDef.foodRestore).coerceAtMost(20f)
            health = (health + itemDef.foodRestore * 0.4f).coerceAtMost(20f)
            if (itemDef.isRawFood && difficulty == Difficulty.NIGHTMARE && Random.nextFloat() < 0.45f) {
                illnessTimer = 8f
                postBanner("Nightmare Illness! Cook meat in a Furnace!")
            }
            consumeSelectedItem(1)
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.EAT)
            spawnParticleBurst(playerX, playerY + 1.3f, playerZ, 0xFF4ADE80.toInt(), 8)
            return
        }

        // Boss Summon Sigils
        if (selectedItemId == BlockIds.TITAN_SUMMON_SIGIL) {
            spawnMobNearPlayer(MobKind.CANVAS_TITAN, distance = 8f)
            consumeSelectedItem(1)
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.EXPLOSION)
            postBanner("THE CANVAS TITAN HAS AWAKENED!")
            return
        }
        if (selectedItemId == BlockIds.VOID_SUMMON_SIGIL) {
            spawnMobNearPlayer(MobKind.VOID_SCRIBBLER, distance = 9f)
            consumeSelectedItem(1)
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.EXPLOSION)
            postBanner("THE VOID SCRIBBLER DESCENDS!")
            return
        }

        // Spawn Eggs
        if (selectedItemId in BlockIds.SPAWN_EGG_START..BlockIds.SPAWN_EGG_END) {
            val mobIndex = selectedItemId - BlockIds.SPAWN_EGG_START
            val kinds = MobKind.values()
            if (mobIndex in kinds.indices) {
                val mobKind = kinds[mobIndex]
                spawnMobNearPlayer(mobKind, distance = 4.5f)
                if (gameMode == GameMode.SURVIVAL) consumeSelectedItem(1)
                PaintSoundEngine.play(PaintSoundEngine.SoundFx.BLOCK_PLACE)
                postBanner("Spawned ${mobKind.displayName}!")
            }
            return
        }

        // Firearms & Vehicles
        if (selectedItemId == BlockIds.REVOLVER) {
            firePlayerProjectile(26f, 0xFF94A3B8.toInt())
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.SHOOT)
            return
        }
        if (selectedItemId == BlockIds.SHOTGUN) {
            firePlayerProjectile(38f, 0xFFF59E0B.toInt())
            firePlayerProjectile(38f, 0xFFF59E0B.toInt())
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.EXPLOSION)
            return
        }
        if (selectedItemId == BlockIds.ASSAULT_RIFLE) {
            firePlayerProjectile(30f, 0xFF22D3EE.toInt())
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.SHOOT)
            return
        }
        if (selectedItemId == BlockIds.PAINT_CAR || selectedItemId == BlockIds.MOTORBIKE) {
            postBanner("Riding vehicle! Vroom vroom!")
            spawnParticleBurst(playerX, playerY + 0.5f, playerZ, 0xFF2563EB.toInt(), 12)
            return
        }

        // Ranged Bow / Staff fires on Use!
        if (itemDef != null && itemDef.isRanged) {
            firePlayerProjectile(itemDef.attackDamage, itemDef.projectileColorHex.toInt())
            return
        }

        val hit = currentTargetHit ?: return

        // Interact with circuit switches / repeaters / doors first
        val circuitFeedback = circuitEngine.tryInteractBlock(hit.bx, hit.by, hit.bz, hit.blockId) { wx, wy, wz, id ->
            setBlock(wx, wy, wz, id, byPlayer = true)
        }
        if (circuitFeedback != null) {
            PaintSoundEngine.play(PaintSoundEngine.SoundFx.CIRCUIT_CLICK)
            postBanner(circuitFeedback)
            return
        }

        // Recover Death Gravestone on tap/interact!
        if (hit.blockId == BlockIds.GRAVESTONE) {
            if (recoverTombAt(hit.bx, hit.by, hit.bz)) {
                setBlock(hit.bx, hit.by, hit.bz, BlockIds.AIR, byPlayer = true)
                PaintSoundEngine.play(PaintSoundEngine.SoundFx.RESPAWN)
                return
            }
        }

        if (hit.blockId == BlockIds.BOSS_ALTAR) {
            val boss = if (entities.any { it.kind == MobKind.CANVAS_TITAN }) MobKind.VOID_SCRIBBLER else MobKind.CANVAS_TITAN
            if (entities.count { it.kind.isBoss } < 2) {
                spawnMobNearPlayer(boss, distance = 7f)
                PaintSoundEngine.play(PaintSoundEngine.SoundFx.EXPLOSION)
                postBanner("${boss.displayName} summoned from the Boss Altar!")
            }
            return
        }

        if (hit.blockId == BlockIds.TNT) {
            explodeAt(hit.bx.toFloat(), hit.by.toFloat(), hit.bz.toFloat(), radius = 3)
            return
        }

        if (hit.blockId == BlockIds.SCRIPT_BLOCK) {
            ScriptEngine.evaluateTrigger(TriggerType.ON_PLAYER_TOUCH, activeScripts, this)
        }

        if (itemDef == null || !itemDef.isBlock) return
        val px = hit.bx + hit.nx
        val py = hit.by + hit.ny
        val pz = hit.bz + hit.nz
        if (py !in 1 until ChunkData.SIZE_Y) return
        if (itemDef.solid && abs(px + 0.5f - playerX) < 0.65f && abs(pz + 0.5f - playerZ) < 0.65f && py in floor(playerY).toInt()..floor(playerY + 1.6f).toInt()) {
            return
        }
        setBlock(px, py, pz, itemDef.id, byPlayer = true)
        circuitEngine.onBlockPlaced(px, py, pz, itemDef.id, playerYaw)
        // Creative has UNLIMITED blocks! Only consume in Survival.
        if (gameMode == GameMode.SURVIVAL) {
            consumeSelectedItem(1)
        }
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.BLOCK_PLACE)
        spawnParticleBurst(px + 0.5f, py + 0.5f, pz + 0.5f, itemDef.primaryColorHex.toInt(), 6)
        ScriptEngine.evaluateTrigger(TriggerType.ON_BLOCK_PLACED, activeScripts, this)
    }

    private fun breakBlockAt(bx: Int, by: Int, bz: Int, blockId: Int) {
        if (blockId == BlockIds.BEDROCK && gameMode != GameMode.CREATIVE) return
        val def = BlockCatalog.get(blockId)
        setBlock(bx, by, bz, BlockIds.AIR, byPlayer = true)
        circuitEngine.onBlockRemoved(bx, by, bz)
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.BLOCK_BREAK)
        val color = (def?.primaryColorHex ?: 0xFF94A3B8).toInt()
        spawnParticleBurst(bx + 0.5f, by + 0.5f, bz + 0.5f, color, 14)
        discoverBlock(blockId)

        if (blockId == BlockIds.GRAVESTONE && recoverTombAt(bx, by, bz)) {
            ScriptEngine.evaluateTrigger(TriggerType.ON_BLOCK_BROKEN, activeScripts, this)
            return
        }

        if (gameMode == GameMode.SURVIVAL) {
            val canDrop = BlockCatalog.canHarvestDrop(blockId, selectedItemId)
            if (!canDrop) {
                val toolName = def?.preferredTool?.name ?: "Herramienta"
                val tierReq = def?.requiredTier ?: 1
                postBanner("¡Herramienta insuficiente! Requiere $toolName Tier $tierReq")
                spawnParticleBurst(bx + 0.5f, by + 0.5f, bz + 0.5f, 0xFF64748B.toInt(), 10)
                ScriptEngine.evaluateTrigger(TriggerType.ON_BLOCK_BROKEN, activeScripts, this)
                return
            }
            val dropId = when (blockId) {
                BlockIds.STONE -> BlockIds.COBBLESTONE
                BlockIds.GRASS, BlockIds.SAVANNA_GRASS, BlockIds.SAGE_GRASS, BlockIds.LAVENDER_GRASS, BlockIds.AUTUMN_GRASS -> BlockIds.DIRT
                BlockIds.COAL_ORE -> BlockIds.COAL_CHUNK
                BlockIds.COBALT_ORE -> BlockIds.COBALT_GEM
                BlockIds.PRISMITE_ORE -> BlockIds.PRISMITE_SHARD
                BlockIds.EMBERSTONE_ORE -> BlockIds.EMBERSTONE_GEM
                BlockIds.AMETHYST_BLOCK, BlockIds.AMETHYST_CLUSTER -> BlockIds.AMETHYST_SHARD
                BlockIds.WIRE_CABLE_ON -> BlockIds.WIRE_CABLE
                BlockIds.WIRE_LEVER_ON -> BlockIds.WIRE_LEVER
                BlockIds.WIRE_BUTTON_ON -> BlockIds.WIRE_BUTTON
                BlockIds.PRESSURE_PLATE_ON -> BlockIds.PRESSURE_PLATE
                BlockIds.DAYLIGHT_SENSOR_ON -> BlockIds.DAYLIGHT_SENSOR
                BlockIds.DETECTOR_BLOCK_ON -> BlockIds.DETECTOR_BLOCK
                BlockIds.TIMER_CLOCK_ON -> BlockIds.TIMER_CLOCK
                BlockIds.SIGNAL_TORCH_OFF -> BlockIds.SIGNAL_TORCH
                BlockIds.WIRE_REPEATER_ON -> BlockIds.WIRE_REPEATER
                BlockIds.WIRE_COMPARATOR_ON -> BlockIds.WIRE_COMPARATOR
                BlockIds.GATE_AND_ON -> BlockIds.GATE_AND
                BlockIds.GATE_OR_ON -> BlockIds.GATE_OR
                BlockIds.GATE_XOR_ON -> BlockIds.GATE_XOR
                BlockIds.GATE_NAND_OFF -> BlockIds.GATE_NAND
                BlockIds.GATE_LATCH_ON -> BlockIds.GATE_LATCH
                BlockIds.WIRE_LAMP_ON -> BlockIds.WIRE_LAMP
                BlockIds.PISTON_EXTENDED -> BlockIds.PISTON_BLOCK
                BlockIds.STICKY_PISTON_EXTENDED -> BlockIds.STICKY_PISTON
                BlockIds.SIGNAL_DOOR_OPEN -> BlockIds.SIGNAL_DOOR
                BlockIds.NOTE_SYNTH_ON -> BlockIds.NOTE_SYNTH
                BlockIds.LAUNCH_PAD_ON -> BlockIds.LAUNCH_PAD
                BlockIds.PISTON_HEAD -> BlockIds.AIR
                BlockIds.OAK_LEAVES, BlockIds.BIRCH_LEAVES -> if (Random.nextFloat() < 0.25f) BlockIds.PAINT_APPLE else BlockIds.AIR
                BlockIds.SAKURA_LEAVES -> if (Random.nextFloat() < 0.30f) BlockIds.SAKURA_MOCHI else BlockIds.SAKURA_LEAVES
                else -> blockId
            }
            if (dropId != BlockIds.AIR) {
                giveItemToPlayer(dropId, 1)
            }
        }
        ScriptEngine.evaluateTrigger(TriggerType.ON_BLOCK_BROKEN, activeScripts, this)
    }

    private fun applyDamageToPlayer(rawDmg: Float, cause: String = "Eliminado en combate") {
        if (gameMode != GameMode.SURVIVAL || isPlayerDead) return
        val def = totalDefense()
        val mitigation = (def / 28f).coerceIn(0f, 0.78f)
        val finalDmg = (rawDmg * (1f - mitigation)).coerceAtLeast(0.4f)
        health = (health - finalDmg).coerceAtLeast(0f)
        playerHurtTimer = 0.35f
        lastDeathCause = cause
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.PLAYER_HURT)
        spawnParticleBurst(playerX, playerY + 1f, playerZ, 0xFFDC2626.toInt(), 8)
        if (health <= 0f) {
            handleSurvivalDeath(cause)
        }
    }

    private fun updateSurvivalVitals(dt: Float) {
        if (gameMode == GameMode.CREATIVE) {
            health = 20f
            hunger = 20f
            oxygen = 20f
            illnessTimer = 0f
            isPlayerDead = false
            return
        }

        val drainMult = (if (difficulty == Difficulty.NIGHTMARE) 0.14f else 0.08f) * (if (isSprinting) 1.5f else 1f)
        hungerDrainAccum += dt * drainMult
        if (hungerDrainAccum >= 1f) {
            hungerDrainAccum = 0f
            if (hunger > 0f) hunger = (hunger - 0.5f).coerceAtLeast(0f)
        }
        if (hunger >= 16f && health < 20f) {
            health = (health + dt * 0.4f).coerceAtMost(20f)
        } else if (hunger <= 0f) {
            health = (health - dt * 0.7f).coerceAtLeast(0f)
            if (health <= 0f) lastDeathCause = "Muerto de hambre"
        }

        val headInWater = VoxelPhysics.isWaterAt(playerX, playerY + 1.55f, playerZ) { x, y, z -> getBlock(x, y, z) }
        if (headInWater) {
            oxygen = (oxygen - dt * 2.0f).coerceAtLeast(0f)
            if (oxygen <= 0f) {
                health = (health - dt * 2.5f).coerceAtLeast(0f)
                if (health <= 0f) lastDeathCause = "Ahogado bajo el agua"
            }
        } else {
            oxygen = (oxygen + dt * 5f).coerceAtMost(20f)
        }

        if (illnessTimer > 0f) {
            illnessTimer -= dt
            health = (health - dt * 0.8f).coerceAtLeast(1f)
        }

        val blockAtFeet = getBlock(floor(playerX).toInt(), floor(playerY).toInt(), floor(playerZ).toInt())
        if (blockAtFeet == BlockIds.LAVA) {
            applyDamageToPlayer(dt * 6f, cause = "Calcinado en lava")
        } else if (blockAtFeet == BlockIds.INK_SLUDGE) {
            applyDamageToPlayer(dt * 3f, cause = "Disuelto en tinta oscura")
        }

        if (health <= 0f && !isPlayerDead) {
            handleSurvivalDeath(lastDeathCause.ifBlank { "Eliminado en supervivencia" })
        }
    }

    fun handleSurvivalDeath(cause: String = lastDeathCause.ifBlank { "Eliminado en combate" }) {
        if (isPlayerDead) return
        val tx = floor(playerX).toInt()
        val ty = floor(playerY).toInt().coerceIn(2, ChunkData.SIZE_Y - 4)
        val tz = floor(playerZ).toInt()

        val savedItems = inventory.filter { it.itemId != BlockIds.AIR && it.count > 0 }
        val savedArmor = armorSlots.filter { it.itemId != BlockIds.AIR && it.count > 0 }

        if (savedItems.isNotEmpty() || savedArmor.isNotEmpty()) {
            setBlock(tx, ty, tz, BlockIds.GRAVESTONE, byPlayer = true)
            setBlock(tx, ty + 1, tz, BlockIds.AIR, byPlayer = true)
            tombs.add(
                TombData(
                    id = UUID.randomUUID().toString(),
                    x = tx, y = ty, z = tz,
                    items = savedItems,
                    armor = savedArmor
                )
            )
            clearInventory()
            lastDeathTombCoords = "($tx, $ty, $tz)"
            spawnParticleBurst(tx + 0.5f, ty + 1.0f, tz + 0.5f, 0xFF22D3EE.toInt(), 24)
            postBanner("¡Has muerto! Tumba guardada en ($tx, $ty, $tz).")
        } else {
            lastDeathTombCoords = ""
            postBanner("¡Has muerto! Pulsa Reaparecer para volver al mundo.")
        }

        health = 0f
        playerVx = 0f
        playerVy = 0f
        playerVz = 0f
        isMiningHeld = false
        miningProgress = 0f
        lastDeathCause = cause
        isPlayerDead = true
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.DEATH)
    }

    fun respawnFromDeath() {
        health = 20f
        hunger = 18f
        oxygen = 20f
        illnessTimer = 0f
        playerHurtTimer = 0f
        isPlayerDead = false
        playerVx = 0f
        playerVy = 0f
        playerVz = 0f
        playerX = 8.5f
        var sy = ChunkData.SIZE_Y - 2
        while (sy > 2 && getBlock(8, sy, 8) == BlockIds.AIR) sy--
        playerY = (sy + 1.5f).coerceAtLeast(18f)
        playerZ = 8.5f
        fallPeakY = playerY
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.RESPAWN)
        if (lastDeathTombCoords.isNotBlank()) {
            postBanner("¡Reaparecido! Recupera tu tumba en $lastDeathTombCoords.")
        } else {
            postBanner("¡Has reaparecido en el punto inicial!")
        }
    }

    fun recoverTombAt(bx: Int, by: Int, bz: Int): Boolean {
        val match = tombs.firstOrNull { it.x == bx && it.y == by && it.z == bz }
            ?: tombs.firstOrNull { abs(it.x - bx) <= 1 && abs(it.y - by) <= 1 && abs(it.z - bz) <= 1 }
            ?: return false
        for (slot in match.items) {
            giveItemToPlayer(slot.itemId, slot.count)
        }
        for (a in match.armor) {
            val def = BlockCatalog.get(a.itemId)
            val aIdx = def?.armorSlot?.ordinal
            if (aIdx != null && armorSlots[aIdx].itemId == BlockIds.AIR) {
                armorSlots[aIdx] = a
            } else {
                giveItemToPlayer(a.itemId, a.count)
            }
        }
        tombs.remove(match)
        spawnParticleBurst(bx + 0.5f, by + 0.8f, bz + 0.5f, 0xFFFACC15.toInt(), 24)
        postBanner("¡Items recuperados de tu tumba (${match.items.size + match.armor.size} stacks)!")
        return true
    }

    fun loadTombs(list: List<TombData>) {
        tombs.clear()
        tombs.addAll(list)
    }

    fun tombsSnapshot(): List<TombData> = tombs.toList()

    private fun updateTombBeacons(dt: Float) {
        if (tombs.isEmpty()) return
        tombParticleAccum += dt
        if (tombParticleAccum >= 0.45f) {
            tombParticleAccum = 0f
            for (t in tombs) {
                particles.add(
                    PaintedParticle(
                        x = t.x + 0.5f + (Random.nextFloat() - 0.5f) * 0.3f,
                        y = t.y + 1.1f,
                        z = t.z + 0.5f + (Random.nextFloat() - 0.5f) * 0.3f,
                        vx = 0f, vy = 2.6f, vz = 0f,
                        colorArgb = 0xFF22D3EE.toInt(),
                        life = 1.1f,
                        maxLife = 1.1f,
                        size = 0.18f
                    )
                )
            }
        }
    }

    private fun updateNightmareEnvironment(dt: Float) {
        if (difficulty != Difficulty.NIGHTMARE || gameMode == GameMode.CREATIVE) return

        if (isStormActive) {
            torchRainTimer += dt
            if (torchRainTimer > 3.5f) {
                torchRainTimer = 0f
                val px = floor(playerX).toInt()
                val py = floor(playerY).toInt()
                val pz = floor(playerZ).toInt()
                loop@ for (dx in -6..6) {
                    for (dy in -3..4) {
                        for (dz in -6..6) {
                            if (getBlock(px + dx, py + dy, pz + dz) == BlockIds.TORCH) {
                                setBlock(px + dx, py + dy, pz + dz, BlockIds.AIR)
                                spawnParticleBurst(px + dx + 0.5f, py + dy + 0.5f, pz + dz + 0.5f, 0xFF475569.toInt(), 8)
                                postBanner("Storm extinguished a Torch! Use Prismite Lamps!")
                                break@loop
                            }
                        }
                    }
                }
            }
        }

        if (playerY < 16f) {
            val px = floor(playerX).toInt()
            val py = floor(playerY).toInt()
            val pz = floor(playerZ).toInt()
            var hasLight = false
            for (dx in -5..5) {
                for (dy in -3..3) {
                    for (dz in -5..5) {
                        val def = BlockCatalog.get(getBlock(px + dx, py + dy, pz + dz))
                        if (def != null && def.lightLevel >= 10) hasLight = true
                    }
                }
            }
            if (!hasLight) {
                chillAccum += dt
                if (chillAccum > 4f) {
                    chillAccum = 0f
                    applyDamageToPlayer(1.5f)
                    postBanner("Nightmare Darkness Chill! Place a Lamp or Torch!")
                }
            } else {
                chillAccum = 0f
            }
        }
    }

    private fun updateEntities(dt: Float) {
        val iter = entities.iterator()
        val toRemove = ArrayList<EntityState>()

        while (iter.hasNext()) {
            val e = iter.next()
            if (e.hp <= 0f) {
                toRemove.add(e)
                continue
            }
            if (e.hurtTimer > 0f) e.hurtTimer = (e.hurtTimer - dt).coerceAtLeast(0f)
            e.actionCooldown -= dt

            val dx = playerX - e.x
            val dy = playerY - e.y
            val dz = playerZ - e.z
            val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)

            if (!e.kind.isBoss && !e.isTamed && dist > 62f) {
                toRemove.add(e)
                continue
            }

            if (e.kind.isBoss && !e.phase2Active && e.hp < e.maxHp * 0.55f) {
                e.phase2Active = true
                if (difficulty == Difficulty.NIGHTMARE) {
                    postBanner("${e.kind.displayName} ENRAGED (Nightmare Phase 2)!")
                    if (e.kind == MobKind.CANVAS_TITAN) {
                        setBlock(e.x.toInt() + 3, e.y.toInt(), e.z.toInt(), BlockIds.HEALING_TOTEM)
                        setBlock(e.x.toInt() - 3, e.y.toInt(), e.z.toInt(), BlockIds.HEALING_TOTEM)
                    } else if (e.kind == MobKind.VOID_SCRIBBLER) {
                        spawnMobNearPlayer(MobKind.INK_SLIME, distance = 4f)
                        spawnMobNearPlayer(MobKind.INK_SLIME, distance = 5f)
                    }
                }
            }

            if (e.kind == MobKind.CANVAS_TITAN && e.phase2Active && e.actionCooldown <= 0f) {
                val tx = floor(e.x).toInt()
                val ty = floor(e.y).toInt()
                val tz = floor(e.z).toInt()
                var totemFound = false
                for (ox in -5..5) for (oz in -5..5) {
                    if (getBlock(tx + ox, ty, tz + oz) == BlockIds.HEALING_TOTEM ||
                        getBlock(tx + ox, ty + 1, tz + oz) == BlockIds.HEALING_TOTEM
                    ) {
                        totemFound = true
                    }
                }
                if (totemFound) {
                    e.hp = (e.hp + 8f).coerceAtMost(e.maxHp)
                    spawnParticleBurst(e.x, e.y + 2f, e.z, 0xFF10B981.toInt(), 10)
                }
            }

            when {
                e.isTamed -> {
                    if (!e.isSitting) {
                        val foe = entities.firstOrNull {
                            !it.isTamed && (it.customBehavior == CreatureBehavior.HOSTILE || it.customBehavior == CreatureBehavior.AQUATIC_HOSTILE)
                        }
                        if (foe != null && sqrt((foe.x - e.x) * (foe.x - e.x) + (foe.z - e.z) * (foe.z - e.z)) < 15f) {
                            moveEntityToward(e, foe.x, foe.z, dt)
                            if (sqrt((foe.x - e.x) * (foe.x - e.x) + (foe.z - e.z) * (foe.z - e.z)) < 2.1f && e.actionCooldown <= 0f) {
                                e.actionCooldown = 1.0f
                                damageEntity(foe, 6.5f)
                            }
                        } else if (dist > 3.2f) {
                            moveEntityToward(e, playerX, playerZ, dt)
                        }
                        if (dist > 26f) {
                            e.x = playerX + 2f; e.y = playerY + 1f; e.z = playerZ + 2f
                        }
                    }
                }
                e.customBehavior == CreatureBehavior.HOSTILE || e.customBehavior == CreatureBehavior.AQUATIC_HOSTILE -> {
                    val isAquatic = e.customBehavior == CreatureBehavior.AQUATIC_HOSTILE
                    val inWater = VoxelPhysics.isWaterAt(e.x, e.y + 0.3f, e.z) { x, y, z -> getBlock(x, y, z) }
                    val canChaseOnLand = !isAquatic || (difficulty == Difficulty.NIGHTMARE && isStormActive)

                    if (dist < 25f && (inWater || canChaseOnLand || e.kind == MobKind.VOID_SCRIBBLER || e.kind == MobKind.CRYSTAL_DRAKE || e.kind == MobKind.LAVA_IMP)) {
                        moveEntityToward(e, playerX, playerZ, dt)
                        if (difficulty == Difficulty.NIGHTMARE && (e.kind == MobKind.CAVE_GOLEM || e.kind == MobKind.CANVAS_TITAN || e.kind == MobKind.FROST_YETI) && e.actionCooldown <= 0f) {
                            val fx = floor(e.x + (dx / dist) * 1.2f).toInt()
                            val fz = floor(e.z + (dz / dist) * 1.2f).toInt()
                            val fy = floor(e.y + 1f).toInt()
                            val blk = getBlock(fx, fy, fz)
                            if (blk == BlockIds.DIRT || blk == BlockIds.OAK_PLANKS || blk == BlockIds.GLASS) {
                                setBlock(fx, fy, fz, BlockIds.AIR)
                                spawnParticleBurst(fx + 0.5f, fy + 0.5f, fz + 0.5f, 0xFF78350F.toInt(), 8)
                            }
                        }

                        // Ranged attacks from Skeletons, Imps, Drake, Void Scribbler
                        val isRangedMob = e.kind in setOf(
                            MobKind.CHARCOAL_SKELETON, MobKind.PIRATE_SKELETON,
                            MobKind.LAVA_IMP, MobKind.CRYSTAL_DRAKE, MobKind.VOID_SCRIBBLER
                        )
                        if (isRangedMob && dist in 4.5f..18f && e.actionCooldown <= 0f && gameMode == GameMode.SURVIVAL) {
                            e.actionCooldown = if (e.kind.isBoss) 2.2f else 3.0f
                            val pSpd = 12f
                            projectiles.add(
                                ProjectileState(
                                    id = nextProjectileId++,
                                    fromPlayer = false,
                                    x = e.x, y = e.y + 1.1f, z = e.z,
                                    vx = (dx / dist) * pSpd,
                                    vy = (dy / dist) * pSpd + 0.8f,
                                    vz = (dz / dist) * pSpd,
                                    damage = e.kind.damage * (if (difficulty == Difficulty.NIGHTMARE) 1.3f else 0.9f),
                                    colorArgb = e.customAccentColor
                                )
                            )
                        }

                        if (dist < (if (e.kind.isBoss) 3.4f else 2.2f) && e.actionCooldown <= 0f) {
                            e.actionCooldown = if (e.kind.isBoss) 1.3f else 1.5f
                            if (e.kind == MobKind.ERASER_CREEPER) {
                                explodeAt(e.x, e.y, e.z, radius = 2)
                                if (difficulty == Difficulty.NIGHTMARE) {
                                    setBlock(floor(e.x).toInt(), floor(e.y).toInt(), floor(e.z).toInt(), BlockIds.INK_SLUDGE)
                                }
                                toRemove.add(e)
                            } else if (gameMode == GameMode.SURVIVAL && !isPlayerDead) {
                                val rawDmg = e.kind.damage * (if (difficulty == Difficulty.NIGHTMARE) 1.35f else 1.0f)
                                applyDamageToPlayer(rawDmg, cause = "Derrotado por ${e.kind.displayName}")
                            }
                        } else if (e.kind == MobKind.VOID_SCRIBBLER && e.phase2Active && difficulty == Difficulty.NIGHTMARE && e.actionCooldown <= 0f) {
                            e.actionCooldown = 2.6f
                            setBlock(floor(playerX).toInt(), floor(playerY - 1f).toInt(), floor(playerZ).toInt(), BlockIds.INK_SLUDGE)
                            spawnParticleBurst(playerX, playerY + 0.3f, playerZ, 0xFF7C3AED.toInt(), 12)
                        }
                    } else {
                        wanderEntity(e, dt)
                    }
                }
                else -> wanderEntity(e, dt)
            }

            val isFlyer = e.kind in setOf(
                MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON,
                MobKind.VOID_SCRIBBLER, MobKind.CRYSTAL_DRAKE, MobKind.CLOUD_OWL,
                MobKind.SHADOW_BAT, MobKind.CANYON_WYVERN, MobKind.SAKURA_SPIRIT, MobKind.LAVA_IMP
            )
            if (isFlyer) {
                val targetY = (playerY + if (e.kind.isBoss || e.kind in setOf(MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON)) 3.2f else 1.8f)
                e.y += ((targetY - e.y) * 1.4f * dt)
                e.y = e.y.coerceIn(4f, ChunkData.SIZE_Y - 2f)
            } else {
                val below = getBlock(floor(e.x).toInt(), floor(e.y - 0.1f).toInt(), floor(e.z).toInt())
                val atFeet = getBlock(floor(e.x).toInt(), floor(e.y + 0.2f).toInt(), floor(e.z).toInt())
                if (atFeet != BlockIds.AIR && atFeet != BlockIds.WATER) {
                    val defFeet = BlockCatalog.get(atFeet)
                    if (defFeet?.solid == true) {
                        e.y += 1.0f
                    }
                } else if (below == BlockIds.AIR) {
                    e.y = (e.y - 9.8f * dt).coerceAtLeast(2f)
                }
            }
        }

        if (toRemove.isNotEmpty()) {
            entities.removeAll(toRemove.toSet())
        }
    }

    private fun updateProjectiles(dt: Float) {
        if (projectiles.isEmpty()) return
        val dead = ArrayList<ProjectileState>()
        for (p in projectiles) {
            p.life -= dt
            if (p.life <= 0f) {
                dead.add(p); continue
            }
            p.vy -= 6.5f * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt

            if (Random.nextFloat() < 0.45f) {
                particles.add(
                    PaintedParticle(
                        x = p.x, y = p.y, z = p.z,
                        vx = 0f, vy = 0.2f, vz = 0f,
                        colorArgb = p.colorArgb, life = 0.22f, maxLife = 0.22f, size = 0.11f
                    )
                )
            }

            val hitBlock = getBlock(floor(p.x).toInt(), floor(p.y).toInt(), floor(p.z).toInt())
            if (hitBlock != BlockIds.AIR && hitBlock != BlockIds.WATER) {
                spawnParticleBurst(p.x, p.y, p.z, p.colorArgb, 7)
                dead.add(p)
                continue
            }

            if (p.fromPlayer) {
                val hitMob = entities.firstOrNull { e ->
                    val dx = e.x - p.x; val dy = (e.y + 0.8f) - p.y; val dz = e.z - p.z
                    (dx * dx + dy * dy + dz * dz) < (1.15f * e.kind.scale) * (1.15f * e.kind.scale)
                }
                if (hitMob != null) {
                    damageEntity(hitMob, p.damage)
                    dead.add(p)
                }
            } else if (gameMode == GameMode.SURVIVAL && !isPlayerDead) {
                val dx = playerX - p.x; val dy = (playerY + 0.9f) - p.y; val dz = playerZ - p.z
                if (dx * dx + dy * dy + dz * dz < 0.75f) {
                    applyDamageToPlayer(p.damage, cause = "Impacto de proyectil enemigo")
                    dead.add(p)
                }
            }
        }
        if (dead.isNotEmpty()) projectiles.removeAll(dead.toSet())
    }

    private fun isMobObstacle(bx: Int, by: Int, bz: Int): Boolean {
        val bId = getBlock(bx, by, bz)
        if (bId == BlockIds.AIR || bId == BlockIds.WATER) return false
        val def = BlockCatalog.get(bId)
        return def?.solid == true
    }

    private fun moveMobWithCollision(e: EntityState, stepX: Float, stepZ: Float) {
        val isFlyer = e.kind in setOf(
            MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON,
            MobKind.VOID_SCRIBBLER, MobKind.CRYSTAL_DRAKE, MobKind.CLOUD_OWL,
            MobKind.SHADOW_BAT, MobKind.CANYON_WYVERN, MobKind.SAKURA_SPIRIT, MobKind.LAVA_IMP
        )
        if (isFlyer) {
            e.x += stepX
            e.z += stepZ
            return
        }

        // Try movement along X
        val targetX = e.x + stepX
        val midY = floor(e.y + 0.65f).toInt()
        val headY = floor(e.y + 1.45f).toInt()
        val txBx = floor(targetX).toInt()
        val curBz = floor(e.z).toInt()

        val solidMidX = isMobObstacle(txBx, midY, curBz)
        val solidHeadX = isMobObstacle(txBx, headY, curBz)

        if (!solidMidX && !solidHeadX) {
            e.x = targetX
        } else {
            val stepUpMid = isMobObstacle(txBx, midY + 1, curBz)
            val stepUpHead = isMobObstacle(txBx, headY + 1, curBz)
            if (!stepUpMid && !stepUpHead) {
                e.x = targetX
                e.y += 1.0f
            }
        }

        // Try movement along Z
        val targetZ = e.z + stepZ
        val curBx = floor(e.x).toInt()
        val tzBz = floor(targetZ).toInt()

        val solidMidZ = isMobObstacle(curBx, midY, tzBz)
        val solidHeadZ = isMobObstacle(curBx, headY, tzBz)

        if (!solidMidZ && !solidHeadZ) {
            e.z = targetZ
        } else {
            val stepUpMid = isMobObstacle(curBx, midY + 1, tzBz)
            val stepUpHead = isMobObstacle(curBx, headY + 1, tzBz)
            if (!stepUpMid && !stepUpHead) {
                e.z = targetZ
                e.y += 1.0f
            }
        }
    }

    private fun moveEntityToward(e: EntityState, tx: Float, tz: Float, dt: Float) {
        val dx = tx - e.x
        val dz = tz - e.z
        val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        e.yaw = Math.toDegrees(atan2(dx.toDouble(), (-dz).toDouble())).toFloat()
        val spd = e.kind.speed
        moveMobWithCollision(e, (dx / len) * spd * dt, (dz / len) * spd * dt)
        e.animPhase += dt
    }

    private fun wanderEntity(e: EntityState, dt: Float) {
        e.animPhase += dt * 0.6f
        val rad = Math.toRadians(e.yaw.toDouble())
        val spd = e.kind.speed * 0.35f
        moveMobWithCollision(e, sin(rad).toFloat() * spd * dt, -cos(rad).toFloat() * spd * dt)
        if (Random.nextFloat() < 0.02f) {
            e.yaw = (e.yaw + Random.nextFloat() * 140f - 70f)
        }
    }

    private fun damageEntity(e: EntityState, dmg: Float, isCrit: Boolean = false, applyKnockback: Boolean = false) {
        e.hp -= dmg
        e.hurtTimer = 0.25f
        PaintSoundEngine.play(if (isCrit) PaintSoundEngine.SoundFx.CRIT_HIT else PaintSoundEngine.SoundFx.HIT_MOB)
        if (applyKnockback) {
            val kx = e.x - playerX
            val kz = e.z - playerZ
            val kLen = sqrt(kx * kx + kz * kz).coerceAtLeast(0.01f)
            val kb = if (e.kind.isBoss) 0.25f else 0.72f
            val nx = e.x + (kx / kLen) * kb
            val nz = e.z + (kz / kLen) * kb
            if (getBlock(floor(nx).toInt(), floor(e.y + 0.5f).toInt(), floor(nz).toInt()) == BlockIds.AIR) {
                e.x = nx
                e.z = nz
            }
            if (!e.kind.isBoss) e.y += 0.18f
        }
        if (isCrit) {
            spawnParticleBurst(e.x, e.y + 1.15f, e.z, 0xFFFACC15.toInt(), 14)
        }
        spawnParticleBurst(e.x, e.y + 0.9f, e.z, e.customAccentColor, 10)
        if (e.hp <= 0f) {
            when (e.kind) {
                MobKind.CANVAS_TITAN -> {
                    giveItemToPlayer(BlockIds.TITAN_CORE_BLOCK, 1)
                    giveItemToPlayer(BlockIds.STARSTEEL_INGOT, 3)
                    postBanner("VICTORY! Canvas Titan defeated! Looted Titan Core!")
                }
                MobKind.VOID_SCRIBBLER -> {
                    giveItemToPlayer(BlockIds.PAINT_BRUSH_WAND, 1)
                    giveItemToPlayer(BlockIds.PRISMITE_SHARD, 5)
                    postBanner("VICTORY! Void Scribbler vanquished! Looted Creator Brush!")
                }
                MobKind.BRUSH_SHEEP -> {
                    giveItemToPlayer(BlockIds.WOOL_WHITE, 2); giveItemToPlayer(BlockIds.RAW_MEAT, 1)
                }
                MobKind.DOODLE_COW, MobKind.SAVANNA_GAZELLE -> giveItemToPlayer(BlockIds.RAW_MEAT, 2)
                MobKind.MOOSHROOM_CALF -> {
                    giveItemToPlayer(BlockIds.MUSHROOM_PURPLE, 2); giveItemToPlayer(BlockIds.GLOW_BERRY, 2)
                }
                MobKind.SAKURA_FOX -> giveItemToPlayer(BlockIds.SAKURA_MOCHI, 1)
                MobKind.CRYSTAL_DRAKE -> giveItemToPlayer(BlockIds.AMETHYST_SHARD, 3)
                MobKind.LAVA_IMP, MobKind.MAGMA_CRAB -> giveItemToPlayer(BlockIds.EMBERSTONE_GEM, 1)
                MobKind.FROST_YETI -> giveItemToPlayer(BlockIds.COBALT_GEM, 1)
                MobKind.INK_SLIME, MobKind.CHARCOAL_SKELETON, MobKind.PIRATE_SKELETON -> giveItemToPlayer(BlockIds.INK_DROP, 1)
                else -> {}
            }
            ScriptEngine.evaluateTrigger(TriggerType.ON_MOB_DEFEATED, activeScripts, this)
        }
    }

    fun explodeAt(cx: Float, cy: Float, cz: Float, radius: Int) {
        val bx = floor(cx).toInt()
        val by = floor(cy).toInt()
        val bz = floor(cz).toInt()
        for (dx in -radius..radius) for (dy in -radius..radius) for (dz in -radius..radius) {
            if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                val blk = getBlock(bx + dx, by + dy, bz + dz)
                if (blk != BlockIds.BEDROCK && blk != BlockIds.OBSIDIAN && blk != BlockIds.GRAVESTONE) {
                    setBlock(bx + dx, by + dy, bz + dz, BlockIds.AIR)
                }
            }
        }
        PaintSoundEngine.play(PaintSoundEngine.SoundFx.EXPLOSION)
        spawnParticleBurst(cx, cy + 0.5f, cz, 0xFFEF4444.toInt(), 24)
        val dist = sqrt((playerX - cx) * (playerX - cx) + (playerY - cy) * (playerY - cy) + (playerZ - cz) * (playerZ - cz))
        if (dist < radius + 1.5f && gameMode == GameMode.SURVIVAL) {
            applyDamageToPlayer(7.5f, cause = "Explosión cercana")
        }
    }

    private fun updateParticles(dt: Float) {
        val dead = ArrayList<PaintedParticle>()
        for (p in particles) {
            p.life -= dt
            if (p.life <= 0f) {
                dead.add(p)
            } else {
                p.vy -= 12f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
            }
        }
        if (dead.isNotEmpty()) particles.removeAll(dead.toSet())
    }

    private fun updateScriptsAndSpawning(dt: Float) {
        scriptTickTimer += dt
        if (scriptTickTimer >= 3.0f) {
            scriptTickTimer = 0f
            ScriptEngine.evaluateTrigger(TriggerType.ON_TIMER_TICK, activeScripts, this)
        }

        mobSpawnTimer -= dt
        if (mobSpawnTimer <= 0f) {
            mobSpawnTimer = if (difficulty == Difficulty.NIGHTMARE) 6f else 10f
            if (entities.size < 16 && worldType != WorldType.FLAT) {
                val isNight = worldTime > 0.55f || worldTime < 0.08f
                val spawnHostile = isNight || isStormActive || playerY < 16f
                val biome = generator.sampleBiomeAt(floor(playerX).toInt(), floor(playerZ).toInt())
                val mob = when {
                    worldType == WorldType.INFINITE_SEA -> {
                        listOf(MobKind.REEF_SERPENT, MobKind.ABYSSAL_SHARK, MobKind.ELECTRIC_JELLY, MobKind.REEF_TURTLE, MobKind.PIRATE_SKELETON).random()
                    }
                    playerY < 16f -> {
                        listOf(MobKind.CAVE_GOLEM, MobKind.INK_SLIME, MobKind.SHADOW_BAT, MobKind.CHARCOAL_SKELETON, MobKind.COPPER_AUTOMATON).random()
                    }
                    spawnHostile -> when (biome) {
                        BiomeKind.FROST_PEAKS, BiomeKind.CRYSTAL_GLACIER -> listOf(MobKind.FROST_YETI, MobKind.CHARCOAL_SKELETON).random()
                        BiomeKind.AMETHYST_CANYON, BiomeKind.CRIMSON_BADLANDS -> listOf(MobKind.STONE_BEETLE, MobKind.CRYSTAL_DRAKE, MobKind.CANYON_WYVERN).random()
                        BiomeKind.VOLCANIC_WASTES -> listOf(MobKind.LAVA_IMP, MobKind.MAGMA_CRAB).random()
                        BiomeKind.RED_DESERT -> listOf(MobKind.DESERT_SCORPION, MobKind.CHARCOAL_SKELETON).random()
                        else -> listOf(MobKind.INK_SLIME, MobKind.CHARCOAL_SKELETON, MobKind.ERASER_CREEPER).random()
                    }
                    else -> when (biome) {
                        BiomeKind.SAKURA_GROVE -> listOf(MobKind.SAKURA_FOX, MobKind.SAKURA_SPIRIT, MobKind.CLOUD_OWL).random()
                        BiomeKind.LAVENDER_MEADOW -> listOf(MobKind.STARLIGHT_JELLY, MobKind.MEADOW_DEER, MobKind.BRUSH_SHEEP).random()
                        BiomeKind.BAMBOO_HIGHLANDS -> listOf(MobKind.PANDA_CUB, MobKind.RED_PANDA).random()
                        BiomeKind.CORAL_SHORES -> listOf(MobKind.REEF_TURTLE, MobKind.CLOUD_OWL).random()
                        BiomeKind.MUSHROOM_BOG -> listOf(MobKind.MOOSHROOM_CALF, MobKind.CLOUD_OWL).random()
                        BiomeKind.GOLDEN_SAVANNA -> listOf(MobKind.SAVANNA_GAZELLE, MobKind.PAINT_PUP).random()
                        BiomeKind.RED_DESERT, BiomeKind.CRIMSON_BADLANDS -> listOf(MobKind.DESERT_SCORPION, MobKind.SAVANNA_GAZELLE).random()
                        BiomeKind.AMETHYST_CANYON -> listOf(MobKind.STONE_BEETLE, MobKind.CLOUD_OWL).random()
                        BiomeKind.VOLCANIC_WASTES -> listOf(MobKind.MAGMA_CRAB, MobKind.LAVA_IMP).random()
                        BiomeKind.FROST_PEAKS, BiomeKind.CRYSTAL_GLACIER -> listOf(MobKind.FROST_YETI, MobKind.PAINT_PUP).random()
                        else -> listOf(MobKind.PAINT_PUP, MobKind.BRUSH_SHEEP, MobKind.DOODLE_COW, MobKind.MEADOW_DEER, MobKind.CLOUD_OWL).random()
                    }
                }
                spawnMobNearPlayer(mob, distance = 12f)
            }
        }
    }

    fun spawnMobNearPlayer(kind: MobKind, distance: Float = 6f, customAsset: CustomAsset? = null) {
        val angle = Random.nextFloat() * 6.283f
        val sx = playerX + cos(angle) * distance
        val sz = playerZ + sin(angle) * distance
        val ix = floor(sx).toInt()
        val iz = floor(sz).toInt()
        var sy = ChunkData.SIZE_Y - 2
        while (sy > 2 && getBlock(ix, sy, iz) == BlockIds.AIR) sy--
        val spawnY = (sy + 1.2f).coerceAtLeast(18f)

        val state = EntityState(
            uid = nextEntityUid++,
            kind = kind,
            customAssetId = customAsset?.id,
            customName = customAsset?.name,
            customShape = customAsset?.creatureShape ?: kind.shape,
            customBehavior = customAsset?.creatureBehavior ?: kind.behavior,
            customBodyColor = customAsset?.accentColorHex?.toInt() ?: kind.bodyColor,
            customAccentColor = customAsset?.pixelsArgb?.getOrNull(136) ?: kind.accentColor,
            customPixels = customAsset?.pixelsArgb,
            x = sx, y = spawnY, z = sz,
            hp = customAsset?.maxHealth ?: kind.maxHp,
            maxHp = customAsset?.maxHealth ?: kind.maxHp
        )
        entities.add(state)
    }

    fun spawnParticleBurst(x: Float, y: Float, z: Float, colorArgb: Int, count: Int) {
        repeat(count) {
            particles.add(
                PaintedParticle(
                    x = x, y = y, z = z,
                    vx = (Random.nextFloat() - 0.5f) * 4.5f,
                    vy = Random.nextFloat() * 4.5f + 1f,
                    vz = (Random.nextFloat() - 0.5f) * 4.5f,
                    colorArgb = colorArgb,
                    life = 0.55f,
                    maxLife = 0.55f
                )
            )
        }
    }

    fun giveItemToPlayer(itemId: Int, amount: Int): Boolean {
        var remaining = amount
        for (i in inventory.indices) {
            if (inventory[i].itemId == itemId && inventory[i].count < 64) {
                val add = minOf(remaining, 64 - inventory[i].count)
                inventory[i] = InventorySlot(itemId, inventory[i].count + add)
                remaining -= add
                if (remaining <= 0) return true
            }
        }
        for (i in inventory.indices) {
            if (inventory[i].itemId == BlockIds.AIR || inventory[i].count <= 0) {
                val add = minOf(remaining, 64)
                inventory[i] = InventorySlot(itemId, add)
                remaining -= add
                if (remaining <= 0) return true
            }
        }
        return remaining < amount
    }

    fun countItem(itemId: Int): Int = inventory.filter { it.itemId == itemId }.sumOf { it.count }

    fun consumeItem(itemId: Int, amount: Int): Boolean {
        if (gameMode == GameMode.CREATIVE) return true
        if (countItem(itemId) < amount) return false
        var rem = amount
        for (i in inventory.indices) {
            if (inventory[i].itemId == itemId) {
                val take = minOf(rem, inventory[i].count)
                val left = inventory[i].count - take
                inventory[i] = if (left > 0) InventorySlot(itemId, left) else InventorySlot()
                rem -= take
                if (rem <= 0) return true
            }
        }
        return true
    }

    private fun consumeSelectedItem(amount: Int) {
        // Unlimited blocks & items in Creative Mode!
        if (gameMode == GameMode.CREATIVE) return
        val idx = selectedHotbarIndex.coerceIn(0, 8)
        val slot = inventory[idx]
        if (slot.itemId == BlockIds.AIR) return
        val left = slot.count - amount
        inventory[idx] = if (left > 0) InventorySlot(slot.itemId, left) else InventorySlot()
    }

    fun moveInventoryToHotbar(invIdx: Int) {
        if (invIdx !in inventory.indices) return
        if (invIdx in 0..8) {
            selectedHotbarIndex = invIdx
        } else {
            val prev = inventory[selectedHotbarIndex]
            inventory[selectedHotbarIndex] = inventory[invIdx]
            inventory[invIdx] = prev
        }
    }

    fun dropInventorySlot(invIdx: Int) {
        if (invIdx !in inventory.indices) return
        val slot = inventory[invIdx]
        if (slot.itemId == BlockIds.AIR) return
        val name = BlockCatalog.get(slot.itemId)?.name ?: "Item"
        inventory[invIdx] = InventorySlot()
        postBanner("Dropped $name")
    }

    fun postBanner(msg: String) {
        bannerMessage = msg
        bannerTimer = 4.0f
    }

    fun currentDaylightFactor(): Float {
        if (isStormActive) return 0.32f
        val sunElevation = sin(worldTime * Math.PI * 2.0).toFloat()
        return ((sunElevation + 0.45f) * 0.72f).coerceIn(0.16f, 1.0f)
    }

    fun currentSunTint(): FloatArray {
        val sunEl = sin(worldTime * Math.PI * 2.0).toFloat()
        val cosT = cos(worldTime * Math.PI * 2.0).toFloat()
        return when {
            isStormActive -> floatArrayOf(0.85f, 0.55f, 0.85f)
            sunEl < -0.15f -> floatArrayOf(0.55f, 0.65f, 0.96f) // Cool moonlight
            abs(sunEl) < 0.25f -> floatArrayOf(1.0f, 0.82f, 0.62f) // Warm Dawn / Sunset glow
            cosT < 0f -> floatArrayOf(1.0f, 0.98f, 0.94f)
            else -> floatArrayOf(1.0f, 0.98f, 0.95f)
        }
    }

    fun currentDayPhaseLabel(): String {
        return when {
            isStormActive -> "Storm"
            worldTime in 0.0f..0.12f -> "Dawn"
            worldTime in 0.12f..0.44f -> "Day"
            worldTime in 0.44f..0.56f -> "Sunset"
            else -> "Night"
        }
    }

    fun currentSkyColor(): FloatArray {
        if (isStormActive) return floatArrayOf(0.24f, 0.08f, 0.20f)
        val sunEl = sin(worldTime * Math.PI * 2.0).toFloat()
        val dayFactor = ((sunEl + 1f) * 0.5f).coerceIn(0.05f, 1f)
        val sunsetBoost = (1f - abs(sunEl) * 3.5f).coerceIn(0f, 1f)
        return floatArrayOf(
            (0.05f + 0.48f * dayFactor + 0.28f * sunsetBoost).coerceIn(0f, 1f),
            (0.07f + 0.72f * dayFactor + 0.08f * sunsetBoost).coerceIn(0f, 1f),
            (0.16f + 0.82f * dayFactor).coerceIn(0f, 1f)
        )
    }

    fun activeBoss(): EntityState? = entities.firstOrNull { it.kind.isBoss && it.hp > 0f }
    fun entitiesSnapshot(): List<EntityState> = entities.toList()
    fun projectilesSnapshot(): List<ProjectileState> = projectiles.toList()
    fun particlesSnapshot(): List<PaintedParticle> = particles.toList()
    fun remotePlayersSnapshot(): List<RemotePlayerState> = remotePlayers.values.toList()

    fun upsertRemotePlayer(state: RemotePlayerState) {
        remotePlayers[state.id] = state
    }

    fun pruneStaleRemotePlayers() {
        val now = System.currentTimeMillis()
        remotePlayers.entries.removeIf { now - it.value.lastSeenMs > 8000L }
    }
}
