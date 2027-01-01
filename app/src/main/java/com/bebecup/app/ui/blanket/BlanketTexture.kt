package com.bebecup.app.ui.blanket

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 이불 장면을 그리는 화면. 화면 쪽이 [show]로 넘긴 가장 새로운 모습만 그리고, 넘어온 것이 없으면 쉰다.
 * 화면이 바뀔 때 다른 것과 함께 흐려질 수 있도록 TextureView를 쓴다.
 * @param onDrawn 첫 장이 화면에 나온 뒤 한 번 부른다.
 * @param onFail 이 기기에서 그리지 못할 때 부른다.
 */
@SuppressLint("ViewConstructor")
class BlanketTexture(context: Context, private val onDrawn: () -> Unit, private val onFail: () -> Unit) : TextureView(context), TextureView.SurfaceTextureListener {
    private val prefs = context.getSharedPreferences("blanket", Context.MODE_PRIVATE)
    private val thread = HandlerThread("blanket").apply { start() }
    private val hand = Handler(thread.looper)
    private val renderer = BlanketRenderer(context.applicationContext.assets)
    private val waiting = AtomicReference<Frame?>(null)
    @Volatile private var images: Map<String, Bitmap> = emptyMap()
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY; private var egl: EGLContext = EGL14.EGL_NO_CONTEXT; private var surface: EGLSurface = EGL14.EGL_NO_SURFACE; private var config: EGLConfig? = null
    private var texture: SurfaceTexture? = null
    private var broken = false; private var drawn = false; private var last: Frame? = null
    private var step = prefs.getInt("step", 0).coerceIn(0, SCALES.lastIndex); private var began = 0L; private var frames = 0

    init { isOpaque = true; surfaceTextureListener = this }

    fun show(frame: Frame, images: Map<String, Bitmap>) { this.images = images; if (waiting.getAndSet(frame) == null) hand.post(::draw) }

    override fun onSurfaceTextureAvailable(t: SurfaceTexture, w: Int, h: Int) { hand.post { open(t, w, h) } }
    override fun onSurfaceTextureSizeChanged(t: SurfaceTexture, w: Int, h: Int) { hand.post { size(t, w, h); last?.let { waiting.compareAndSet(null, it) }; draw() } }
    override fun onSurfaceTextureUpdated(t: SurfaceTexture) = Unit
    override fun onSurfaceTextureDestroyed(t: SurfaceTexture): Boolean { hand.post { close(); t.release() }; return false }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); hand.post { finish(); thread.quitSafely() } }

    private var wide = 1; private var tall = 1
    /** 아주 촘촘한 화면은 조금 성기게 그려도 눈에 띄지 않고 발열이 준다. */
    private fun size(t: SurfaceTexture, w: Int, h: Int) { val k = min(1f, FULL / min(w, h)) * SCALES[step]; wide = (w * k).roundToInt().coerceAtLeast(1); tall = (h * k).roundToInt().coerceAtLeast(1); viewW = w; viewH = h; t.setDefaultBufferSize(wide, tall) }
    private var viewW = 0; private var viewH = 0

    private fun open(t: SurfaceTexture, w: Int, h: Int) {
        if (broken) return
        try {
            if (egl == EGL14.EGL_NO_CONTEXT) begin()
            size(t, w, h); texture = t; surface = EGL14.eglCreateWindowSurface(display, config, t, intArrayOf(EGL14.EGL_NONE), 0); check(surface != EGL14.EGL_NO_SURFACE) { "그릴 면을 만들지 못함 ${EGL14.eglGetError()}" }
            check(EGL14.eglMakeCurrent(display, surface, surface, egl)) { "그릴 면을 잡지 못함 ${EGL14.eglGetError()}" }
            if (!started) { renderer.start(); started = true }
            last?.let { waiting.compareAndSet(null, it) }; draw()
        } catch (e: RuntimeException) { fail(e) }
    }
    private var started = false

    private fun begin() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY); val v = IntArray(2); check(EGL14.eglInitialize(display, v, 0, v, 1)) { "EGL을 켜지 못함" }
        val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        EGL14.eglChooseConfig(display, intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_NONE), 0, found, 0, 1, n, 0)
        config = found[0] ?: error("OpenGL ES 3을 쓸 수 없음"); egl = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
        check(egl != EGL14.EGL_NO_CONTEXT) { "OpenGL ES 3을 열지 못함 ${EGL14.eglGetError()}" }
    }

    private fun close() { if (surface == EGL14.EGL_NO_SURFACE) return; EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); EGL14.eglDestroySurface(display, surface); surface = EGL14.EGL_NO_SURFACE; texture = null }
    private fun finish() { close(); if (egl != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, egl); egl = EGL14.EGL_NO_CONTEXT; started = false; EGL14.eglReleaseThread() }

    private fun draw() {
        if (broken || surface == EGL14.EGL_NO_SURFACE) return
        val f = waiting.getAndSet(null) ?: return; last = f
        try {
            if (!EGL14.eglMakeCurrent(display, surface, surface, egl)) return again(f)
            val more = renderer.sync(images); renderer.draw(f, wide, tall); if (!EGL14.eglSwapBuffers(display, surface)) return again(f)
            watch(); if (!drawn) { drawn = true; post(onDrawn) }
            if (more) { waiting.compareAndSet(null, f); hand.post(::draw) }
        } catch (e: RuntimeException) { fail(e) }
    }

    /** 앱이 뒤에 있는 동안 그리는 환경을 잃었으면 처음부터 다시 만든다. 면이 잠깐 없는 것뿐이면 다음 모습을 기다린다. */
    private fun again(f: Frame) {
        val why = EGL14.eglGetError(); if (why != EGL14.EGL_CONTEXT_LOST && why != EGL14.EGL_BAD_CONTEXT) return
        check(++losses <= 3) { "그리는 환경을 거듭 잃음" }; Log.w(TAG, "그리는 환경을 잃어 다시 만듦"); val t = texture; finish(); last = f; if (t != null) open(t, viewW, viewH)
    }
    private var losses = 0

    /** 이어서 그리는데도 한 장에 오래 걸리면 한 단계 성기게 그린다. */
    private fun watch() {
        val now = SystemClock.elapsedRealtime(); if (began == 0L || now - seen > 60) { began = now; frames = 0 }; seen = now; frames++
        if (frames < 90) return
        val mean = (now - began) / frames.toFloat(); began = 0L
        if (mean > 25f && step < SCALES.lastIndex) { step++; prefs.edit().putInt("step", step).apply(); Log.i(TAG, "한 장에 ${mean.toInt()}ms라 ${SCALES[step]}배로 줄임"); texture?.let { size(it, viewW, viewH) } }
    }
    private var seen = 0L

    private fun fail(e: RuntimeException) { broken = true; Log.e(TAG, "이 기기에서 이불을 그리지 못함", e); post(onFail) }

    private companion object { const val TAG = "Blanket"; const val FULL = 1260f; val SCALES = floatArrayOf(1f, 0.8f, 0.62f) }
}
