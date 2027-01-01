package com.bebecup.app.ui.blanket

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/** 이불 타일과 볕 그림. GL을 쓰지 않는 화면의 바탕이며, 빛깔은 common.glsl의 lightAt과 맞춘다. */
class Quilt private constructor(val tile: ImageBitmap, val sun: ImageBitmap) {
    private val brush = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))

    /** [scroll]만큼 위로 밀린 이불. */
    fun DrawScope.quilt(scroll: Float, night: Boolean, sway: Float = 0f) {
        val k = density * TILE_DP / tile.width; val step = tile.height * k; val from = -(((scroll % step) + step) % step)
        clipRect { translate(0f, from) { scale(k, k, Offset.Zero) { drawRect(brush, size = Size(size.width / k, (size.height + step) / k), colorFilter = if (night) NIGHT else DAY) } } }
        if (night) drawRect(lamp(size), blendMode = BlendMode.Multiply) else shine(sway, 1f)
    }

    /** 창으로 든 볕. 그늘진 곳을 어둡게 한다. */
    fun DrawScope.shine(sway: Float, strength: Float) {
        val wide = max(size.width * 2f, size.height); val w = (wide / 2f).roundToInt(); val h = wide.roundToInt()
        clipRect { drawImage(sun, IntOffset.Zero, IntSize(sun.width, sun.height), IntOffset(((size.width - w) / 2f + sway * w).roundToInt(), ((size.height - h) / 2f).roundToInt()), IntSize(w, h), strength, blendMode = BlendMode.Multiply, filterQuality = FilterQuality.Medium) }
    }

    private var lampSize = Size.Zero; private var lampBrush: Brush? = null
    private fun lamp(size: Size): Brush {
        lampBrush?.takeIf { lampSize == size }?.let { return it }
        val unit = max(size.width, size.height * 0.5f); val reach = unit * 2.4f
        val stops = Array(13) { i -> val t = i / 12f; val lit = exp(-(t * 2.4f / 1.02f).pow(1.5f)); t to Color(mix(0.143f, lit), mix(0.222f, lit), mix(0.437f, lit)) }
        return Brush.radialGradient(*stops, center = Offset(size.width * 0.16f, size.height * 0.17f), radius = reach).also { lampSize = size; lampBrush = it }
    }

    companion object {
        /** 타일 하나(양파 두 칸)의 폭. quilt.frag의 256dp와 같다. */
        const val TILE_DP = 256f
        private val DAY = light(1.110f, 1.070f, 0.995f)
        /** 밤의 이불은 사진과 글자가 도드라지게 등불보다 어둡게 둔다. quilt.frag의 DIM과 같다. */
        private const val DIM = 0.62f
        private val NIGHT = light(1.155f * DIM, 0.90f * DIM, 0.71f * DIM)
        private fun light(r: Float, g: Float, b: Float) = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(r, g, b, 1f) })
        private fun mix(a: Float, t: Float) = a + (1f - a) * t

        @Volatile private var made: Quilt? = null
        fun of(context: Context): Quilt = made ?: synchronized(this) { made ?: make(context.applicationContext).also { made = it } }

        private fun make(context: Context): Quilt {
            fun read(name: String) = context.assets.open("blanket/$name").use { BitmapFactory.decodeStream(it) } ?: error("$name 을 읽지 못함")
            val raw = read("sun.webp"); val n = raw.width * raw.height; val px = IntArray(n); raw.getPixels(px, 0, raw.width, 0, 0, raw.width, raw.height)
            for (i in 0 until n) { val s = AndroidColor.red(px[i]) / 255f; px[i] = AndroidColor.rgb((mix(0.752f, s) * 255).roundToInt(), (mix(0.808f, s) * 255).roundToInt(), (mix(0.884f, s) * 255).roundToInt()) }
            return Quilt(read("quilt.webp").asImageBitmap(), Bitmap.createBitmap(px, raw.width, raw.height, Bitmap.Config.ARGB_8888).asImageBitmap())
        }
    }
}
