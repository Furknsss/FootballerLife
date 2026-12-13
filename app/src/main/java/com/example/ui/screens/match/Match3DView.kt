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
        val originX = if (s.phase == MatchPhase.CRITICAL_DECISION) s.activeDecision?.ballX ?: s.ball.x
            else if (s.ball.isShotInFlight) s.ball.startX else s.lastGesturePreview?.startX ?: s.cameraFocusX
        val originY = if (s.phase == MatchPhase.CRITICAL_DECISION) s.activeDecision?.ballY ?: s.ball.y
            else if (s.ball.isShotInFlight) s.ball.startY else s.lastGesturePreview?.startY ?: s.cameraFocusY
        val x = originX - 50f
        val z = (originY - 50f) * WORLD_WIDTH
        val goalDistance = (50f - direction*x).coerceIn(5f, 100f)
        val narrow = aspect < 0.9f
        // Close behind-ball camera. Aim between the ball and goal, with a shoulder offset
        // so the controlled player does not completely cover the ball.
        val distance = if (narrow) 15f else 12f
        val height = if (narrow) 8.5f else 6.5f
        val eye = floatArrayOf(x - direction*distance, height, z + direction*2.0f)
        val center = floatArrayOf(x + direction*goalDistance.coerceIn(12f, 29f), 1.1f, z*0.52f)
        return Mat4.multiply(
            Mat4.perspective(if (narrow) 66f else 61f, aspect.coerceIn(0.35f, 3.5f), 0.25f, 400f),
            Mat4.lookAt(eye, center, floatArrayOf(0f, 1f, 0f))
        )
    }

    fun project(point: PitchPoint, s: LiveMatchUiState, width: Float, height: Float): Offset? {
        if (width <= 0f || height <= 0f) return null
        val input = floatArrayOf(point.x - 50f, point.z / PITCH_Z_TO_METERS + 0.08f, (point.y - 50f) * WORLD_WIDTH, 1f)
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
            if (t >= 0f && gy in 0f..2.44f && kotlin.math.abs(gz) <= (50f - GOAL_MOUTH_MIN_Y) * WORLD_WIDTH) {
                return PitchPoint(if (s.userIsHome) 99f else 1f, 50f + gz / WORLD_WIDTH, gy * PITCH_Z_TO_METERS)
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
        val c = floatArrayOf(0.06f + (1f-alpha)*0.10f, 0.17f + (1f-alpha)*0.15f, 0.08f, 1f)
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

    private class FloatArrayPool {
        private var data = FloatArray(4096)
        private var size = 0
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
    private var vbo = 0
    private var vertexCount = 0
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
        program = buildProgram(VERTEX, FRAGMENT)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        uMvp = GLES20.glGetUniformLocation(program, "uMvp")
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
        val key = "${s.fixture.id}/${s.userIsHome}/${homeColor.contentHashCode()}/${awayColor.contentHashCode()}"
        if (stadiumKey != key) {
            val data = buildStadium(s)
            upload(stadiumVbo, data, GLES20.GL_STATIC_DRAW)
            stadiumCount = data.size / 7
            stadiumKey = key
        }
        drawBuffer(stadiumVbo, stadiumCount)
        val data = buildPlayersAndBall(s)
        upload(vbo, data, GLES20.GL_DYNAMIC_DRAW)
        drawBuffer(vbo, data.size / 7)
    }

    private fun upload(buffer: Int, data: FloatArray, usage: Int) {
        val fb = uploadBuffer?.takeIf { it.capacity() >= data.size }
            ?: ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().also { uploadBuffer = it }
        fb.clear(); fb.put(data); fb.flip()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, fb, usage)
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
                val green = if (c % 2 == 0) floatArrayOf(0.15f, 0.48f, 0.21f, 1f)
                else floatArrayOf(0.12f, 0.41f, 0.18f, 1f)
                m.quad(x0, 0f, z0, x1, 0f, z0, x1, 0f, z1, x0, 0f, z1, green)
            }
        }

        // ---- Saha çizgileri ----
        val white = floatArrayOf(0.92f, 0.95f, 0.92f, 1f)
        fun line(x0: Float, z0: Float, x1: Float, z1: Float, w: Float = 0.35f) {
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
        m.box(gx, crossY / 2f, -postZ, 0.28f, crossY / 2f, 0.28f, post)
        m.box(gx, crossY / 2f, postZ, 0.28f, crossY / 2f, 0.28f, post)
        m.box(gx, crossY, 0f, 0.28f, 0.28f, postZ, post)
        val netColor = floatArrayOf(0.8f, 0.9f, 0.85f, 0.35f)
        val netBack = gx + if (attackingRight) 3f else -3f
        for (i in 0..10) {
            val z = -postZ + i * (postZ * 2f / 10f)
            m.box(netBack, crossY / 2f, z, 0.035f, crossY / 2f, 0.035f, netColor)
            m.box((gx + netBack) / 2f, crossY, z, 1.5f, 0.035f, 0.035f, netColor)
        }
        for (i in 0..5) {
            val y = i * (crossY / 5f)
            m.box(netBack, y, 0f, 0.035f, 0.035f, postZ, netColor)
            m.box((gx + netBack) / 2f, y, -postZ, 1.5f, 0.035f, 0.035f, netColor)
            m.box((gx + netBack) / 2f, y, postZ, 1.5f, 0.035f, 0.035f, netColor)
        }

        // ---- Tribünler (basit kutular + renkli kalabalık noktaları) ----
        val concrete = floatArrayOf(0.18f, 0.21f, 0.26f, 1f)
        // The old solid stand blocks occluded the spectators. Use visible stepped rows.
        m.box(gx + if (attackingRight) 14f else -14f, 0.6f, 0f, 10f, 0.6f, 40f, concrete)
        m.box(0f, 0.6f, 42f, 55f, 0.6f, 8f, concrete)
        m.box(0f, 0.6f, -42f, 55f, 0.6f, 8f, concrete)
        for (tier in 0 until 7) {
            val x = gx + (if (attackingRight) 1f else -1f) * (8f + tier * 1.7f)
            val y = 1.0f + tier * 1.0f
            m.box(x, y, 0f, 0.85f, 0.20f, 39f, concrete)
            for (i in 0 until 64) {
                val z = -37.5f + i * 1.2f
                val tint = when ((i * 17 + tier * 3) % 5) {
                    0 -> homeColor
                    1 -> awayColor
                    2 -> floatArrayOf(0.82f, 0.85f, 0.89f, 1f)
                    else -> floatArrayOf(0.36f, 0.43f, 0.50f, 1f)
                }
                m.box(x, y + 0.56f, z, 0.22f, 0.36f, 0.25f, tint)
            }
        }
        for (i in 0 until 120) {
            val rnd = ((i * 73) % 97).toFloat() / 97f
            val rnd2 = ((i * 41 + 13) % 89).toFloat() / 89f
            val cz = -38f + rnd * 76f
            val cy = 2f + rnd2 * 6f
            val c = if (i % 3 == 0) homeColor else if (i % 3 == 1) awayColor
            else floatArrayOf(0.8f, 0.78f, 0.7f, 1f)
            m.box(gx + if (attackingRight) 10f else -10f, cy, cz, 0.35f, 0.35f, 0.35f, c)
        }

        // Tiered stands, pitch-side LED ribbon, roof structure and floodlights.
        val trim = floatArrayOf(0.095f,0.14f,0.19f,1f)
        val led = floatArrayOf(0.20f,0.76f,0.45f,1f)
        val lamp = floatArrayOf(0.94f,0.98f,1f,1f)
        for (side in listOf(-1f,1f)) {
            m.box(0f,0.65f,side*34.4f,53f,0.65f,0.16f,trim)
            for (i in 0 until 20) {
                m.box(-48f+i*5f,0.72f,side*34.2f,2.32f,0.18f,0.12f,if(i%3==0) led else trim)
            }
            for (tier in 0 until 5) {
                val z=side*(38f+tier*2.1f); val y=1.5f+tier*1.3f
                m.box(0f,y,z,55f,0.30f,1.05f,trim)
                for (i in 0 until 72) {
                    val x=-53f+i*1.5f
                    val color=when((i*17+tier*7)%6){0->homeColor;1->awayColor;2->lamp;else->concrete}
                    m.box(x,y+0.62f,z,0.24f,0.32f,0.22f,color)
                }
            }
            for (x in listOf(-48f,48f)) {
                m.box(x,11f,side*44f,0.24f,11f,0.24f,trim)
                m.box(x,22f,side*44f,3.0f,0.35f,0.75f,lamp)
            }
            m.box(0f,9.5f,side*47f,55f,0.25f,3.5f,trim)
        }
        return m.build()
    }

    private fun buildPlayersAndBall(s: LiveMatchUiState): FloatArray {
        val m = MeshBuilder()
        // ---- Oyuncular ----
        fun toWorldX(px: Float) = px - 50f
        fun toWorldZ(py: Float) = (py - 50f) * 0.64f
        fun drawPlayer(p: PitchPlayerNode) {
            val wx = toWorldX(p.x)
            val wz = toWorldZ(p.y)
            val stride = if (p.isMakingRun) sin(timeSec*9f+p.number) else 0f
            val bob = kotlin.math.abs(stride)*0.10f + p.elevationZ/PITCH_Z_TO_METERS
            val team = if (p.position == Position.GK) floatArrayOf(0.92f,0.66f,0.19f,1f) else if (p.isHome) homeColor else awayColor
            fun hex(value: String, fallback: FloatArray): FloatArray {
                val input = value.trim()
                if (!input.matches(Regex("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?"))) return fallback
                val c = android.graphics.Color.parseColor(input)
                return floatArrayOf(android.graphics.Color.red(c)/255f, android.graphics.Color.green(c)/255f, android.graphics.Color.blue(c)/255f, 1f)
            }
            val skin = hex(p.skinToneHex,floatArrayOf(0.75f,0.54f,0.39f,1f))
            val shorts=hex(p.kitShortsColorHex,floatArrayOf(0.90f,0.92f,0.94f,1f))
            val boots=floatArrayOf(0.10f,0.12f,0.14f,1f)
            val hair=hex(p.hairColorHex,floatArrayOf(0.12f,0.08f,0.05f,1f))
            val dir=if (p.isHome) 1f else -1f
            m.shadow(wx,wz,0.95f,0.6f,0.35f)
            if (p.isDivingOrSliding) {
                val dz=if(p.diveDirectionY<0f) -1f else 1f
                m.limb(wx,0.45f,wz,wx,0.9f,wz+dz*0.85f,0.28f,0.38f,team)
                m.sphere(wx,0.93f,wz+dz*1.12f,0.22f,skin)
                m.limb(wx,0.75f,wz+dz*0.65f,wx,0.92f,wz+dz*1.6f,0.13f,0.10f,skin)
                for (side in listOf(-1f,1f)) m.limb(wx+side*0.18f,0.45f,wz,wx+side*0.24f,0.22f,wz-dz*0.8f,0.15f,0.09f,shorts)
            } else {
                val hip=0.95f+bob
                val shoulder=1.57f+bob
                m.limb(wx,hip,wz,wx+dir*0.06f,shoulder,wz,0.26f,0.33f,team,10)
                for (side in listOf(-1f,1f)) {
                    val lateral=wz+side*0.19f
                    val kick=if(p.visualPose==PlayerVisualPose.KICK_STRIKE && side>0f) 0.75f else stride*side*0.28f
                    val kneeX=wx+dir*kick; val footX=wx+dir*kick*1.5f
                    m.limb(wx,hip,lateral,kneeX,0.52f+bob,lateral,0.16f,0.12f,shorts)
                    m.limb(kneeX,0.52f+bob,lateral,footX,0.15f+bob,lateral,0.10f,0.07f,team)
                    m.box(footX+dir*0.09f,0.10f+bob,lateral,0.18f,0.08f,0.095f,boots)
                    val armZ=wz+side*0.41f
                    m.limb(wx,shoulder-0.06f,armZ,wx-dir*stride*side*0.19f,1.20f+bob,armZ+side*0.08f,0.11f,0.085f,team)
                    m.limb(wx-dir*stride*side*0.19f,1.20f+bob,armZ+side*0.08f,wx-dir*stride*side*0.25f,0.98f+bob,armZ+side*0.07f,0.075f,0.06f,skin)
                }
                m.sphere(wx+dir*0.06f,1.83f+bob,wz,0.21f,skin,10,7)
                m.sphere(wx-dir*0.025f,1.91f+bob,wz,0.17f,hair,10,5)
            }
            if (p.isUser) {
                val ring = floatArrayOf(0.2f, 0.95f, 0.55f, 1f)
                for (i in 0 until 16) {
                    val a0 = i * (2f * Math.PI.toFloat() / 16f)
                    val a1 = (i + 1) * (2f * Math.PI.toFloat() / 16f)
                    m.quad(wx+cos(a0)*0.77f,0.08f,wz+sin(a0)*0.77f,wx+cos(a1)*0.77f,0.08f,wz+sin(a1)*0.77f,
                        wx+cos(a1)*0.87f,0.08f,wz+sin(a1)*0.87f,wx+cos(a0)*0.87f,0.08f,wz+sin(a0)*0.87f,ring)
                }
            }
        }
        s.players.forEach { drawPlayer(it) }

        // ---- Top ----
        val bx = toWorldX(s.ball.x)
        val bz = toWorldZ(s.ball.y)
        val by = 0.45f + s.ball.z / PITCH_Z_TO_METERS
        m.shadow(bx, bz, 0.5f, 0.5f, 0.4f)
        m.sphere(bx, by, bz, 0.45f, floatArrayOf(1f, 1f, 1f, 1f), 12, 8)

        return m.build()
    }

    companion object {
        private const val VERTEX = """
            attribute vec3 aPos;
            attribute vec4 aColor;
            uniform mat4 uMvp;
            varying vec4 vColor;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
                vColor = aColor;
            }
        """
        private const val FRAGMENT = """
            precision mediump float;
            varying vec4 vColor;
            void main() { gl_FragColor = vColor; }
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
