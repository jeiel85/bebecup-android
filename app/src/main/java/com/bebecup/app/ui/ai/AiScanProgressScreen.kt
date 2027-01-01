package com.bebecup.app.ui.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.ui.blanket.LooseBlanket
import com.bebecup.app.ui.blanket.Pictures
import com.bebecup.app.ui.blanket.SceneSpace
import com.bebecup.app.ui.blanket.Thing
import com.bebecup.app.ui.blanket.rememberLooseTable
import com.bebecup.app.ui.components.EmptyState
import com.bebecup.app.ui.kit.Beads
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.QuiltGround
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import kotlin.math.min
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull

/** 맡긴 동안: 베베컵이 지금 살펴보는 사진이 이불 위로 한 장씩 내려와 쌓인다. */
@Composable
fun AiScanProgressScreen(viewModel: BabyCupViewModel) {
    if (viewModel.aiScanFailed) return Failed(viewModel)
    val table = rememberLooseTable(); var pile by remember { mutableStateOf(emptyList<Pair<Int, String>>()) }
    LaunchedEffect(Unit) { snapshotFlow { viewModel.aiLookingAt }.filterNotNull().conflate().collect { uri -> pile = (pile + ((pile.lastOrNull()?.first ?: 0) + 1 to uri)).takeLast(PILE); delay(PACE) } }

    LooseBlanket(table, pile, modifier = Modifier.testTag("ai_scan_progress_view"), side = 640, things = { a ->
        val wide = min(a.wide * 0.56f, a.tall * 0.62f)
        val photos = pile.map { (n, uri) ->
            val luck = Random(n * 31 + 5)
            fun jig(k: Float) = (luck.nextFloat() * 2f - 1f) * k
            Thing("$n", uri, a.mid + jig(wide * 0.20f), a.y(0.50f) + jig(a.tall * 0.09f), wide, jig(13f), n)
        }
        photos + Thing("camera", Pictures.key(R.drawable.prop_camera), a.mid + a.wide * 0.30f, a.y(0.88f), wide * 0.52f, 12f, 10_000, prop = true) + Thing("bunny", Pictures.key(R.drawable.prop_bunny), a.mid - a.wide * 0.31f, a.y(0.84f), wide * 0.56f, -7f, 10_001, prop = true)
    }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 28.dp, vertical = 20.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            SceneSpace(table, Modifier.fillMaxWidth().weight(1f))
            val total = viewModel.aiTotalCount; val gettingModel = viewModel.aiProgressStep == BabyCupViewModel.STEP_FACE_MODEL
            Text(viewModel.aiProgressStep.ifBlank { "준비하고 있어요" }, style = onQuilt(MaterialTheme.typography.headlineSmall), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
            Beads(if (gettingModel) viewModel.aiFaceModelProgress else if (total > 0) viewModel.aiAnalyzedCount.toFloat() / total else null, Modifier.widthIn(max = 420.dp))
            Text(if (gettingModel) "처음 한 번만 받아요" else if (total > 0) "${total}장 가운데 ${viewModel.aiAnalyzedCount}장째" else " ", style = onQuilt(MaterialTheme.typography.titleSmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("사진은 이 기기 안에서만 살펴봐요. 밖으로 나가지 않아요.", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
private const val PILE = 6
/** 아무리 빨리 살펴봐도 사진이 놓이는 것은 이만큼(밀리초) 띄운다. */
private const val PACE = 900L

@Composable
private fun Failed(viewModel: BabyCupViewModel) = QuiltGround(Modifier.testTag("ai_scan_progress_view")) {
    val modelMissing = viewModel.aiFaceModelMissing
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(24.dp), Alignment.Center) {
        EmptyState(
            R.drawable.prop_bunny, if (modelMissing) "얼굴 인식 기능을 받지 못했어요" else "사진을 살펴보다 멈췄어요",
            if (modelMissing) "처음 한 번은 Google Play 서비스에서 얼굴 인식 기능을 받아야 해요. 인터넷에 연결한 뒤 다시 시도해 주세요. Google Play 서비스가 없는 기기에서는 쓸 수 없어요." else "잠시 뒤 다시 시도해 주세요. 계속 안 되면 사진 접근 권한을 확인해 주세요.",
        ) { FeltButton("다시 시도", { viewModel.startAiCuration() }); PlainButton("홈으로", { viewModel.navigateHome() }, style = onQuilt(MaterialTheme.typography.labelMedium)) }
    }
}
