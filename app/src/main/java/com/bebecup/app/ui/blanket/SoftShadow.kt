package com.bebecup.app.ui.blanket

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt

/** 볕이 드는 쪽(왼쪽 위)과 맞는 부드러운 그림자. 흐린 네모(둥근 것은 흐린 원) 하나를 아홉 조각으로 늘여 쓴다. */
object SoftShadow {
    private const val EDGE = 32; private const val CUT = 48; private const val N = 2 * CUT + 1
    private val CUTS = intArrayOf(0, CUT, CUT + 1, N); private val ROUND = floatArrayOf(1f, 2f, 4f, 8f, 16f)
    val day = Color(0xFF24362F); val night = Color(0xFF120F18)

    private val image: ImageBitmap by lazy {
        val line = FloatArray(N) { i -> val x = (minOf(i, N - 1 - i) + 0.5f - EDGE) / (EDGE / 3f); 1f / (1f + exp(-1.7f * x)) }
        val px = IntArray(N * N) { i -> val a = (line[i % N] * line[i / N] * 255f).roundToInt(); a shl 24 }
        Bitmap.createBitmap(px, N, N, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /** 흐린 원. 둥근 정도를 흐린 정도로 나눈 값([ROUND])마다 하나씩 둔다. */
    private val discs = arrayOfNulls<ImageBitmap>(ROUND.size)
    private fun disc(i: Int): ImageBitmap = discs[i] ?: run {
        val b = CUT / (ROUND[i] + 3f); val px = IntArray(N * N) { k -> val d = hypot((k % N - CUT).toFloat(), (k / N - CUT).toFloat()); (255f / (1f + exp(-1.7f * (ROUND[i] * b - d) / b))).roundToInt() shl 24 }
        Bitmap.createBitmap(px, N, N, Bitmap.Config.ARGB_8888).asImageBitmap().also { discs[i] = it }
    }

    /** [rect]의 그림자를 [blur]만큼 흐려 [offset]만큼 옮겨 드리운다. [round]는 귀퉁이의 둥근 정도. */
    fun DrawScope.soft(rect: Rect, blur: Float, offset: Offset, color: Color, alpha: Float, round: Float = 0f) {
        val m = blur * 3f; val r = rect.translate(offset); val curved = round > blur * 0.8f; val image = if (curved) disc(ROUND.indices.minBy { abs(ln(ROUND[it] * blur / round)) }) else this@SoftShadow.image
        val c = if (curved) round + m else (m * CUT / EDGE).coerceAtMost(minOf(r.width, r.height) / 2f + m)
        val xs = intArrayOf((r.left - m).roundToInt(), (r.left - m + c).roundToInt(), (r.right + m - c).roundToInt(), (r.right + m).roundToInt()); val ys = intArrayOf((r.top - m).roundToInt(), (r.top - m + c).roundToInt(), (r.bottom + m - c).roundToInt(), (r.bottom + m).roundToInt())
        val tint = ColorFilter.tint(color)
        for (j in 0..2) for (i in 0..2) { val w = xs[i + 1] - xs[i]; val h = ys[j + 1] - ys[j]; if (w > 0 && h > 0) drawImage(image, IntOffset(CUTS[i], CUTS[j]), IntSize(CUTS[i + 1] - CUTS[i], CUTS[j + 1] - CUTS[j]), IntOffset(xs[i], ys[j]), IntSize(w, h), alpha, colorFilter = tint) }
    }

    /** 이불에서 [z]만큼 뜬 것의 그림자: 바닥에 닿은 어두운 둘레와 옮겨 간 그림자 */
    fun DrawScope.resting(rect: Rect, z: Float, night: Boolean, strength: Float = 1f, round: Float = 0f) {
        val color = if (night) SoftShadow.night else day; val dp = density
        soft(rect, 1.6f * dp, Offset(0.4f * dp, 0.9f * dp), color, 0.42f * strength / (1f + z / (12f * dp)), round)
        soft(rect, (2.2f * dp + z * 0.42f), Offset(0.55f * z + 1.4f * dp, 0.8f * z + 2.2f * dp), color, 0.40f * strength, round)
    }
}
