package com.bebecup.app.ui.blanket

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** 이불 위에 자리를 정해 둔 것 하나. 자리와 폭은 화소, [turn]은 도(°)이다. */
data class Thing(val key: String, val image: String, val x: Float, val y: Float, val wide: Float, val turn: Float = 0f, val layer: Int = 0, val prop: Boolean = false, val z: Float = 0f)

/** 사진과 소품을 늘어놓은 이불. 손으로 집어 움직일 수 있고, 놓으면 제자리로 돌아간다. */
class LooseScene : Scene {
    private var width = 0f; private var height = 0f; private var dp = 1f
    private val bodies = LinkedHashMap<String, Body>()
    private val ratios = HashMap<String, Float>()
    private var things = emptyList<Thing>()
    private var held: String? = null
    private var time = 0f
    private val glow = Spring(0f, 24f, 1f); private var glowX = 0f; private var glowY = 0f
    /** 목록과 함께 밀려 올라간 거리 */
    var scroll = 0f

    override val busy: Boolean get() = held != null || !glow.calm(0.01f) || bodies.values.any { !it.calm(dp) }

    /** [next]대로 놓는다. 처음 보는 것은 위에서 차례로 내려앉고, 이제 없는 것은 사라진다. */
    fun place(width: Float, height: Float, dp: Float, next: List<Thing>) {
        val resized = this.width != width || this.dp != dp; this.width = width; this.height = height; this.dp = dp; if (next == things && !resized) return
        things = next; var n = 0; val keys = next.mapTo(HashSet()) { it.key }
        for ((i, t) in next.withIndex()) {
            val turn = Math.toRadians(t.turn.toDouble()).toFloat(); val old = bodies[t.key]?.takeIf { it.image == t.image }
            val b = old ?: Body(t.image, t.key.hashCode(), t.prop).also { b -> bodies[t.key] = b; b.ratio = ratios[t.image] ?: 0f }; b.layer = t.layer + i * 0.001f
            if (old != null) { b.fade.goal = 1f; if (resized && b.calm(dp)) b.jump(t.x, t.y, t.wide, turn, t.z) else { if (abs(b.x.goal - t.x) + abs(b.y.goal - t.y) > 30f * dp) b.z.speed += 420f * dp; b.go(t.x, t.y, t.wide, turn, t.z) } }
            else { b.jump(t.x + 26f * dp * b.crooked, t.y - 46f * dp, t.wide * 1.10f, turn + 0.16f * b.crooked, 150f * dp); b.fade.jump(0f); b.after(0.05f + 0.085f * n++) { b.fade.goal = 1f; b.go(t.x, t.y, t.wide, turn, t.z) } }
        }
        for ((k, b) in bodies) if (k !in keys) b.fade.goal = 0f
    }

    /** [image]의 가로/세로. 아직 모르면 1. */
    fun shapeOf(image: String): Float = ratios[image] ?: 1f

    fun shape(image: String, ratio: Float) { ratios[image] = ratio; for (b in bodies.values) if (b.image == image) b.ratio = ratio }

    /** 볕을 [x], [y]에 모은다. */
    fun shine(x: Float, y: Float, strength: Float) { glowX = x; glowY = y; glow.goal = strength }

    fun hit(x: Float, y: Float): String? = bodies.entries.filter { (_, b) -> b.fade.goal > 0f }.sortedByDescending { it.value.layer }.firstOrNull { (_, b) ->
        val dx = x - b.x.now; val dy = y + scroll - b.y.now; val c = cos(b.turn.now); val s = sin(b.turn.now); abs(c * dx + s * dy) < b.wide.now / 2f && abs(c * dy - s * dx) < b.wide.now / b.shape / 2f
    }?.key

    fun press(key: String) { val b = bodies[key] ?: return; held = key; b.z.goal = 30f * dp }
    fun drag(dx: Float, dy: Float) { val t = things.firstOrNull { it.key == held } ?: return; val b = bodies[t.key] ?: return; b.x.stiff = 700f; b.y.stiff = 700f; b.x.goal = t.x + dx; b.y.goal = t.y + dy; b.z.goal = 56f * dp; b.turn.goal = Math.toRadians(t.turn.toDouble()).toFloat() + (dx / width) * 0.5f }
    fun release(vx: Float = 0f, vy: Float = 0f) {
        val t = things.firstOrNull { it.key == held }; held = null; val b = bodies[t?.key] ?: return; val far = hypot(b.x.now - t!!.x, b.y.now - t.y)
        b.x.stiff = 70f; b.y.stiff = 70f; b.go(t.x, t.y, t.wide, Math.toRadians(t.turn.toDouble()).toFloat(), t.z); if (far > 20f * dp) { b.x.speed = vx.coerceIn(-1800f * dp, 1800f * dp) * 0.5f; b.y.speed = vy.coerceIn(-1800f * dp, 1800f * dp) * 0.5f }
    }

    override fun step(seconds: Float) {
        var left = seconds.coerceAtMost(0.05f); time += left
        while (left > 0f) { val dt = minOf(left, 1f / 240f); for (b in bodies.values) b.step(dt, dp); glow.step(dt); left -= dt }
        bodies.entries.removeAll { (_, b) -> b.fade.goal == 0f && b.fade.now < 0.02f && b.calm(dp) }
    }

    override fun frame(night: Float, wind: Float): Frame {
        val sheets = bodies.entries.sortedBy { (k, b) -> if (k == held) 1e6f else b.layer }.map { it.value.sheet(time, dp, scroll) }.filter { it.y + it.halfH * 1.4f > 0f && it.y - it.halfH * 1.4f < height && it.fade > 0.01f }
        return Frame(width, height, dp, sheets, scroll, night, wind, glowX, glowY - scroll, width * 0.62f, glow.now.coerceIn(0f, 1f))
    }
}
