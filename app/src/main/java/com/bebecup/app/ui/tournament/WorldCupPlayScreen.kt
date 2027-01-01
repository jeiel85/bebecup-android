package com.bebecup.app.ui.tournament

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.domain.tournament.TournamentEngine
import com.bebecup.app.ui.blanket.BlanketStage
import com.bebecup.app.ui.blanket.DuelScene
import com.bebecup.app.ui.blanket.Let
import com.bebecup.app.ui.blanket.Pictures
import com.bebecup.app.ui.blanket.Side
import com.bebecup.app.ui.blanket.rememberClock
import com.bebecup.app.ui.components.AgeBadge
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.WoodButton
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import kotlinx.coroutines.delay

private const val VOTE_ARM_DELAY_MS = 350L

/** 대진 하나. 이불 위에 놓인 두 사진 가운데 마음이 가는 쪽을 누르거나, 아닌 쪽을 밀어낸다. */
@Composable
fun WorldCupPlayView(viewModel: BabyCupViewModel) {
    val match = viewModel.currentMatch; val bracket = viewModel.bracket
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current; val scene = remember { DuelScene() }; val pictures = remember { Pictures(context) }; val clock = rememberClock(scene, match)
    var shapes by remember { mutableIntStateOf(0) } // 사진의 모양을 알 때마다 손이 닿는 자리도 다시 잡는다

    // 빠르게 두 번 눌러도 다음 대결까지 정해지지 않게, 새 사진이 놓이고 잠깐 뒤부터 받는다.
    var armed by remember(match) { mutableStateOf(false) }
    LaunchedEffect(match) { delay(VOTE_ARM_DELAY_MS); armed = true }

    // 대진이 끝나 우승 화면으로 넘어가는 동안에는 마지막 모습이 그대로 남는다.
    LaunchedEffect(bracket) {
        if (bracket == null) return@LaunchedEffect
        val photos = bracket.pool.associateBy { it.id }; scene.show(bracket.map { it.id }) { it.toString() }; clock.wake()
        for ((i, id) in scene.wanted().withIndex()) {
            val photo = photos[id] ?: continue; pictures.photo(id.toString(), photo.uriString, if (i < 4) LARGE else SMALL)
            pictures.ready[id.toString()]?.let { scene.shape(id, it.width / it.height.toFloat()); shapes++; clock.wake() }
        }
        delay(LEAVE_MS); pictures.keep(scene.alive().map(Int::toString).toSet()) // 진 사진은 밀려나는 동안 보이다가 다 나간 뒤에 놓아준다
    }

    Box(Modifier.fillMaxSize().testTag("world_cup_play_view")) {
        BlanketStage({ clock.frame }, pictures, Modifier.fillMaxSize())
        if (match != null && bracket != null) Table(viewModel, match, bracket, scene, shapes, clock::wake, { armed }, onClose = { confirmExit = true })
    }

    if (confirmExit) Ask("월드컵을 그만할까요?", { confirmExit = false }, "그만하기", { confirmExit = false; viewModel.navigateHome() }, no = "계속하기") { Text("지금까지 고른 것은 저장되지 않아요. 보관함 사진은 그대로 남아 있어요.") }
}

