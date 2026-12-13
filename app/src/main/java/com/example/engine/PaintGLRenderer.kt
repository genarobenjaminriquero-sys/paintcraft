package com.example.engine

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.model.BlockCatalog
import com.example.model.BlockIds
import com.example.model.CameraMode
import com.example.model.CreatureShape
import com.example.model.EntityState
import com.example.model.GameOptions
import com.example.model.MobKind
import com.example.model.PaintedParticle
import com.example.model.PlayerSkinPresets
import com.example.model.ProjectileState
import com.example.model.RemotePlayerState
import com.example.model.ToolKind
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class PaintGLRenderer(
    private val simulationProvider: () -> GameSimulation?,
    private val optionsProvider: () -> GameOptions
) : GLSurfaceView.Renderer {

    private var worldProgram = 0
    private var colorProgram = 0
    private var entityProgram = 0

    private var atlasTextureId = 0
    private var skinTextureId = 0
    private var mobAtlasTextureId = 0
    private val customMobTexIds = ConcurrentHashMap<String, Int>()
    private var uploadedAtlasVersion = -1
    private var lastSkinHash = 0

    // World shader locations
    private var aPosLoc = 0
    private var aTexLoc = 0
    private var aShadeLoc = 0
    private var aGlowLoc = 0
    private var uMvpLoc = 0
    private var uTexLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uAlphaLoc = 0
    private var uDaylightLoc = 0
    private var uSunTintLoc = 0
    private var uTimeLoc = 0
    private var uShimmerLoc = 0

    // Solid color shader locations
    private var cPosLoc = 0
    private var cMvpLoc = 0
    private var cColorLoc = 0

    // Entity textured shader locations
    private var ePosLoc = 0
    private var eTexLoc = 0
    private var eShadeLoc = 0
    private var eMvpLoc = 0
    private var eSamplerLoc = 0
    private var eUvRectLoc = 0
    private var eTintLoc = 0
    private var eLightLoc = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewportWidth = 1280
    private var viewportHeight = 720
    private var lastFov = 72f
    private var totalTime = 0f

    private class GlChunkBuffers(
        var opaqueBuf: FloatBuffer? = null,
        var opaqueCount: Int = 0,
        var transBuf: FloatBuffer? = null,
        var transCount: Int = 0
    )

    private val chunkBuffers = ConcurrentHashMap<ChunkCoord, GlChunkBuffers>()
    private val readyMeshes = ConcurrentHashMap<ChunkCoord, ChunkMeshData>()
    private val meshingInFlight = ConcurrentHashMap.newKeySet<ChunkCoord>()
    private val meshExecutor = Executors.newFixedThreadPool(2)

    private lateinit var unitCubeBuf: FloatBuffer
    private lateinit var texturedBoxBuf: FloatBuffer
    private lateinit var wireCubeBuf: FloatBuffer
    private var lastFrameMs = System.currentTimeMillis()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        worldProgram = createProgram(WORLD_VERT_SHADER, WORLD_FRAG_SHADER)
        aPosLoc = GLES20.glGetAttribLocation(worldProgram, "aPos")
        aTexLoc = GLES20.glGetAttribLocation(worldProgram, "aTex")
        aShadeLoc = GLES20.glGetAttribLocation(worldProgram, "aShade")
        aGlowLoc = GLES20.glGetAttribLocation(worldProgram, "aGlow")
        uMvpLoc = GLES20.glGetUniformLocation(worldProgram, "uMvp")
        uTexLoc = GLES20.glGetUniformLocation(worldProgram, "uTex")
        uFogColorLoc = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        uAlphaLoc = GLES20.glGetUniformLocation(worldProgram, "uAlpha")
        uDaylightLoc = GLES20.glGetUniformLocation(worldProgram, "uDaylight")
        uSunTintLoc = GLES20.glGetUniformLocation(worldProgram, "uSunTint")
        uTimeLoc = GLES20.glGetUniformLocation(worldProgram, "uTime")
        uShimmerLoc = GLES20.glGetUniformLocation(worldProgram, "uShimmer")

        colorProgram = createProgram(COLOR_VERT_SHADER, COLOR_FRAG_SHADER)
        cPosLoc = GLES20.glGetAttribLocation(colorProgram, "aPos")
        cMvpLoc = GLES20.glGetUniformLocation(colorProgram, "uMvp")
        cColorLoc = GLES20.glGetUniformLocation(colorProgram, "uColor")

        entityProgram = createProgram(ENTITY_VERT_SHADER, ENTITY_FRAG_SHADER)
        ePosLoc = GLES20.glGetAttribLocation(entityProgram, "aPos")
        eTexLoc = GLES20.glGetAttribLocation(entityProgram, "aTex")
        eShadeLoc = GLES20.glGetAttribLocation(entityProgram, "aShade")
        eMvpLoc = GLES20.glGetUniformLocation(entityProgram, "uMvp")
        eSamplerLoc = GLES20.glGetUniformLocation(entityProgram, "uTex")
        eUvRectLoc = GLES20.glGetUniformLocation(entityProgram, "uUvRect")
        eTintLoc = GLES20.glGetUniformLocation(entityProgram, "uTint")
        eLightLoc = GLES20.glGetUniformLocation(entityProgram, "uLight")

        val texIds = IntArray(3)
        GLES20.glGenTextures(3, texIds, 0)
        atlasTextureId = texIds[0]
        skinTextureId = texIds[1]
        mobAtlasTextureId = texIds[2]
        uploadAtlasTexture()
        uploadSkinTexture(PlayerSkinPresets.defaultWhiteBlackEyes())
        uploadBitmapTexture(mobAtlasTextureId, MobTextureAtlas.bitmap)

        unitCubeBuf = makeFloatBuffer(buildUnitCubeVertices())
        texturedBoxBuf = makeFloatBuffer(buildTexturedBoxVertices())
        wireCubeBuf = makeFloatBuffer(buildWireCubeVertices())
        chunkBuffers.clear()
        readyMeshes.clear()
        customMobTexIds.clear()
        lastFrameMs = System.currentTimeMillis()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        updateProjection(optionsProvider().fovDegrees)
    }

    private fun updateProjection(fov: Float) {
        lastFov = fov
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, fov.coerceIn(50f, 110f), aspect, 0.08f, 180f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.currentTimeMillis()
        val dt = ((now - lastFrameMs) / 1000f).coerceIn(0.001f, 0.05f)
        lastFrameMs = now
        totalTime += dt

        val sim = simulationProvider() ?: run {
            GLES20.glClearColor(0.55f, 0.80f, 0.98f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            return
        }

        val opts = optionsProvider()
        val targetFov = if (sim.isSprinting) opts.fovDegrees + 6f else opts.fovDegrees
        if (abs(targetFov - lastFov) > 0.5f) {
            updateProjection(targetFov)
        }

        if (uploadedAtlasVersion != PaintTextureAtlas.version) {
            uploadAtlasTexture()
        }
        val skinHash = opts.playerSkinPixels.hashCode()
        if (skinHash != lastSkinHash) {
            uploadSkinTexture(opts.playerSkinPixels)
            lastSkinHash = skinHash
        }

        sim.tick(dt, opts)

        val sky = sim.currentSkyColor()
        val daylight = sim.currentDaylightFactor()
        val sunTint = sim.currentSunTint()

        GLES20.glClearColor(sky[0], sky[1], sky[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Upload completed async meshes (up to 4 per frame) + schedule dirty chunks in background
        val visibleChunks = sim.visibleChunkCoords(opts.renderDistanceChunks)
        var uploadedThisFrame = 0
        for (coord in visibleChunks) {
            val ready = readyMeshes.remove(coord)
            if (ready != null && uploadedThisFrame < 4) {
                chunkBuffers[coord] = GlChunkBuffers(
                    opaqueBuf = if (ready.opaqueVertexCount > 0) makeFloatBuffer(ready.opaqueVertices) else null,
                    opaqueCount = ready.opaqueVertexCount,
                    transBuf = if (ready.translucentVertexCount > 0) makeFloatBuffer(ready.translucentVertices) else null,
                    transCount = ready.translucentVertexCount
                )
                uploadedThisFrame++
            }
            val chunk = sim.chunks[coord]
            if (chunk != null && (chunk.isDirty || !chunkBuffers.containsKey(coord)) && meshingInFlight.add(coord)) {
                chunk.isDirty = false
                meshExecutor.execute {
                    try {
                        val mesh = ChunkMesher.buildMesh(
                            chunk = chunk,
                            getWorldBlock = { wx, wy, wz -> sim.getBlock(wx, wy, wz) },
                            getFacing = { wx, wy, wz -> sim.circuitEngine.getFacing(wx, wy, wz) },
                            getPower = { wx, wy, wz -> sim.circuitEngine.getPowerAt(wx, wy, wz) }
                        )
                        readyMeshes[coord] = mesh
                    } finally {
                        meshingInFlight.remove(coord)
                    }
                }
            }
        }
        val visibleSet = visibleChunks.toHashSet()
        chunkBuffers.keys.removeIf { it !in visibleSet }
        readyMeshes.keys.removeIf { it !in visibleSet }

        setupCamera(sim, opts)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 0. Draw Painted 3D Sun/Moon with Glow Halos, Starfield & Tinted Multi-Layer Clouds
        GLES20.glUseProgram(colorProgram)
        drawSkyObjects(sim, daylight, sunTint)

        val fogDensity = if (sim.isStormActive) 0.019f else (0.0085f + (5 - opts.renderDistanceChunks) * 0.0016f)

        // 1. Draw Opaque World Chunks with Day/Night + Torch/Redwire Lighting
        GLES20.glUseProgram(worldProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTextureId)
        GLES20.glUniform1i(uTexLoc, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform3f(uFogColorLoc, sky[0], sky[1], sky[2])
        GLES20.glUniform1f(uFogDensityLoc, fogDensity)
        GLES20.glUniform1f(uAlphaLoc, 1.0f)
        GLES20.glUniform1f(uDaylightLoc, daylight)
        GLES20.glUniform3f(uSunTintLoc, sunTint[0], sunTint[1], sunTint[2])
        GLES20.glUniform1f(uTimeLoc, totalTime)
        GLES20.glUniform1f(uShimmerLoc, 0.0f)

        for (coord in visibleChunks) {
            val cb = chunkBuffers[coord] ?: continue
            val ob = cb.opaqueBuf ?: continue
            if (cb.opaqueCount > 0) {
                drawWorldBuffer(ob, cb.opaqueCount)
            }
        }

        // 2. Draw Soft Contact Ground Shadows, Textured Mobs, Bosses, HP Bars & Rayman Avatars
        val entityLight = daylight.coerceIn(0.34f, 1.0f)
        val targetedUid = sim.targetedMob?.uid ?: -1
        for (entity in sim.entitiesSnapshot()) {
            val shadowR = (0.48f * entity.kind.scale).coerceIn(0.32f, 1.6f)
            drawGroundShadow(sim, entity.x, entity.y, entity.z, shadowR, isTargeted = (entity.uid == targetedUid))
            drawEntity3D(entity, entityLight)
            if (!entity.kind.isBoss && entity.hp < entity.maxHp && entity.hp > 0f) {
                drawMobHpBar3D(entity)
            }
        }
        for (rp in sim.remotePlayersSnapshot()) {
            drawGroundShadow(sim, rp.x, rp.y, rp.z, 0.44f, isTargeted = false)
            drawRemotePlayer3D(rp, entityLight)
        }
        if (opts.cameraMode != CameraMode.FIRST_PERSON) {
            drawGroundShadow(sim, sim.playerX, sim.playerY, sim.playerZ, 0.44f, isTargeted = false)
            drawLocalPlayerAvatar(sim, opts, entityLight)
        }

        // 3. Draw Projectiles, Particles & Crisp Block Target Highlight
        GLES20.glUseProgram(colorProgram)
        for (proj in sim.projectilesSnapshot()) {
            drawProjectile3D(proj)
        }
        for (p in sim.particlesSnapshot()) {
            drawParticle3D(p)
        }

        sim.currentTargetHit?.let { hit ->
            val prog = sim.miningProgress.coerceIn(0f, 1f)
            val pulse = 1.012f + sin(totalTime * 6.5f) * 0.006f
            val wr = if (prog > 0.02f) 1.0f else 0.96f
            val wg = if (prog > 0.02f) (1.0f - prog * 0.72f) else 0.98f
            val wb = if (prog > 0.02f) (0.35f - prog * 0.30f) else 1.0f
            drawWireBox(hit.bx.toFloat(), hit.by.toFloat(), hit.bz.toFloat(), pulse, wr, wg, wb, 0.92f)
            if (prog > 0.02f) {
                drawBlockBreakCracks(hit.bx.toFloat(), hit.by.toFloat(), hit.bz.toFloat(), prog)
            }
        }

        // 4. Draw Translucent World Chunks with Animated Water Shimmer (Water, Glass, Sakura, Ice)
        GLES20.glUseProgram(worldProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTextureId)
        GLES20.glDepthMask(false)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniform1f(uAlphaLoc, 0.84f)
        GLES20.glUniform1f(uDaylightLoc, daylight)
        GLES20.glUniform3f(uSunTintLoc, sunTint[0], sunTint[1], sunTint[2])
        GLES20.glUniform1f(uTimeLoc, totalTime)
        GLES20.glUniform1f(uShimmerLoc, 1.0f)
        for (coord in visibleChunks) {
            val cb = chunkBuffers[coord] ?: continue
            val tb = cb.transBuf ?: continue
            if (cb.transCount > 0) {
                drawWorldBuffer(tb, cb.transCount)
            }
        }
        GLES20.glDepthMask(true)

        // 5. Draw First-Person Rayman Hand + Held Item/Weapon/Block
        if (opts.cameraMode == CameraMode.FIRST_PERSON) {
            drawHeldItemViewModel(sim, opts)
        }
    }

    private fun drawSkyObjects(sim: GameSimulation, daylight: Float, sunTint: FloatArray) {
        val angle = sim.worldTime * Math.PI.toFloat() * 2f
        val orbitR = 74f
        val sunX = sim.playerX + cos(angle) * orbitR
        val sunY = sim.playerY + sin(angle) * orbitR
        val sunZ = sim.playerZ - 18f
        if (sunY > sim.playerY - 14f) {
            // Outer warm halo + crisp sun core
            drawSolidBox(sunX - 6.2f, sunY - 6.2f, sunZ - 6.2f, 12.4f, 12.4f, 12.4f, 1.0f, 0.82f, 0.34f, 0.24f)
            drawSolidBox(sunX - 3.8f, sunY - 3.8f, sunZ - 3.8f, 7.6f, 7.6f, 7.6f, 1.0f, 0.94f, 0.56f, 1f)
        }
        val moonX = sim.playerX - cos(angle) * orbitR
        val moonY = sim.playerY - sin(angle) * orbitR
        if (moonY > sim.playerY - 14f) {
            drawSolidBox(moonX - 5.2f, moonY - 5.2f, sunZ - 5.2f, 10.4f, 10.4f, 10.4f, 0.72f, 0.85f, 1.0f, 0.22f)
            drawSolidBox(moonX - 3.2f, moonY - 3.2f, sunZ - 3.2f, 6.4f, 6.4f, 6.4f, 0.92f, 0.96f, 1f, 1f)
        }

        // Dense twinkling constellation starfield at dusk & night
        if (daylight < 0.65f && !sim.isStormActive) {
            val starAlpha = ((0.65f - daylight) * 2.1f).coerceIn(0f, 0.96f)
            for (s in 0 until 48) {
                val az = s * 0.1309f + (s % 5) * 0.21f
                val el = 0.20f + ((s * 7) % 9) * 0.085f
                val r = 70f
                val sx = sim.playerX + cos(az) * cos(el) * r
                val sy = sim.playerY + sin(el) * r
                val sz = sim.playerZ + sin(az) * cos(el) * r
                val twinkle = 0.45f + 0.55f * sin(totalTime * 2.9f + s * 1.37f)
                val size = if (s % 4 == 0) 0.75f else 0.48f
                drawSolidBox(sx, sy, sz, size, size, size, 0.98f, 0.96f, 0.88f, starAlpha * twinkle)
            }
        }

        // Layered Volumetric-Style MS-Paint Clouds with warm sunset tint
        val cloudAlpha = if (sim.isStormActive) 0.52f else (0.58f + 0.30f * daylight)
        val cloudR = (if (sim.isStormActive) 0.32f else (0.48f + 0.50f * daylight)) * sunTint[0]
        val cloudG = (if (sim.isStormActive) 0.30f else (0.50f + 0.48f * daylight)) * sunTint[1]
        val cloudB = (if (sim.isStormActive) 0.40f else (0.56f + 0.44f * daylight)) * sunTint[2]
        val baseCx = kotlin.math.floor(sim.playerX / 32.0).toInt() * 32
        val baseCz = kotlin.math.floor(sim.playerZ / 32.0).toInt() * 32
        val drift = (totalTime * 1.4f) % 64f
        for (ox in -1..1) {
            for (oz in -1..1) {
                val cx = baseCx + ox * 32f + drift - 32f
                val cz = baseCz + oz * 32f
                drawSolidBox(cx, 55.6f, cz, 10.5f, 1.4f, 6.0f, cloudR * 0.86f, cloudG * 0.86f, cloudB * 0.90f, cloudAlpha)
                drawSolidBox(cx + 1.2f, 57.0f, cz + 0.8f, 7.6f, 1.8f, 4.2f, cloudR, cloudG, cloudB, cloudAlpha)
                drawSolidBox(cx + 3.0f, 58.6f, cz + 1.6f, 4.2f, 1.1f, 2.5f, cloudR, cloudG, cloudB, cloudAlpha * 0.9f)
            }
        }
    }

    private fun drawGroundShadow(sim: GameSimulation, x: Float, y: Float, z: Float, radius: Float, isTargeted: Boolean) {
        val ix = kotlin.math.floor(x).toInt()
        val iz = kotlin.math.floor(z).toInt()
        var gy = kotlin.math.floor(y + 0.1f).toInt()
        var hitGround = false
        for (step in 0..8) {
            val chk = gy - step
            if (chk < 1) break
            val b = sim.getBlock(ix, chk, iz)
            if (b != BlockIds.AIR && b != BlockIds.WATER) {
                gy = chk + 1
                hitGround = true
                break
            }
        }
        if (!hitGround) return
        val distFade = (1f - (y - gy).coerceAtLeast(0f) * 0.14f).coerceIn(0.15f, 1f)
        val sy = gy + 0.02f
        GLES20.glUseProgram(colorProgram)
        drawSolidBox(x - radius, sy, z - radius, radius * 2f, 0.02f, radius * 2f, 0.06f, 0.08f, 0.12f, 0.34f * distFade)
        if (isTargeted) {
            drawWireBox(x - radius * 1.15f, sy - 0.01f, z - radius * 1.15f, radius * 2.3f, 0.98f, 0.30f, 0.28f, 0.85f)
        }
    }

    private fun drawMobHpBar3D(e: EntityState) {
        val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
        val barW = 0.86f * e.kind.scale.coerceAtMost(1.5f)
        val barH = 0.09f
        val barY = e.y + (when (e.customShape) {
            CreatureShape.QUADRUPED -> 1.05f
            CreatureShape.SLIME_FLOATER -> 1.05f
            CreatureShape.SEA_SERPENT -> 0.95f
            CreatureShape.BIPED -> 2.10f
        }) * e.kind.scale
        GLES20.glUseProgram(colorProgram)
        drawPivotedColorLimb(e.x, barY, e.z, e.yaw, 0f, 0f, 0f, 0f, 0f, 0f, 0f, barW + 0.06f, barH + 0.04f, 0.05f, 0.10f, 0.12f, 0.16f, 0.85f)
        drawPivotedColorLimb(e.x, barY + 0.02f, e.z, e.yaw, -(barW * (1f - frac)) * 0.5f, 0f, 0f, 0f, 0f, 0f, 0f, barW * frac, barH, 0.06f, 0.94f, 0.24f, 0.28f, 0.98f)
    }

    private fun raycastCameraDistance(
        sim: GameSimulation,
        startX: Float, startY: Float, startZ: Float,
        dirX: Float, dirY: Float, dirZ: Float,
        maxDist: Float
    ): Float {
        var d = 0.30f
        val step = 0.14f
        while (d <= maxDist) {
            val cx = startX + dirX * d
            val cy = startY + dirY * d
            val cz = startZ + dirZ * d
            val bx = kotlin.math.floor(cx).toInt()
            val by = kotlin.math.floor(cy).toInt()
            val bz = kotlin.math.floor(cz).toInt()
            val bId = sim.getBlock(bx, by, bz)
            if (bId != BlockIds.AIR && bId != BlockIds.WATER) {
                val def = BlockCatalog.get(bId)
                if (def?.solid == true) {
                    return (d - 0.24f).coerceAtLeast(0.35f)
                }
            }
            d += step
        }
        return maxDist
    }

    private fun setupCamera(sim: GameSimulation, opts: GameOptions) {
        val eyeX = sim.playerX
        val crouchDrop = if (sim.isCrouching) -0.24f else 0f
        val bob = if (opts.viewBobbing && sim.isMovingOnGround && !sim.isPlayerDead) sin(sim.walkPhase * 2f) * 0.055f else 0f
        val deathDrop = if (sim.isPlayerDead) -1.05f else 0f
        val eyeY = (sim.playerY + 1.52f + crouchDrop + bob + deathDrop).coerceAtLeast(sim.playerY + 0.35f)
        val eyeZ = sim.playerZ
        val upX = if (sim.isPlayerDead) 0.42f else 0f
        val upY = if (sim.isPlayerDead) 0.90f else 1f

        val dir = VoxelPhysics.lookVector(sim.playerYaw, sim.playerPitch)
        when (opts.cameraMode) {
            CameraMode.FIRST_PERSON -> {
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    eyeX, eyeY, eyeZ,
                    eyeX + dir[0], eyeY + dir[1], eyeZ + dir[2],
                    upX, upY, 0f
                )
            }
            CameraMode.THIRD_PERSON_BACK -> {
                val maxDist = 3.9f
                val rayX = -dir[0]
                val rayY = -dir[1] + 0.22f
                val rayZ = -dir[2]
                val len = sqrt(rayX * rayX + rayY * rayY + rayZ * rayZ).coerceAtLeast(0.001f)
                val nx = rayX / len; val ny = rayY / len; val nz = rayZ / len
                val actualDist = raycastCameraDistance(sim, eyeX, eyeY, eyeZ, nx, ny, nz, maxDist)
                val cx = eyeX + nx * actualDist
                val cy = (eyeY + ny * actualDist).coerceAtLeast(sim.playerY + 0.42f)
                val cz = eyeZ + nz * actualDist
                Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, eyeX, eyeY - 0.18f, eyeZ, upX, upY, 0f)
            }
            CameraMode.THIRD_PERSON_FRONT -> {
                val maxDist = 3.6f
                val rayX = dir[0]
                val rayY = dir[1] + 0.18f
                val rayZ = dir[2]
                val len = sqrt(rayX * rayX + rayY * rayY + rayZ * rayZ).coerceAtLeast(0.001f)
                val nx = rayX / len; val ny = rayY / len; val nz = rayZ / len
                val actualDist = raycastCameraDistance(sim, eyeX, eyeY, eyeZ, nx, ny, nz, maxDist)
                val cx = eyeX + nx * actualDist
                val cy = (eyeY + ny * actualDist).coerceAtLeast(sim.playerY + 0.42f)
                val cz = eyeZ + nz * actualDist
                Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, eyeX, eyeY - 0.18f, eyeZ, upX, upY, 0f)
            }
        }
    }

    private fun drawWorldBuffer(buf: FloatBuffer, count: Int) {
        val stride = ChunkMesher.FLOATS_PER_VERTEX * 4
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aTexLoc)
        GLES20.glVertexAttribPointer(aTexLoc, 2, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(5)
        GLES20.glEnableVertexAttribArray(aShadeLoc)
        GLES20.glVertexAttribPointer(aShadeLoc, 1, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(aGlowLoc)
        GLES20.glVertexAttribPointer(aGlowLoc, 1, GLES20.GL_FLOAT, false, stride, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
    }

    private fun resolveCustomMobTex(entity: EntityState): Int {
        val key = entity.customAssetId ?: entity.customName ?: "custom_${entity.uid}"
        customMobTexIds[key]?.let { return it }
        val px = entity.customPixels ?: return 0
        if (px.size != 256) return 0
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val tid = ids[0]
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 0 until 16) for (x in 0 until 16) {
            bmp.setPixel(x, y, px[y * 16 + x])
        }
        uploadBitmapTexture(tid, bmp)
        bmp.recycle()
        customMobTexIds[key] = tid
        return tid
    }

    private fun drawEntity3D(e: EntityState, light: Float) {
        val s = e.kind.scale
        val hurt = e.hurtTimer > 0f
        val tintR = 1.0f
        val tintG = if (hurt) 0.38f else 1.0f
        val tintB = if (hurt) 0.38f else 1.0f
        val customTex = if (e.customPixels != null) resolveCustomMobTex(e) else 0
        val useMobTex = customTex == 0
        val texId = if (useMobTex) mobAtlasTextureId else customTex

        val faceUv = if (useMobTex) MobTextureAtlas.tileUvBounds(MobTextureAtlas.faceTileId(e.kind)) else floatArrayOf(0f, 0f, 1f, 1f)
        val headSideUv = if (useMobTex) MobTextureAtlas.tileUvBounds(MobTextureAtlas.headSideTileId(e.kind)) else null
        val bodyUv = if (useMobTex) MobTextureAtlas.tileUvBounds(MobTextureAtlas.bodyTileId(e.kind)) else floatArrayOf(0f, 0f, 1f, 1f)
        val customCr = ((e.customBodyColor shr 16) and 0xFF) / 255f * tintR * light
        val customCg = ((e.customBodyColor shr 8) and 0xFF) / 255f * tintG * light
        val customCb = (e.customBodyColor and 0xFF) / 255f * tintB * light
        val effLight = if (e.kind.isBoss || e.kind == MobKind.MOOSHROOM_CALF || e.kind == MobKind.LAVA_IMP || e.kind == MobKind.STARLIGHT_JELLY || e.kind == MobKind.SAKURA_SPIRIT) 1.05f else light

        val yaw = e.yaw
        val gait = e.animPhase * 6.0f
        val legSwingDeg = sin(gait) * 34f
        val armSwingDeg = sin(gait) * 30f
        val breath = sin(totalTime * 2.8f + e.uid) * 0.025f * s
        val bodyBob = abs(sin(gait)) * 0.045f * s + breath
        val headBobPitch = sin(gait * 2f) * 4f
        val headLookYaw = sin(totalTime * 1.3f + e.uid * 1.7f) * 8f

        when (e.customShape) {
            CreatureShape.QUADRUPED -> {
                val isShell = e.kind == MobKind.REEF_TURTLE || e.kind == MobKind.STONE_BEETLE
                val isCrabScorpion = e.kind == MobKind.DESERT_SCORPION || e.kind == MobKind.MAGMA_CRAB
                val bodyH = when {
                    isShell -> 0.30f * s
                    isCrabScorpion -> 0.24f * s
                    else -> 0.44f * s
                }
                val torsoY = (if (e.isSitting) 0.22f else 0.32f) * s + bodyBob
                val legLen = if (isShell || isCrabScorpion) 0.24f * s else 0.34f * s

                // Main articulated torso
                drawPivotedTexturedLimb(
                    cx = e.x, pivotY = torsoY, cz = e.z, yawDeg = yaw,
                    ox = 0f, oy = 0f, oz = 0f, limbPivotY = 0f,
                    pitchDeg = sin(gait * 2f) * 2.5f, rollDeg = 0f, extraYawDeg = 0f,
                    sx = if (isShell || isCrabScorpion) 0.78f * s else 0.66f * s,
                    sy = bodyH,
                    sz = 0.88f * s,
                    uvRect = bodyUv, texId = texId, r = tintR, g = tintG, b = tintB, a = 1f, light = effLight
                )

                // Domed shell / beetle carapace
                if (isShell) {
                    val sr = ((e.kind.accentColor shr 16) and 0xFF) / 255f * effLight * tintR
                    val sg = ((e.kind.accentColor shr 8) and 0xFF) / 255f * effLight * tintG
                    val sb = (e.kind.accentColor and 0xFF) / 255f * effLight * tintB
                    drawPivotedColorLimb(
                        e.x, torsoY + bodyH * 0.9f, e.z, yaw, 0f, 0f, 0.02f * s, 0f,
                        0f, 0f, 0f, 0.64f * s, 0.16f * s, 0.74f * s, sr, sg, sb, 1f
                    )
                }

                // Single-face Head (-Z only!) + ears / horns / antlers / pincers
                val headY = torsoY + bodyH * 0.45f
                drawTexturedHead(
                    cx = e.x, pivotY = headY, cz = e.z, yawDeg = yaw,
                    ox = 0f, oy = 0f, oz = -0.52f * s,
                    pitchDeg = headBobPitch, rollDeg = 0f, extraYawDeg = headLookYaw,
                    sx = 0.46f * s, sy = 0.42f * s, sz = 0.44f * s,
                    faceUv = faceUv, sideUv = headSideUv, texId = texId,
                    fallbackR = customCr, fallbackG = customCg, fallbackB = customCb,
                    r = tintR, g = tintG, b = tintB, light = effLight
                )

                // Species silhouettes (Ears, Antlers, Pincers & Scorpion Stinger)
                val ar = ((e.kind.accentColor shr 16) and 0xFF) / 255f * effLight * tintR
                val ag = ((e.kind.accentColor shr 8) and 0xFF) / 255f * effLight * tintG
                val ab = (e.kind.accentColor and 0xFF) / 255f * effLight * tintB
                val br = ((e.kind.bodyColor shr 16) and 0xFF) / 255f * effLight * tintR
                val bg = ((e.kind.bodyColor shr 8) and 0xFF) / 255f * effLight * tintG
                val bb = (e.kind.bodyColor and 0xFF) / 255f * effLight * tintB

                if (e.kind in setOf(MobKind.PAINT_PUP, MobKind.SAKURA_FOX, MobKind.RED_PANDA, MobKind.PANDA_CUB)) {
                    drawPivotedColorLimb(e.x, headY + 0.40f * s, e.z, yaw, -0.15f * s, 0f, -0.48f * s, 0f, 0f, -10f, headLookYaw, 0.12f * s, 0.15f * s, 0.10f * s, br, bg, bb, 1f)
                    drawPivotedColorLimb(e.x, headY + 0.40f * s, e.z, yaw, 0.15f * s, 0f, -0.48f * s, 0f, 0f, 10f, headLookYaw, 0.12f * s, 0.15f * s, 0.10f * s, br, bg, bb, 1f)
                } else if (e.kind in setOf(MobKind.DOODLE_COW, MobKind.MEADOW_DEER, MobKind.SAVANNA_GAZELLE, MobKind.MOOSHROOM_CALF)) {
                    drawPivotedColorLimb(e.x, headY + 0.40f * s, e.z, yaw, -0.17f * s, 0f, -0.46f * s, 0f, -12f, -18f, headLookYaw, 0.08f * s, 0.22f * s, 0.08f * s, ar, ag, ab, 1f)
                    drawPivotedColorLimb(e.x, headY + 0.40f * s, e.z, yaw, 0.17f * s, 0f, -0.46f * s, 0f, -12f, 18f, headLookYaw, 0.08f * s, 0.22f * s, 0.08f * s, ar, ag, ab, 1f)
                } else if (isCrabScorpion) {
                    val pinchAngle = sin(totalTime * 4f + e.uid) * 14f
                    drawPivotedColorLimb(e.x, torsoY + 0.10f * s, e.z, yaw, -0.46f * s, 0f, -0.56f * s, 0f, 0f, 0f, -20f + pinchAngle, 0.18f * s, 0.14f * s, 0.34f * s, br, bg, bb, 1f)
                    drawPivotedColorLimb(e.x, torsoY + 0.10f * s, e.z, yaw, 0.46f * s, 0f, -0.56f * s, 0f, 0f, 0f, 20f - pinchAngle, 0.18f * s, 0.14f * s, 0.34f * s, br, bg, bb, 1f)
                } else if (e.kind == MobKind.DESERT_CAMEL) {
                    // Curved desert camel hump
                    drawPivotedTexturedLimb(e.x, torsoY + bodyH * 0.95f, e.z, yaw, 0f, 0f, 0.06f * s, 0f, 0f, 0f, 0f, 0.46f * s, 0.38f * s, 0.52f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                } else if (e.kind == MobKind.FOREST_BEAR) {
                    // Thick muscular shoulder hump & bear ears
                    drawPivotedColorLimb(e.x, headY + 0.34f * s, e.z, yaw, -0.16f * s, 0f, -0.46f * s, 0f, 0f, -8f, headLookYaw, 0.11f * s, 0.11f * s, 0.08f * s, br, bg, bb, 1f)
                    drawPivotedColorLimb(e.x, headY + 0.34f * s, e.z, yaw, 0.16f * s, 0f, -0.46f * s, 0f, 0f, 8f, headLookYaw, 0.11f * s, 0.11f * s, 0.08f * s, br, bg, bb, 1f)
                    drawPivotedColorLimb(e.x, torsoY + bodyH * 0.85f, e.z, yaw, 0f, 0f, -0.18f * s, 0f, 0f, 0f, 0f, 0.68f * s, 0.22f * s, 0.42f * s, br, bg, bb, 1f)
                } else if (e.kind == MobKind.CAVE_SPIDER) {
                    // Spider venom chelicerae fangs
                    drawPivotedColorLimb(e.x, headY - 0.08f * s, e.z, yaw, -0.10f * s, 0f, -0.58f * s, 0f, 15f, 0f, 0f, 0.06f * s, 0.14f * s, 0.08f * s, 0.95f, 0.95f, 0.98f, 1f)
                    drawPivotedColorLimb(e.x, headY - 0.08f * s, e.z, yaw, 0.10f * s, 0f, -0.58f * s, 0f, 15f, 0f, 0f, 0.06f * s, 0.14f * s, 0.08f * s, 0.95f, 0.95f, 0.98f, 1f)
                }

                // 4 Hip-Pivoted Rotating Legs! (8 legs for Cave Spider)
                val hipY = torsoY + 0.04f * s
                val hindPitch = if (e.isSitting) -58f else -legSwingDeg
                if (e.kind == MobKind.CAVE_SPIDER) {
                    // 8 sprawling jointed arachnid legs
                    for (i in 0 until 4) {
                        val zOff = (-0.30f + i * 0.20f) * s
                        val swing = sin(gait + i * 1.57f) * 28f
                        drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, -0.36f * s, 0f, zOff, -legLen * 0.6f, swing, -28f, 0f, 0.11f * s, legLen * 1.3f, 0.11f * s, bodyUv, texId, tintR * 0.82f, tintG * 0.82f, tintB * 0.82f, 1f, effLight)
                        drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, 0.36f * s, 0f, zOff, -legLen * 0.6f, -swing, 28f, 0f, 0.11f * s, legLen * 1.3f, 0.11f * s, bodyUv, texId, tintR * 0.82f, tintG * 0.82f, tintB * 0.82f, 1f, effLight)
                    }
                } else {
                    drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, -0.22f * s, 0f, -0.28f * s, -legLen, legSwingDeg, 0f, 0f, 0.17f * s, legLen, 0.17f * s, bodyUv, texId, tintR * 0.84f, tintG * 0.84f, tintB * 0.84f, 1f, effLight)
                    drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, 0.22f * s, 0f, -0.28f * s, -legLen, -legSwingDeg, 0f, 0f, 0.17f * s, legLen, 0.17f * s, bodyUv, texId, tintR * 0.84f, tintG * 0.84f, tintB * 0.84f, 1f, effLight)
                    drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, -0.22f * s, 0f, 0.28f * s, -legLen, hindPitch, 0f, 0f, 0.17f * s, legLen, 0.17f * s, bodyUv, texId, tintR * 0.84f, tintG * 0.84f, tintB * 0.84f, 1f, effLight)
                    drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, 0.22f * s, 0f, 0.28f * s, -legLen, if (e.isSitting) -58f else legSwingDeg, 0f, 0f, 0.17f * s, legLen, 0.17f * s, bodyUv, texId, tintR * 0.84f, tintG * 0.84f, tintB * 0.84f, 1f, effLight)
                }

                // Articulated Tail (or arched stinger tail for Desert Scorpion)
                val tailWagDeg = sin(totalTime * 6.5f + e.uid) * (if (e.isTamed) 28f else 15f)
                if (e.kind == MobKind.DESERT_SCORPION) {
                    drawPivotedTexturedLimb(e.x, torsoY + 0.18f * s, e.z, yaw, 0f, 0f, 0.44f * s, 0f, -45f, 0f, tailWagDeg * 0.4f, 0.14f * s, 0.44f * s, 0.14f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                } else if (e.kind != MobKind.CAVE_SPIDER) {
                    drawPivotedTexturedLimb(e.x, torsoY + bodyH * 0.65f, e.z, yaw, 0f, 0f, 0.44f * s, -0.10f * s, 38f, 0f, tailWagDeg, 0.14f * s, 0.16f * s, 0.30f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                }

                if (e.isTamed) {
                    GLES20.glUseProgram(colorProgram)
                    drawPivotedColorLimb(e.x, torsoY + bodyH * 0.55f, e.z, yaw, 0f, 0f, -0.34f * s, 0f, 0f, 0f, 0f, 0.50f * s, 0.10f * s, 0.14f * s, 0.96f, 0.18f, 0.24f, 1f)
                }
            }
            CreatureShape.BIPED -> {
                val legH = 0.64f * s
                val armH = 0.58f * s
                val hipY = e.y + legH
                val shoulderY = e.y + 1.26f * s + breath

                // Hip-pivoted rotating legs
                drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, -0.14f * s, 0f, 0f, -legH, legSwingDeg, 0f, 0f, 0.20f * s, legH, 0.22f * s, bodyUv, texId, tintR * 0.85f, tintG * 0.85f, tintB * 0.85f, 1f, effLight)
                drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, 0.14f * s, 0f, 0f, -legH, -legSwingDeg, 0f, 0f, 0.20f * s, legH, 0.22f * s, bodyUv, texId, tintR * 0.85f, tintG * 0.85f, tintB * 0.85f, 1f, effLight)

                // Torso
                drawPivotedTexturedLimb(e.x, e.y + 0.64f * s + breath, e.z, yaw, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.54f * s, 0.68f * s, 0.32f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)

                // Shoulder-pivoted arms (Skeletons raise arms forward to aim!)
                val isAiming = e.kind == MobKind.CHARCOAL_SKELETON || e.kind == MobKind.PIRATE_SKELETON
                val isWraith = e.kind == MobKind.DUNGEON_WRAITH
                val leftArmPitch = when {
                    isWraith -> -55f + sin(totalTime * 3f) * 12f
                    isAiming -> -68f + armSwingDeg * 0.3f
                    else -> -armSwingDeg
                }
                val rightArmPitch = when {
                    isWraith -> -55f - sin(totalTime * 3f) * 12f
                    isAiming -> -72f - armSwingDeg * 0.3f
                    else -> armSwingDeg
                }
                drawPivotedTexturedLimb(e.x, shoulderY, e.z, yaw, -0.37f * s, 0f, 0f, -armH, leftArmPitch, 4f, 0f, 0.18f * s, armH, 0.20f * s, bodyUv, texId, tintR * 0.92f, tintG * 0.92f, tintB * 0.92f, 1f, effLight)
                drawPivotedTexturedLimb(e.x, shoulderY, e.z, yaw, 0.37f * s, 0f, 0f, -armH, rightArmPitch, -4f, 0f, 0.18f * s, armH, 0.20f * s, bodyUv, texId, tintR * 0.92f, tintG * 0.92f, tintB * 0.92f, 1f, effLight)

                // Single-face Head (-Z only!) with natural look sway
                drawTexturedHead(
                    cx = e.x, pivotY = e.y + 1.33f * s + breath, cz = e.z, yawDeg = yaw,
                    ox = 0f, oy = 0f, oz = 0f,
                    pitchDeg = headBobPitch * 0.7f, rollDeg = 0f, extraYawDeg = headLookYaw,
                    sx = 0.50f * s, sy = 0.50f * s, sz = 0.50f * s,
                    faceUv = faceUv, sideUv = headSideUv, texId = texId,
                    fallbackR = customCr, fallbackG = customCg, fallbackB = customCb,
                    r = tintR, g = tintG, b = tintB, light = effLight
                )

                if (isWraith) {
                    // Floating ethereal ghostly robes swaying
                    val robeWave = sin(totalTime * 4.5f) * 15f
                    drawPivotedTexturedLimb(e.x, hipY, e.z, yaw, 0f, 0f, 0f, -0.45f * s, robeWave, 0f, 0f, 0.44f * s, 0.52f * s, 0.34f * s, bodyUv, texId, tintR, tintG, tintB, 0.88f, effLight)
                }

                if (e.kind == MobKind.CANVAS_TITAN) {
                    GLES20.glUseProgram(colorProgram)
                    val pulse = if (e.phase2Active) 1.0f else 0.76f
                    drawPivotedColorLimb(e.x, e.y + 1.84f * s + breath, e.z, yaw, 0f, 0f, 0f, 0f, 0f, 0f, headLookYaw, 0.54f * s, 0.14f * s, 0.54f * s, 0.98f, 0.82f * pulse, 0.16f, 1f)
                    // Titan Pauldrons + orbiting Phase-2 shard
                    drawPivotedColorLimb(e.x, shoulderY + 0.04f * s, e.z, yaw, -0.42f * s, 0f, 0f, 0f, 0f, 10f, 0f, 0.28f * s, 0.18f * s, 0.36f * s, 0.08f, 0.72f, 0.65f, 1f)
                    drawPivotedColorLimb(e.x, shoulderY + 0.04f * s, e.z, yaw, 0.42f * s, 0f, 0f, 0f, 0f, -10f, 0f, 0.28f * s, 0.18f * s, 0.36f * s, 0.08f, 0.72f, 0.65f, 1f)
                    if (e.phase2Active) {
                        val orbA = totalTime * 3.5f
                        drawSolidBox(e.x + cos(orbA) * 1.4f, e.y + 1.2f * s, e.z + sin(orbA) * 1.4f, 0.32f, 0.32f, 0.32f, 0.16f, 0.92f, 0.84f, 1f)
                    }
                }
            }
            CreatureShape.SLIME_FLOATER -> {
                val isDragon = e.kind in setOf(
                    MobKind.FIRE_DRAGON, MobKind.FROST_DRAGON, MobKind.STORM_DRAGON, MobKind.VOID_DRAGON
                )
                val isFlyer = isDragon || e.kind in setOf(
                    MobKind.VOID_SCRIBBLER, MobKind.CRYSTAL_DRAKE, MobKind.CLOUD_OWL,
                    MobKind.SHADOW_BAT, MobKind.CANYON_WYVERN, MobKind.SAKURA_SPIRIT, MobKind.LAVA_IMP
                )
                val bob = sin(e.animPhase * 3.8f + e.uid) * (if (isFlyer) 0.16f else 0.12f) * s
                val squashY = if (isFlyer) 1f else (1f + sin(e.animPhase * 4.5f) * 0.12f).coerceIn(0.80f, 1.22f)
                val squashXZ = kotlin.math.sqrt(1f / squashY)
                val bodyAlpha = if (e.kind == MobKind.INK_SLIME || e.kind == MobKind.ELECTRIC_JELLY || e.kind == MobKind.STARLIGHT_JELLY) 0.90f else 1f

                // Single-face Head/Core (-Z only -> never 6 faces on slimes or owls!)
                drawTexturedHead(
                    cx = e.x, pivotY = e.y + 0.14f * s + bob, cz = e.z, yawDeg = yaw,
                    ox = 0f, oy = 0f, oz = 0f,
                    pitchDeg = if (isFlyer) sin(totalTime * 3f + e.uid) * 6f else 0f, rollDeg = 0f, extraYawDeg = 0f,
                    sx = 0.72f * s * squashXZ, sy = 0.64f * s * squashY, sz = 0.72f * s * squashXZ,
                    faceUv = faceUv, sideUv = headSideUv, texId = texId,
                    fallbackR = customCr, fallbackG = customCg, fallbackB = customCb,
                    r = tintR, g = tintG, b = tintB, light = effLight, a = bodyAlpha
                )

                if (isFlyer) {
                    // Hinged Rotational Flapping Wings from Left & Right Shoulders!
                    val flapAngle = sin(e.animPhase * 9.5f + totalTime * 4.2f) * 40f
                    val wingLen = if (isDragon) 1.25f * s else if (e.kind.isBoss || e.kind == MobKind.CRYSTAL_DRAKE || e.kind == MobKind.CANYON_WYVERN) 0.92f * s else 0.64f * s
                    val wingY = e.y + 0.48f * s + bob
                    drawPivotedTexturedLimb(e.x, wingY, e.z, yaw, -0.34f * s, 0f, 0.04f * s, -0.05f * s, 0f, flapAngle, 0f, wingLen, 0.12f * s, 0.38f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight, pivotOffsetX = -wingLen * 0.5f)
                    drawPivotedTexturedLimb(e.x, wingY, e.z, yaw, 0.34f * s, 0f, 0.04f * s, -0.05f * s, 0f, -flapAngle, 0f, wingLen, 0.12f * s, 0.38f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight, pivotOffsetX = wingLen * 0.5f)

                    if (isDragon) {
                        // Large Dragon Horns & Articulated Dragon Tail
                        val ar = ((e.kind.accentColor shr 16) and 0xFF) / 255f * effLight * tintR
                        val ag = ((e.kind.accentColor shr 8) and 0xFF) / 255f * effLight * tintG
                        val ab = (e.kind.accentColor and 0xFF) / 255f * effLight * tintB
                        drawPivotedColorLimb(e.x, e.y + 0.60f * s + bob, e.z, yaw, -0.22f * s, 0f, 0.10f * s, 0f, -24f, -18f, 0f, 0.10f * s, 0.38f * s, 0.10f * s, ar, ag, ab, 1f)
                        drawPivotedColorLimb(e.x, e.y + 0.60f * s + bob, e.z, yaw, 0.22f * s, 0f, 0.10f * s, 0f, -24f, 18f, 0f, 0.10f * s, 0.38f * s, 0.10f * s, ar, ag, ab, 1f)
                        val tailSway = sin(totalTime * 4.2f + e.uid) * 20f
                        drawPivotedTexturedLimb(e.x, e.y + 0.18f * s + bob, e.z, yaw, 0f, 0f, 0.52f * s, 0f, 14f, 0f, tailSway, 0.22f * s, 0.20f * s, 0.74f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                    }

                    if (e.kind == MobKind.VOID_SCRIBBLER) {
                        GLES20.glUseProgram(colorProgram)
                        val orb = totalTime * 2.8f
                        for (k in 0 until 3) {
                            val ang = orb + k * 2.094f
                            drawSolidBox(e.x + cos(ang) * 1.35f, e.y + 0.65f * s + bob, e.z + sin(ang) * 1.35f, 0.24f, 0.24f, 0.24f, 0.90f, 0.45f, 0.98f, 1f)
                        }
                    }
                } else if (e.kind == MobKind.ELECTRIC_JELLY || e.kind == MobKind.STARLIGHT_JELLY) {
                    // Floating tentacles swaying gently underneath jellyfish
                    val tentSwing = sin(totalTime * 4f + e.uid) * 16f
                    for (tx in listOf(-0.20f, 0.20f)) {
                        drawPivotedTexturedLimb(e.x, e.y + 0.16f * s + bob, e.z, yaw, tx * s, 0f, 0f, -0.26f * s, tentSwing, 0f, 0f, 0.09f * s, 0.28f * s, 0.09f * s, bodyUv, texId, tintR, tintG, tintB, 0.88f, effLight)
                    }
                }
            }
            CreatureShape.SEA_SERPENT -> {
                val segYaw1 = sin(e.animPhase * 5.5f) * 16f
                val segYaw2 = sin(e.animPhase * 5.5f - 1.0f) * 24f
                val segYaw3 = sin(e.animPhase * 5.5f - 2.0f) * 30f
                val baseSerpY = e.y + 0.22f * s

                // Single-face Head + Dorsal Ridge + 3 Undulating Segments
                drawTexturedHead(
                    cx = e.x, pivotY = baseSerpY, cz = e.z, yawDeg = yaw,
                    ox = 0f, oy = 0f, oz = -0.32f * s,
                    pitchDeg = 0f, rollDeg = 0f, extraYawDeg = segYaw1 * 0.4f,
                    sx = if (e.kind == MobKind.CLOWNFISH) 0.32f * s else if (e.kind == MobKind.MANTA_RAY) 0.72f * s else 0.54f * s,
                    sy = if (e.kind == MobKind.MANTA_RAY) 0.22f * s else 0.44f * s,
                    sz = 0.56f * s,
                    faceUv = faceUv, sideUv = headSideUv, texId = texId,
                    fallbackR = customCr, fallbackG = customCg, fallbackB = customCb,
                    r = tintR, g = tintG, b = tintB, light = effLight
                )

                if (e.kind == MobKind.MANTA_RAY) {
                    // Wide undulating manta ray pectoral wings
                    val wingWave = sin(e.animPhase * 4.5f) * 22f
                    drawPivotedTexturedLimb(e.x, baseSerpY + 0.02f * s, e.z, yaw, -0.52f * s, 0f, 0f, 0f, 0f, wingWave, 0f, 0.65f * s, 0.08f * s, 0.60f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                    drawPivotedTexturedLimb(e.x, baseSerpY + 0.02f * s, e.z, yaw, 0.52f * s, 0f, 0f, 0f, 0f, -wingWave, 0f, 0.65f * s, 0.08f * s, 0.60f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                } else if (e.kind == MobKind.KRAKEN_LEVIATHAN) {
                    // 6 sprawling abyssal leviathan tentacles
                    for (k in 0 until 6) {
                        val ang = k * 1.047f + sin(totalTime * 3f + k) * 0.25f
                        val tx = cos(ang) * 0.65f * s
                        val tz = sin(ang) * 0.65f * s
                        val tSwing = sin(totalTime * 4.5f + k * 1.2f) * 26f
                        drawPivotedTexturedLimb(e.x, baseSerpY, e.z, yaw, tx, 0f, tz, -0.4f * s, tSwing, 0f, 0f, 0.16f * s, 0.72f * s, 0.16f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                    }
                } else if (e.kind == MobKind.DOLPHIN) {
                    // Dorsal fin & flippers
                    val ar = ((e.kind.accentColor shr 16) and 0xFF) / 255f * effLight * tintR
                    val ag = ((e.kind.accentColor shr 8) and 0xFF) / 255f * effLight * tintG
                    val ab = (e.kind.accentColor and 0xFF) / 255f * effLight * tintB
                    drawPivotedColorLimb(e.x, baseSerpY + 0.28f * s, e.z, yaw, 0f, 0f, 0.15f * s, 0f, -20f, 0f, 0f, 0.08f * s, 0.22f * s, 0.18f * s, ar, ag, ab, 1f)
                }

                drawPivotedTexturedLimb(e.x, baseSerpY + 0.04f * s, e.z, yaw, 0f, 0f, 0.26f * s, 0f, 0f, 0f, segYaw1, 0.44f * s, 0.36f * s, 0.58f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                drawPivotedTexturedLimb(e.x, baseSerpY + 0.06f * s, e.z, yaw, sin(e.animPhase * 5.5f) * 0.16f * s, 0f, 0.78f * s, 0f, 0f, 0f, segYaw2, 0.34f * s, 0.28f * s, 0.52f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                drawPivotedTexturedLimb(e.x, baseSerpY + 0.08f * s, e.z, yaw, -sin(e.animPhase * 5.5f) * 0.22f * s, 0f, 1.22f * s, 0f, 0f, 0f, segYaw3, 0.20f * s, 0.20f * s, 0.40f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                drawPivotedTexturedLimb(e.x, baseSerpY + 0.04f * s, e.z, yaw, 0f, 0f, 0.26f * s, 0f, 0f, 0f, segYaw1, 0.44f * s, 0.36f * s, 0.58f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                drawPivotedTexturedLimb(e.x, baseSerpY + 0.06f * s, e.z, yaw, sin(e.animPhase * 5.5f) * 0.16f * s, 0f, 0.78f * s, 0f, 0f, 0f, segYaw2, 0.34f * s, 0.28f * s, 0.52f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
                drawPivotedTexturedLimb(e.x, baseSerpY + 0.08f * s, e.z, yaw, -sin(e.animPhase * 5.5f) * 0.22f * s, 0f, 1.22f * s, 0f, 0f, 0f, segYaw3, 0.20f * s, 0.20f * s, 0.40f * s, bodyUv, texId, tintR, tintG, tintB, 1f, effLight)
            }
        }
    }

    /**
     * Rayman-style player avatar for remote LAN friends:
     * Large single-face head, smaller detached torso, 2 floating hands, 2 floating feet!
     */
    private fun drawRemotePlayer3D(rp: RemotePlayerState, light: Float) {
        val r = ((rp.colorArgb shr 16) and 0xFF) / 255f
        val g = ((rp.colorArgb shr 8) and 0xFF) / 255f
        val b = (rp.colorArgb and 0xFF) / 255f
        val hr = ((rp.skinHeadColor shr 16) and 0xFF) / 255f
        val hg = ((rp.skinHeadColor shr 8) and 0xFF) / 255f
        val hb = (rp.skinHeadColor and 0xFF) / 255f
        val er = ((rp.skinEyeColor shr 16) and 0xFF) / 255f
        val eg = ((rp.skinEyeColor shr 8) and 0xFF) / 255f
        val eb = (rp.skinEyeColor and 0xFF) / 255f

        val floatBob = sin(totalTime * 3.5f) * 0.032f
        GLES20.glUseProgram(colorProgram)
        drawPivotedColorLimb(rp.x, rp.y + 0.03f, rp.z, rp.yaw, -0.15f, 0f, 0f, 0f, 0f, 0f, 0f, 0.20f, 0.16f, 0.28f, r * 0.85f * light, g * 0.85f * light, b * 0.85f * light, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 0.03f, rp.z, rp.yaw, 0.15f, 0f, 0f, 0f, 0f, 0f, 0f, 0.20f, 0.16f, 0.28f, r * 0.85f * light, g * 0.85f * light, b * 0.85f * light, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 0.56f + floatBob, rp.z, rp.yaw, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.34f, 0.38f, 0.24f, r * light, g * light, b * light, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 0.58f + floatBob * 1.3f, rp.z, rp.yaw, -0.36f, 0f, -0.05f, 0f, 0f, 0f, 0f, 0.17f, 0.17f, 0.17f, hr * light, hg * light, hb * light, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 0.58f - floatBob * 1.3f, rp.z, rp.yaw, 0.36f, 0f, -0.05f, 0f, 0f, 0f, 0f, 0.17f, 0.17f, 0.17f, hr * light, hg * light, hb * light, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 1.14f + floatBob, rp.z, rp.yaw, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.54f, 0.54f, 0.54f, hr * light, hg * light, hb * light, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 1.38f + floatBob, rp.z, rp.yaw, -0.11f, 0f, -0.28f, 0f, 0f, 0f, 0f, 0.09f, 0.12f, 0.04f, er, eg, eb, 1f)
        drawPivotedColorLimb(rp.x, rp.y + 1.38f + floatBob, rp.z, rp.yaw, 0.11f, 0f, -0.28f, 0f, 0f, 0f, 0f, 0.09f, 0.12f, 0.04f, er, eg, eb, 1f)
    }

    /**
     * Rayman-style local player avatar:
     * - Large single-face textured head with user's exact 16x16 skin face on -Z & solid head color on sides/back
     * - Smaller detached torso floating cleanly below with forward sprint lean
     * - Two floating hands & rotating heel-toe floating feet (NO leg/arm sticks!)
     */
    private fun drawLocalPlayerAvatar(sim: GameSimulation, opts: GameOptions, light: Float) {
        val px = opts.playerSkinPixels
        val headCol = px.getOrNull(18) ?: 0xFFFFFFFF.toInt()
        val bodyCol = px.getOrNull(220) ?: headCol
        val hurtTintG = if (sim.playerHurtTimer > 0f) 0.42f else 1.0f
        val hurtTintB = if (sim.playerHurtTimer > 0f) 0.42f else 1.0f

        val hr = ((headCol shr 16) and 0xFF) / 255f
        val hg = ((headCol shr 8) and 0xFF) / 255f * hurtTintG
        val hb = (headCol and 0xFF) / 255f * hurtTintB

        val br = ((bodyCol shr 16) and 0xFF) / 255f
        val bg = ((bodyCol shr 8) and 0xFF) / 255f * hurtTintG
        val bb = (bodyCol and 0xFF) / 255f * hurtTintB

        val yaw = sim.avatarBodyYaw
        val moving = sim.isMovingOnGround || abs(sim.inputForward) > 0.05f || abs(sim.inputStrafe) > 0.05f
        val walkCycle = sim.walkPhase * 4.5f
        val stride = if (moving) sin(walkCycle) * 0.24f else 0f
        val footPitchL = if (moving) sin(walkCycle) * 28f else 0f
        val footPitchR = if (moving) -sin(walkCycle) * 28f else 0f
        val stepLiftL = if (moving) kotlin.math.max(0f, cos(walkCycle)) * 0.14f else 0f
        val stepLiftR = if (moving) kotlin.math.max(0f, -cos(walkCycle)) * 0.14f else 0f

        val idleFloat = sin(totalTime * 3.4f) * 0.032f
        val crouchOff = if (sim.isCrouching) -0.14f else 0f
        val sprintLean = if (moving && sim.isSprinting) -10f else if (moving) -4f else 0f
        val punch = sin(sim.swingAnim * Math.PI.toFloat()) * 0.36f
        val headLeadYaw = ((((sim.playerYaw - sim.avatarBodyYaw) % 360f) + 540f) % 360f) - 180f
        val deadPitch = if (sim.isPlayerDead) 78f else 0f
        val deadDrop = if (sim.isPlayerDead) -0.35f else 0f

        val helmDef = BlockCatalog.get(sim.armorSlots[0].itemId)
        val chestDef = BlockCatalog.get(sim.armorSlots[1].itemId)
        val bootsDef = BlockCatalog.get(sim.armorSlots[3].itemId)

        val ftr = bootsDef?.let { ((it.primaryColorHex shr 16) and 0xFF) / 255f } ?: (hr * 0.90f)
        val ftg = (bootsDef?.let { ((it.primaryColorHex shr 8) and 0xFF) / 255f } ?: (hg * 0.90f)) * hurtTintG
        val ftb = (bootsDef?.let { (it.primaryColorHex and 0xFF) / 255f } ?: (hb * 0.90f)) * hurtTintB

        val cr = chestDef?.let { ((it.primaryColorHex shr 16) and 0xFF) / 255f } ?: br
        val cg = (chestDef?.let { ((it.primaryColorHex shr 8) and 0xFF) / 255f } ?: bg) * hurtTintG
        val cb = (chestDef?.let { (it.primaryColorHex and 0xFF) / 255f } ?: bb) * hurtTintB

        // 1. Two Floating Heel-Toe Animated Feet + Dark Shoe Soles (NO leg sticks)
        GLES20.glUseProgram(colorProgram)
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.02f + stepLiftL, sim.playerZ, yaw, -0.16f, 0f, stride, 0f, footPitchL, 0f, 0f, 0.21f, 0.14f, 0.29f, ftr * light, ftg * light, ftb * light, 1f)
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.005f + stepLiftL, sim.playerZ, yaw, -0.16f, 0f, stride, 0f, footPitchL, 0f, 0f, 0.22f, 0.04f, 0.30f, 0.14f * light, 0.16f * light, 0.20f * light, 1f)
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.02f + stepLiftR, sim.playerZ, yaw, 0.16f, 0f, -stride, 0f, footPitchR, 0f, 0f, 0.21f, 0.14f, 0.29f, ftr * light, ftg * light, ftb * light, 1f)
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.005f + stepLiftR, sim.playerZ, yaw, 0.16f, 0f, -stride, 0f, footPitchR, 0f, 0f, 0.22f, 0.04f, 0.30f, 0.14f * light, 0.16f * light, 0.20f * light, 1f)

        // 2. Smaller Detached Torso + Waist Belt Trim floating above feet with dynamic sprint lean
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.54f + idleFloat + crouchOff + deadDrop, sim.playerZ, yaw, 0f, 0f, 0f, 0f, sprintLean + deadPitch, 0f, 0f, 0.34f, 0.38f, 0.23f, cr * light, cg * light, cb * light, 1f)
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.55f + idleFloat + crouchOff + deadDrop, sim.playerZ, yaw, 0f, 0f, 0f, 0f, sprintLean + deadPitch, 0f, 0f, 0.36f, 0.07f, 0.25f, 0.18f * light, 0.20f * light, 0.26f * light, 1f)

        // 3. Two Floating Hands hovering beside torso (animated swing + punch arc)
        val handBobL = sin(totalTime * 3.8f) * 0.032f
        val handBobR = cos(totalTime * 3.8f) * 0.032f
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.58f + idleFloat + crouchOff + handBobL + deadDrop, sim.playerZ, yaw, -0.38f, 0f, -stride * 0.85f - 0.05f, 0f, -footPitchL * 0.6f, 0f, 0f, 0.18f, 0.18f, 0.18f, hr * light, hg * light, hb * light, 1f)
        drawPivotedColorLimb(sim.playerX, sim.playerY + 0.58f + idleFloat + crouchOff + handBobR + punch * 0.26f + deadDrop, sim.playerZ, yaw, 0.38f, 0f, stride * 0.85f - 0.05f - punch, 0f, -footPitchR * 0.6f - punch * 95f, 0f, 0f, 0.18f, 0.18f, 0.18f, hr * light, hg * light, hb * light, 1f)

        // Multi-part miniature held weapon/tool/block hovering at right floating hand!
        BlockCatalog.get(sim.selectedItemId)?.let { held ->
            val ir = ((held.primaryColorHex shr 16) and 0xFF) / 255f
            val ig = ((held.primaryColorHex shr 8) and 0xFF) / 255f
            val ib = (held.primaryColorHex and 0xFF) / 255f
            val toolY = sim.playerY + 0.63f + idleFloat + crouchOff + punch * 0.30f + deadDrop
            val toolZ = stride * 0.85f - 0.22f - punch
            val toolPitch = -22f - punch * 85f
            if (held.isBlock) {
                drawPivotedColorLimb(sim.playerX, toolY, sim.playerZ, yaw, 0.41f, 0f, toolZ, 0f, toolPitch, 0f, 0f, 0.17f, 0.17f, 0.17f, ir, ig, ib, 1f)
            } else {
                drawPivotedColorLimb(sim.playerX, toolY, sim.playerZ, yaw, 0.41f, 0f, toolZ, 0f, toolPitch, 0f, 0f, 0.06f, 0.30f, 0.06f, 0.47f, 0.25f, 0.08f, 1f)
                drawPivotedColorLimb(sim.playerX, toolY + 0.22f, sim.playerZ, yaw, 0.41f, 0f, toolZ - 0.05f, 0f, toolPitch, 0f, 0f, 0.18f, 0.11f, 0.09f, ir, ig, ib, 1f)
            }
        }

        // 4. Large Single-Face Rayman Head (-Z shows exact drawn 16x16 face, other 5 sides clean skin tone!)
        val headY = sim.playerY + 1.12f + idleFloat + crouchOff + deadDrop
        drawTexturedHead(
            cx = sim.playerX, pivotY = headY, cz = sim.playerZ, yawDeg = yaw,
            ox = 0f, oy = 0f, oz = 0f,
            pitchDeg = (sim.playerPitch * 0.25f).coerceIn(-20f, 20f) + deadPitch,
            rollDeg = 0f,
            extraYawDeg = headLeadYaw.coerceIn(-40f, 40f),
            sx = 0.55f, sy = 0.55f, sz = 0.55f,
            faceUv = floatArrayOf(0f, 0f, 1f, 1f),
            sideUv = null,
            texId = skinTextureId,
            fallbackR = hr * light, fallbackG = hg * light, fallbackB = hb * light,
            r = 1f, g = hurtTintG, b = hurtTintB, light = light.coerceAtLeast(0.55f)
        )

        if (helmDef != null) {
            GLES20.glUseProgram(colorProgram)
            val hmr = ((helmDef.primaryColorHex shr 16) and 0xFF) / 255f
            val hmg = ((helmDef.primaryColorHex shr 8) and 0xFF) / 255f
            val hmb = (helmDef.primaryColorHex and 0xFF) / 255f
            drawPivotedColorLimb(sim.playerX, headY + 0.44f, sim.playerZ, yaw, 0f, 0f, 0f, 0f, 0f, 0f, headLeadYaw.coerceIn(-40f, 40f), 0.59f, 0.18f, 0.59f, hmr * light, hmg * light, hmb * light, 1f)
        }
    }

    /**
     * Draws a textured box whose -Z FRONT face (vertices 0..5) uses `faceUv`,
     * and whose remaining 5 faces (vertices 6..35) use `sideUv` (if provided) or a clean solid color box.
     * Guarantees mobs and players NEVER appear with 6 faces!
     */
    private fun drawTexturedHead(
        cx: Float, pivotY: Float, cz: Float,
        yawDeg: Float,
        ox: Float, oy: Float, oz: Float,
        pitchDeg: Float, rollDeg: Float, extraYawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        faceUv: FloatArray,
        sideUv: FloatArray?,
        texId: Int,
        fallbackR: Float, fallbackG: Float, fallbackB: Float,
        r: Float, g: Float, b: Float,
        light: Float,
        a: Float = 1f
    ) {
        if (sideUv == null) {
            // Draw slightly inset shaded color core for sides/back/top/bottom so custom mobs & players have 1 face cleanly!
            GLES20.glUseProgram(colorProgram)
            drawPivotedColorLimb(
                cx, pivotY, cz, yawDeg, ox, oy, oz, 0f,
                pitchDeg, rollDeg, extraYawDeg,
                sx * 0.992f, sy * 0.992f, sz * 0.992f,
                fallbackR, fallbackG, fallbackB, a
            )
        }

        GLES20.glUseProgram(entityProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(eSamplerLoc, 0)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, pivotY, cz)
        Matrix.rotateM(modelMatrix, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        if (extraYawDeg != 0f) Matrix.rotateM(modelMatrix, 0, -extraYawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        texturedBoxBuf.position(0)
        GLES20.glEnableVertexAttribArray(ePosLoc)
        GLES20.glVertexAttribPointer(ePosLoc, 3, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
        texturedBoxBuf.position(3)
        GLES20.glEnableVertexAttribArray(eTexLoc)
        GLES20.glVertexAttribPointer(eTexLoc, 2, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
        texturedBoxBuf.position(5)
        GLES20.glEnableVertexAttribArray(eShadeLoc)
        GLES20.glVertexAttribPointer(eShadeLoc, 1, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)

        GLES20.glUniformMatrix4fv(eMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(eTintLoc, r, g, b, a)
        GLES20.glUniform1f(eLightLoc, light)

        // Front face (-Z) ONLY = vertices 0..5
        GLES20.glUniform4f(eUvRectLoc, faceUv[0], faceUv[1], faceUv[2] - faceUv[0], faceUv[3] - faceUv[1])
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

        // Remaining 5 faces (back, right, left, top, bottom) = vertices 6..35 with clean sideUv (no eyes!)
        if (sideUv != null) {
            GLES20.glUniform4f(eUvRectLoc, sideUv[0], sideUv[1], sideUv[2] - sideUv[0], sideUv[3] - sideUv[1])
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 6, 30)
        }
    }

    private fun drawPivotedTexturedLimb(
        cx: Float, pivotY: Float, cz: Float,
        yawDeg: Float,
        ox: Float, oy: Float, oz: Float,
        limbPivotY: Float,
        pitchDeg: Float, rollDeg: Float, extraYawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        uvRect: FloatArray,
        texId: Int,
        r: Float, g: Float, b: Float, a: Float,
        light: Float,
        pivotOffsetX: Float = 0f
    ) {
        GLES20.glUseProgram(entityProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(eSamplerLoc, 0)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, pivotY, cz)
        Matrix.rotateM(modelMatrix, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        if (extraYawDeg != 0f) Matrix.rotateM(modelMatrix, 0, -extraYawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        if (pivotOffsetX != 0f || limbPivotY != 0f) {
            Matrix.translateM(modelMatrix, 0, pivotOffsetX, limbPivotY, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        texturedBoxBuf.position(0)
        GLES20.glEnableVertexAttribArray(ePosLoc)
        GLES20.glVertexAttribPointer(ePosLoc, 3, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
        texturedBoxBuf.position(3)
        GLES20.glEnableVertexAttribArray(eTexLoc)
        GLES20.glVertexAttribPointer(eTexLoc, 2, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
        texturedBoxBuf.position(5)
        GLES20.glEnableVertexAttribArray(eShadeLoc)
        GLES20.glVertexAttribPointer(eShadeLoc, 1, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)

        GLES20.glUniformMatrix4fv(eMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(eUvRectLoc, uvRect[0], uvRect[1], uvRect[2] - uvRect[0], uvRect[3] - uvRect[1])
        GLES20.glUniform4f(eTintLoc, r, g, b, a)
        GLES20.glUniform1f(eLightLoc, light)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    private fun drawPivotedColorLimb(
        cx: Float, pivotY: Float, cz: Float,
        yawDeg: Float,
        ox: Float, oy: Float, oz: Float,
        limbPivotY: Float,
        pitchDeg: Float, rollDeg: Float, extraYawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        GLES20.glUseProgram(colorProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, cx, pivotY, cz)
        Matrix.rotateM(modelMatrix, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        if (extraYawDeg != 0f) Matrix.rotateM(modelMatrix, 0, -extraYawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.translateM(modelMatrix, 0, -sx * 0.5f, limbPivotY, -sz * 0.5f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        unitCubeBuf.position(0)
        GLES20.glEnableVertexAttribArray(cPosLoc)
        GLES20.glVertexAttribPointer(cPosLoc, 3, GLES20.GL_FLOAT, false, 12, unitCubeBuf)
        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(cColorLoc, r, g, b, a)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    private fun drawProjectile3D(p: ProjectileState) {
        val r = ((p.colorArgb shr 16) and 0xFF) / 255f
        val g = ((p.colorArgb shr 8) and 0xFF) / 255f
        val b = (p.colorArgb and 0xFF) / 255f
        drawSolidBox(p.x - 0.10f, p.y - 0.10f, p.z - 0.10f, 0.20f, 0.20f, 0.20f, r, g, b, 1f)
    }

    private fun drawParticle3D(p: PaintedParticle) {
        val r = ((p.colorArgb shr 16) and 0xFF) / 255f
        val g = ((p.colorArgb shr 8) and 0xFF) / 255f
        val b = (p.colorArgb and 0xFF) / 255f
        val a = (p.life / p.maxLife).coerceIn(0.1f, 1f)
        drawSolidBox(p.x - p.size * 0.5f, p.y - p.size * 0.5f, p.z - p.size * 0.5f, p.size, p.size, p.size, r, g, b, a)
    }

    private fun drawHeldItemViewModel(sim: GameSimulation, opts: GameOptions) {
        if (sim.isPlayerDead) return
        val swing = sin(sim.swingAnim * Math.PI.toFloat()) * 0.40f
        val walkBobX = if (sim.isMovingOnGround) sin(sim.walkPhase * 2f) * 0.024f else 0f
        val walkBobY = if (sim.isMovingOnGround) abs(cos(sim.walkPhase * 2f)) * 0.028f else 0f
        val idleBob = sin(totalTime * 2.5f) * 0.014f

        val skinCol = opts.playerSkinPixels.getOrNull(18) ?: 0xFFFFFFFF.toInt()
        val sr = ((skinCol shr 16) and 0xFF) / 255f
        val sg = ((skinCol shr 8) and 0xFF) / 255f
        val sb = (skinCol and 0xFF) / 255f

        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        val baseMatrix = FloatArray(16)
        Matrix.setIdentityM(baseMatrix, 0)
        Matrix.translateM(baseMatrix, 0, 0.45f - swing * 0.24f + walkBobX, -0.37f - swing * 0.16f + idleBob - walkBobY, -0.88f)
        Matrix.rotateM(baseMatrix, 0, 22f + swing * 54f, 0f, 1f, 0f)
        Matrix.rotateM(baseMatrix, 0, -18f - swing * 38f, 1f, 0f, 0f)

        fun emitPart(ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, cr: Float, cg: Float, cb: Float) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ox - sx * 0.5f, oy - sy * 0.5f, oz - sz * 0.5f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            val combined = FloatArray(16)
            Matrix.multiplyMM(combined, 0, baseMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, combined, 0)
            unitCubeBuf.position(0)
            GLES20.glEnableVertexAttribArray(cPosLoc)
            GLES20.glVertexAttribPointer(cPosLoc, 3, GLES20.GL_FLOAT, false, 12, unitCubeBuf)
            GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(cColorLoc, cr, cg, cb, 1f)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
        }

        // First-person Rayman Floating Hand!
        GLES20.glUseProgram(colorProgram)
        val item = BlockCatalog.get(sim.selectedItemId)
        if (item == null) {
            emitPart(0.02f, -0.06f, -0.02f, 0.16f, 0.16f, 0.16f, sr, sg, sb)
            return
        }
        emitPart(0.0f, -0.10f, 0.05f, 0.13f, 0.13f, 0.14f, sr, sg, sb)

        val hex = item.primaryColorHex
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f

        if (item.isBlock) {
            // Render real textured voxel cube for blocks held by floating hand!
            GLES20.glUseProgram(entityProgram)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, atlasTextureId)
            GLES20.glUniform1i(eSamplerLoc, 0)
            val uv = PaintTextureAtlas.tileUvBounds(item.topTile)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 0f, -0.08f, -0.06f)
            Matrix.scaleM(modelMatrix, 0, 0.24f, 0.24f, 0.24f)
            val combined = FloatArray(16)
            Matrix.multiplyMM(combined, 0, baseMatrix, 0, modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, combined, 0)
            texturedBoxBuf.position(0)
            GLES20.glEnableVertexAttribArray(ePosLoc)
            GLES20.glVertexAttribPointer(ePosLoc, 3, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
            texturedBoxBuf.position(3)
            GLES20.glEnableVertexAttribArray(eTexLoc)
            GLES20.glVertexAttribPointer(eTexLoc, 2, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
            texturedBoxBuf.position(5)
            GLES20.glEnableVertexAttribArray(eShadeLoc)
            GLES20.glVertexAttribPointer(eShadeLoc, 1, GLES20.GL_FLOAT, false, 24, texturedBoxBuf)
            GLES20.glUniformMatrix4fv(eMvpLoc, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(eUvRectLoc, uv[0], uv[1], uv[2] - uv[0], uv[3] - uv[1])
            GLES20.glUniform4f(eTintLoc, 1f, 1f, 1f, 1f)
            GLES20.glUniform1f(eLightLoc, 1.0f)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
            return
        }

        when (item.toolKind) {
            ToolKind.PICKAXE -> {
                emitPart(0f, -0.02f, 0f, 0.055f, 0.34f, 0.055f, 0.48f, 0.26f, 0.08f)
                emitPart(0f, 0.16f, 0f, 0.28f, 0.06f, 0.07f, r, g, b)
                emitPart(-0.13f, 0.12f, 0f, 0.06f, 0.08f, 0.065f, r * 0.88f, g * 0.88f, b * 0.88f)
                emitPart(0.13f, 0.12f, 0f, 0.06f, 0.08f, 0.065f, r * 0.88f, g * 0.88f, b * 0.88f)
            }
            ToolKind.SWORD, ToolKind.SPEAR -> {
                emitPart(0f, -0.14f, 0f, 0.07f, 0.05f, 0.07f, 0.94f, 0.78f, 0.18f) // Pommel
                emitPart(0f, -0.08f, 0f, 0.052f, 0.12f, 0.052f, 0.45f, 0.24f, 0.08f)
                emitPart(0f, -0.01f, 0f, 0.20f, 0.045f, 0.075f, 0.24f, 0.26f, 0.32f)
                emitPart(0f, 0.17f, 0f, 0.075f, 0.33f, 0.032f, r, g, b)
                emitPart(0f, 0.35f, 0f, 0.042f, 0.05f, 0.025f, r, g, b)
            }
            ToolKind.AXE -> {
                emitPart(0f, -0.02f, 0f, 0.055f, 0.34f, 0.055f, 0.48f, 0.26f, 0.08f)
                emitPart(-0.07f, 0.14f, 0f, 0.15f, 0.15f, 0.055f, r, g, b)
                emitPart(-0.13f, 0.14f, 0f, 0.04f, 0.18f, 0.035f, (r + 0.2f).coerceAtMost(1f), (g + 0.2f).coerceAtMost(1f), (b + 0.2f).coerceAtMost(1f))
            }
            ToolKind.SHOVEL -> {
                emitPart(0f, -0.04f, 0f, 0.05f, 0.30f, 0.05f, 0.48f, 0.26f, 0.08f)
                emitPart(0f, 0.15f, 0f, 0.13f, 0.14f, 0.04f, r, g, b)
            }
            ToolKind.BOW -> {
                emitPart(0f, 0.02f, 0f, 0.06f, 0.34f, 0.07f, r, g, b)
                emitPart(0f, 0.02f, 0.07f, 0.02f, 0.34f, 0.02f, 0.92f, 0.94f, 0.96f)
                emitPart(0f, 0.02f, -0.08f, 0.03f, 0.03f, 0.26f, 0.85f, 0.55f, 0.22f) // Nocked arrow
            }
            ToolKind.STAFF, ToolKind.PAINTBRUSH -> {
                emitPart(0f, -0.02f, 0f, 0.055f, 0.34f, 0.055f, 0.45f, 0.24f, 0.08f)
                emitPart(0f, 0.18f, 0f, 0.12f, 0.12f, 0.12f, r, g, b)
                emitPart(0f, 0.26f, 0f, 0.06f, 0.06f, 0.06f, 0.98f, 0.96f, 0.85f)
            }
            else -> {
                emitPart(0f, 0f, -0.04f, 0.15f, 0.15f, 0.15f, r, g, b)
            }
        }
    }

    private fun drawSolidBox(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, a: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        unitCubeBuf.position(0)
        GLES20.glEnableVertexAttribArray(cPosLoc)
        GLES20.glVertexAttribPointer(cPosLoc, 3, GLES20.GL_FLOAT, false, 12, unitCubeBuf)
        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(cColorLoc, r, g, b, a)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 36)
    }

    private fun drawBlockBreakCracks(bx: Float, by: Float, bz: Float, prog: Float) {
        val stage = (prog * 5f).toInt().coerceIn(1, 5)
        val pulse = 1f + sin(totalTime * 12f) * 0.012f
        val cr = if (stage >= 4) 0.95f else 0.12f
        val cg = if (stage >= 4) 0.22f else 0.12f
        val cb = if (stage >= 4) 0.18f else 0.15f
        val crackAlpha = (0.55f + prog * 0.42f).coerceAtMost(0.96f)

        // Tinted fracture core
        drawSolidBox(
            bx - 0.003f, by - 0.003f, bz - 0.003f,
            1.006f, 1.006f, 1.006f,
            cr, cg, cb, 0.10f + prog * 0.22f
        )

        val pad = -0.005f * pulse
        if (stage >= 1) {
            drawSolidBox(bx + 0.46f, by - pad, bz + 0.12f, 0.08f, 1f + pad * 2f, 0.76f, cr, cg, cb, crackAlpha)
            drawSolidBox(bx + 0.12f, by - pad, bz + 0.46f, 0.76f, 1f + pad * 2f, 0.08f, cr, cg, cb, crackAlpha)
        }
        if (stage >= 2) {
            drawSolidBox(bx - pad, by + 0.46f, bz + 0.15f, 1f + pad * 2f, 0.08f, 0.70f, cr, cg, cb, crackAlpha)
            drawSolidBox(bx + 0.20f, by + 0.20f, bz - pad, 0.60f, 0.60f, 1f + pad * 2f, cr, cg, cb, crackAlpha * 0.9f)
        }
        if (stage >= 3) {
            drawSolidBox(bx + 0.22f, by + 0.22f, bz - pad, 0.10f, 0.56f, 1f + pad * 2f, cr, cg, cb, crackAlpha)
            drawSolidBox(bx + 0.68f, by + 0.15f, bz - pad, 0.10f, 0.68f, 1f + pad * 2f, cr, cg, cb, crackAlpha)
            drawSolidBox(bx - pad, by + 0.18f, bz + 0.32f, 1f + pad * 2f, 0.64f, 0.10f, cr, cg, cb, crackAlpha)
        }
        if (stage >= 4) {
            val inset = 0.88f - (prog - 0.6f) * 0.25f
            drawWireBox(bx + (1f - inset) * 0.5f, by + (1f - inset) * 0.5f, bz + (1f - inset) * 0.5f, inset, 1f, 0.25f, 0.2f, 0.95f)
            drawSolidBox(bx + 0.35f, by + 0.35f, bz + 0.35f, 0.30f, 0.30f, 0.30f, 1f, 0.9f, 0.3f, 0.35f)
        }
        if (stage >= 5) {
            val shakeX = sin(totalTime * 45f) * 0.015f
            val shakeZ = cos(totalTime * 45f) * 0.015f
            drawWireBox(bx + shakeX, by, bz + shakeZ, 1.018f, 1f, 0.1f, 0.1f, 1f)
        }
    }

    private fun drawWireBox(x: Float, y: Float, z: Float, s: Float, r: Float, g: Float, b: Float, a: Float) {
        val pad = (s - 1f) * 0.5f
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x - pad, y - pad, z - pad)
        Matrix.scaleM(modelMatrix, 0, s, s, s)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        wireCubeBuf.position(0)
        GLES20.glEnableVertexAttribArray(cPosLoc)
        GLES20.glVertexAttribPointer(cPosLoc, 3, GLES20.GL_FLOAT, false, 12, wireCubeBuf)
        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(cColorLoc, r, g, b, a)
        GLES20.glLineWidth(4f)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24)
    }

    private fun uploadAtlasTexture() {
        uploadBitmapTexture(atlasTextureId, PaintTextureAtlas.bitmap)
        uploadedAtlasVersion = PaintTextureAtlas.version
    }

    private fun uploadBitmapTexture(texId: Int, bmp: Bitmap) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
    }

    private fun uploadSkinTexture(pixels: List<Int>) {
        if (pixels.size != 256) return
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 0 until 16) for (x in 0 until 16) {
            bmp.setPixel(x, y, pixels[y * 16 + x])
        }
        uploadBitmapTexture(skinTextureId, bmp)
        bmp.recycle()
    }

    private fun makeFloatBuffer(data: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
    }

    private fun createProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    private fun buildUnitCubeVertices(): FloatArray = floatArrayOf(
        0f,0f,1f, 1f,0f,1f, 1f,1f,1f,  0f,0f,1f, 1f,1f,1f, 0f,1f,1f,
        1f,0f,0f, 0f,0f,0f, 0f,1f,0f,  1f,0f,0f, 0f,1f,0f, 1f,1f,0f,
        0f,0f,0f, 0f,0f,1f, 0f,1f,1f,  0f,0f,0f, 0f,1f,1f, 0f,1f,0f,
        1f,0f,1f, 1f,0f,0f, 1f,1f,0f,  1f,0f,1f, 1f,1f,0f, 1f,1f,1f,
        0f,1f,1f, 1f,1f,1f, 1f,1f,0f,  0f,1f,1f, 1f,1f,0f, 0f,1f,0f,
        0f,0f,0f, 1f,0f,0f, 1f,0f,1f,  0f,0f,0f, 1f,0f,1f, 0f,0f,1f
    )

    /**
     * Centered in X/Z (-0.5..+0.5), Y from 0..1, with upright UV (0,0 top -> 1,1 bottom) and per-face shading.
     */
    private fun buildTexturedBoxVertices(): FloatArray {
        val out = ArrayList<Float>(36 * 6)
        fun addFace(
            x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
            x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
            shade: Float
        ) {
            fun p(x: Float, y: Float, z: Float, u: Float, v: Float) {
                out.add(x); out.add(y); out.add(z); out.add(u); out.add(v); out.add(shade)
            }
            p(x0, y0, z0, u0, v0); p(x1, y1, z1, u1, v1); p(x2, y2, z2, u2, v2)
            p(x0, y0, z0, u0, v0); p(x2, y2, z2, u2, v2); p(x3, y3, z3, u3, v3)
        }
        // -Z Front face (looking along -Z in mob/player local frame -> upright face!)
        addFace(0.5f, 1f, -0.5f, 0f, 0f, 0.5f, 0f, -0.5f, 0f, 1f, -0.5f, 0f, -0.5f, 1f, 1f, -0.5f, 1f, -0.5f, 1f, 0f, 0.96f)
        // +Z Back face
        addFace(-0.5f, 1f, 0.5f, 0f, 0f, -0.5f, 0f, 0.5f, 0f, 1f, 0.5f, 0f, 0.5f, 1f, 1f, 0.5f, 1f, 0.5f, 1f, 0f, 0.78f)
        // +X Right face
        addFace(0.5f, 1f, 0.5f, 0f, 0f, 0.5f, 0f, 0.5f, 0f, 1f, 0.5f, 0f, -0.5f, 1f, 1f, 0.5f, 1f, -0.5f, 1f, 0f, 0.86f)
        // -X Left face
        addFace(-0.5f, 1f, -0.5f, 0f, 0f, -0.5f, 0f, -0.5f, 0f, 1f, -0.5f, 0f, 0.5f, 1f, 1f, -0.5f, 1f, 0.5f, 1f, 0f, 0.82f)
        // +Y Top face
        addFace(-0.5f, 1f, -0.5f, 0f, 0f, -0.5f, 1f, 0.5f, 0f, 1f, 0.5f, 1f, 0.5f, 1f, 1f, 0.5f, 1f, -0.5f, 1f, 0f, 1.0f)
        // -Y Bottom face
        addFace(-0.5f, 0f, 0.5f, 0f, 0f, -0.5f, 0f, -0.5f, 0f, 1f, 0.5f, 0f, -0.5f, 1f, 1f, 0.5f, 0f, 0.5f, 1f, 0f, 0.62f)
        return out.toFloatArray()
    }

    private fun buildWireCubeVertices(): FloatArray = floatArrayOf(
        0f,0f,0f, 1f,0f,0f,  1f,0f,0f, 1f,0f,1f,  1f,0f,1f, 0f,0f,1f,  0f,0f,1f, 0f,0f,0f,
        0f,1f,0f, 1f,1f,0f,  1f,1f,0f, 1f,1f,1f,  1f,1f,1f, 0f,1f,1f,  0f,1f,1f, 0f,1f,0f,
        0f,0f,0f, 0f,1f,0f,  1f,0f,0f, 1f,1f,0f,  1f,0f,1f, 1f,1f,1f,  0f,0f,1f, 0f,1f,1f
    )

    companion object {
        private const val WORLD_VERT_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec2 aTex;
            attribute float aShade;
            attribute float aGlow;
            varying vec2 vTex;
            varying float vShade;
            varying float vGlow;
            varying float vDist;
            varying vec3 vWorldPos;
            void main() {
                vec4 p = uMvp * vec4(aPos, 1.0);
                gl_Position = p;
                vTex = aTex;
                vShade = aShade;
                vGlow = aGlow;
                vDist = p.w;
                vWorldPos = aPos;
            }
        """

        private const val WORLD_FRAG_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAlpha;
            uniform float uDaylight;
            uniform vec3 uSunTint;
            uniform float uTime;
            uniform float uShimmer;
            varying vec2 vTex;
            varying float vShade;
            varying float vGlow;
            varying float vDist;
            varying vec3 vWorldPos;
            void main() {
                vec4 tex = texture2D(uTex, vTex);
                if (tex.a < 0.08) discard;
                float shimmer = 0.0;
                if (uShimmer > 0.5) {
                    shimmer = 0.06 * sin(vWorldPos.x * 2.4 + uTime * 2.8) * cos(vWorldPos.z * 2.2 - uTime * 2.1);
                }
                vec3 skyLit = tex.rgb * (vShade + shimmer) * uSunTint * uDaylight;
                vec3 torchLit = tex.rgb * vec3(1.10, 0.95, 0.80) * vGlow;
                vec3 lit = max(skyLit, torchLit) + tex.rgb * max(0.0, vGlow - 0.85) * 0.38;
                float fog = clamp(exp(-pow(vDist * uFogDensity, 2.0)), 0.14, 1.0);
                vec3 col = mix(uFogColor, lit, fog);
                gl_FragColor = vec4(col, tex.a * uAlpha);
            }
        """

        private const val ENTITY_VERT_SHADER = """
            uniform mat4 uMvp;
            uniform vec4 uUvRect;
            attribute vec3 aPos;
            attribute vec2 aTex;
            attribute float aShade;
            varying vec2 vTex;
            varying float vShade;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
                vTex = uUvRect.xy + aTex * uUvRect.zw;
                vShade = aShade;
            }
        """

        private const val ENTITY_FRAG_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec4 uTint;
            uniform float uLight;
            varying vec2 vTex;
            varying float vShade;
            void main() {
                vec4 tex = texture2D(uTex, vTex);
                if (tex.a < 0.08) discard;
                vec3 rgb = tex.rgb * uTint.rgb * vShade * uLight;
                gl_FragColor = vec4(rgb, tex.a * uTint.a);
            }
        """

        private const val COLOR_VERT_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val COLOR_FRAG_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}
