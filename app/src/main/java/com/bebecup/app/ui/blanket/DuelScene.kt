package com.bebecup.app.ui.blanket

import com.bebecup.app.domain.tournament.TournamentEngine
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

enum class Side { LEFT, RIGHT }

/** 손을 떼었을 때 벌어지는 일 */
sealed interface Let {
    /** 그 자리로 돌아간다. */
    data object Back : Let
    /** 이 쪽이 뽑혔다. */
    data class Pick(val side: Side) : Let
}

/**
 * 두 사진이 맞붙는 이불 위. 대진에 든 사진이 모두 이불 위 어딘가에 있다:
 * 남은 사진은 오른쪽 위에 쌓여 있고, 가운데에 둘이 놓이고, 이긴 사진은 왼쪽 아래에 모인다.
 * 화면에 기대지 않는 셈이라 시험할 수 있다.
 */
class DuelScene : Scene {
    var width = 0f; private set
    var height = 0f; private set
    var dp = 1f; private set
    private var top = 0f
    private var bottom = 0f
    private val bodies = LinkedHashMap<Int, Body>()
    private var bracket: TournamentEngine.Snapshot<Int>? = null
    private var sides = emptyList<Int>()
    private var held: Side? = null
    private var tossing = false
    private var looking = false
    private var fromX = 0f; private var fromY = 0f
    private val glow = Spring(0f, 60f, 1f)
    private var glowX = 0f; private var glowY = 0f
    private var time = 0f

    override val busy: Boolean get() = held != null || !glow.calm(0.01f) || bodies.values.any { !it.calm(dp) }
    /** 밀어내서 지금 손을 떼면 이 사진이 진다. */
    var leaving: Side? = null; private set

    /** 화면 크기와, 글이 차지해 사진을 놓지 않을 위아래. */
    fun resize(width: Float, height: Float, dp: Float, top: Float, bottom: Float) {
        if (this.width == width && this.height == height && this.top == top && this.bottom == bottom) return
        this.width = width; this.height = height; this.dp = dp; this.top = top; this.bottom = bottom
        arrange(still = true)
    }

    /** 사진의 가로세로 비율을 알게 되었다. */
    fun shape(id: Int, ratio: Float) { bodies[id]?.let { if (it.ratio != ratio) { it.ratio = ratio; if (width > 0f) arrange() } } }

    fun show(next: TournamentEngine.Snapshot<Int>, image: (Int) -> String) {
        if (next == bracket) return
        val before = sides; val first = bracket == null; bracket = next; held = null; leaving = null; tossing = false; looking = false
        sides = listOf(next.pool[2 * next.matchIndex], next.pool[2 * next.matchIndex + 1])
        val alive = next.pool.drop(2 * next.matchIndex).toSet() + next.winners
        for (id in next.pool) bodies.getOrPut(id) { Body(image(id), id) }
        if (width <= 0f) return
        if (!first) for ((i, id) in before.withIndex()) bodies[id]?.let { if (id in alive) won(it) else lost(it, i == 0) }
        arrange(fresh = if (first) sides.toSet() else emptySet(), hold = if (first) emptySet() else before.toSet())
    }

    /** 뽑힌 사진은 볕을 받으며 한번 떠올랐다가 더미로 간다. */
    private fun won(b: Body) { b.z.goal = 84f * dp; b.wide.goal = b.wide.now * 1.05f; b.turn.goal = 0f; b.layer = 50f; glowX = b.x.now; glowY = b.y.now; glow.now = max(glow.now, 0.5f); glow.goal = 1f }

    private fun lost(b: Body, left: Boolean) {
        b.layer = -1f; b.x.goal = if (left) -b.wide.now * 0.8f else width + b.wide.now * 0.8f; b.y.goal = b.y.now + 30f * dp; b.turn.goal = b.turn.now + if (left) -0.35f else 0.35f; b.z.goal = 10f * dp; b.x.stiff = 60f; b.fade.goal = 0f
    }

