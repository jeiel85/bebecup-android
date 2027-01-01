package com.bebecup.app.ui.blanket

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import coil.imageLoader
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Precision
import coil.size.Scale
import com.bebecup.app.R
import com.bebecup.app.ui.blanket.SoftShadow.resting
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** 이불 장면에 쓰는 그림. 사진은 기기 안에서 읽기만 한다. */
@Stable
class Pictures(private val context: Context) {
    val ready = mutableStateMapOf<String, Bitmap>()
    /** 지워졌거나 권한이 없어 열지 못한 사진 */
    val lost = mutableStateListOf<String>()
    private val sizes = HashMap<String, Int>()

    /** [uri]의 사진을 긴 변이 [side] 화소쯤 되게 읽는다. 이미 그만큼 크게 읽었으면 그대로 둔다. */
    suspend fun photo(key: String, uri: String, side: Int) {
        if (key in lost) { if (key !in ready) miss(key); return }
        if ((sizes[key] ?: 0) >= side) return
        val request = ImageRequest.Builder(context).data(uri).size(side, side).scale(Scale.FIT).precision(Precision.INEXACT).allowHardware(false).build()
        when (val r = context.imageLoader.execute(request)) {
            is SuccessResult -> { val b = bitmap(r.drawable, side); if (b == null) miss(key) else { sizes[key] = side; ready[key] = b } }
            is ErrorResult -> { Log.w("Blanket", "사진을 열지 못함", r.throwable); miss(key) }
        }
    }

    /** 열지 못한 사진은 빈 종이 대신 토끼가 옅게 찍힌 사진으로 보인다. */
    private suspend fun miss(key: String) {
        if (key !in lost) lost += key; art(R.drawable.prop_bunny); val bunny = ready[key(R.drawable.prop_bunny)] ?: return
        ready[key] = Bitmap.createBitmap(360, 480, Bitmap.Config.ARGB_8888).also { b -> val h = 300f; val w = h * bunny.width / bunny.height; android.graphics.Canvas(b).apply { drawColor(0xFFE9E3D6.toInt()); drawBitmap(bunny, null, android.graphics.RectF(180f - w / 2f, 240f - h / 2f, 180f + w / 2f, 240f + h / 2f), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply { alpha = 120 }) } }
    }

    suspend fun art(@DrawableRes id: Int) { val key = key(id); if (key !in ready) withContext(Dispatchers.IO) { BitmapFactory.decodeResource(context.resources, id, BitmapFactory.Options().apply { inScaled = false }) }?.let { ready[key] = it } }
    /** [keys]의 그림을 읽는다. "art:"로 시작하면 앱에 든 그림이고 나머지는 사진 주소다. */
    suspend fun load(keys: List<String>, side: Int, seen: (String, Float) -> Unit) { for (k in keys) { if (k.startsWith("art:")) art(k.removePrefix("art:").toInt()) else photo(k, k, side); ready[k]?.let { seen(k, it.width / it.height.toFloat()) } } }
    fun keep(keys: Set<String>) { for (k in ready.keys.filter { it !in keys }) { ready.remove(k); sizes.remove(k) } }

    private fun bitmap(d: android.graphics.drawable.Drawable, side: Int): Bitmap? {
        (d as? android.graphics.drawable.BitmapDrawable)?.bitmap?.let { if (it.config == Bitmap.Config.ARGB_8888 || it.config == Bitmap.Config.RGB_565) return it else return it.copy(Bitmap.Config.ARGB_8888, false) }
        val w = d.intrinsicWidth.takeIf { it > 0 } ?: side; val h = d.intrinsicHeight.takeIf { it > 0 } ?: side      // 움직이는 그림 따위는 첫 모습을 쓴다
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { d.setBounds(0, 0, w, h); d.draw(android.graphics.Canvas(it)) }
    }

    companion object { fun key(@DrawableRes id: Int) = "art:$id" }
}

