package com.bebecup.app

import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.ai.PhotoAnalysisEntity
import com.bebecup.app.domain.model.ShortlistItem
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShortlistItemTest {
    private fun item(face: Boolean, good: String = "[]", weak: String = "[]", reason: String? = null) = ShortlistItem(
        BabyPhoto(id = 1, uriString = "content://test/1", title = "", description = "", takenDate = ""),
        PhotoAnalysisEntity(
            photoId = 1, analysisVersion = PhotoAnalysisEntity.CURRENT_ANALYSIS_VERSION, blurScore = 0.9f, faceDetected = face, faceCount = if (face) 1 else 0,
            faceCenterScore = 0f, eyeOpenScore = 0f, expressionScore = 0f, exposureScore = 0.9f, compositionScore = 0.9f, duplicatePenalty = 0f, overallScore = 50f,
            qualityGrade = "D", rejectReasonsJson = weak, positiveReasonsJson = good, aiReasonKo = reason, analyzedAtMillis = 1L
        )
    )

    @Test
    fun `a photo without a face is never said to show a sharp face`() =
        assertEquals(listOf("얼굴을 찾지 못했어요"), item(face = false, good = """["얼굴이 선명하게 보여요"]""", reason = "선명하게 찍혔어요.").why)

    @Test
    fun `at most two reasons, the measured ones first`() {
        assertEquals(listOf("하나", "둘"), item(face = true, good = """["하나","둘","셋"]""", reason = "문장").why)
        assertEquals(listOf("문장"), item(face = true, weak = """["아쉬운 점"]""", reason = "문장").why)
        assertEquals(listOf("아쉬운 점"), item(face = true, weak = """["아쉬운 점"]""", reason = " ").why)
    }
}