/** 사진 위에 얹히는 글과 손이 닿는 자리. 사진 자체는 [BlanketStage]가 그린다. */
@Composable
private fun Table(
    viewModel: BabyCupViewModel, match: TournamentEngine.Match<BabyPhoto>, bracket: TournamentEngine.Snapshot<BabyPhoto>,
    scene: DuelScene, shapes: Int, wake: () -> Unit, armed: () -> Boolean, onClose: () -> Unit,
) {
    val density = LocalDensity.current; val type = MaterialTheme.typography; val ink = MaterialTheme.colorScheme
    var all by remember { mutableStateOf(IntSize.Zero) }; var head by remember { mutableIntStateOf(0) }; var foot by remember { mutableIntStateOf(0) }; var laid by remember { mutableIntStateOf(0) }
    LaunchedEffect(all, head, foot) { if (all.width > 0 && head > 0 && foot > 0) { scene.resize(all.width.toFloat(), all.height.toFloat(), density.density, head.toFloat(), foot.toFloat()); laid++; wake() } }
    val waiting = bracket.pool.size - 2 * bracket.matchIndex - 2; var touching by remember { mutableStateOf<Side?>(null) }; var leaving by remember { mutableStateOf<Side?>(null) }

    Box(Modifier.fillMaxSize().onSizeChanged { all = it }) {
        if (laid > 0) for (side in Side.entries) {
            val photo = if (side == Side.LEFT) match.left else match.right; val other = if (side == Side.LEFT) match.right else match.left
            Contestant(
                photo, side, scene, shapes + laid, viewModel, touching == null, armed, wake,
                onTouch = { touching = it; leaving = scene.leaving }, onPick = { viewModel.vote(match, if (it == side) photo else other) },
            )
        }
        Row(Modifier.fillMaxWidth().onSizeChanged { head = it.height }.windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            WoodButton(Icons.Default.Close, "월드컵 그만하기", onClose)
            Column(Modifier.weight(1f)) {
                Text(viewModel.currentRoundName, style = onQuilt(type.headlineLarge), color = ink.onBackground)
                val step = if (viewModel.currentMatchLabel.isEmpty()) "마지막 대결이에요" else "${viewModel.currentMatchLabel} 대결"
                Text(if (waiting > 0) "$step · 남은 사진 ${waiting}장" else step, style = onQuilt(type.bodySmall), color = ink.onSurfaceVariant)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { foot = it.height }.windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 84.dp, end = 24.dp, top = 14.dp, bottom = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (leaving != null) "손을 떼면 다른 사진이 이겨요" else "마음이 가는 사진을 눌러요", style = onQuilt(type.titleSmall), color = ink.onBackground, textAlign = TextAlign.Center)
            Text("길게 누르면 크게 보여요 · 아닌 사진은 밀어내요", style = onQuilt(type.bodySmall), color = ink.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Contestant(
    photo: BabyPhoto, side: Side, scene: DuelScene, seen: Int, viewModel: BabyCupViewModel, resting: Boolean,
    armed: () -> Boolean, wake: () -> Unit, onTouch: (Side?) -> Unit, onPick: (Side) -> Unit,
) {
    val spot = remember(seen, photo.id, side) { scene.touch(side) } ?: return; val density = LocalDensity.current; val haptic = LocalHapticFeedback.current
    val pick by rememberUpdatedState(onPick); val ready by rememberUpdatedState(armed); // 같은 사진이 같은 쪽에 남으면 손짓은 새로 시작하지 않으므로 늘 지금 것을 본다
    val age = viewModel.ageOf(photo); val label by animateFloatAsState(if (resting && armed()) 1f else 0f, tween(if (resting) 260 else 90), label = "label")
    Box(
        with(density) { Modifier.absoluteOffset(spot[0].toDp(), spot[1].toDp()).size(spot[2].toDp(), spot[3].toDp()) }
            .testTag(if (side == Side.LEFT) "vote_left_candidate" else "vote_right_candidate")
            .semantics { role = Role.Button; contentDescription = if (age == null) "아기 사진" else "${age.shortLabel} 때 사진"; onClick("이 사진 고르기") { if (ready()) pick(side); true } }
            .pointerInput(photo.id, side) { hold(side, scene, { ready() }, { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }, { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }, { onTouch(it); wake() }) { pick(it) } },
    ) { if (age != null) AgeBadge(age, Modifier.align(Alignment.BottomStart).padding(12.dp).alpha(label)) }
}

/** 누르면 고르고, 밀어내면 다른 쪽을 고르고, 길게 누르면 크게 본다. */
private suspend fun PointerInputScope.hold(side: Side, scene: DuelScene, armed: () -> Boolean, tick: () -> Unit, thump: () -> Unit, changed: (Side?) -> Unit, pick: (Side) -> Unit) = awaitEachGesture {
    val down = awaitFirstDown(); if (!armed()) return@awaitEachGesture
    down.consume(); if (!scene.press(side, down.position.x / size.width * 2f - 1f, down.position.y / size.height * 2f - 1f)) return@awaitEachGesture
    tick(); changed(side)
    val pace = VelocityTracker().apply { addPointerInputChange(down) }; var moved = false; var looked = false; var left = scene.leaving; var gone = true; var at = down.uptimeMillis; var end: Let = Let.Back
    try { while (true) {
        val rest = viewConfiguration.longPressTimeoutMillis - (at - down.uptimeMillis) // 손끝이 떨려도 길게 누른 시간은 처음부터 센다
        val event = if (moved || looked) awaitPointerEvent() else if (rest <= 0L) null else withTimeoutOrNull(rest) { awaitPointerEvent() }
        if (event == null) { looked = true; scene.look(); thump(); changed(side); continue }
        val finger = event.changes.firstOrNull { it.id == down.id }; if (finger == null || finger.isConsumed) break; at = finger.uptimeMillis
        pace.addPointerInputChange(finger); finger.consume(); if (!finger.pressed) { gone = false; break }
        val d: Offset = finger.position - down.position
        if (!moved && !looked && d.getDistance() > viewConfiguration.touchSlop) moved = true
        if (moved) { scene.drag(d.x, d.y); if (scene.leaving != left) { left = scene.leaving; tick() }; changed(side) }
    } } finally { val v = pace.calculateVelocity(); end = scene.release(v.x, v.y, gone); changed(null) } // 손짓이 도중에 끊겨도 사진을 놓는다
    (end as? Let.Pick)?.let { thump(); pick(it.side) }
}

private const val LARGE = 1200
private const val SMALL = 360
private const val LEAVE_MS = 1_500L
