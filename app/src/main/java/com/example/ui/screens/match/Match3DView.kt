package com.example.ui.screens.match

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.ui.geometry.Offset
import com.example.engine.match.PitchPoint
import com.example.engine.match.GOAL_MOUTH_MIN_Y
import com.example.engine.match.PITCH_Z_TO_METERS
import com.example.engine.LiveMatchUiState
import com.example.engine.MatchPhase
import com.example.engine.PitchPlayerNode
import com.example.engine.PlayerVisualPose
import com.example.model.Position
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * GERÇEK 3D MAÇ SAHNESİ (OpenGL ES 2.0)
 *
 * Jetpack Compose 2D Canvas'ın aksine burada gerçek bir 3D dünya kurulur:
 * - perspektif kamera, derinlik testi, ışık-gölge,
 * - 3D saha, kale ve file, tribünler,
 * - prosedürel 3D oyuncu figürleri ve top.
 *
 * Not: Bu bir prototiptir. Hazır 3D model (.glb) olmadığı için oyuncular
 * prosedürel geometriden üretilir; fotoğraftaki fotogerçekçi kalite hedeflenmez.
 */
class Match3DSurfaceView(context: Context) : GLSurfaceView(context) {
    private val sceneRenderer = Match3DRenderer()

    init {
        // Bazı cihazlarda varsayılan EGL config şeffaf/boş bir yüzey üretir.
        // RGBA8888 + derinlik isteyerek sahnenin görünür olmasını garanti et.
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setEGLContextClientVersion(2)
        setRenderer(sceneRenderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        preserveEGLContextOnPause = true
    }

    fun updateScene(state: LiveMatchUiState, timeSec: Float, homeColor: FloatArray, awayColor: FloatArray) {
        sceneRenderer.update(state, timeSec, homeColor, awayColor)
        requestRender()
    }
}

/** Column-major 4x4 matriks yardımcıları (OpenGL standart). */
private object Mat4 {
    fun identity() = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )

    fun perspective(fovDeg: Float, aspect: Float, near: Float, far: Float): FloatArray {
        val f = 1f / kotlin.math.tan(Math.toRadians(fovDeg.toDouble()).toFloat() / 2f)
        val nf = 1f / (near - far)
        return floatArrayOf(
            f / aspect, 0f, 0f, 0f,
            0f, f, 0f, 0f,
            0f, 0f, (far + near) * nf, -1f,
            0f, 0f, 2f * far * near * nf, 0f
        )
    }

    fun lookAt(eye: FloatArray, center: FloatArray, up: FloatArray): FloatArray {
        val fx = center[0] - eye[0]; val fy = center[1] - eye[1]; val fz = center[2] - eye[2]
        val rl = 1f / kotlin.math.sqrt(fx * fx + fy * fy + fz * fz).coerceAtLeast(0.0001f)
        val nx = fx * rl; val ny = fy * rl; val nz = fz * rl
        val sx = ny * up[2] - nz * up[1]
        val sy = nz * up[0] - nx * up[2]
        val sz = nx * up[1] - ny * up[0]
        val sl = 1f / kotlin.math.sqrt(sx * sx + sy * sy + sz * sz).coerceAtLeast(0.0001f)
        val ux = sx * sl; val uy = sy * sl; val uz = sz * sl
        val vx = uy * nz - uz * ny
        val vy = uz * nx - ux * nz
        val vz = ux * ny - uy * nx
        // Column-major view matrix: 3. kolon = -forward, son satır translation.
        // (ileri yönü '+' koyarsak sahne kameranın arkasında kalır ve ekran siyah olur.)
        return floatArrayOf(
            ux, vx, -nx, 0f,
            uy, vy, -ny, 0f,
            uz, vz, -nz, 0f,
            -(ux * eye[0] + uy * eye[1] + uz * eye[2]),
            -(vx * eye[0] + vy * eye[1] + vz * eye[2]),
            (nx * eye[0] + ny * eye[1] + nz * eye[2]),
            1f
        )
    }

    fun multiply(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(16)
        for (c in 0..3) {
            for (r in 0..3) {
                var sum = 0f
                for (k in 0..3) sum += a[k * 4 + r] * b[c * 4 + k]
                out[c * 4 + r] = sum
            }
        }
        return out
    }
}

