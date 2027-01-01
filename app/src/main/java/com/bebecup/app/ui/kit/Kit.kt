package com.bebecup.app.ui.kit

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bebecup.app.ui.blanket.SoftShadow
import com.bebecup.app.ui.theme.CoralInk
import com.bebecup.app.ui.theme.CoralLamp
import com.bebecup.app.ui.theme.CreamSoft
import com.bebecup.app.ui.theme.InkOnQuilt
import com.bebecup.app.ui.theme.LocalNight

/** 이불에 바로 적는 작은 글의 색. 거즈 위의 글보다 짙다. */
val quiltInk: Color @Composable get() = if (LocalNight.current) CreamSoft else InkOnQuilt

/** 산호색 글자. 낮의 펠트 산호는 글자로 쓰기에 옅어 더 짙은 것을 쓴다. */
val coralInk: Color @Composable get() = if (LocalNight.current) CoralLamp else CoralInk

/** 이불에 바로 얹는 글자. 누빈 결 위에서도 또렷하도록 옅은 빛을 두른다. */
@Composable
fun onQuilt(style: TextStyle): TextStyle = if (LocalNight.current) style.copy(shadow = Shadow(Color(0xCC1A1413), Offset(0f, 1f), 10f)) else style.copy(shadow = Shadow(Color(0xB3F4F8EA), Offset(0f, 0f), 12f))

/** 이불에 바로 적는 글. 밑에 가장자리를 푼 층을 깔아, 낮에는 누빔의 그늘에서도 밤에는 수유등 바로 아래에서도 읽힌다. [spread]는 층이 글 밖으로 나가는 너비로, 이웃한 줄을 덮지 않을 만큼만 둔다. */
@Composable
fun QuiltText(text: String, modifier: Modifier = Modifier, style: TextStyle, color: Color = MaterialTheme.colorScheme.onBackground, textAlign: TextAlign? = null, minLines: Int = 1, strength: Float = 0.55f, spread: Dp = 4.dp) {
    var laid by remember { mutableStateOf<TextLayoutResult?>(null) }; val night = LocalNight.current
    Text(text, modifier.drawBehind { laid?.let { if (night) dusk(it, strength * 0.9f, spread) else sunlight(it, strength, spread) } }, style = onQuilt(style), color = color, textAlign = textAlign, minLines = minLines, onTextLayout = { laid = it })
}

/** 줄마다 그 줄의 너비만큼만 깐다. 칸 너비로 깔면 짧은 줄 끝에서 띠처럼 보인다. */
private fun DrawScope.layer(laid: TextLayoutResult, color: Color, strength: Float, blur: Float, over: Float) {
    for (i in 0 until laid.lineCount) {
        val left = laid.getLineLeft(i); val right = laid.getLineRight(i); if (right <= left) continue
        val top = laid.getLineTop(i) - if (i == 0) over else 0f; val bottom = laid.getLineBottom(i) + if (i == laid.lineCount - 1) over else 0f
        with(SoftShadow) { soft(Rect(left - blur, top, right + blur, bottom), blur, Offset.Zero, color, strength) }
    }
}

private fun DrawScope.sunlight(laid: TextLayoutResult, strength: Float, spread: Dp) = layer(laid, Color(0xFFF4F8EA), strength, spread.toPx(), (spread - 4.dp).toPx())

/** 어두운 네모로 보이지 않도록, 옅은 층 위에 글 모양대로 번지는 어둠을 겹친다. 큰 글은 층만으로 넉넉하고, 번지면 바로 아랫줄을 덮는다. */
private fun DrawScope.dusk(laid: TextLayoutResult, strength: Float, spread: Dp) {
    val color = Color(0xFF1A1413); val large = laid.layoutInput.style.fontSize.value >= 24f; layer(laid, color, strength, (spread + 1.dp).toPx(), if (large) 0f else spread.toPx())
    if (!large) for (reach in NIGHT_REACH) drawText(laid, color, alpha = 0.8f, shadow = Shadow(color.copy(alpha = 0.8f), Offset.Zero, reach.toPx()))
}
private val NIGHT_REACH = listOf(8.dp, 4.dp)

/** 주된 단추: 펠트 조각에 실땀을 둘렀다. */
@Composable
fun FeltButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) =
    Patch(onClick, modifier, enabled, Stuff.FELT, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, if (LocalNight.current) Color(0xFFFFE3CF) else Color(0xFFFFE9DA), text, icon)

/** 그다음 단추: 거즈 조각 */
@Composable
fun GauzeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) =
    Patch(onClick, modifier, enabled, Stuff.GAUZE, MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f), text, icon)

