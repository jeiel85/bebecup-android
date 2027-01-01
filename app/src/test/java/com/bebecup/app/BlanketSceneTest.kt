package com.bebecup.app

import com.bebecup.app.domain.tournament.TournamentEngine
import com.bebecup.app.ui.blanket.DuelScene
import com.bebecup.app.ui.blanket.Frame
import com.bebecup.app.ui.blanket.Let
import com.bebecup.app.ui.blanket.LooseScene
import com.bebecup.app.ui.blanket.Pace
import com.bebecup.app.ui.blanket.Scene
import com.bebecup.app.ui.blanket.Side
import com.bebecup.app.ui.blanket.Thing
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 이불 위 장면의 셈: 사진이 어디에 놓이고, 손짓이 무엇이 되고, 언제 멈추는지 */
class BlanketSceneTest {
    private val w = 1080f; private val h = 2400f; private val dp = 2.75f
    private fun Scene.settle(seconds: Float = 4f) { var t = 0f; while (t < seconds) { step(1f / 60f); t += 1f / 60f } }
    private fun Frame.at(image: String) = sheets.first { it.image == image }

    private fun duel(size: Int = 8, width: Float = w, height: Float = h): Pair<DuelScene, TournamentEngine<Int>> {
        val engine = TournamentEngine((1..size).toList()); val scene = DuelScene(); scene.resize(width, height, dp, 260f, 300f)
        scene.show(engine.snapshot()!!) { "$it" }; (1..size).forEach { scene.shape(it, if (it % 2 == 0) 0.75f else 1.5f) }; scene.settle(); return scene to engine
    }

    @Test
    fun `the two photos lie inside the screen and everything comes to rest`() {
        for ((width, height) in listOf(w to h, 2560f to 1600f, 1600f to 2560f, 720f to 1280f)) {
            val (scene, _) = duel(width = width, height = height); assertFalse("$width x $height", scene.busy)
            for (id in 1..2) { val s = scene.frame(0f, 0f).at("$id"); assertTrue("$id 가로", s.x - s.halfW > -width * 0.02f && s.x + s.halfW < width * 1.02f); assertTrue("$id 세로", s.y - s.halfH > 200f && s.y + s.halfH < height - 200f); assertEquals(1f, s.fade, 0.01f) }
        }
    }

    @Test
    fun `a tap picks the photo, pushing one away picks the other, a small nudge picks nothing`() {
        val (scene, _) = duel(); scene.press(Side.LEFT, 0f, 0f); assertEquals(Let.Pick(Side.LEFT), scene.release(0f, 0f))
        scene.press(Side.LEFT, 0f, 0f); scene.drag(-w * 0.5f, 20f); assertEquals(Side.LEFT, scene.leaving); assertEquals(Let.Pick(Side.RIGHT), scene.release(-200f, 0f))
        scene.press(Side.RIGHT, 0f, 0f); scene.drag(w * 0.08f, 10f); assertEquals(null, scene.leaving); assertEquals(Let.Back, scene.release(0f, 0f))
        scene.press(Side.RIGHT, 0f, 0f); scene.drag(w * 0.16f, 0f); assertEquals("휙 던지면 밀어낸 것이다", Let.Pick(Side.LEFT), scene.release(5_000f, 0f))
    }

    @Test
    fun `looking closely or losing the touch never votes`() {
        val (scene, _) = duel(); val before = scene.frame(0f, 0f).at("1").halfW; scene.press(Side.LEFT, 0f, 0f); scene.look(); scene.settle(); assertTrue(scene.frame(0f, 0f).at("1").halfW > before); assertEquals(Let.Back, scene.release(0f, 0f))
        scene.press(Side.LEFT, 0f, 0f); scene.drag(-w * 0.6f, 0f); assertEquals(Let.Back, scene.release(-3_000f, 0f, cancelled = true)); scene.settle(); assertEquals(before, scene.frame(0f, 0f).at("1").halfW, 2f)
    }

    @Test
    fun `the loser leaves the quilt, the winner waits small, and the next two come in`() {
        val (scene, engine) = duel(); engine.currentMatch!!.let { engine.vote(it, it.left) }; scene.show(engine.snapshot()!!) { "$it" }; scene.settle(6f)
        val f = scene.frame(0f, 0f); assertTrue("진 사진은 사라진다", f.sheets.none { it.image == "2" }); assertTrue("이긴 사진은 작게 남는다", f.at("1").halfW < w * 0.12f); assertTrue(f.at("3").halfW > w * 0.25f); assertTrue(f.at("4").halfW > w * 0.25f); assertFalse(scene.busy)
        assertEquals(listOf(3, 4), scene.wanted().take(2)); assertNotNull(scene.touch(Side.LEFT))
    }