/** Shared camera for rendering, ground picking and projected swipe previews. */
object Match3DCamera {
    private const val WORLD_WIDTH = 0.64f
    fun matrix(s: LiveMatchUiState, aspect: Float): FloatArray {
        val direction = if (s.userIsHome) 1f else -1f
        // Anchor the camera to the playable situation rather than the moving ball.
        // Keep it stable throughout a gesture and its result animation.
        val originX = if (s.phase == MatchPhase.CRITICAL_DECISION) s.ball.x else s.lastGesturePreview?.startX ?: s.ball.startX
        val originY = if (s.phase == MatchPhase.CRITICAL_DECISION) s.ball.y else s.lastGesturePreview?.startY ?: s.ball.startY
        val x = originX - 50f
        val z = (originY - 50f) * WORLD_WIDTH
        val goalDistance = (50f - direction*x).coerceIn(5f, 100f)
        val narrow = aspect < 0.9f
        // Close behind-ball camera. Aim between the ball and goal, with a shoulder offset
        // so the controlled player does not completely cover the ball.
        val travel = when {
            s.phase == MatchPhase.GOAL_CELEBRATION -> 1f
            s.phase != MatchPhase.ACTION_RESOLUTION -> 0f
            s.ball.startX != originX || s.ball.startY != originY -> 1f
            else -> s.ball.flightProgress
        }
        val follow = travel * travel * (3f - 2f * travel)
        val distance = (if (narrow) 9.6f else 10.5f) - follow * 1.2f
        val height = (if (narrow) 7.45f else 6.6f) - follow * 1.1f
        val length = kotlin.math.hypot(goalDistance, z)
        val eye = floatArrayOf(x - direction * distance * goalDistance / length, height,
            z + distance * z / length + direction * 0.45f)
        val focus = (9f / length).coerceAtMost(1f)
        val center = floatArrayOf(x + direction * goalDistance * focus, 0.6f, z * (1f - focus))
        // Orbit around the ball. Picking, guide lines and GL use this exact matrix.
        val yaw = s.cameraYaw * (1f - follow * 0.45f)
        if (yaw != 0f) {
            val c = cos(yaw)
            val sn = sin(yaw)
            for (point in arrayOf(eye,center)) {
                val dx = point[0]-x
                val dz = point[2]-z
                point[0] = x + dx*c - dz*sn
                point[2] = z + dx*sn + dz*c
            }
        }
        if (follow > 0f) {
            // Track wide passes as well as shots, without moving the camera during aiming.
            val dx = (s.ball.x - originX) * follow
            val dz = (s.ball.y - originY) * WORLD_WIDTH * follow
            eye[0] += dx * 0.52f
            eye[2] += dz * 0.52f
            center[0] += (s.ball.x - 50f - center[0]) * follow * 0.85f
            center[2] += ((s.ball.y - 50f) * WORLD_WIDTH - center[2]) * follow * 0.85f
        }
        return Mat4.multiply(
            Mat4.perspective(if (narrow) 54f else 59f, aspect.coerceIn(0.35f, 3.5f), 0.25f, 400f),
            Mat4.lookAt(eye, center, floatArrayOf(0f, 1f, 0f))
        )
    }

    fun project(point: PitchPoint, s: LiveMatchUiState, width: Float, height: Float): Offset? {
        if (width <= 0f || height <= 0f) return null
        val input = floatArrayOf(point.x - 50f, point.z / PITCH_Z_TO_METERS + 0.16f, (point.y - 50f) * WORLD_WIDTH, 1f)
        val out = FloatArray(4)
        Matrix.multiplyMV(out, 0, matrix(s, width / height), 0, input, 0)
        if (out[3] <= 0.0001f) return null
        return Offset((out[0] / out[3] + 1f) * width / 2f, (1f - out[1] / out[3]) * height / 2f)
    }

    fun pick(screen: Offset, s: LiveMatchUiState, width: Float, height: Float): PitchPoint? {
        if (width <= 0f || height <= 0f) return null
        val inverse = FloatArray(16)
        if (!Matrix.invertM(inverse, 0, matrix(s, width / height), 0)) return null
        val x = 2f * screen.x / width - 1f
        val y = 1f - 2f * screen.y / height
        fun unproject(z: Float): FloatArray? {
            val out = FloatArray(4)
            Matrix.multiplyMV(out, 0, inverse, 0, floatArrayOf(x, y, z, 1f), 0)
            if (kotlin.math.abs(out[3]) < 0.0001f) return null
            return FloatArray(3) { out[it] / out[3] }
        }
        val near = unproject(-1f) ?: return null
        val far = unproject(1f) ?: return null
        val dx = far[0] - near[0]; val dy = far[1] - near[1]; val dz = far[2] - near[2]
        // A swipe onto the visible goal mouth targets the goal line, not the turf behind it.
        val gx = if (s.userIsHome) 50f else -50f
        if (kotlin.math.abs(dx) > 0.0001f) {
            val t = (gx - near[0]) / dx
            val gy = near[1] + dy * t
            val gz = near[2] + dz * t
            if (t >= 0f && gy in 0f..5f && kotlin.math.abs(gz) <= (53f - GOAL_MOUTH_MIN_Y) * WORLD_WIDTH) {
                return PitchPoint(if (s.userIsHome) 99f else 1f, 50f + gz / WORLD_WIDTH,
                    (gy - 0.16f).coerceAtLeast(0f) * PITCH_Z_TO_METERS)
            }
        }
        if (dy >= -0.0001f) return null
        val t = -near[1] / dy
        if (t < 0f) return null
        return PitchPoint((near[0] + dx * t + 50f).coerceIn(0f, 100f), (50f + (near[2] + dz * t) / WORLD_WIDTH).coerceIn(0f, 100f))
    }
}

/** Dinamik üçgen geometri biriktirici. */
private class MeshBuilder {
    private val verts = FloatArrayPool()

    fun triangle(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        color: FloatArray
    ) {
        verts.add(ax, ay, az, color); verts.add(bx, by, bz, color); verts.add(cx, cy, cz, color)
    }

