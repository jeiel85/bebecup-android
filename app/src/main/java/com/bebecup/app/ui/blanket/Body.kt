package com.bebecup.app.ui.blanket

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** 목표를 향해 가는 값 하나. */
class Spring(var now: Float, var stiff: Float = 150f, var damp: Float = 0.82f) {
    var goal = now
    var speed = 0f
    fun step(dt: Float) {
        speed += (stiff * (goal - now) - 2f * damp * sqrt(stiff) * speed) * dt
        now += speed * dt
    }
    fun jump(to: Float) { now = to; goal = to; speed = 0f }
    fun calm(unit: Float) = abs(goal - now) < unit && abs(speed) < unit * 6f
}

/**
 * 인화한 사진(또는 소품) 한 장의 몸. 자리·높이·각도·크기가 저마다 목표를 따라가고,
 * 빠르게 움직이면 종이가 휘었다가 멈추면서 잦아든다.
 * @param seed 놓이는 각도와 말린 귀퉁이를 정한다. 같은 사진은 늘 같은 버릇을 가진다.
 */
class Body(val image: String, seed: Int, val prop: Boolean = false) {
    private val luck = Random(seed * 7919 + 13)
    /** 가로를 세로로 나눈 값. 사진을 읽기 전에는 모른다. */
    var ratio = 0f
    val x = Spring(0f); val y = Spring(0f); val z = Spring(0f, 130f, 0.74f); val turn = Spring(0f, 120f, 0.8f); val wide = Spring(0f, 140f, 0.9f)
    val tiltX = Spring(0f, 260f, 0.55f); val tiltY = Spring(0f, 260f, 0.55f); val bend = Spring(0f, 300f, 0.26f); val fade = Spring(1f, 90f, 1f)
    private var bendAt = 0f
    private val curlX = if (luck.nextFloat() < 0.62f) 1f else -1f
    private val curlY = if (luck.nextFloat() < 0.5f) 1f else -1f
    private val curlDp = 9f + luck.nextFloat() * 15f
    private val curlFrom = 0.25f + luck.nextFloat() * 0.3f
    /** 놓일 때 삐뚤어지는 정도(-1~1) */
    val crooked = luck.nextFloat() * 2f - 1f
    var placed = false
    var layer = 0f
    /** 이만큼 지난 뒤에 [later]를 한다. */
    private var wait = 0f
    private var later: (() -> Unit)? = null

    fun after(seconds: Float, act: () -> Unit) { if (seconds <= 0f) { later = null; act() } else { wait = seconds; later = act } }

    fun go(x: Float, y: Float, wide: Float, turn: Float, z: Float = 0f) { this.x.goal = x; this.y.goal = y; this.wide.goal = wide; this.turn.goal = turn; this.z.goal = z }
    fun jump(x: Float, y: Float, wide: Float, turn: Float, z: Float = 0f) { this.x.jump(x); this.y.jump(y); this.wide.jump(wide); this.turn.jump(turn); this.z.jump(z); placed = true }

    fun step(dt: Float, dp: Float) {
        later?.let { act -> wait -= dt; if (wait <= 0f) { later = null; act() } }
        x.step(dt); y.step(dt); z.step(dt); turn.step(dt); wide.step(dt); tiltX.step(dt); tiltY.step(dt); fade.step(dt)
        if (z.now < 0f) { if (z.speed < -60f * dp) bend.speed += min(-z.speed * 0.9f, 420f * dp); z.now = 0f; z.speed = 0f }      // 내려앉으며 낭창거린다
        val pace = hypot(x.speed, y.speed) / dp
        if (pace > 40f) bendAt = atan2(y.speed, x.speed) - turn.now
        bend.goal = (min(pace, 2200f) * 0.016f + min(z.now / dp, 120f) * 0.10f) * dp
        bend.step(dt)
    }

    fun calm(dp: Float) = later == null && x.calm(dp * 0.3f) && y.calm(dp * 0.3f) && z.calm(dp * 0.3f) && turn.calm(0.002f) && wide.calm(dp * 0.3f) && tiltX.calm(dp * 0.3f) && tiltY.calm(dp * 0.3f) && bend.calm(dp * 0.3f) && fade.calm(0.01f)

    val shape: Float get() = if (ratio > 0f) ratio.coerceIn(0.56f, 1.78f) else 0.75f
    fun sheet(time: Float, dp: Float, scroll: Float = 0f): Sheet {
        val hw = wide.now / 2f; val border = if (prop) 0f else border(wide.now, shape); val hh = (hw - border) / shape + border; val up = (z.now / (40f * dp)).coerceIn(0f, 1f)
        return Sheet(
            image, prop, x.now, y.now - scroll, z.now, turn.now, hw, hh, border, bendAt, bend.now, if (up > 0f) up * 1.6f * dp * sin(time * 2.3f + crooked * 9f) else 0f, tiltX.now, tiltY.now,
            curlX, curlY, curlFrom, if (prop) 0f else curlDp * dp * (wide.now / (220f * dp)).coerceIn(0.2f, 1.2f) * (1f - 0.55f * up), fade.now.coerceIn(0f, 1f), if (prop) wide.now * 0.10f else 0f,
        )
    }

    companion object {
        /** 흰 테두리. 짧은 변의 얼마쯤이다. */
        fun border(wide: Float, shape: Float) = min(wide, wide / shape) * 0.038f
        /** 흰 테두리까지 쳐서 이 네모에 드는 가장 큰 폭 */
        fun fit(boxW: Float, boxH: Float, shape: Float): Float = min(boxW, boxH * shape * (if (shape < 1f) 1.02f else 0.985f))
    }
}
