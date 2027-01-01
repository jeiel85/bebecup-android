package com.bebecup.app

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.bebecup.app.data.AppDatabase
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.TournamentRecord
import com.bebecup.app.data.ai.PhotoAnalysisEntity
import com.bebecup.app.data.children.ChildEntity
import com.bebecup.app.domain.model.ShortlistItem
import com.bebecup.app.ui.theme.Gauze
import com.bebecup.app.ui.theme.MyApplicationTheme
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 그림이 있는 사진으로 모든 화면을 낮과 밤에 한 번씩 그려 본다. 사진은 누가 봐도 그림인 삽화다(src/test/resources/baby).
 * -Proborazzi.test.record=true로 돌리면 build/outputs/roborazzi/gallery_*.png가 남는다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalRoborazziApi::class)
@Config(qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi-keyshidden-nonav", sdk = [34]) // 1080x2340, 스토어 스크린샷의 크기
class ScreenGalleryTest {
    @get:Rule(order = 0) val models = TestViewModels()
    @get:Rule(order = 1) val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private lateinit var viewModel: BabyCupViewModel

    @Before
    fun setUp() {
        context.getSharedPreferences("bebecup_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private val pale = mutableListOf<String>()

    /** 화면을 다 돈 뒤에 모자란 글을 한꺼번에 알린다. */
    @After
    fun inkIsReadable() = assertEquals("바탕과 대비가 모자란 글", emptyList<String>(), pale)

    @After
    fun tearDown() { Thread { AppDatabase.getDatabase(context).clearAllTables() }.apply { start(); join() } }

    private fun photos(): List<Int> = runBlocking {
        val dao = AppDatabase.getDatabase(context).babyPhotoDao()
        val ids = (1..12).map { i ->
            val file = File(context.cacheDir, "baby$i.jpg"); javaClass.getResourceAsStream("/baby/baby%02d.jpg".format(i))!!.use { s -> file.outputStream().use(s::copyTo) }
            dao.insertPhoto(BabyPhoto(uriString = "file:///" + file.path.replace('\\', '/').trimStart('/'), title = "사진 $i", description = "", takenDate = "2026-%02d-1%d".format(12 - i % 4, i % 9))).toInt()
        }
        dao.markBest(ids, 1_000L); ids
    }

    private fun shot(name: String) {
        repeat(6) { Thread.sleep(120); compose.mainClock.advanceTimeBy(400); compose.waitForIdle() }
        // 크게 보기는 따로 된 창이라 화면 전체를 찍는다.
        val file = "build/outputs/roborazzi/gallery_$name.png"; if (name.startsWith("peek")) captureScreenRoboImage(filePath = file) else compose.onRoot().captureRoboImage(filePath = file)
        // 낮의 글은 이불의 그늘에서도 읽혀야 한다. 펠트 단추 위의 크림색 글만 뺀다(단추 색을 지키느라 4.1~4.3이다).
        if (!name.startsWith("peek")) {
            val read = compose.readInk(); check(read.isNotEmpty()) { "$name 화면에서 글을 하나도 재지 못함" }
            if (System.getProperty("roborazzi.test.record") == "true") File("build/outputs/roborazzi/ink.tsv").appendText(read.joinToString("") { "$name\t${it.text.replace("\n", " ")}\t${it.sp}\t${it.weight}\t%08X\t${it.large}\t%.2f\t%.2f\t%.2f\n".format(it.ink.toArgb(), it.usual, it.shade, it.seen) })
            if (!name.endsWith("night")) pale += read.filter { it.ink != Gauze && !it.readable }.map { "$name: $it" }
        }
    }

    private fun start(dark: Boolean, kept: Boolean = true) {
        // 사진을 먼저 담아 두고 앱을 켠다(켜는 도중에 담으면 첫 시험에서 목록이 늦게 온다).
        if (kept) { photos(); runBlocking { AppDatabase.getDatabase(context).childrenDao().insertChild(ChildEntity(name = "하린", birthDate = "2026-02-03", createdAtMillis = 1L)) } }
        viewModel = models.open(); if (kept) viewModel.completeOnboarding()
        compose.setContent { MyApplicationTheme(dark) { MainContentScreen(viewModel) } }
        if (kept) waitOnRoom { viewModel.childrenLoaded && viewModel.children.isNotEmpty() && viewModel.bestPhotos.value.size == 12 }
    }

    private fun go(screen: UiScreen) { compose.runOnIdle { viewModel.navigateTo(screen) } }
    private fun tap(tag: String) { compose.onNodeWithTag(tag).performClick() }

    private fun duel(dark: Boolean) {
        val n = if (dark) "night" else "day"; start(dark)
        compose.runOnIdle { viewModel.startWorldCup(8, null, null) }; shot("duel_$n")
        repeat(3) { compose.runOnIdle { viewModel.currentMatch?.let { viewModel.vote(it, it.left) } }; compose.waitForIdle() }; shot("duel_later_$n")
        compose.onNodeWithTag("vote_left_candidate").assertExists(); check(viewModel.currentScreen is UiScreen.WorldCupPlay)
        repeat(4) { compose.runOnIdle { viewModel.currentMatch?.let { viewModel.vote(it, it.left) } }; compose.waitForIdle() }
        waitOnRoom { viewModel.currentScreen is UiScreen.WorldCupWinner }; shot("winner_$n")
    }

    /** 사진이 쌓인 집의 홈·보관함·월드컵 설정·인화함·기록 */
    private fun tour(dark: Boolean) {
        val n = if (dark) "night" else "day"; start(dark); val kept = viewModel.bestPhotos.value
        runBlocking {
            val dao = AppDatabase.getDatabase(context).babyPhotoDao(); kept.take(3).forEach { dao.setInPrintCart(it.id, true) }
            listOf(Triple(kept[1], null, 8), Triple(kept[4], "2026-10", 4), Triple(kept[6], "2026-09", 8)).forEachIndexed { i, (p, month, size) -> dao.insertTournament(TournamentRecord(winnerPhotoId = p.id, winnerTitle = "", winnerUriString = p.uriString, timestamp = 1_790_000_000_000L + i * 3_000_000_000L, totalParticipants = size, tournamentTitle = "", monthKey = month)) }
        }
        waitOnRoom { viewModel.tournaments.value.size == 3 && viewModel.printCartPhotos.value.size == 3 }
        shot("home_$n"); go(UiScreen.BestBox); shot("box_$n"); tap("peek_${kept[0].id}"); shot("peek_$n"); compose.runOnIdle { viewModel.navigateHome() }
        go(UiScreen.WorldCupSetup); shot("setup_$n"); go(UiScreen.PrintCart); shot("print_$n"); go(UiScreen.TournamentHistoryList); shot("history_$n")
    }

    /** 맡기기·추천 결과·아이들·설정 */
    private fun desk(dark: Boolean) {
        val n = if (dark) "night" else "day"; start(dark); val kept = viewModel.bestPhotos.value
        go(UiScreen.AiScanSetup); shot("ask_$n"); go(UiScreen.AiScanProgress); shot("progress_$n")
        compose.runOnIdle {
            viewModel.showCurationResult(kept.take(6).mapIndexed { i, p ->
                ShortlistItem(p, PhotoAnalysisEntity(photoId = p.id, analysisVersion = PhotoAnalysisEntity.CURRENT_ANALYSIS_VERSION, blurScore = 0.9f, faceDetected = true, faceCount = 1, faceCenterScore = 0.9f, eyeOpenScore = 0.9f, expressionScore = 0.9f, exposureScore = 0.9f, compositionScore = 0.9f, duplicatePenalty = 0f, overallScore = 94f - i * 5, qualityGrade = "A", rejectReasonsJson = "[]", positiveReasonsJson = "[\"얼굴이 선명하게 보여요\",\"눈을 또렷하게 뜨고 있어요\"]", analyzedAtMillis = 1L))
            }, lookedAt = 48)
            viewModel.toggleShortlistApproval(kept[1].id)
        }
        shot("result_$n"); go(UiScreen.Children); shot("children_$n"); go(UiScreen.Settings); shot("settings_$n")
    }

    /** 처음 켠 집: 처음 화면 네 쪽과 빈 화면들 */
    private fun first(dark: Boolean) {
        val n = if (dark) "night" else "day"; start(dark, kept = false)
        for (i in 1..3) { shot("first${i}_$n"); tap("onboarding_next_button") }; shot("first4_$n"); tap("onboarding_start_without_nudge_button"); shot("home_empty_$n")
        go(UiScreen.BestBox); shot("box_empty_$n"); go(UiScreen.PrintCart); shot("print_empty_$n")
    }

    @Test fun `duel by day`() = duel(false)
    @Test fun `duel by night`() = duel(true)
    @Test fun `tour by day`() = tour(false)
    @Test fun `tour by night`() = tour(true)
    @Test fun `desk by day`() = desk(false)
    @Test fun `desk by night`() = desk(true)
    @Test fun `first by day`() = first(false)

    /** 화면 크기가 달라도 사진과 글이 겹치거나 잘리지 않는지 본다. */
    private fun sizes(n: String) {
        start(false, kept = false); shot("first1_$n"); repeat(3) { tap("onboarding_next_button") }; shot("first4_$n"); tap("onboarding_start_without_nudge_button"); photos(); waitOnRoom { viewModel.bestPhotos.value.size == 12 }
        shot("home_$n"); go(UiScreen.BestBox); shot("box_$n"); tap("peek_${viewModel.bestPhotos.value[0].id}"); shot("peek_$n"); compose.runOnIdle { viewModel.navigateHome() }; go(UiScreen.WorldCupSetup); shot("setup_$n")
        runBlocking { AppDatabase.getDatabase(context).babyPhotoDao().setInPrintCart(viewModel.bestPhotos.value[0].id, true) }; go(UiScreen.PrintCart); waitOnRoom { viewModel.printCartPhotos.value.size == 1 }; shot("print_$n"); go(UiScreen.Settings); shot("settings_$n")
        compose.runOnIdle { viewModel.startWorldCup(4, null, null) }; shot("duel_$n"); repeat(3) { compose.runOnIdle { viewModel.currentMatch?.let { viewModel.vote(it, it.left) } }; compose.waitForIdle() }; waitOnRoom { viewModel.currentScreen is UiScreen.WorldCupWinner }; shot("winner_$n")
    }

    @Test @Config(qualifiers = "w800dp-h1232dp-port-xhdpi") fun `on a tablet`() = sizes("tablet")
    @Test @Config(qualifiers = "w1280dp-h752dp-land-xhdpi") fun `on a tablet on its side`() = sizes("side")
    @Test @Config(qualifiers = "w320dp-h569dp-port-xhdpi", fontScale = 1.3f) fun `on a small phone with large text`() = sizes("small")
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi") fun `on a phone on its side`() = sizes("low")
}