    fun quad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        color: FloatArray
    ) {
        triangle(ax, ay, az, bx, by, bz, cx, cy, cz, color)
        triangle(ax, ay, az, cx, cy, cz, dx, dy, dz, color)
    }

    /** Şading uygulanmış küp. */
    fun box(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, base: FloatArray) {
        val x0 = cx - sx; val x1 = cx + sx
        val y0 = cy - sy; val y1 = cy + sy
        val z0 = cz - sz; val z1 = cz + sz
        fun shade(m: Float) = floatArrayOf(base[0] * m, base[1] * m, base[2] * m, base[3])
        val top = shade(1.0f); val front = shade(0.82f); val side = shade(0.66f); val dark = shade(0.5f)
        // üst
        quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, top)
        // ön
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, front)
        // arka
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, dark)
        // sağ
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, side)
        // sol
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, side)
    }

    /** Tapered articulated limb with simple directional lighting. */
    fun limb(ax: Float, ay: Float, az: Float, bx: Float, by: Float, bz: Float, r0: Float, r1: Float, color: FloatArray, segments: Int = 7) {
        val dx = bx-ax; val dy = by-ay; val dz = bz-az
        val len = kotlin.math.sqrt(dx*dx+dy*dy+dz*dz).coerceAtLeast(0.0001f)
        val nx = dx/len; val ny = dy/len; val nz = dz/len
        val refX = if (kotlin.math.abs(ny) > 0.9f) 1f else 0f
        val refY = if (refX == 1f) 0f else 1f
        var ux = -nz*refY; var uy = nz*refX; var uz = nx*refY-ny*refX
        val ul = kotlin.math.sqrt(ux*ux+uy*uy+uz*uz).coerceAtLeast(0.0001f)
        ux/=ul; uy/=ul; uz/=ul
        val vx = ny*uz-nz*uy; val vy = nz*ux-nx*uz; val vz = nx*uy-ny*ux
        fun pt(x: Float, y: Float, z: Float, r: Float, a: Float): FloatArray {
            val ca = cos(a); val sa = sin(a)
            return floatArrayOf(x+r*(ux*ca+vx*sa), y+r*(uy*ca+vy*sa), z+r*(uz*ca+vz*sa))
        }
        for (i in 0 until segments) {
            val a = 2f*Math.PI.toFloat()*i/segments; val b = 2f*Math.PI.toFloat()*(i+1)/segments
            val q0 = pt(ax,ay,az,r0,a); val q1 = pt(ax,ay,az,r0,b)
            val q2 = pt(bx,by,bz,r1,b); val q3 = pt(bx,by,bz,r1,a)
            val light = (0.78f+0.22f*cos(a+0.6f)).coerceIn(0.5f,1f)
            val shade = floatArrayOf(color[0]*light,color[1]*light,color[2]*light,color[3])
            quad(q0[0],q0[1],q0[2],q1[0],q1[1],q1[2],q2[0],q2[1],q2[2],q3[0],q3[1],q3[2],shade)
        }
    }

    /** Düşük poligonlu küre (top / kafa). */
    fun sphere(cx: Float, cy: Float, cz: Float, r: Float, base: FloatArray, seg: Int = 10, rings: Int = 6) {
        for (i in 0 until seg) {
            val a0 = (i.toFloat() / seg) * 2f * Math.PI.toFloat()
            val a1 = ((i + 1).toFloat() / seg) * 2f * Math.PI.toFloat()
            for (j in 0 until rings) {
                val p0 = (j.toFloat() / rings) * Math.PI.toFloat()
                val p1 = ((j + 1).toFloat() / rings) * Math.PI.toFloat()
                fun pt(a: Float, p: Float) = floatArrayOf(
                    cx + r * sin(p) * cos(a),
                    cy + r * cos(p),
                    cz + r * sin(p) * sin(a)
                )
                val p00 = pt(a0, p0); val p10 = pt(a1, p0); val p11 = pt(a1, p1); val p01 = pt(a0, p1)
                val shade = 0.72f + 0.28f * cos(p0)
                val c = floatArrayOf(base[0] * shade, base[1] * shade, base[2] * shade, base[3])
                triangle(p00[0], p00[1], p00[2], p10[0], p10[1], p10[2], p11[0], p11[1], p11[2], c)
                triangle(p00[0], p00[1], p00[2], p11[0], p11[1], p11[2], p01[0], p01[1], p01[2], c)
            }
        }
    }

    /** Yerdeki yumuşak gölge (yatay elips). */
    fun shadow(cx: Float, cz: Float, rx: Float, rz: Float, alpha: Float) {
        val c = floatArrayOf(0.01f, 0.04f, 0.06f, alpha)
        val steps = 12
        for (i in 0 until steps) {
            val a0 = (i.toFloat() / steps) * 2f * Math.PI.toFloat()
            val a1 = ((i + 1).toFloat() / steps) * 2f * Math.PI.toFloat()
            triangle(
                cx, 0.03f, cz,
                cx + cos(a0) * rx, 0.03f, cz + sin(a0) * rz,
                cx + cos(a1) * rx, 0.03f, cz + sin(a1) * rz,
                c
            )
        }
    }

    fun build(): FloatArray = verts.toArray()
    fun reset() { verts.size = 0 }
    val data get() = verts.data
    val size get() = verts.size

    fun face(start: Int, cx: Float, cz: Float, dx: Float, dz: Float) {
        val length = kotlin.math.hypot(dx,dz)
        if (length < 0.05f) return
        val c = dx/length
        val s = dz/length
        val buffer = data
        for (i in start until size step 7) {
            val x = buffer[i]-cx
            val z = buffer[i+2]-cz
            buffer[i] = cx + c*x - s*z
            buffer[i+2] = cz + s*x + c*z
        }
    }

    private class FloatArrayPool {
        var data = FloatArray(4096)
        var size = 0
        private fun ensure(n: Int) {
            if (size + n > data.size) data = data.copyOf(data.size * 2 + n)
        }
        fun add(x: Float, y: Float, z: Float, c: FloatArray) {
            ensure(7)
            data[size++] = x; data[size++] = y; data[size++] = z
            data[size++] = c[0]; data[size++] = c[1]; data[size++] = c[2]; data[size++] = c[3]
        }
        fun toArray(): FloatArray = data.copyOf(size)
    }
}

