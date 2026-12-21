package com.example.ui.screens.match

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

/** Bake the crowd once per GL context. Spectators, stairs and banners cost one draw with the pitch. */
internal fun createTerraceTexture() {
    val bitmap = Bitmap.createBitmap(2048, 512, Bitmap.Config.ARGB_8888)
    val c = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rng = Random(129)
    val skin = intArrayOf(0xffbf8154.toInt(), 0xffe2ac7b.toInt(), 0xff704332.toInt(), 0xfff4c896.toInt())
    val shirts = intArrayOf(0xff23519b.toInt(), 0xffd43648.toInt(), 0xfff1eee8.toInt(),
        0xff232a38.toInt(), 0xff417bcc.toInt(), 0xffa0acbb.toInt())
    c.drawColor(0xff16202c.toInt())
    for (row in 0..21) {
        val y = 24f + row * 19f
        paint.color = 0xff343e51.toInt()
        c.drawRect(0f,y-4f,2048f,y+1f,paint)
        for (seat in 0 until 112) {
            val x = seat * (2048f / 112f) + 8f + rng.nextInt(-2,3)
            val top = y + rng.nextInt(-4,4)
            val section = seat / 28
            if (seat % 28 < 3) continue
            val shade = if (rng.nextInt(10) < 5) shirts[section % 3] else shirts.random(rng)
            val face = skin.random(rng)
            paint.color = 0xff131924.toInt()
            c.drawRoundRect(x-8f,top-3f,x+10f,top+17f,5f,6f,paint)
            paint.color = shade
            c.drawRoundRect(x-7f,top-5f,x+7f,top+13f,5f,5f,paint)
            paint.color = 0x44000000
            c.drawRect(x+3f,top-2f,x+7f,top+13f,paint)
            paint.color = face
            c.drawCircle(x,top-8f,4.7f,paint)
            val raised = rng.nextInt(7) == 0
            paint.strokeWidth = 3f
            for (side in listOf(-1f,1f)) {
                c.drawLine(x+side*6f,top,x+side*9f,top+if (raised) -14f else 8f,paint)
            }
            paint.color = if (rng.nextBoolean()) Color.BLACK else 0xff55372b.toInt()
            c.drawArc(x-5f,top-13f,x+5f,top-4f,165f,210f,true,paint)
        }
        paint.color = Color.argb((21-row)*6, 9,13,27)
        c.drawRect(0f,y-13f,2048f,y+6f,paint)
    }
    for (block in 0..3) {
        val x = block * 512f
        for (step in 0..43) {
            val y = step * 10f
            paint.color = 0xff968e86.toInt()
            c.drawRect(x,y,x+55f,y+10f,paint)
            paint.color = 0xffded7cc.toInt()
            c.drawRect(x,y,x+55f,y+4f,paint)
        }
        paint.color = 0xff212634.toInt()
        c.drawRect(x+25f,0f,x+29f,420f,paint)
        paint.color = 0xffcdd2db.toInt()
        c.drawRect(x+25f,0f,x+27f,420f,paint)
        paint.color = if (block%2 == 0) 0xff145cbb.toInt() else 0xffcc2845.toInt()
        c.drawRect(x,420f,x+512f,512f,paint)
        paint.color = Color.WHITE
        paint.textSize = 41f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        c.drawText(if (block%2 == 0) "FOOTBALLER LIFE" else "★   MATCHDAY   ★",x+60f,480f,paint)
    }
    val id = IntArray(1)
    GLES20.glGenTextures(1,id,0)
    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,id[0])
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR_MIPMAP_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR)
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE)
    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,bitmap,0)
    GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
    bitmap.recycle()
}
