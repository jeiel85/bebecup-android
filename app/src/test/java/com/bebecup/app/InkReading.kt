package com.bebecup.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** 글 하나와 바로 뒤 바탕의 대비(WCAG). [usual]은 글자 둘레 바탕의 가운데 값, [shade]는 가장 대비가 낮은 5%의 경계, [seen]은 획 가운데 제 색 그대로 보이는 몫(무엇에 덮이면 줄어든다). */
data class InkReading(val text: String, val sp: Float, val weight: Int, val ink: Color, val usual: Double, val shade: Double, val seen: Float) {
    /** WCAG의 큰 글씨: 24px 이상이거나 굵은 18.7px 이상 */
    val large get() = sp >= 24f || (sp >= 18.7f && weight >= 700)
    /** 작은 글은 보통 4.5, 누빔의 그늘에서도 4.0을 넘는다. 큰 글은 어디서나 3.0. */
    val readable get() = seen > 0.78f && if (large) usual >= 3.0 && shade >= 3.0 else usual >= 4.5 && shade >= 4.0
    override fun toString() = "%s (%.2f, 그늘 %.2f, 제 색인 획 %.2f)".format(text, usual, shade, seen)
}

private fun light(c: Int): Double { fun f(v: Int): Double { val s = v / 255.0; return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }; return 0.2126 * f(c shr 16 and 255) + 0.7152 * f(c shr 8 and 255) + 0.0722 * f(c and 255) }
private fun contrast(a: Double, b: Double) = (max(a, b) + 0.05) / (min(a, b) + 0.05)

/** 지금 화면에 보이는 글을 모두 잰다. 기울어졌거나 잘린 글은 자리가 맞지 않아 뺀다. */
fun ComposeContentTestRule.readInk(): List<InkReading> {
    waitForIdle()
    // captureToImage는 Robolectric에서 다시 그려지기를 기다리다 멈춘다. 뷰를 직접 그린다.
    val root = onRoot().fetchSemanticsNode(); val view = (root.root as ViewRootForTest).view; val page = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
    runOnUiThread { view.draw(android.graphics.Canvas(page)) }; val origin = root.positionInRoot
    return onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { node ->
        val box = node.boundsInRoot; val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()
        val found = mutableListOf<TextLayoutResult>(); runOnUiThread { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(found) }
        val layout = found.firstOrNull() ?: return@mapNotNull null; val style = layout.layoutInput.style
        val w = layout.size.width; val h = layout.size.height
        if (text.isBlank() || !style.color.isSpecified || abs(box.width - w) > 1.5f || abs(box.height - h) > 1.5f) return@mapNotNull null
        val near = 10; val mask = ImageBitmap(w + 2 * near, h + 2 * near)
        // 여기서 받는 글 배치는 칸 너비로 다시 셈한 것이라, 가운데로 모은 글은 그만큼 당겨야 화면의 자리와 맞는다.
        val spare = w - layout.multiParagraph.width; val shift = when (style.textAlign) { TextAlign.Center -> spare / 2; TextAlign.End, TextAlign.Right -> spare; else -> 0f }
        Canvas(mask).let { it.translate(near + shift, near.toFloat()); layout.multiParagraph.paint(it, Color.Black, Shadow.None) }
        val m = mask.asAndroidBitmap(); val mw = m.width; val mh = m.height; val alpha = IntArray(mw * mh).also { m.getPixels(it, 0, mw, 0, 0, mw, mh) }; val ink = BooleanArray(alpha.size) { alpha[it] ushr 24 > 24 }
        val edge = grow(ink, mw, mh, 3); val round = grow(ink, mw, mh, near)
        val pen = android.graphics.Color.argb(255, (style.color.red * 255).roundToInt(), (style.color.green * 255).roundToInt(), (style.color.blue * 255).roundToInt()); val penLight = light(pen)
        fun at(x: Int, y: Int, dx: Int, dy: Int): Int? { val px = (box.left - origin.x).roundToInt() - near + x + dx; val py = (box.top - origin.y).roundToInt() - near + y + dy; return if (px in 0 until page.width && py in 0 until page.height) page.getPixel(px, py) else null }
        fun far(a: Int, b: Int) = abs((a shr 16 and 255) - (b shr 16 and 255)) + abs((a shr 8 and 255) - (b shr 8 and 255)) + abs((a and 255) - (b and 255))
        // 글자 획의 한가운데가 정말 그 색인지 본다. 자리가 한두 점 어긋나면 맞추고, 반 넘게 다른 것에 가려졌으면 뺀다.
        val strokes = (0 until mw * mh).filter { alpha[it] ushr 24 > 250 }; if (strokes.size < 20) return@mapNotNull null; val core = strokes.filterIndexed { i, _ -> i % (strokes.size / 400 + 1) == 0 }
        fun fits(dx: Int, dy: Int) = core.count { i -> at(i % mw, i / mw, dx, dy)?.let { far(it, pen) < 36 } == true }.toFloat() / core.size
        val (dx, dy) = (-2..2).flatMap { x -> (-2..2).map { y -> x to y } }.maxBy { fits(it.first, it.second) - (abs(it.first) + abs(it.second)) * 0.001f }
        val seen = fits(dx, dy); if (seen < 0.5f) return@mapNotNull null
        val readings = ArrayList<Double>()
        for (y in 0 until mh) for (x in 0 until mw) if (round[y * mw + x] && !edge[y * mw + x]) at(x, y, dx, dy)?.let { readings += contrast(penLight, light(it)) }
        if (readings.size < 50) return@mapNotNull null
        readings.sort(); InkReading(text, style.fontSize.value, style.fontWeight?.weight ?: 400, style.color, readings[readings.size / 2], readings[readings.size / 20], seen)
    }
}

/** 글자 모양을 [by]픽셀만큼 넓힌다. */
private fun grow(from: BooleanArray, w: Int, h: Int, by: Int): BooleanArray {
    val across = BooleanArray(from.size); for (y in 0 until h) { var last = -by - 1; for (x in 0 until w) { if (from[y * w + x]) last = x; if (x - last <= by) across[y * w + x] = true }; last = w + by + 1; for (x in w - 1 downTo 0) { if (from[y * w + x]) last = x; if (last - x <= by) across[y * w + x] = true } }
    val out = BooleanArray(from.size); for (x in 0 until w) { var last = -by - 1; for (y in 0 until h) { if (across[y * w + x]) last = y; if (y - last <= by) out[y * w + x] = true }; last = h + by + 1; for (y in h - 1 downTo 0) { if (across[y * w + x]) last = y; if (last - y <= by) out[y * w + x] = true } }
    return out
}
