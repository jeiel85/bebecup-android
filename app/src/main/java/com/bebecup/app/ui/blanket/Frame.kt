package com.bebecup.app.ui.blanket

/**
 * 이불 위에 놓인 것 하나가 이 순간 놓인 모습. 자리와 길이는 모두 화면 화소이고 (0,0)은 왼쪽 위다.
 * 사진([prop]이 거짓)은 흰 테두리를 두른 휘는 종이, 소품은 투명한 그림 그대로 그린다.
 */
class Sheet(
    val image: String,
    val prop: Boolean,
    val x: Float,
    val y: Float,
    /** 이불에서 뜬 높이 */
    val z: Float,
    /** 도는 각(라디안) */
    val turn: Float,
    val halfW: Float,
    val halfH: Float,
    val border: Float,
    /** 휘는 쪽(라디안)과 휜 만큼, 물결 */
    val bendAt: Float = 0f,
    val bend: Float = 0f,
    val wave: Float = 0f,
    /** 손으로 누르거나 들 때 기우는 만큼(가장자리 높이) */
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    /** 말린 귀퉁이: 쪽(-1~1), 말리기 시작하는 몫, 높이 */
    val curlX: Float = 1f,
    val curlY: Float = 1f,
    val curlFrom: Float = 0.4f,
    val curl: Float = 0f,
    val fade: Float = 1f,
    /** 소품의 두께. 그림자 길이를 정한다. */
    val tall: Float = 0f,
)

/** 한 장을 그리는 데 드는 것 전부. 화면 쪽에서 만들어 그리는 쪽으로 넘긴다. */
class Frame(
    val width: Float,
    val height: Float,
    val dp: Float,
    val sheets: List<Sheet> = emptyList(),
    /** 이불이 위로 밀려 올라간 거리 */
    val scroll: Float = 0f,
    /** 0 낮, 1 밤 */
    val night: Float = 0f,
    val time: Float = 0f,
    val glowX: Float = 0f,
    val glowY: Float = 0f,
    val glowR: Float = 1f,
    val glow: Float = 0f,
)
