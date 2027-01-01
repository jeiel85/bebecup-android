package com.bebecup.app

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.opengl.GLES30
import android.os.SystemClock
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bebecup.app.data.AppDatabase
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.domain.tournament.TournamentEngine
import com.bebecup.app.ui.blanket.BlanketRenderer
import com.bebecup.app.ui.blanket.DuelScene
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen
import java.io.File
import java.nio.ByteBuffer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 기기의 OpenGL로 이불과 사진을 실제로 그려 본다. 셰이더는 PC 시험으로는 확인할 수 없다. */
@RunWith(AndroidJUnit4::class)
class BlanketOnDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    /** AGP가 결과로 거두어 가는 폴더. 없으면 남기지 않는다. */
    private fun keep(b: Bitmap, name: String) { InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let { dir -> File(dir, "$name.png").apply { parentFile?.mkdirs() }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }

    private fun <T> withGl(w: Int, h: Int, body: () -> T): T {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); val v = IntArray(2); check(EGL14.eglInitialize(display, v, 0, v, 1)); val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        EGL14.eglChooseConfig(display, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_NONE), 0, found, 0, 1, n, 0)
        val egl = EGL14.eglCreateContext(display, found[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0); val surface = EGL14.eglCreatePbufferSurface(display, found[0], intArrayOf(EGL14.EGL_WIDTH, w, EGL14.EGL_HEIGHT, h, EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(display, surface, surface, egl))
        try { return body() } finally { EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(display, surface); EGL14.eglDestroyContext(display, egl) }
    }

    private fun read(w: Int, h: Int): Bitmap {
        val buffer = ByteBuffer.allocateDirect(w * h * 4); GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buffer); buffer.rewind(); val raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { copyPixelsFromBuffer(buffer) }
        return Bitmap.createBitmap(raw, 0, 0, w, h, android.graphics.Matrix().apply { preScale(1f, -1f) }, false)
    }

    private fun Bitmap.mean(x: Float, y: Float, r: Int = 6): FloatArray { val s = FloatArray(3); var n = 0; for (j in -r..r) for (i in -r..r) { val c = getPixel((x + i).toInt().coerceIn(0, width - 1), (y + j).toInt().coerceIn(0, height - 1)); s[0] += Color.red(c); s[1] += Color.green(c); s[2] += Color.blue(c); n++ }; for (k in 0..2) s[k] /= n.toFloat(); return s }

    /**
     * 화면의 [from]~[to] 높이에 사진이 올라올 때까지 기다려 그림으로 남긴다. 사진을 읽는 일과 그리는 일이 다른 스레드에서 돌아 `waitForIdle`만으로는 마지막 장을 보장하지 못한다.
     * 이불은 풀빛이라 붉은 기운이 없고, 삽화는 살빛과 나무 빛이 넓다.
     */
    private fun photosLieOn(tag: String, name: String, from: Float, to: Float) {
        var part = 0f; val end = SystemClock.uptimeMillis() + 15_000; var shot: Bitmap? = null
        do {
            Thread.sleep(300); compose.waitForIdle()
            // 느린 에뮬레이터는 첫 장면 하나에 2초를 넘기기도 하는데, captureToImage는 2초 안에 다시 그려지지 않으면 예외를 낸다. 다음 차례에 다시 찍는다.
            val now = try { compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false) } catch (_: ComposeTimeoutException) { continue }; shot = now
            val y = (now.height * from).toInt(); val rows = (now.height * (to - from)).toInt(); val px = IntArray(now.width * rows); now.getPixels(px, 0, now.width, 0, y, now.width, rows)
            part = px.count { Color.red(it) - Color.green(it) > 25 } / px.size.toFloat()
        } while (part < 0.04f && SystemClock.uptimeMillis() < end)
        keep(checkNotNull(shot) { "$name: 15초 안에 화면을 한 번도 찍지 못함" }, name); assertTrue("$name: 사진이 보이지 않음($part)", part >= 0.04f)
    }

    @Test
    fun the_shaders_draw_the_quilt_and_both_photos() {
        val w = 720; val h = 1480; val engine = TournamentEngine(listOf(1, 2, 3, 4)); val scene = DuelScene(); scene.resize(w.toFloat(), h.toFloat(), 2f, 180f, 200f); scene.show(engine.snapshot()!!) { "$it" }
        val colors = listOf(Color.rgb(210, 60, 50), Color.rgb(50, 80, 210), Color.rgb(60, 160, 70), Color.rgb(220, 190, 60)); val photos = colors.mapIndexed { i, c -> "${i + 1}" to Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(c) } }.toMap()
        (1..4).forEach { scene.shape(it, 0.75f) }; repeat(300) { scene.step(1f / 60f) }
        withGl(w, h) {
            val renderer = BlanketRenderer(context.assets); renderer.start(); while (renderer.sync(photos)) Unit
            val shots = listOf(0f, 1f).map { night -> renderer.draw(scene.frame(night, 2f), w, h); assertEquals(GLES30.GL_NO_ERROR, GLES30.glGetError()); read(w, h).also { keep(it, if (night > 0f) "shader_night" else "shader_day") } }
            for ((k, shot) in shots.withIndex()) {
                val sheets = scene.frame(0f, 0f).sheets; val red = sheets.first { it.image == "1" }.let { shot.mean(it.x, it.y) }; val blue = sheets.first { it.image == "2" }.let { shot.mean(it.x, it.y) }
                assertTrue("붉은 사진 ${red.toList()}", red[0] > red[1] * 1.5f && red[0] > red[2] * 1.5f); assertTrue("푸른 사진 ${blue.toList()}", blue[2] > blue[0] * 1.15f && blue[2] > blue[1])
                // 셈이 깨진 화소(NaN)는 새까맣게 나온다.
                val px = IntArray(w * h); shot.getPixels(px, 0, w, 0, 0, w, h); val dead = px.count { it and 0xFFFFFF == 0 }; assertTrue("$k: 새까만 화소 $dead", dead < px.size / 2000)
            }
            val day = shots[0].mean(w * 0.06f, h * 0.55f, 20).sum(); val night = shots[1].mean(w * 0.06f, h * 0.55f, 20).sum(); assertTrue("낮 $day 밤 $night", day > night * 1.4f)
        }
    }

    @Test
    fun a_whole_cup_can_be_played_by_touch() {
        val vm = ViewModelProvider(compose.activity)[BabyCupViewModel::class.java]; compose.runOnUiThread { vm.completeOnboarding() }
        val dao = AppDatabase.getDatabase(context).babyPhotoDao()
        runBlocking {
            val ids = (1..4).map { i -> val file = File(context.cacheDir, "cup$i.jpg"); javaClass.getResourceAsStream("/baby/baby%02d.jpg".format(i))!!.use { s -> file.outputStream().use(s::copyTo) }; dao.insertPhoto(BabyPhoto(uriString = "file://${file.path}", title = "$i", description = "", takenDate = "2026-10-0$i")).toInt() }; dao.markBest(ids, 1_000L)
        }
        try {
            compose.waitUntil(10_000) { vm.bestPhotos.value.size >= 4 }; photosLieOn("main_scaffold", "app_home", 0.15f, 0.48f)
            compose.runOnUiThread { vm.startWorldCup(4, null, null) }; compose.waitUntil(10_000) { vm.currentMatch != null }
            for (i in 1..3) {
                val match = vm.currentMatch!!; Thread.sleep(1_200); compose.waitForIdle(); if (i == 1) photosLieOn("world_cup_play_view", "app_duel", 0.15f, 0.48f)
                compose.onNodeWithTag(if (i % 2 == 0) "vote_right_candidate" else "vote_left_candidate").performClick(); compose.waitUntil(10_000) { vm.currentMatch != match }
            }
            compose.waitUntil(10_000) { vm.currentScreen is UiScreen.WorldCupWinner }; photosLieOn("world_cup_winner_view", "app_winner", 0.05f, 0.55f)
        } finally { runBlocking { dao.getKeptPhotos().filter { "cup" in it.uriString }.let { mine -> dao.deletePhotos(mine.map { it.id }) } } }
    }
}