/** 이불과 그 위의 것들. 그릴 수 있는 기기에서는 GL로, 아니면 [BlanketCanvas]로 그린다. */
@Composable
fun BlanketStage(frame: () -> Frame?, pictures: Pictures, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var drawn by remember { mutableStateOf(false) }; var able by remember { mutableStateOf(canDraw(context)) }
    Box(modifier) {
        if (!drawn || !able) BlanketCanvas(frame, pictures, Modifier.fillMaxSize())
        if (able) AndroidView(factory = { BlanketTexture(it, onDrawn = { drawn = true }, onFail = { able = false }) }, modifier = Modifier.fillMaxSize(), update = { view -> val images = pictures.ready.toMap(); frame()?.takeIf { it.width > 0f }?.let { view.show(it, images) } }) // 자리를 잡기 전에는 아래의 그림이 그대로 보인다
    }
}

private fun canDraw(context: Context) = (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.deviceConfigurationInfo?.let { it.reqGlEsVersion >= 0x30000 } ?: false

/** GL을 쓰지 못하는 기기와 첫 장이 나오기 전에 보이는 그림. 휘는 것만 빼고 자리·각도·그림자가 같다. */
@Composable
fun BlanketCanvas(frame: () -> Frame?, pictures: Pictures, modifier: Modifier = Modifier) {
    val quilt = Quilt.of(LocalContext.current)
    Canvas(modifier) {
        val f = frame(); val night = (f?.night ?: 0f) > 0.5f
        with(quilt) { quilt(f?.scroll ?: 0f, night) }
        for (s in f?.sheets.orEmpty()) sheet(s, pictures.ready[s.image], night)
    }
}

private val PAPER = Color(0xFFFBF8F1); private val PAPER_NIGHT = Color(0xFFCDB79E); private val EMPTY = Color(0xFFE6E0D3)
private val DUSK = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(0.93f, 0.84f, 0.74f, 1f) })

private fun DrawScope.sheet(s: Sheet, image: Bitmap?, night: Boolean) {
    if (s.prop && image == null) return
    withTransform({ translate(s.x, s.y); rotate(Math.toDegrees(s.turn.toDouble()).toFloat(), Offset.Zero); val k = 1f + s.z / (size.height * 1.6f); scale(k, k, Offset.Zero) }) {
        val paper = Rect(-s.halfW, -s.halfH, s.halfW, s.halfH)
        if (s.prop) { val w = (s.halfW * 2).roundToInt(); val h = (w * image!!.height / image.width.toFloat()).roundToInt(); drawImage(image.asImageBitmap(), IntOffset.Zero, IntSize(image.width, image.height), IntOffset(-w / 2, -h / 2), IntSize(w, h), s.fade, colorFilter = if (night) DUSK else null, filterQuality = FilterQuality.Medium); return@withTransform }
        resting(paper, s.z, night, s.fade); drawRect(if (night) PAPER_NIGHT else PAPER, paper.topLeft, paper.size, s.fade)
        val inner = Rect(paper.left + s.border, paper.top + s.border, paper.right - s.border, paper.bottom - s.border)
        if (image == null) drawRect(EMPTY, inner.topLeft, inner.size, s.fade) else {
            val want = inner.width / inner.height; val have = image.width / image.height.toFloat(); val w = if (have > want) (image.height * want).roundToInt() else image.width; val h = if (have > want) image.height else (image.width / want).roundToInt()
            drawImage(image.asImageBitmap(), IntOffset((image.width - w) / 2, (image.height - h) / 2), IntSize(w, h), IntOffset(inner.left.roundToInt(), inner.top.roundToInt()), IntSize(inner.width.roundToInt(), inner.height.roundToInt()), s.fade, colorFilter = if (night) DUSK else null, filterQuality = FilterQuality.Medium)
        }
        drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), paper.topLeft, Offset(paper.left + paper.width * 0.7f, paper.top + paper.height * 0.5f)), paper.topLeft, Size(paper.width, paper.height), s.fade)
    }
}

/** 나뭇잎이 흔들리는 시간. 움직임을 꺼 둔 기기에서는 멈춰 있고, 가만히 두면 [REST]초 뒤에 바람이 잦아든다. */
@Composable
fun rememberWind(touched: Any? = Unit): FloatState {
    val context = LocalContext.current; val wind = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(touched) {
        if (Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return@LaunchedEffect
        var spent = 0f
        while (spent < REST) { withInfiniteAnimationFrameMillis { }; delay(34); val slow = ((REST - spent) / 6f).coerceIn(0f, 1f); spent += 0.05f; wind.floatValue += 0.05f * slow }
    }
    return wind
}
private const val REST = 40f
