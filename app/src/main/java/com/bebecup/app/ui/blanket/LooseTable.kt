package com.bebecup.app.ui.blanket

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

/** 늘어놓을 자리. 모두 화소이며 [top]은 목록을 밀지 않았을 때 화면 위에서부터의 거리다. */
class Area(val wide: Float, val top: Float, val tall: Float, val screen: Float, val dp: Float) { val mid get() = wide / 2f; fun y(part: Float) = top + tall * part }

/** 늘어놓은 이불을 화면에 얹는 데 드는 것들 */
@Stable
class LooseTable(val scene: LooseScene, internal val clock: StageClock, internal val pictures: Pictures) {
    internal var size by mutableStateOf(IntSize.Zero)
    /** 늘어놓을 빈자리([SceneSpace])의 처음 위치와 높이 */
    internal var top by mutableFloatStateOf(0f); internal var tall by mutableFloatStateOf(0f)
    internal fun scrollTo(px: Float) { if (abs(scene.scroll - px) > 0.25f) { scene.scroll = px; clock.wake() } }
    fun wake() = clock.wake()
}

@Composable
fun rememberLooseTable(): LooseTable {
    val context = LocalContext.current; val config = LocalConfiguration.current; val scene = remember { LooseScene() }; val clock = rememberClock(scene); val pictures = remember { Pictures(context) }
    return remember(clock, config.screenWidthDp, config.screenHeightDp) { LooseTable(scene, clock, pictures) }
}

/**
 * 화면 가득 이불을 깔고 [things]가 정한 대로 늘어놓는다. 그 위에 [content]를 얹는다.
 * @param on [things]가 기대는 값. 바뀌면 다시 놓는다.
 * @param side 사진을 읽을 크기(긴 변의 화소)
 */
@Composable
fun LooseBlanket(table: LooseTable, vararg on: Any?, modifier: Modifier = Modifier, side: Int = 900, things: LooseScene.(Area) -> List<Thing>, content: @Composable BoxScope.() -> Unit) {
    val dp = LocalDensity.current.density
    LaunchedEffect(table, table.size, table.top, table.tall, dp, *on) {
        if (table.size.width == 0 || table.tall == 0f) return@LaunchedEffect
        val w = table.size.width.toFloat(); val h = table.size.height.toFloat(); val area = Area(w, table.top, table.tall, h, dp)
        // 그림을 먼저 읽고 놓는다. 빈 종이가 떨어졌다가 사진으로 바뀌지 않고, 자리도 사진의 모양을 알고 나서 정한다.
        val images = table.scene.things(area).map { it.image }.distinct(); table.pictures.load(images, side) { image, ratio -> table.scene.shape(image, ratio) }
        table.scene.place(w, h, dp, table.scene.things(area)); table.wake(); table.pictures.keep(images.toSet())
    }
    Box(modifier.fillMaxSize().onSizeChanged { table.size = it }) { BlanketStage({ table.clock.frame }, table.pictures, Modifier.fillMaxSize()); content() }
}

/** 이불 위의 것이 놓이는 빈자리. 여기서 집어 움직일 수 있다. */
@Composable
fun SceneSpace(table: LooseTable, modifier: Modifier = Modifier, onTap: (String) -> Unit = {}) {
    var here by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { c -> here = c.positionInRoot(); val tall = c.size.height.toFloat(); if (table.tall != tall) { table.top = here.y + table.scene.scroll; table.tall = tall } else table.scrollTo(table.top - here.y) }.grab(table, { here }, onTap))
}

/** 이 목록을 밀면 이불과 그 위의 것도 함께 밀린다. */
@Composable
fun Modifier.follows(table: LooseTable): Modifier {
    var pushed by rememberSaveable { mutableFloatStateOf(0f) }
    remember(table) { table.scene.scroll = pushed }
    return nestedScroll(remember(table) { object : NestedScrollConnection { override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset { pushed = table.scene.scroll - consumed.y; table.scrollTo(pushed); return Offset.Zero } } })
}

/** 이 자리에서 이불 위의 것을 집어 움직일 수 있게 한다. 위아래로 밀면 목록에 맡긴다. */
@Composable
private fun Modifier.grab(table: LooseTable, origin: () -> Offset, onTap: (String) -> Unit): Modifier {
    val haptic = LocalHapticFeedback.current
    return pointerInput(table, onTap) {
        awaitEachGesture {
            val down = awaitFirstDown(); val at = down.position + origin(); val key = table.scene.hit(at.x, at.y) ?: return@awaitEachGesture
            table.scene.press(key); table.wake(); var taken = false; val pace = VelocityTracker().apply { addPointerInputChange(down) }
            while (true) {
                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id }; if (c == null || (c.isConsumed && !taken)) { table.scene.release(); table.wake(); break }
                pace.addPointerInputChange(c); val d = c.position - down.position
                if (!c.pressed) { val v = pace.calculateVelocity(); table.scene.release(v.x, v.y); table.wake(); if (taken) c.consume() else if (d.getDistance() < viewConfiguration.touchSlop) onTap(key); break }
                if (!taken && d.getDistance() > viewConfiguration.touchSlop && abs(d.x) >= abs(d.y)) { taken = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                if (taken) { c.consume(); table.scene.drag(d.x, d.y); table.wake() }
            }
        }
    }
}
