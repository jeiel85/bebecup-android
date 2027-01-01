package com.bebecup.app.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bebecup.app.ui.blanket.SoftShadow.resting
import com.bebecup.app.ui.components.BabyPhotoIllustration
import com.bebecup.app.ui.theme.LocalNight
import com.bebecup.app.ui.theme.Pen

internal val LampFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(0.90f, 0.80f, 0.70f, 1f) })

/**
 * 인화한 사진 한 장. 흰 테두리가 있고, [note]를 주면 아래 여백을 넓혀 손글씨로 적는다.
 * @param shape 사진 자리의 가로/세로
 */
@Composable
fun PhotoPrint(uri: String, modifier: Modifier = Modifier, turn: Float = 0f, shape: Float = 1f, note: String? = null, border: Dp = 7.dp, lift: Dp = 3.dp, onShape: ((Float) -> Unit)? = null, over: @Composable BoxScope.() -> Unit = {}) {
    val night = LocalNight.current
    Column(
        modifier.graphicsLayer { rotationZ = turn }.drawBehind { val all = Rect(Offset.Zero, size); resting(all, lift.toPx(), night); drawRect(if (night) Color(0xFFCFBCA3) else Color(0xFFFCF9F2)); drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.09f)), size.height - 1.5f.dp.toPx(), size.height), Offset(0f, size.height - 1.5f.dp.toPx()), Size(size.width, 1.5f.dp.toPx())) }.padding(border),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(shape).drawWithContent { drawContent(); drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = if (night) 0.07f else 0.17f), Color.Transparent), Offset.Zero, Offset(size.width * 0.75f, size.height * 0.55f))) }) { BabyPhotoIllustration(uri, Modifier.fillMaxSize(), onShape); over() }
        if (note != null) Box(Modifier.fillMaxWidth().height(30.dp).padding(top = 3.dp), Alignment.Center) { Text(note, fontFamily = Pen, fontSize = 17.sp, color = if (night) Color(0xFF33261C) else Color(0xFF3C4A55), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

/** 이불 위의 소품 그림. 그림자는 그림에 맞춰 두 번 겹쳐 드리운다. */
@Composable
fun Prop(id: Int, modifier: Modifier = Modifier, turn: Float = 0f) {
    val night = LocalNight.current; val art = painterResource(id)
    Box(modifier.graphicsLayer { rotationZ = turn }, Alignment.Center) {
        for ((d, a) in listOf(7.dp to 0.10f, 4.5.dp to 0.13f, 2.5.dp to 0.16f, 1.dp to 0.18f)) Image(art, null, Modifier.matchParentSize().graphicsLayer { translationX = d.toPx() * 0.7f; translationY = d.toPx(); val k = 1f + d.toPx() / size.maxDimension.coerceAtLeast(1f); scaleX = k; scaleY = k }, contentScale = ContentScale.Fit, alpha = a, colorFilter = ColorFilter.tint(if (night) Color(0xFF120F18) else Color(0xFF24362F)))
        Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = if (night) LampFilter else null)
    }
}

/** 몇 번째에 놓이느냐로 정해지는 삐뚤어진 각도 */
fun crooked(seed: Int, most: Float = 2.6f): Float { val h = (seed * 2654435761L).toInt(); return ((h ushr 8 and 0xFFFF) / 65535f * 2f - 1f) * most }
