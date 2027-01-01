package com.bebecup.app.ui.blanket

/**
 * 그리는 쪽이 밀리는지 잰다. 바람처럼 일부러 띄엄띄엄 그리는 때와 화면 쪽이 늦은 때는 세지 않고,
 * 그리는 동안 이미 다음 모습이 와 있어 쉬지 않고 이어 그린 장만 센다.
 */
class Pace {
    private var last = 0L; private var behind = false; private var spent = 0L; private var count = 0

    /**
     * 한 장을 다 그렸다.
     * @param now 지금 시각(밀리초)
     * @param waiting 그리는 동안 다음 모습이 와서 기다리고 있다.
     * @param upload 사진을 올리느라 오래 걸린 장이라 세지 않는다.
     * @return 성기게 그려야 할 만큼 느리다.
     */
    fun drew(now: Long, waiting: Boolean, upload: Boolean): Boolean {
        if (behind && !upload) { spent += now - last; count++ }
        last = now; behind = waiting
        if (count < ENOUGH) return false
        val mean = spent / count.toFloat(); spent = 0L; count = 0; return mean > SLOW
    }

    private companion object { const val ENOUGH = 60; const val SLOW = 25f }
}
