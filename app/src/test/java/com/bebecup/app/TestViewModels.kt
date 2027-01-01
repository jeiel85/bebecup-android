package com.bebecup.app

import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf

/**
 * 시험이 쓰는 뷰모델을 만들고, 시험이 끝나면 닫은 뒤 메인 스레드에 남은 일을 마저 돌린다.
 *
 * 닫지 않은 뷰모델은 시험이 끝난 뒤에도 DB의 변화를 받아 화면 상태를 바꾼다. 그 소식을 나를 일이 메인 스레드에 예약된 채로
 * Robolectric이 줄을 비우면, Compose(`AndroidUiDispatcher`)는 이미 예약했다고 여겨 다시는 나르지 않는다.
 * 그러면 같은 프로세스의 다음 시험이 `AppNotIdleException`으로 멈춘다(느린 CI에서 가끔).
 * 화면이 먼저 닫혀야 하니 compose 규칙보다 바깥에 둔다(`order`가 더 작게).
 */
class TestViewModels : ExternalResource() {
    private val store = ViewModelStore()
    private var made = 0

    fun open(handle: SavedStateHandle = SavedStateHandle()): BabyCupViewModel =
        BabyCupViewModel(ApplicationProvider.getApplicationContext(), handle).also { store.put("${made++}", it) }

    override fun after() {
        store.clear()
        shadowOf(Looper.getMainLooper()).idle()
    }
}

/**
 * Room은 자기 스레드에서 답하고 뷰모델은 그 답을 메인 스레드에서 받는다. 시험도 메인 스레드에서 도니 기다리는 동안 그 줄을 직접 돌려야 한다.
 * `ComposeTestRule.waitUntil`은 돌리지 않아서, 답이 조금만 늦으면 시간만 보내고 실패한다.
 */
fun waitOnRoom(seconds: Int = 30, condition: () -> Boolean) {
    repeat(seconds * 100) {
        shadowOf(Looper.getMainLooper()).idle()
        if (condition()) return
        Thread.sleep(10)
    }
    throw AssertionError("${seconds}초를 기다려도 조건이 맞지 않음")
}
