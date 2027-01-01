package com.bebecup.app.ui.kit

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bebecup.app.ui.blanket.SoftShadow
import com.bebecup.app.ui.blanket.SoftShadow.resting
import com.bebecup.app.ui.blanket.SoftShadow.soft
import com.bebecup.app.ui.theme.LocalNight

/** 이불 위에 놓는 것들의 재료. 결만 담은 회색 타일이라 어떤 빛깔로도 물들일 수 있다. */
enum class Stuff(internal val file: String, /** 타일 한 장의 폭 */ internal val wide: Dp) { FELT("felt", 150.dp), GAUZE("gauze", 210.dp), WOOD("wood", 190.dp) }

internal class Weave(val brush: Brush, val side: Int)

private val woven = java.util.concurrent.ConcurrentHashMap<Stuff, Weave>()
internal fun weave(context: Context, stuff: Stuff): Weave = woven.getOrPut(stuff) {
    val b = context.assets.open("blanket/${stuff.file}.webp").use { BitmapFactory.decodeStream(it) } ?: error("${stuff.file} 결을 읽지 못함")
    Weave(ShaderBrush(ImageShader(b.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)), b.width)
}

/** 결 타일의 평균 밝기(tools/blanket/stuff.py의 MEAN). 물들인 빛깔이 이만큼 어두워지지 않게 되돌린다. */
private const val MEAN = 0.82f

/** [path] 안을 [color]로 물들인 재료로 채운다. */
internal fun DrawScope.fill(weave: Weave, stuff: Stuff, path: Path, color: Color) {
    val k = stuff.wide.toPx() / weave.side; val dye = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(color.red / MEAN, color.green / MEAN, color.blue / MEAN, 1f) })
    clipPath(path) { scale(k, k, Offset.Zero) { drawRect(weave.brush, size = Size(size.width / k, size.height / k), colorFilter = dye) } }
}

/** 실땀. 천을 누른 그늘 위에 실이 도톰하게 놓인다. */
internal fun DrawScope.stitch(path: Path, thread: Color, on: Float = 7f, off: Float = 4.6f) {
    val dp = density; val dash = PathEffect.dashPathEffect(floatArrayOf(on * dp, off * dp))
    translate(0.3f * dp, 0.9f * dp) { drawPath(path, Color.Black.copy(alpha = 0.26f), style = Stroke(2.1f * dp, cap = StrokeCap.Round, pathEffect = dash)) }
    drawPath(path, thread, style = Stroke(1.7f * dp, cap = StrokeCap.Round, pathEffect = dash)); translate(-0.25f * dp, -0.35f * dp) { drawPath(path, Color.White.copy(alpha = 0.34f), style = Stroke(0.6f * dp, cap = StrokeCap.Round, pathEffect = dash)) }
}

internal fun rounded(size: Size, radius: Float, inset: Float = 0f) = Path().apply { addRoundRect(RoundRect(Rect(inset, inset, size.width - inset, size.height - inset), CornerRadius((radius - inset).coerceAtLeast(0f).coerceAtMost((size.minDimension - 2 * inset) / 2f)))) }

/**
 * 이불 위에 놓인 천 조각(또는 나무 조각)처럼 그린다.
 * @param lift 뜬 높이. 눌렀을 때 줄이면 가라앉아 보인다.
 * @param thread 둘레를 따라 놓은 실땀의 빛깔. 없으면 놓지 않는다.
 */
fun Modifier.patch(stuff: Stuff, color: Color, radius: Dp, lift: () -> Dp = { 3.dp }, thread: Color? = null, hem: Dp = 6.dp, shadow: Float = 1f): Modifier = composed {
    val weave = weave(LocalContext.current, stuff); val night = LocalNight.current
    drawWithCache {
        val r = radius.toPx().coerceAtMost(size.minDimension / 2f); val edge = rounded(size, r); val seam = if (thread != null) rounded(size, r, hem.toPx()) else null; val all = Rect(Offset.Zero, size)
        val rim = Brush.linearGradient(listOf(Color.White.copy(alpha = if (night) 0.16f else 0.55f), Color.Transparent, Color.Black.copy(alpha = if (night) 0.34f else 0.16f)), Offset.Zero, Offset(size.width, size.height)); val line = Stroke(1.5f.dp.toPx())
        onDrawBehind { resting(all, lift().toPx(), night, shadow, r); fill(weave, stuff, edge, color); drawPath(edge, rim, style = line); if (seam != null) stitch(seam, thread!!) }
    }
}

/** 이불 가장자리를 두른 단: 화면 아래를 다 덮는 천과 위쪽의 실땀 한 줄 */
fun Modifier.binding(): Modifier = composed {
    val weave = weave(LocalContext.current, Stuff.GAUZE); val night = LocalNight.current; val color = if (night) Color(0xFF3B3A2F) else Color(0xFFC3D3B0); val thread = if (night) Color(0xFF8C8C70) else Color(0xFFF7F3E2)
    drawWithCache {
        val all = Rect(0f, 0f, size.width, size.height); val edge = Path().apply { addRect(all) }; val y = 8.dp.toPx(); val seam = Path().apply { moveTo(-2f, y); lineTo(size.width, y) }
        val roll = Brush.verticalGradient(listOf(Color.White.copy(alpha = if (night) 0.14f else 0.42f), Color.Transparent, Color.Black.copy(alpha = 0.07f)), 0f, y * 2.2f)
        onDrawBehind { soft(Rect(-size.width, 0f, size.width * 2f, size.height * 2f), 5.dp.toPx(), Offset(0f, -1.5f.dp.toPx()), if (night) SoftShadow.night else SoftShadow.day, 0.42f); fill(weave, Stuff.GAUZE, edge, color); drawRect(roll, size = Size(size.width, y * 2.2f)); stitch(seam, thread) }
    }
}