private class Match3DRenderer : GLSurfaceView.Renderer {
    private var program = 0
    private var aPos = 0
    private var aColor = 0
    private var uMvp = 0
    private var uImpact = 0
    private var vbo = 0
    private val dynamicMesh = MeshBuilder()
    private var aspect = 1f
    private var uploadBuffer: FloatBuffer? = null
    private var stadiumVbo = 0
    private var stadiumCount = 0
    private var stadiumKey: String? = null

    @Volatile private var state: LiveMatchUiState? = null
    @Volatile private var timeSec = 0f
    @Volatile private var homeColor = floatArrayOf(0.9f, 0.2f, 0.2f, 1f)
    @Volatile private var awayColor = floatArrayOf(0.2f, 0.4f, 0.9f, 1f)

    fun update(s: LiveMatchUiState, t: Float, home: FloatArray, away: FloatArray) {
        state = s; timeSec = t; homeColor = home; awayColor = away
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.03f, 0.08f, 0.05f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        program = buildProgram(VERTEX, FRAGMENT)
        createTerraceTexture()
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
        uImpact = GLES20.glGetUniformLocation(program, "uImpact")
        val bufs = IntArray(2); GLES20.glGenBuffers(2, bufs, 0); vbo = bufs[0]; stadiumVbo = bufs[1]
        stadiumKey = null
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.coerceAtLeast(1)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClearColor(0.045f, 0.075f, 0.12f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        val s = state ?: return
        if (program == 0) return
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, Match3DCamera.matrix(s, aspect), 0)
        val netTime = if (s.phase == MatchPhase.GOAL_CELEBRATION) (44 - s.resolutionTicksRemaining).coerceIn(0,44) else 0
        val ripple = if (netTime >= 5) sin((netTime - 5)*0.43f) * kotlin.math.exp(-(netTime - 5)*0.105f) else 0f
        GLES20.glUniform3f(uImpact, (s.ball.y-50f)*0.64f, s.ball.endHeightZ/PITCH_Z_TO_METERS + 0.24f, ripple)
        val key = "${s.fixture.id}/${s.userIsHome}/${homeColor.contentHashCode()}/${awayColor.contentHashCode()}"
        if (stadiumKey != key) {
            val data = buildStadium(s)
            upload(stadiumVbo, data, GLES20.GL_STATIC_DRAW)
            stadiumCount = data.size / 7
            stadiumKey = key
        }
        drawBuffer(stadiumVbo, stadiumCount)
        dynamicMesh.reset()
        buildPlayersAndBall(s, dynamicMesh)
        upload(vbo, dynamicMesh.data, GLES20.GL_DYNAMIC_DRAW, dynamicMesh.size)
        drawBuffer(vbo, dynamicMesh.size / 7)
    }

