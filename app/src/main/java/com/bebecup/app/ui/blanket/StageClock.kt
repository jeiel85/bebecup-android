package com.bebecup.app.ui.blanket

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.bebecup.app.ui.theme.LocalNight
import kotlinx.coroutines.flow.first

/** 이불 위 장면 하나. 셈은 화면 스레드에서 하고, 그리는 쪽에는 [Frame]만 넘긴다. */
interface Scene {
    /** 아직 움직이는 것이 있다. */
    val busy: Boolean
    fun step(seconds: Float)
    fun frame(night: Float, wind: Float): Frame
}

/** 움직이는 것이 있을 때만 장면을 셈하고, 가만히 있으면 바람이 불 때만 다시 그린다. */
@Stable
class StageClock(private val scene: Scene) {
    var frame by mutableStateOf<Frame?>(null)
        private set
    private var kick by mutableIntStateOf(0)

    /** 장면을 건드린 뒤에 부른다. */
    fun wake() { kick++ }

    suspend fun run(night: Float, wind: FloatState) {
        while (true) {
            var last = 0L
            while (scene.busy) { withFrameNanos { now -> scene.step(if (last == 0L) 1f / 60f else (now - last) / 1e9f); last = now }; frame = scene.frame(night, wind.floatValue) }
            val seen = kick
            snapshotFlow { kick to wind.floatValue }.first { (now, w) -> frame = scene.frame(night, w); now != seen }
        }
    }
}

@Composable
fun rememberClock(scene: Scene, touched: Any? = Unit): StageClock {
    val clock = remember(scene) { StageClock(scene) }; val night = if (LocalNight.current) 1f else 0f; val wind = rememberWind(touched)
    LaunchedEffect(clock, night) { clock.run(night, wind) }
    return clock
}