    @Test
    fun `a whole cup of sixteen never leaves a photo without a place`() {
        val (scene, engine) = duel(16)
        var rounds = 0
        while (true) { val m = engine.currentMatch ?: break; engine.vote(m, m.right); rounds++; val next = engine.snapshot() ?: break; scene.show(next) { "$it" }; repeat(20) { scene.step(1f / 60f) }; for (s in scene.frame(1f, 0f).sheets) assertTrue("${s.image}: ${s.x}, ${s.y}, ${s.halfW}", s.x.isFinite() && s.y.isFinite() && s.halfW.isFinite() && s.halfW > 0f) }
        assertEquals(15, rounds)
    }

    @Test
    fun `a second finger on the other photo changes nothing`() {
        val (scene, _) = duel(); assertTrue(scene.press(Side.LEFT, 0f, 0f)); assertFalse(scene.press(Side.RIGHT, 0f, 0f)); assertEquals(Let.Pick(Side.LEFT), scene.release(0f, 0f)); assertTrue(scene.press(Side.RIGHT, 0f, 0f))
    }

    @Test
    fun `a photo being looked at stays up while the others find their shape`() {
        val (scene, _) = duel(); scene.press(Side.LEFT, 0f, 0f); scene.look(); scene.settle(); val up = scene.frame(0f, 0f).at("1"); scene.shape(5, 0.6f); scene.settle()
        val still = scene.frame(0f, 0f).at("1"); assertEquals(up.halfW, still.halfW, 1f); assertEquals(up.x, still.x, 1f); assertEquals(Let.Back, scene.release(0f, 0f))
    }

    @Test
    fun `only photos still in the cup stay alive`() { val (scene, engine) = duel(); assertEquals((1..8).toSet(), scene.alive()); engine.vote(engine.currentMatch!!, 1); scene.show(engine.snapshot()!!) { "$it" }; assertEquals((1..8).toSet() - 2, scene.alive()) }

    /** [every]밀리초마다 한 장씩, 그리는 동안 다음 장이 [waiting]인 채로 이어 그린다. */
    private fun Pace.run(every: Long, waiting: Boolean, upload: Boolean = false) = (1..400).any { drew(it * every, waiting, upload) }

    @Test
    fun `only a stage that cannot keep up is drawn coarser`() {
        assertFalse("바람은 일부러 띄엄띄엄 그린다", Pace().run(50, waiting = false)); assertFalse("60장을 따라간다", Pace().run(16, waiting = true)); assertFalse("사진을 올리는 동안", Pace().run(40, waiting = true, upload = true)); assertTrue("밀린다", Pace().run(34, waiting = true))
    }

    private fun loose(): LooseScene = LooseScene().apply { place(w, h, dp, listOf(Thing("a", "a", 300f, 600f, 400f, 5f, 0), Thing("b", "b", 700f, 700f, 400f, -5f, 1))); shape("a", 1f); shape("b", 1f); settle() }

    @Test
    fun `things land where they belong and go back after being dragged`() {
        val scene = loose(); assertFalse(scene.busy); assertEquals("b", scene.hit(600f, 680f)); assertEquals("a", scene.hit(200f, 560f)); assertEquals(null, scene.hit(1000f, 2000f))
        scene.press("a"); scene.drag(400f, 300f); scene.settle(1f); assertTrue(abs(scene.frame(0f, 0f).at("a").x - 700f) < 20f); scene.release(900f, 0f); scene.settle(6f); assertEquals(300f, scene.frame(0f, 0f).at("a").x, 3f); assertFalse(scene.busy)
    }

    @Test
    fun `scrolling moves the things with the quilt and the finger still finds them`() {
        val scene = loose(); scene.scroll = 250f; assertEquals(350f, scene.frame(0f, 0f).at("a").y, 3f); assertEquals("a", scene.hit(200f, 310f)); scene.scroll = 2_000f; assertTrue(scene.frame(0f, 0f).sheets.isEmpty())
    }

    @Test
    fun `what is no longer there fades away`() { val scene = loose(); scene.place(w, h, dp, listOf(Thing("b", "b", 540f, 700f, 500f, 0f, 1))); scene.settle(); assertEquals(listOf("b"), scene.frame(0f, 0f).sheets.map { it.image }); assertEquals(250f, scene.frame(0f, 0f).at("b").halfW, 2f) }
}
