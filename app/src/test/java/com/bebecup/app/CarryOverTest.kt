package com.bebecup.app

import android.content.ContentValues
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bebecup.app.data.ALL_MIGRATIONS
import com.bebecup.app.data.AppDatabase
import com.bebecup.app.ui.theme.ThemeMode
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 0.13.0을 쓰던 기기에 1.0.0을 덮어 설치했을 때: 사진 목록·보관함·월드컵 기록·인화함·아이·설정이 그대로 이어진다.
 * 자료 파일은 0.13.0이 내보낸 스키마(schemas/7.json)의 글귀로 직접 만든다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CarryOverTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val name = "carry_over_from_0_13_0"

    @Before
    fun setUp() { context.deleteDatabase(name) }

    @After
    fun tearDown() { context.deleteDatabase(name); context.getSharedPreferences("bebecup_prefs", Context.MODE_PRIVATE).edit().clear().commit() }

    private fun leaveOldDatabase() {
        val schema = JSONObject(File("schemas/com.bebecup.app.data.AppDatabase/7.json").readText()).getJSONObject("database"); assertEquals(7, schema.getInt("version"))
        val db = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)
        val tables = schema.getJSONArray("entities")
        for (i in 0 until tables.length()) {
            val t = tables.getJSONObject(i); fun run(sql: String) = db.execSQL(sql.replace("\${TABLE_NAME}", t.getString("tableName")))
            run(t.getString("createSql")); t.optJSONArray("indices")?.let { ix -> for (k in 0 until ix.length()) run(ix.getJSONObject(k).getString("createSql")) }
        }
        schema.getJSONArray("setupQueries").let { q -> for (i in 0 until q.length()) db.execSQL(q.getString(i)) }
        fun put(table: String, vararg values: Pair<String, Any?>) = db.insertOrThrow(table, null, ContentValues().apply { for ((k, v) in values) when (v) { null -> putNull(k); is Int -> put(k, v); is Long -> put(k, v); else -> put(k, v.toString()) } })
        fun photo(id: Int, best: Long, wins: Int, cart: Int, qty: Int, size: String, face: Int) = put("baby_photos", "id" to id, "uriString" to "content://media/external/images/media/$id", "title" to "IMG_$id.jpg", "description" to "", "takenDate" to "2026-10-1$id", "isSelectedAsBest" to if (best > 0) 1 else 0, "bestSelectedTimestamp" to best, "winsCount" to wins, "matchesCount" to wins + 1, "isInPrintCart" to cart, "printQuantity" to qty, "printSize" to size, "faceIdVersion" to face)
        photo(1, 0, 0, 0, 1, "4x6", 0); photo(2, 100, 2, 1, 3, "5x7", 1); photo(3, 200, 0, 0, 1, "4x6", 1); photo(4, 300, 1, 1, 1, "8x10", 1)
        put("tournament_records", "id" to 1, "winnerPhotoId" to 2, "winnerTitle" to "IMG_2.jpg", "winnerUriString" to "content://media/external/images/media/2", "timestamp" to 1_000L, "totalParticipants" to 4, "tournamentTitle" to "가족 이상형 월드컵", "monthKey" to null, "childId" to null)
        put("tournament_records", "id" to 2, "winnerPhotoId" to 4, "winnerTitle" to "IMG_4.jpg", "winnerUriString" to "content://media/external/images/media/4", "timestamp" to 2_000L, "totalParticipants" to 3, "tournamentTitle" to "10월의 하린 사진", "monthKey" to "2026-10", "childId" to 1L)
        put("children", "id" to 1L, "name" to "하린", "birthDate" to "2026-02-03", "createdAtMillis" to 10L); put("children", "id" to 2L, "name" to "도윤", "birthDate" to "", "createdAtMillis" to 20L)
        db.version = 7; db.close()
    }

    @Test
    fun `photos, kept box, prints, cups and children open as they were`() = runBlocking {
        leaveOldDatabase()
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(*ALL_MIGRATIONS).allowMainThreadQueries().build()
        try {
            val dao = db.babyPhotoDao()
            assertEquals(listOf(4, 3, 2), dao.getBestPhotos().first().map { it.id })
            assertEquals(mapOf(2 to (3 to "5x7"), 4 to (1 to "8x10")), dao.getPrintCartPhotos().first().associate { it.id to (it.printQuantity to it.printSize) })
            assertEquals(2, dao.getPhotoById(2)!!.winsCount); assertEquals("content://media/external/images/media/1", dao.getPhotoById(1)!!.uriString)
            val cups = dao.getAllTournaments().first().associateBy { it.id }
            assertEquals("2026-10" to 1L, cups.getValue(2).monthKey to cups.getValue(2).childId); assertEquals(4, cups.getValue(1).totalParticipants)
            assertEquals(listOf("하린" to "2026-02-03", "도윤" to ""), db.childrenDao().getChildren().map { it.name to it.birthDate })
        } finally { db.close() }
    }

    @Test
    fun `settings are read from the old keys and the first screens do not come back`() {
        context.getSharedPreferences("bebecup_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("onboarding_seen", true).putBoolean("nudge_enabled", true).putLong("last_reviewed_at", 1_700_000_000_000L).putInt("ai_scan_range_days_v2", 30)
            .putBoolean("ai_sleeping_mode", true).putBoolean("ai_similar_only", false).putBoolean("ai_exclude_blurry", false).putString("theme_mode", "dark").putBoolean("baby_profile_prompt_dismissed", true).putString("monthly_cup_skipped_month", "2026-11").commit()
        val vm = BabyCupViewModel(ApplicationProvider.getApplicationContext())
        assertEquals(UiScreen.Dashboard, vm.currentScreen); assertTrue(vm.nudgeEnabled); assertEquals(1_700_000_000_000L, vm.lastReviewedAtMillis); assertEquals(30, vm.aiScanRangeDays)
        assertTrue(vm.aiSleepingModeEnabled); assertFalse(vm.aiSimilarOnly); assertFalse(vm.aiExcludeBlurry); assertEquals(ThemeMode.DARK, vm.themeMode); assertTrue(vm.babyProfilePromptDismissed); assertEquals("2026-11", vm.monthlyCupSkippedMonth)
    }
}