    private fun arrange(still: Boolean = false, fresh: Set<Int> = emptySet(), hold: Set<Int> = emptySet()) {
        val s = bracket ?: return; val small = (if (width > height) height else width) * 0.155f; val waiting = s.pool.drop(2 * s.matchIndex + 2)
        fun put(b: Body, delay: Float, x: Float, y: Float, wide: Float, turn: Float, layer: Float) {
            if (still || !b.placed) { b.jump(x, y, wide, turn); b.layer = layer; return }
            b.after(delay) { b.x.stiff = 105f; b.y.stiff = 120f; b.go(x, y, wide, turn); b.layer = layer; if (delay > 0f || abs(b.x.now - x) > 40f * dp) b.z.speed += 520f * dp; if (b.wide.goal < width * 0.3f) glow.goal = 0f }
        }
        for ((i, id) in waiting.withIndex()) bodies[id]?.let { b -> val w = Body.fit(small, small * 1.25f, b.shape); put(b, if (id in hold) 0.34f else 0.05f * i, width - small * 0.62f - 3f * dp * i.coerceAtMost(4) * b.crooked, top - small * 0.28f + 2f * dp * i.coerceAtMost(4), w, 0.10f + 0.16f * b.crooked, 9f - i * 0.1f) }
        for ((i, id) in s.winners.withIndex()) bodies[id]?.let { b -> val w = Body.fit(small, small * 1.25f, b.shape); put(b, if (id in hold) 0.34f else 0f, small * 0.72f + 4f * dp * b.crooked, height - bottom + small * 0.42f - 2f * dp * (i % 5), w, -0.08f + 0.18f * b.crooked, 10f + i * 0.1f) }
        for ((i, id) in sides.withIndex()) bodies[id]?.let { b ->
            if (!still && i == held?.ordinal) { if (looking) enlarge(b); return@let } // 손에 든 사진은 놓을 때 제자리로 간다
            val spot = spot(b.shape, i == 0)
            if (id in fresh) { b.jump(width * (if (i == 0) 0.9f else 1.2f), -height * 0.2f, spot.wide * 0.8f, 0.5f - i * 0.9f, 160f * dp); b.layer = 20f + i }
            put(b, if (still) 0f else if (fresh.isNotEmpty()) 0.12f + 0.16f * i else 0.20f + 0.12f * i, spot.x, spot.y, spot.wide, spot.turn + b.crooked * 0.028f, 20f + i)
        }
    }

    class Spot(val x: Float, val y: Float, val wide: Float, val turn: Float)
    /** 둘이 놓이는 자리. 세로 화면에서는 왼쪽 위와 오른쪽 아래로 엇갈려 놓아 크게 보이고, 넓은 화면에서는 나란히 놓는다. */
    private fun spot(shape: Float, left: Boolean): Spot {
        val room = height - top - bottom
        if (width > height * 0.95f) { val w = Body.fit(width * 0.43f, room * 0.96f, shape); val apart = minOf(width * 0.23f, w / 2f + 34f * dp); return Spot(width / 2f + (if (left) -apart else apart), top + room * (if (left) 0.485f else 0.515f), w, if (left) -0.045f else 0.04f) }
        val w = Body.fit(width * 0.90f, room * 0.525f, shape); val h = w / shape; val edge = width * 0.045f
        val x = if (left) edge + w / 2f else width - edge - w / 2f; return Spot(x, if (left) top + h / 2f + max(0f, room * 0.25f - h / 2f) * 0.8f else height - bottom - h / 2f - max(0f, room * 0.25f - h / 2f) * 0.8f, w, if (left) -0.060f else 0.045f)
    }

    private fun body(side: Side) = sides.getOrNull(side.ordinal)?.let { bodies[it] }

    /** 손가락이 닿았다. [nx], [ny]는 사진 가운데에서 닿은 쪽(-1~1). 이미 한 장을 잡고 있으면 둘째 손가락은 받지 않는다(거짓). */
    fun press(side: Side, nx: Float, ny: Float): Boolean {
        if (held != null) return false; val b = body(side) ?: return false; held = side; b.layer = 30f; b.z.goal = 34f * dp; b.tiltX.goal = -nx * 15f * dp; b.tiltY.goal = -ny * 15f * dp; fromX = b.x.goal; fromY = b.y.goal; return true
    }

