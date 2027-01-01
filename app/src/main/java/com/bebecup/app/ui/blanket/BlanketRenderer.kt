package com.bebecup.app.ui.blanket

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30.*
import android.opengl.GLUtils
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.sin

/**
 * 이불과 그 위의 사진·소품을 그린다. tools/blanket/preview.js와 같은 셰이더를 같은 순서로 쓴다(한쪽을 고치면 다른 쪽도 고친다).
 * 모든 함수는 그리는 스레드에서만 부른다. 셰이더를 만들지 못하면 [start]가 IllegalStateException을 던진다.
 */
class BlanketRenderer(private val assets: AssetManager) {
    private class Program(val id: Int) { private val at = HashMap<String, Int>(); fun u(name: String) = at.getOrPut(name) { glGetUniformLocation(id, name) } }
    private class Picture(val id: Int, val from: Bitmap)

    private lateinit var quilt: Program; private lateinit var shade: Program; private lateinit var print: Program; private lateinit var prop: Program; private lateinit var propShade: Program
    private val pictures = HashMap<String, Picture>()
    private var cloth = 0; private var sun = 0; private var mesh = 0; private var none = 0; private var blank = 0

    fun start() {
        pictures.clear(); val common = text("common.glsl"); val sheet = text("sheet.glsl")
        quilt = program(common, "full.vert", "quilt.frag"); shade = program(common + sheet, "shade.vert", "shade.frag"); print = program(common + sheet, "print.vert", "print.frag")
        prop = program(common + sheet, "prop.vert", "prop.frag"); propShade = program(common + sheet, "prop.vert", "propshade.frag")
        cloth = load("quilt.webp", GL_REPEAT); sun = load("sun.webp", GL_CLAMP_TO_EDGE)
        blank = upload(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888), GL_CLAMP_TO_EDGE)
        val grid = FloatArray(NX * NY * 12); var k = 0
        for (j in 0 until NY) for (i in 0 until NX) for ((a, b) in CORNERS) { grid[k++] = (i + a) * 2f / NX - 1f; grid[k++] = (j + b) * 2f / NY - 1f }
        val ids = IntArray(2); glGenVertexArrays(2, ids, 0); mesh = ids[0]; none = ids[1]; val buffer = IntArray(1); glGenBuffers(1, buffer, 0)
        glBindVertexArray(mesh); glBindBuffer(GL_ARRAY_BUFFER, buffer[0]); glBufferData(GL_ARRAY_BUFFER, grid.size * 4, ByteBuffer.allocateDirect(grid.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().put(grid).apply { position(0) }, GL_STATIC_DRAW)
        glEnableVertexAttribArray(0); glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0)
    }

    /**
     * 아직 올리지 않은 그림을 하나만 올린다. 여러 장을 한꺼번에 올리면 그 장이 늦어진다.
     * @return 더 올릴 것이 남았는가
     */
    fun sync(images: Map<String, Bitmap>): Boolean {
        val gone = pictures.keys.filter { images[it] !== pictures[it]?.from }; for (name in gone) pictures.remove(name)?.let { glDeleteTextures(1, intArrayOf(it.id), 0) }
        val next = images.entries.filter { it.key !in pictures && !it.value.isRecycled }; next.firstOrNull()?.let { pictures[it.key] = Picture(upload(it.value, GL_CLAMP_TO_EDGE), it.value) }
        return next.size > 1
    }

    fun draw(f: Frame, width: Int, height: Int) {
        glViewport(0, 0, width, height); glDisable(GL_DEPTH_TEST); glDisable(GL_BLEND); glActiveTexture(GL_TEXTURE1); glBindTexture(GL_TEXTURE_2D, sun); glActiveTexture(GL_TEXTURE0)
        for (p in listOf(quilt, shade, print, prop, propShade)) {
            glUseProgram(p.id); glUniform2f(p.u("uRes"), f.width, f.height); glUniform1f(p.u("uDp"), f.dp); glUniform2f(p.u("uScroll"), 0f, f.scroll); glUniform1f(p.u("uNight"), f.night); glUniform1f(p.u("uTime"), f.time)
            glUniform4f(p.u("uGlow"), f.glowX, f.glowY, f.glowR, f.glow); glUniform1i(p.u("uSun"), 1); glUniform1i(p.u(if (p === quilt) "uQuilt" else "uPhoto"), 0)
        }
        glBindVertexArray(none); glUseProgram(quilt.id); glBindTexture(GL_TEXTURE_2D, cloth); glDrawArrays(GL_TRIANGLES, 0, 3); glEnable(GL_BLEND)
        for (s in f.sheets) {
            val picture = pictures[s.image]; if (s.prop && picture == null) continue
            glBindTexture(GL_TEXTURE_2D, picture?.id ?: blank); glBindVertexArray(none); glBlendFunc(GL_DST_COLOR, GL_ZERO)
            if (s.prop) {
                pose(propShade, s); glUniform1f(propShade.u("uGrow"), 1.5f); glUniform1f(propShade.u("uTall"), s.tall); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
                glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); pose(prop, s); glUniform1f(prop.u("uGrow"), 1f); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4); continue
            }
            pose(shade, s); glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
            glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); glBindVertexArray(mesh); pose(print, s); val c = crop(picture?.from, s)
            glUniform4f(print.u("uCrop"), c[0], c[1], 1f - c[0], 1f - c[1]); glUniform1f(print.u("uBorder"), s.border); glUniform1f(print.u("uHas"), if (picture == null) 0f else 1f); glDrawArrays(GL_TRIANGLES, 0, NX * NY * 6)
        }
        glBindVertexArray(none)
    }

    private val cropped = FloatArray(2)
    /** 종이보다 길쭉한 사진은 가운데를 남기고 양끝을 잘라 쓴다. */
    private fun crop(b: Bitmap?, s: Sheet): FloatArray {
        cropped[0] = 0f; cropped[1] = 0f; if (b == null) return cropped
        val paper = (s.halfW - s.border) / (s.halfH - s.border); val photo = b.width / b.height.toFloat()
        if (photo > paper) cropped[0] = (1f - paper / photo) / 2f else cropped[1] = (1f - photo / paper) / 2f
        return cropped
    }

    private fun pose(p: Program, s: Sheet) {
        glUseProgram(p.id); glUniform4f(p.u("uPose"), s.x, s.y, s.z, s.turn); glUniform2f(p.u("uSize"), s.halfW, s.halfH); glUniform4f(p.u("uBend"), cos(s.bendAt), sin(s.bendAt), s.bend, s.wave)
        glUniform2f(p.u("uTilt"), s.tiltX, s.tiltY); glUniform4f(p.u("uCurl"), s.curlX, s.curlY, s.curlFrom, s.curl); glUniform1f(p.u("uFade"), s.fade)
    }

    private fun text(name: String) = assets.open("blanket/$name").bufferedReader().use { it.readText() }
    private fun load(name: String, wrap: Int): Int { val b = assets.open("blanket/$name").use { BitmapFactory.decodeStream(it) } ?: error("$name 을 읽지 못함"); return upload(b, wrap).also { b.recycle() } }
    private fun upload(b: Bitmap, wrap: Int): Int {
        val id = IntArray(1); glGenTextures(1, id, 0); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, id[0]); GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0); glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap); return id[0]
    }

    private fun program(common: String, vert: String, frag: String): Program {
        val p = glCreateProgram()
        for ((type, name) in listOf(GL_VERTEX_SHADER to vert, GL_FRAGMENT_SHADER to frag)) {
            val s = glCreateShader(type); glShaderSource(s, HEAD + common + text(name)); glCompileShader(s); val ok = IntArray(1); glGetShaderiv(s, GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "$name: ${glGetShaderInfoLog(s)}" }; glAttachShader(p, s); glDeleteShader(s)
        }
        glLinkProgram(p); val ok = IntArray(1); glGetProgramiv(p, GL_LINK_STATUS, ok, 0); check(ok[0] != 0) { "$vert+$frag: ${glGetProgramInfoLog(p)}" }; return Program(p)
    }

    private companion object {
        const val HEAD = "#version 300 es\nprecision highp float;precision highp int;precision highp sampler2D;\n"
        const val NX = 24; const val NY = 32
        val CORNERS = listOf(0 to 0, 1 to 0, 0 to 1, 1 to 0, 1 to 1, 0 to 1)
    }
}