@Composable
private fun Patch(onClick: () -> Unit, modifier: Modifier, enabled: Boolean, stuff: Stuff, color: Color, ink: Color, thread: Color, text: String, icon: ImageVector?) {
    val touch = remember { MutableInteractionSource() }; val pressed by touch.collectIsPressedAsState()
    val lift by animateDpAsState(if (pressed || !enabled) 0.5.dp else 5.dp, spring(0.6f, 900f), label = "lift")
    // 누를 수 없을 때는 물 빠진 천이 되어 이불에 붙어 있다.
    val dye = if (enabled) color else lerp(color, MaterialTheme.colorScheme.surfaceVariant, 0.72f); val pen = if (enabled) ink else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.defaultMinSize(minHeight = 58.dp).graphicsLayer { val s = 0.985f + 0.015f * (lift / 5.dp); scaleX = s; scaleY = s }
            .patch(stuff, dye, 20.dp, { lift }, if (enabled) thread else thread.copy(alpha = 0.45f)).clickable(touch, null, enabled, role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp),
        Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = pen)
        Text(text, color = pen, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** 거즈 판 위의 글자 단추 */
@Composable
fun PlainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onBackground, enabled: Boolean = true) = WordButton(text, onClick, modifier, color, MaterialTheme.typography.labelMedium, enabled)

/** 이불에 바로 놓이는 글자 단추 */
@Composable
fun QuiltButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onBackground, style: TextStyle = MaterialTheme.typography.labelMedium) = WordButton(text, onClick, Modifier.zIndex(-1f).then(modifier), color, style, true, quilt = true)

@Composable
private fun WordButton(text: String, onClick: () -> Unit, modifier: Modifier, color: Color, style: TextStyle, enabled: Boolean, quilt: Boolean = false) {
    val touch = remember { MutableInteractionSource() }; val pressed by touch.collectIsPressedAsState()
    Box(modifier.defaultMinSize(48.dp, 48.dp).alpha(if (pressed || !enabled) 0.5f else 1f).clickable(touch, null, enabled, role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp), Alignment.Center) { if (quilt) QuiltText(text, style = style, color = color, textAlign = TextAlign.Center, strength = 0.65f, spread = 8.dp) else Text(text, color = color, style = style, textAlign = TextAlign.Center) }
}

/** 이불에 바로 적는 작은 글. 밑에 깐 층이 곁의 제목이나 사진을 덮지 않도록 그것들보다 먼저 그린다. */
@Composable
fun QuiltNote(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodySmall, textAlign: TextAlign? = null, minLines: Int = 1) =
    QuiltText(text, Modifier.zIndex(-1f).then(modifier), style, quiltInk, textAlign, minLines)

/** 나무 단추: 뒤로 가기, 닫기, 설정 같은 그림 단추 */
@Composable
fun WoodButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, side: Dp = 48.dp, enabled: Boolean = true) {
    val touch = remember { MutableInteractionSource() }; val pressed by touch.collectIsPressedAsState(); val night = LocalNight.current
    val lift by animateDpAsState(if (pressed) 0.5.dp else 4.dp, spring(0.6f, 900f), label = "lift")
    Box(modifier.size(side).patch(Stuff.WOOD, if (night) Color(0xFF9A7350) else Color(0xFFEBCFA4), side / 2, { if (enabled) lift else 0.5.dp }).clickable(touch, null, enabled, role = Role.Button, onClick = onClick), Alignment.Center) {
        Icon(icon, description, Modifier.size(side * 0.46f), tint = (if (night) Color(0xFF2B1D13) else Color(0xFF5A3D22)).copy(alpha = if (enabled) 1f else 0.3f))
    }
}

/** 글과 설정을 담는 거즈 손수건 */
@Composable
fun GauzePanel(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(20.dp), thread: Color? = MaterialTheme.colorScheme.outline, spacing: Dp = 10.dp, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(modifier.patch(Stuff.GAUZE, MaterialTheme.colorScheme.surface, 22.dp, { 2.5.dp }, thread, 7.dp).padding(padding), Arrangement.spacedBy(spacing), content = content)
    }
}

/** 고르는 이름표. 고르면 펠트로 바뀐다. */
@Composable
fun ClothTag(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val lift by animateDpAsState(if (selected) 1.dp else 3.dp, label = "lift"); val c = MaterialTheme.colorScheme
    Box(
        modifier.defaultMinSize(minWidth = 52.dp, minHeight = 48.dp).padding(vertical = 3.dp).patch(if (selected) Stuff.FELT else Stuff.GAUZE, if (selected) c.secondary else c.surface, 13.dp, { lift }, if (selected) c.onSecondary.copy(alpha = 0.8f) else null, 4.dp)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, interactionSource = null, indication = null, onClick = onClick).padding(horizontal = 17.dp, vertical = 10.dp),
        Alignment.Center,
    ) { Text(text, color = if (selected) c.onSecondary else c.onSurface, style = MaterialTheme.typography.labelMedium) }
}

/** 사진에 달린 작은 이름표 */
@Composable
fun SmallLabel(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surface, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.patch(Stuff.GAUZE, color, 7.dp, { 1.dp }).padding(horizontal = 9.dp, vertical = 4.dp), Alignment.Center, content = content)

/** 빼기 표(기본 아이콘 묶음에 없다) */
val Minus: ImageVector by lazy { ImageVector.Builder("Minus", 24.dp, 24.dp, 24f, 24f).path(fill = SolidColor(Color.Black)) { moveTo(5f, 11f); horizontalLineTo(19f); verticalLineTo(13f); horizontalLineTo(5f); close() }.build() }
