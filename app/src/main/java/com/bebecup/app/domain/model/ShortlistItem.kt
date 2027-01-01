package com.bebecup.app.domain.model

import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.ai.PhotoAnalysisEntity
import org.json.JSONArray

/** A photo paired with its cached analysis, for the AI shortlist UI. */
data class ShortlistItem(
    val photo: BabyPhoto,
    val analysis: PhotoAnalysisEntity
) {
    val overallScore: Float get() = analysis.overallScore
    val grade: PhotoQualityGrade get() = PhotoQualityGrade.fromScore(analysis.overallScore)
    val aiReason: String? get() = analysis.aiReasonKo
    val positiveReasons: List<String> get() = parseReasons(analysis.positiveReasonsJson)
    val rejectReasons: List<String> get() = parseReasons(analysis.rejectReasonsJson)

    /** 후보 쪽지에 적는 까닭, 많아야 둘. 얼굴이 없는 사진에 "얼굴이 선명해요"라고 적지 않는다. */
    val why: List<String>
        get() = if (!analysis.faceDetected) listOf("얼굴을 찾지 못했어요")
        else positiveReasons.ifEmpty { listOfNotNull(aiReason?.takeIf { it.isNotBlank() }) }.ifEmpty { rejectReasons }.take(2)

    private fun parseReasons(json: String): List<String> = try {
        val arr = JSONArray(json)
        List(arr.length()) { arr.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }
}