    private fun upload(buffer: Int, data: FloatArray, usage: Int, count: Int = data.size) {
        val fb = uploadBuffer?.takeIf { it.capacity() >= count }
            ?: ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().also { uploadBuffer = it }
        fb.clear(); fb.put(data, 0, count); fb.flip()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, count * 4, fb, usage)
    }

    private fun drawBuffer(buffer: Int, count: Int) {
        if (count == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 28, 0)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, 28, 12)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, count)
    }

    /** Sahneyi her karede LiveMatchUiState'ten yeniden kurar. */
    private fun buildStadium(s: LiveMatchUiState): FloatArray {
        val m = MeshBuilder()
        val attackingRight = s.userIsHome

        // ---- Zemin: 20 x 14 çim karesi ----
        val cols = 20; val rows = 1
        for (c in 0 until cols) {
            for (r in 0 until rows) {
                val x0 = -50f + c * (100f / cols); val x1 = -50f + (c + 1) * (100f / cols)
                val z0 = -32f + r * (64f / rows); val z1 = -32f + (r + 1) * (64f / rows)
                val green = if (c % 2 == 0) floatArrayOf(0.18f, 0.54f, 0.28f, 1f)
                else floatArrayOf(0.14f, 0.48f, 0.24f, 1f)
                m.quad(x0, 0f, z0, x1, 0f, z0, x1, 0f, z1, x0, 0f, z1, green)
            }
        }

        // ---- Saha çizgileri ----
        val white = floatArrayOf(0.92f, 0.95f, 0.92f, 1f)
        fun line(x0: Float, z0: Float, x1: Float, z1: Float, w: Float = 0.15f) {
            val dx=x1-x0; val dz=z1-z0
            val len=kotlin.math.sqrt(dx*dx+dz*dz).coerceAtLeast(0.001f)
            val px=-dz/len*w*0.45f; val pz=dx/len*w*0.45f
            m.quad(x0+px,0.05f,z0+pz,x1+px,0.05f,z1+pz,x1-px,0.05f,z1-pz,x0-px,0.05f,z0-pz,white)
        }
        line(-50f, -32f, 50f, -32f); line(-50f, 32f, 50f, 32f)
        line(-50f, -32f, -50f, 32f); line(50f, -32f, 50f, 32f)
        line(0f, -32f, 0f, 32f)
        for (direction in listOf(-1f,1f)) {
            val goalSide = direction*50f; val boxEdge = direction*33f; val smallEdge = direction*44.5f
            line(goalSide,-20f,boxEdge,-20f); line(goalSide,20f,boxEdge,20f); line(boxEdge,-20f,boxEdge,20f)
            line(goalSide,-9f,smallEdge,-9f); line(goalSide,9f,smallEdge,9f); line(smallEdge,-9f,smallEdge,9f)
            m.box(direction*39f,0.06f,0f,0.17f,0.01f,0.17f,white)
        }
        for (i in 0 until 64) {
            val a=2f*Math.PI.toFloat()*i/64; val b=2f*Math.PI.toFloat()*(i+1)/64
            line(9f*cos(a),9f*sin(a),9f*cos(b),9f*sin(b),0.3f)
        }

        // ---- Kale (3D direkler + file) ----
        val gx = if (attackingRight) 50f else -50f
        val postZ = (50f - GOAL_MOUTH_MIN_Y) * 0.64f
        val crossY = 2.44f
        val post = floatArrayOf(0.95f, 0.97f, 1f, 1f)
        for (side in listOf(-postZ, postZ)) {
            m.limb(gx, 0f, side, gx, crossY, side, 0.11f, 0.11f, post, 10)
        }
        m.limb(gx, crossY, -postZ, gx, crossY, postZ, 0.11f, 0.11f, post, 10)
        val netColor = floatArrayOf(0.8f, 0.9f, 0.85f, 0.35f)
        val netBack = gx + if (attackingRight) 3f else -3f
        for (i in 0..48) {
            val z = -postZ + i * (postZ * 2f / 48f)
            m.box(netBack, crossY / 2f, z, 0.035f, crossY / 2f, 0.035f, netColor)
            m.box((gx + netBack) / 2f, crossY, z, 1.5f, 0.035f, 0.035f, netColor)
        }
        for (i in 0..8) {
            val y = i * (crossY / 8f)
            m.box(netBack, y, 0f, 0.035f, 0.035f, postZ, netColor)
            m.box((gx + netBack) / 2f, y, -postZ, 1.5f, 0.035f, 0.035f, netColor)
            m.box((gx + netBack) / 2f, y, postZ, 1.5f, 0.035f, 0.035f, netColor)
        }

        // Negative alpha selects the terrace atlas. Sloped tiers run continuously into the corners.
        val stand = floatArrayOf(0f, 0f, 0f, -1f)
        val rim = floatArrayOf(0.09f, 0.13f, 0.19f, 1f)
        val led = floatArrayOf(0.87f, 0.95f, 1f, 1f)
        for (side in listOf(-1f, 1f)) {
            m.quad(side*55f,0f,-37f, side*55f,0f,37f, side*71f,19f,53f, side*71f,19f,-53f,stand)
            m.quad(-55f,0f,side*37f, 55f,0f,side*37f, 71f,19f,side*53f, -71f,19f,side*53f,stand)
            m.box(side*68f,19f,0f,5f,0.6f,54f,rim)
            m.box(0f,19f,side*51f,71f,0.6f,4f,rim)
            for (i in -10..10) {
                m.box(side*63f,18.6f,i*5f,0.12f,0.16f,1.65f,led)
                m.box(i*5f,18.6f,side*47f,1.65f,0.16f,0.12f,led)
            }
            for (i in -20 until 20) {
                val a = i * 0.047f
                val b = a + 0.047f
                line(side*(39f-9.15f*cos(a)),9.15f*sin(a),side*(39f-9.15f*cos(b)),9.15f*sin(b),0.16f)
            }
        }
        return m.build()
    }

    private fun buildPlayersAndBall(s: LiveMatchUiState, m: MeshBuilder) {
        // ---- Oyuncular ----
        fun toWorldX(px: Float) = px - 50f
        fun toWorldZ(py: Float) = (py - 50f) * 0.64f
        fun drawPlayer(p: PitchPlayerNode) {
            val dir = if (p.isHome) 1f else -1f
            val waiting = s.phase == MatchPhase.CRITICAL_DECISION
            val approach = if (waiting) 1f else s.approachTicks / 16f
            val progress = if (s.reboundTicks > 0 && s.resolutionTicksRemaining <= s.reboundTicks) 1f else s.ball.flightProgress
            val striker = p.isUser && s.activeDecision?.isDefensive != true
            val carrying = striker && !waiting && s.lastGesturePreview?.inferredKind == com.example.engine.match.GestureActionKind.DRIBBLE_RUN
            val forward = when {
                carrying -> s.ball.targetX - s.ball.startX
                striker && !waiting && !p.isMakingRun -> s.ball.controlX - s.ball.startX
                striker -> dir * 2f
                p.isMakingRun -> p.targetX - p.x
                else -> s.ball.x - p.x
            }
            val lateralAim = when {
                carrying -> s.ball.targetY - s.ball.startY
                striker && !waiting && !p.isMakingRun -> s.ball.controlY - s.ball.startY
                striker -> dir * 1.3f
                p.isMakingRun -> p.targetY - p.y
                else -> s.ball.y - p.y
            } * 0.64f
            val length = kotlin.math.hypot(forward,lateralAim).coerceAtLeast(0.01f)
            val offset = if (carrying) 0.6f + 0.22f * sin(progress*25f) else 0.52f
            val wx = toWorldX(p.x) - if (striker) forward/length * offset * (1f-approach) + dir*2.07f*approach else 0f
            val wz = toWorldZ(p.y) - if (striker) lateralAim/length * offset * (1f-approach) + dir*1.05f*approach else 0f
            val keeper = p.position == Position.GK
            val wall = p.visualPose == PlayerVisualPose.DEFENSIVE_WALL || p.visualPose == PlayerVisualPose.WALL_JUMP
            val stride = when {
                striker && !waiting && approach > 0f -> sin(approach * 10f)
                carrying -> sin(progress*25f)
                p.isMakingRun && (!waiting || s.lookTicks < com.example.engine.match.MatchMovement.LOOK_TICKS) ->
                    sin(timeSec * (if (waiting) 2f else 10f) + p.number) * if (waiting) 0.28f else 1f
                else -> 0f
            }
            val elevation = when {
                keeper -> 0f
                p.visualPose == PlayerVisualPose.BICYCLE_KICK ->
                    if (waiting) 0f else (1f - approach - progress * 2f).coerceAtLeast(0f) * 0.65f
                else -> p.elevationZ/PITCH_Z_TO_METERS
            }
            val bob = kotlin.math.abs(stride)*0.07f + elevation
            val team = if (keeper) floatArrayOf(0.59f,0.94f,0.12f,1f) else if (p.isHome) homeColor else awayColor
            fun hex(value: String, fallback: FloatArray): FloatArray {
                val input = value.trim()
                if (input.isEmpty() || !HEX.matches(input)) return fallback
                val c = android.graphics.Color.parseColor(input)
                return floatArrayOf(android.graphics.Color.red(c)/255f, android.graphics.Color.green(c)/255f, android.graphics.Color.blue(c)/255f, 1f)
            }
            val skin = hex(p.skinToneHex, when (p.number % 3) {
                0 -> floatArrayOf(0.58f,0.33f,0.21f,1f)
                1 -> floatArrayOf(0.96f,0.73f,0.55f,1f)
                else -> floatArrayOf(0.8f,0.53f,0.33f,1f)
            })
            val shorts=hex(p.kitShortsColorHex,floatArrayOf(team[0]*0.57f,team[1]*0.57f,team[2]*0.57f,1f))
            val boots=if (p.isUser) floatArrayOf(1f,0.62f,0.06f,1f) else floatArrayOf(0.06f,0.08f,0.12f,1f)
            val hair=hex(p.hairColorHex,floatArrayOf(0.12f,0.08f,0.05f,1f))
            m.shadow(wx + 0.3f,wz + 0.16f,0.92f,0.46f,0.33f)
            val bodyStart = m.size
            val diving = p.isDivingOrSliding && !wall && approach == 0f && progress >= (if (keeper) 0.32f else 0.74f)
            if (diving && !keeper) {
                val slide = ((progress-0.74f)/0.26f).coerceIn(0f,1f)
                val hip = 0.56f - slide*0.35f
                m.limb(wx-dir*0.55f,hip+0.44f,wz,wx,hip,wz,0.22f,0.18f,team)
                m.sphere(wx-dir*0.64f,hip+0.6f,wz,0.15f,skin)
                for (side in listOf(-1f,1f)) {
                    val z = wz+side*0.14f
                    val foot = wx+dir*(if (side>0f) 0.82f else 0.46f)
                    m.limb(wx,hip,z,wx+dir*0.35f,0.23f,z,0.13f,0.09f,shorts)
                    m.limb(wx+dir*0.35f,0.23f,z,foot,0.11f,z,0.09f,0.06f,team)
                    m.sphere(foot,0.12f,z,0.1f,boots,6,4)
                    m.limb(wx-dir*0.45f,hip+0.38f,z,wx-dir*0.65f,0.08f,z+side*0.4f,0.09f,0.055f,skin)
                }
                m.face(bodyStart,wx,wz,dir*forward,dir*lateralAim)
                return
            }
            if (diving) {
                val dz=if(p.diveDirectionY<0f) -1f else 1f
                val dive = ((progress - 0.32f) / 0.68f).coerceIn(0f, 1f)
                val lift = sin(dive * 3.14f) * 0.35f + dive * (p.elevationZ / PITCH_Z_TO_METERS - 0.68f).coerceIn(-0.58f,1.25f)
                m.limb(wx,0.45f,wz,wx,0.9f+lift,wz+dz*0.85f,0.21f,0.26f,team)
                m.sphere(wx,0.93f+lift,wz+dz*1.12f,0.17f,skin)
                for (side in listOf(-1f,1f)) {
                    m.limb(wx+side*0.19f,0.75f+lift,wz+dz*0.65f,wx+side*0.21f,0.92f+lift,wz+dz*1.6f,0.1f,0.075f,team)
                    m.sphere(wx+side*0.21f,0.92f+lift,wz+dz*1.6f,0.12f,shorts)
                }
                for (side in listOf(-1f,1f)) m.limb(wx+side*0.18f,0.45f,wz,wx+side*0.24f,0.22f,wz-dz*0.8f,0.15f,0.09f,shorts)
            } else {
                val white = floatArrayOf(0.97f,0.98f,1f,1f)
                val receiverKick = !striker && p.isHome == s.userIsHome &&
                    p.id == s.lastGesturePreview?.targetTeammateId && s.ball.startX != s.lastGesturePreview?.startX
                val plant = if (!waiting && !carrying && s.phase == MatchPhase.ACTION_RESOLUTION &&
                    (receiverKick || (striker && s.ball.startX == s.lastGesturePreview?.startX)))
                    (1f - approach * 4f - progress * 2.8f).coerceAtLeast(0f) else 0f
                val hip = (if (keeper) 0.78f else 0.92f) + bob
                val shoulder = hip + 0.56f + 0.016f * sin(timeSec * 3.1f + p.number)
                val chest = wx + dir * (if (keeper) 0.19f else 0.055f + plant * 0.08f)
                m.limb(wx,hip-0.09f,wz,wx,hip+0.08f,wz,0.19f,0.18f,shorts,10)
                m.limb(wx,hip+0.05f,wz,chest,shoulder,wz,0.18f,0.245f,team,12)
                m.limb(chest,shoulder,wz,chest,shoulder+0.075f,wz,0.245f,0.115f,team,12)
                m.limb(chest,shoulder+0.068f,wz,chest,shoulder+0.09f,wz,0.125f,0.11f,white)
                m.limb(chest,shoulder+0.08f,wz,chest,shoulder+0.2f,wz,0.085f,0.08f,skin)
                for (side in listOf(-1f,1f)) {
                    val lateral = wz + side * (if (keeper) 0.26f else 0.135f)
                    val striking = side == dir && (striker || receiverKick)
                    val swing = if (striking && plant > 0f) plant else 0f
                    val kneeX = wx + dir * (0.1f + stride * side * 0.22f + swing * 0.24f + if (keeper) 0.13f else 0f)
                    val footX = wx + dir * (stride * side * 0.36f + swing * 0.54f)
                    val knee = 0.49f + bob + swing * 0.19f
                    val ankle = 0.12f + elevation + (-stride * side).coerceAtLeast(0f) * 0.25f + swing * (0.08f + progress * 2.2f)
                    val hemX = wx + (kneeX-wx) * 0.65f
                    val hemY = hip + (knee-hip) * 0.65f
                    m.limb(wx,hip,wz+side*0.102f,hemX,hemY,lateral,0.13f,0.117f,shorts)
                    m.limb(hemX,hemY,lateral,kneeX,knee,lateral,0.105f,0.084f,skin)
                    m.limb(kneeX,knee,lateral,footX,ankle,lateral,0.089f,0.058f,team)
                    m.limb(kneeX,knee,lateral,kneeX+(footX-kneeX)*0.1f,knee+(ankle-knee)*0.1f,lateral,0.093f,0.093f,white)
                    m.limb(footX-dir*0.07f,ankle-0.025f,lateral,footX+dir*0.18f,ankle-0.05f,lateral,0.09f,0.075f,boots)
                    val armZ = wz + side * 0.235f
                    val elbowZ = armZ + side * (if (keeper) 0.28f else 0.09f + plant*0.19f)
                    val elbowX = chest - dir * (0.06f + stride*side*0.22f)
                    val elbowY = shoulder - 0.27f + plant * 0.16f
                    val handZ = when { wall -> wz + side*0.06f; keeper -> elbowZ + side*0.13f; else -> elbowZ }
                    val handY = elbowY - (if (wall) 0.16f else 0.23f) + plant * 0.16f
                    val handX = elbowX + dir * (if (wall) 0.31f else 0.12f)
                    m.limb(chest,shoulder,armZ,elbowX,elbowY,elbowZ,0.104f,0.076f,team)
                    m.limb(elbowX,elbowY,elbowZ,handX,handY,handZ,0.077f,0.05f,skin)
                    m.sphere(handX,handY,handZ,if (keeper) 0.105f else 0.064f,if (keeper) white else skin,6,4)
                }
                val head = chest + dir * 0.04f
                m.sphere(head,shoulder+0.265f,wz,0.151f,skin,10,7)
                m.sphere(head-dir*0.026f,shoulder+0.335f,wz,0.139f,hair,10,6)
                if (p.isHome == s.userIsHome) {
                    // Jersey numerals follow the spine as the player leans into the kick.
                    val digits = p.number.toString().takeLast(2)
                    val ink = if (team[0]+team[1]+team[2] > 2.25f) boots else white
                    for ((index, digit) in digits.withIndex()) {
                        val bits = DIGITS[digit.digitToIntOrNull() ?: 0]
                        val z = wz + dir * (index - (digits.length-1)*0.5f) * 0.144f
                        for (i in 0..6) {
                            if (bits and (1 shl i) == 0) continue
                            val y = shoulder - 0.19f + SEG_Y[i] * 0.122f
                            val x = wx + (chest-wx) * ((y-hip)/0.56f) - dir*0.25f
                            val horizontal = SEG_X[i] == 0f
                            m.box(x,y,z + dir * SEG_X[i] * 0.053f,0.009f,
                                if (horizontal) 0.016f else 0.065f, if (horizontal) 0.064f else 0.015f,ink)
                        }
                    }
                }
                if (!keeper && !wall) m.face(bodyStart,wx,wz,dir*forward,dir*lateralAim)
            }
        }
        s.players.forEach { p ->
            val forward = if (s.userIsHome) p.x - s.ball.startX else s.ball.startX - p.x
            if (p.isUser || p.position == Position.GK || forward > -6f || kotlin.math.abs(s.cameraYaw) > 0.35f ||
                s.ball.startX < 4f || s.ball.startX > 96f) drawPlayer(p)
        }

        // ---- Top ----
        val netTime = if (s.phase == MatchPhase.GOAL_CELEBRATION) (44 - s.resolutionTicksRemaining).coerceIn(0,44) else 0
        val penetration = if (netTime < 7) netTime * 0.46f else 2.05f + 1.17f * kotlin.math.exp(-(netTime-7)*0.24f)
        val bx = toWorldX(s.ball.x) + (if (s.userIsHome) penetration else -penetration)
        val bz = toWorldZ(s.ball.y)
        val by = 0.16f + (if (netTime > 0) s.ball.endHeightZ * (1f-netTime*netTime/340f).coerceAtLeast(0f) else s.ball.z) / PITCH_Z_TO_METERS
        m.shadow(bx, bz, 0.23f, 0.17f, 0.45f)
        m.sphere(bx, by, bz, 0.16f, floatArrayOf(1f, 1f, 1f, 1f), 16, 10)
        val panel = floatArrayOf(0.04f, 0.08f, 0.16f, 1f)
        val spin = if (s.ball.isShotInFlight) s.ball.flightProgress * 26f else 0f
        for (i in 0..5) {
            val a = spin + i * 1.0472f
            m.sphere(bx + cos(a)*0.132f, by + sin(a)*0.132f, bz + if (i%2==0) 0.06f else -0.06f, 0.052f, panel, 5, 4)
        }

    }

    companion object {
        private val HEX = Regex("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")
        private val DIGITS = intArrayOf(63,6,91,79,102,109,125,7,127,111)
        private val SEG_X = floatArrayOf(0f,1f,1f,0f,-1f,-1f,0f)
        private val SEG_Y = floatArrayOf(1f,0.5f,-0.5f,-1f,-0.5f,0.5f,0f)
        private const val VERTEX = """
            attribute vec3 aPos;
            attribute vec4 aColor;
            uniform mat4 uMvp;
            uniform vec3 uImpact;
            varying mediump vec4 vColor;
            varying mediump vec3 vWorld;
            varying mediump float vDistance;
            void main() {
                vec3 pos = aPos;
                if (abs(aColor.a - 0.35) < 0.001 && abs(pos.x) > 52.9) {
                    float weight = max(0.0, 1.0 - length(pos.zy - uImpact.xy) / 2.6);
                    pos.x += sign(pos.x) * weight * uImpact.z;
                }
                gl_Position = uMvp * vec4(pos, 1.0);
                vColor = aColor;
                vWorld = aPos;
                vDistance = gl_Position.w;
            }
        """
        private const val FRAGMENT = """
            precision mediump float;
            uniform sampler2D terrace;
            varying mediump vec4 vColor;
            varying mediump vec3 vWorld;
            varying mediump float vDistance;
            void main() {
                vec3 color = vColor.rgb;
                if (vColor.a < 0.0) {
                    float along = abs(vWorld.x) - abs(vWorld.z) > 17.98 ? vWorld.z : vWorld.x;
                    vec2 uv = vec2(along / 66.0 + 0.58, 1.0 - vWorld.y / 19.0);
                    gl_FragColor = texture2D(terrace, uv);
                    return;
                }
                if (abs(vWorld.y) < 0.002) {
                    vec2 cell = floor(vWorld.xz * vec2(16.0, 9.0));
                    float grain = fract(sin(dot(cell, vec2(2.13, 5.71))) * 87.1);
                    float detail = 1.0 - smoothstep(10.0, 38.0, vDistance);
                    color *= 1.0 + detail * (grain - 0.5) * 0.19;
                    color *= 1.04 - 0.17 * smoothstep(20.0, 33.0, abs(vWorld.z));
                }
                float haze = 0.22 * smoothstep(18.0, 85.0, vDistance);
                gl_FragColor = vec4(mix(color, vec3(0.42,0.55,0.68), haze), vColor.a);
            }
        """

        private fun buildProgram(vs: String, fs: String): Int {
            fun compile(type: Int, src: String): Int {
                val sh = GLES20.glCreateShader(type)
                GLES20.glShaderSource(sh, src)
                GLES20.glCompileShader(sh)
                val status = IntArray(1)
                GLES20.glGetShaderiv(sh, GLES20.GL_COMPILE_STATUS, status, 0)
                if (status[0] == 0) {
                    android.util.Log.e("Match3D", "Shader compile error: ${GLES20.glGetShaderInfoLog(sh)}")
                }
                return sh
            }
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, compile(GLES20.GL_VERTEX_SHADER, vs))
            GLES20.glAttachShader(p, compile(GLES20.GL_FRAGMENT_SHADER, fs))
            GLES20.glLinkProgram(p)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                android.util.Log.e("Match3D", "Program link error: ${GLES20.glGetProgramInfoLog(p)}")
                return 0
            }
            return p
        }
    }
}