    fun drag(dx: Float, dy: Float) {
        val side = held ?: return; val b = body(side) ?: return; if (looking) return
        tossing = true; b.x.stiff = 900f; b.y.stiff = 900f; b.x.goal = fromX + dx; b.y.goal = fromY + dy; b.z.goal = 62f * dp; b.turn.goal = (b.x.goal - width / 2f) / width * 0.28f; b.tiltX.goal = 0f; b.tiltY.goal = 0f
        val other = body(other(side)); val out = hypot(dx, dy) > reach(); leaving = if (out) side else null
        other?.z?.goal = if (out) 46f * dp else 0f; other?.let { glowX = it.x.now; glowY = it.y.now }; glow.goal = if (out) 0.8f else 0f
    }

    /** 이만큼 끌면 밀어낸 것으로 친다. */
    private fun reach() = (if (width > height) height else width) * 0.34f

    /** 길게 눌러 크게 본다. */
    fun look() { val b = held?.let(::body) ?: return; if (tossing) return; looking = true; enlarge(b); b.tiltX.goal = 0f; b.tiltY.goal = 0f; b.layer = 40f }

    private fun enlarge(b: Body) = b.go(width / 2f, height / 2f, Body.fit(width * 0.96f, height * 0.86f, b.shape), 0f, 90f * dp)

    fun release(vx: Float, vy: Float, cancelled: Boolean = false): Let {
        val side = held ?: return Let.Back; val b = body(side) ?: return Let.Back; held = null; leaving = null; b.tiltX.goal = 0f; b.tiltY.goal = 0f
        val wasTossing = tossing; val wasLooking = looking; tossing = false; looking = false
        if (!cancelled && !wasLooking) {
            if (!wasTossing) return Let.Pick(side)
            val flung = hypot(vx, vy) > 1100f * dp && hypot(b.x.goal - fromX, b.y.goal - fromY) > reach() * 0.35f
            if (flung || hypot(b.x.goal - fromX, b.y.goal - fromY) > reach()) { b.x.speed = vx; b.y.speed = vy; return Let.Pick(other(side)) }
        }
        glow.goal = 0f; body(other(side))?.z?.goal = 0f; arrange(); return Let.Back
    }

    private fun other(s: Side) = if (s == Side.LEFT) Side.RIGHT else Side.LEFT

    override fun step(seconds: Float) {
        var left = seconds.coerceAtMost(0.05f); time += left
        while (left > 0f) { val dt = minOf(left, 1f / 240f); for (b in bodies.values) b.step(dt, dp); glow.step(dt); left -= dt }
        bodies.entries.removeAll { (_, b) -> b.layer == -1f && b.fade.now < 0.02f }
    }

    /** 그림을 읽어야 할 사진. 큰 것이 먼저다. */
    fun wanted(): List<Int> { val s = bracket ?: return emptyList(); return sides + s.pool.drop(2 * s.matchIndex + 2).take(4) + s.winners.takeLast(3) }

    /** 아직 대진에 남은 사진. 진 사진의 그림은 놓아주어도 된다. */
    fun alive(): Set<Int> { val s = bracket ?: return emptySet(); return s.pool.drop(2 * s.matchIndex).toSet() + s.winners }

    /** 손이 닿는 네모. 왼쪽·위·폭·키 */
    fun touch(side: Side): FloatArray? { val b = body(side) ?: return null; val p = spot(b.shape, side == Side.LEFT); val h = p.wide / b.shape; return floatArrayOf(p.x - p.wide / 2f, p.y - h / 2f, p.wide, h) }

    override fun frame(night: Float, wind: Float): Frame {
        val s = bracket; val hidden = if (s == null) emptySet() else (s.pool.drop(2 * s.matchIndex + 2).drop(5) + s.winners.dropLast(5)).filter { bodies[it]?.calm(dp) == true }.toSet()
        val sheets = bodies.entries.filter { it.key !in hidden && it.value.placed }.sortedBy { it.value.layer }.map { it.value.sheet(time, dp) }
        return Frame(width, height, dp, sheets, 0f, night, wind, glowX, glowY, width * 0.55f, glow.now.coerceIn(0f, 1f))
    }
}
