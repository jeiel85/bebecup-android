package com.bebecup.app.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.bebecup.app.ui.blanket.SoftShadow.resting
import com.bebecup.app.ui.theme.Coral
import com.bebecup.app.ui.theme.LocalNight
import com.bebecup.app.ui.theme.Mustard
import com.bebecup.app.ui.theme.Pea

/** 판 안의 덧붙이는 말 */
@Composable
fun Caption(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** 켜고 끄기: 펠트 띠 위를 미끄러지는 나무 단추 */
@Composable
fun ToggleRow(label: String, checked: Boolean, modifier: Modifier = Modifier, detail: String? = null, onChange: (Boolean) -> Unit) =
    Row(modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).toggleable(checked, role = Role.Switch, interactionSource = null, indication = null, onValueChange = onChange), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface); if (detail != null) Caption(detail) }
        val at by animateFloatAsState(if (checked) 1f else 0f, spring(0.7f, 600f), label = "knob"); val c = MaterialTheme.colorScheme; val night = LocalNight.current
        Box(Modifier.size(58.dp, 34.dp).patch(Stuff.FELT, if (checked) c.secondary else c.surfaceVariant, 17.dp, { 0.5.dp }, if (checked) c.onSecondary.copy(alpha = 0.7f) else c.outline, 4.dp), Alignment.CenterStart) {
            Box(Modifier.padding(horizontal = 3.dp).graphicsLayer { translationX = at * 24.dp.toPx(); rotationZ = at * 180f }.size(28.dp).patch(Stuff.WOOD, if (night) Color(0xFFB08A62) else Color(0xFFEBCFA4), 14.dp, { 2.5.dp })) {
                Canvas(Modifier.fillMaxSize()) { for (dx in listOf(-3.4f, 3.4f)) { drawCircle(Color(0xFF5A3D22), 1.9f.dp.toPx(), center + Offset(dx.dp.toPx(), 0f)); drawCircle(Color.White.copy(alpha = 0.35f), 1.9f.dp.toPx(), center + Offset(dx.dp.toPx(), 0.7f.dp.toPx()), style = Stroke(0.6f.dp.toPx())) } }
            }
        }
    }

/** 얼마나 되었는지: 실에 꿴 나무 구슬이 하나씩 왼쪽으로 밀려간다. [progress]가 null이면 좌우로 오간다. */
@Composable
fun Beads(progress: Float?, modifier: Modifier = Modifier) {
    val wood = weave(LocalContext.current, Stuff.WOOD); val night = LocalNight.current; val thread = MaterialTheme.colorScheme.onSurfaceVariant
    val part = if (progress != null) animateFloatAsState(progress.coerceIn(0f, 1f), tween(450), label = "beads") else rememberInfiniteTransition(label = "beads").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse), label = "beads")
    Canvas(modifier.fillMaxWidth().height(44.dp).semantics { progressBarRangeInfo = if (progress != null) ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) else ProgressBarRangeInfo.Indeterminate }) {
        val r = 11.dp.toPx(); val n = ((size.width * 0.66f) / (2 * r)).toInt().coerceIn(3, 14); fun sag(x: Float) = size.height * 0.36f + 7.dp.toPx() * (1f - (2f * x / size.width - 1f).let { it * it })
        val line = Path().apply { moveTo(0f, sag(0f)); for (i in 1..24) { val x = size.width * i / 24f; lineTo(x, sag(x)) } }
        drawPath(line, Color.Black.copy(alpha = 0.16f), style = Stroke(2.4f.dp.toPx(), cap = StrokeCap.Round)); drawPath(line, thread, style = Stroke(1.3f.dp.toPx(), cap = StrokeCap.Round))
        for (i in n - 1 downTo 0) { val t = (part.value * n - i).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }; val left = r + i * 2 * r; val right = size.width - r - (n - 1 - i) * 2 * r; val x = right + (left - right) * t; bead(wood, Offset(x, sag(x)), r, DYES[i % DYES.size], night) }
    }
}
private val DYES = listOf(Coral, Color(0xFFF1E3C8), Mustard, Color(0xFF8DB0B4), Pea)

private fun DrawScope.bead(wood: Weave, at: Offset, r: Float, color: Color, night: Boolean) {
    val box = Rect(at, r); resting(box, 2.dp.toPx(), night, 0.9f, r); val c = if (night) Color(color.red * 0.82f, color.green * 0.72f, color.blue * 0.62f) else color
    fill(wood, Stuff.WOOD, Path().apply { addOval(box) }, c)
    drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = 0.42f), 0.42f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.34f), center = at + Offset(-r * 0.34f, -r * 0.40f), radius = r * 1.7f), r, at)
}

/** 동그란 나무 수틀. 얼굴을 끼워 둔다. */
@Composable
fun Hoop(side: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.size(side).patch(Stuff.WOOD, if (LocalNight.current) Color(0xFF9A7350) else Color(0xFFE3C293), side / 2, { 3.dp }).padding(side * 0.085f), Alignment.Center, content = content)

/** 물어보거나 알려 주는 거즈 쪽지 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Ask(title: String?, onDismiss: () -> Unit, yes: String?, onYes: () -> Unit = {}, no: String? = "취소", yesTag: String? = null, yesEnabled: Boolean = true, content: @Composable ColumnScope.() -> Unit) =
    BasicAlertDialog(onDismiss, Modifier.widthIn(max = 420.dp)) {
        GauzePanel(Modifier.fillMaxWidth(), PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp), spacing = 12.dp) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleLarge)
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) { Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp), content = content) }
            Row(Modifier.align(Alignment.End)) {
                if (no != null) PlainButton(no, onDismiss, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (yes != null) PlainButton(yes, onYes, if (yesTag != null) Modifier.testTag(yesTag) else Modifier, MaterialTheme.colorScheme.primary, enabled = yesEnabled)
            }
        }
    }

/** 사진 한 장을 집어 들어 크게 본다. 아래에 [actions]를 놓는다. 둘레를 누르면 내려놓는다. 화면 읽기가 뒤의 목록으로 새지 않게 따로 된 창에 띄운다. */
@Composable
fun PhotoPeek(uri: String, note: String?, onClose: () -> Unit, actions: @Composable ColumnScope.() -> Unit = {}) = Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    val up = remember { Animatable(0f) }; var shape by remember(uri) { mutableFloatStateOf(1f) }; LaunchedEffect(uri) { up.animateTo(1f, spring(0.68f, 320f)) }
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window; SideEffect { window?.setDimAmount(0f) } // 둘레는 아래에서 직접 어둡게 한다
    Box(Modifier.fillMaxSize().testTag("photo_peek").semantics { paneTitle = "크게 보기"; dismiss("닫기") { onClose(); true } }.graphicsLayer { alpha = up.value.coerceIn(0f, 1f) }.background(if (LocalNight.current) Color(0xB8120E0D) else Color(0x8C1C2A22)).pointerInput(onClose) { detectTapGestures { onClose() } }) {
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp), Alignment.Center) {
            val wide = minOf(maxWidth, 620.dp, maxHeight * 0.60f * shape)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
                PhotoPrint(uri, Modifier.width(wide).graphicsLayer { val k = 0.86f + 0.14f * up.value; scaleX = k; scaleY = k; translationY = (1f - up.value) * 40.dp.toPx() }.pointerInput(Unit) { detectTapGestures { } }, -1.2f, shape, note, 10.dp, 16.dp, onShape = { shape = it.coerceIn(0.4f, 2.4f) })
                Spacer(Modifier.height(8.dp)); Column(Modifier.widthIn(max = 380.dp).fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally, actions)
            }
        }
        WoodButton(Icons.Default.Close, "닫기", onClose, Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp))
    }
}
