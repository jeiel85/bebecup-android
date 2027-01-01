package com.bebecup.app.ui.onboarding

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.ui.blanket.Area
import com.bebecup.app.ui.blanket.LooseBlanket
import com.bebecup.app.ui.blanket.Pictures
import com.bebecup.app.ui.blanket.SceneSpace
import com.bebecup.app.ui.blanket.Thing
import com.bebecup.app.ui.blanket.rememberLooseTable
import com.bebecup.app.ui.children.FACE_ID_MODEL_SIZE_LABEL
import com.bebecup.app.ui.components.rememberNudgeOptIn
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.Stuff
import com.bebecup.app.ui.kit.ToggleRow
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.kit.pagePadding
import com.bebecup.app.ui.kit.patch
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import kotlin.math.min
import kotlinx.coroutines.launch

/** First launch: the four-step journey, ending with the opt-in for "사진이 쌓이면 알려 드려요". Shown once. */
private val pages = listOf(
    "사진이 쌓이면\n알려 드려요" to "확인 안 한 아기 사진이 몇 장 쌓였는지 세어 두었다가 알려 드려요.",
    "후보를 먼저\n추려 드려요" to "흔들리거나 눈 감은 사진은 빼요. 이 기기 안에서만 보고, 사진은 밖으로 나가지 않아요.",
    "둘 중 한 장씩\n가족이 골라요" to "보관한 사진끼리 1:1로 겨뤄 한 장을 뽑아요.",
    "뽑은 사진은\n인화함에 모아요" to "모아 두었다가 원하는 인화 앱이나 사이트로 한 번에 보내요.",
)

/**
 * 처음 화면. 같은 사진 여섯 장이 쪽마다 다시 놓인다: 어질러진 더미 → 추린 석 장 → 마주 놓인 두 장 → 봉투에 담긴 사진.
 * 여기 나오는 사진은 설명을 위한 삽화이며 보관함에는 들어가지 않는다.
 */
@Composable
fun OnboardingScreen(viewModel: BabyCupViewModel) {
    val pager = rememberPagerState(pageCount = { pages.size }); val scope = rememberCoroutineScope(); val table = rememberLooseTable(); val page = pager.targetPage
    // 아이 얼굴 구분 is a ~10 MB download, so it is off unless the parent turns it on here.
    var faceId by rememberSaveable { mutableStateOf(false) }; val optIn = rememberNudgeOptIn(viewModel) { viewModel.completeOnboarding(downloadFaceId = faceId) }

    LooseBlanket(table, page, things = { story(page, it) }) {
        Column(Modifier.fillMaxSize().testTag("onboarding_view").padding(pagePadding(top = 2.dp, bottom = 16.dp)), horizontalAlignment = Alignment.CenterHorizontally) {
            PlainButton("건너뛰기", { viewModel.completeOnboarding(downloadFaceId = faceId) }, Modifier.align(Alignment.End).testTag("onboarding_skip_button"), MaterialTheme.colorScheme.onSurfaceVariant, onQuilt(MaterialTheme.typography.labelMedium))
            SceneSpace(table, Modifier.fillMaxWidth().weight(1f))
            HorizontalPager(pager, Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { i ->
                Column(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                    Text(pages[i].first, style = onQuilt(MaterialTheme.typography.displaySmall), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                    Text(pages[i].second, Modifier.widthIn(max = 380.dp), style = onQuilt(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, minLines = 2)
                }
            }
            Row(Modifier.padding(vertical = 14.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { repeat(pages.size) { i -> val side by animateDpAsState(if (i == page) 15.dp else 9.dp, label = "dot"); Box(Modifier.size(side).patch(Stuff.FELT, if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, side / 2, { 1.5.dp })) } }
            Column(Modifier.widthIn(max = 460.dp), Arrangement.spacedBy(12.dp)) {
                if (pager.currentPage == pages.lastIndex) {
                    GauzePanel(Modifier.fillMaxWidth(), PaddingValues(horizontal = 20.dp, vertical = 12.dp), null) { ToggleRow("아이가 둘 이상이에요", faceId, Modifier.testTag("onboarding_face_id_switch"), "얼굴로 아이를 구분해 아이별로 월드컵을 열어요. 얼굴 구분 파일(${FACE_ID_MODEL_SIZE_LABEL})을 받아요.") { faceId = it } }
                    FeltButton("알림 받고 시작하기", optIn.request, Modifier.fillMaxWidth().testTag("onboarding_start_button"))
                    GauzeButton("알림 없이 시작하기", { viewModel.completeOnboarding(downloadFaceId = faceId) }, Modifier.fillMaxWidth().testTag("onboarding_start_without_nudge_button"))
                } else FeltButton("다음", { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, Modifier.fillMaxWidth().testTag("onboarding_next_button"))
            }
        }
    }
}

private val ART = listOf(R.drawable.art_peek, R.drawable.art_bath, R.drawable.art_sleep, R.drawable.art_hat, R.drawable.art_step, R.drawable.art_ginkgo)

/** [page]째 쪽의 놓임새 */
private fun story(page: Int, a: Area): List<Thing> {
    val unit = min(a.wide * 0.46f, a.tall * 0.50f)
    fun photo(i: Int, x: Float, y: Float, k: Float, turn: Float, layer: Int) = Thing("art$i", Pictures.key(ART[i]), a.mid + x * unit, a.y(0.5f) + y * unit, unit * k, turn, layer)
    fun prop(id: Int, x: Float, y: Float, k: Float, turn: Float, layer: Int) = Thing("prop$id", Pictures.key(id), a.mid + x * unit, a.y(0.5f) + y * unit, unit * k, turn, layer, prop = true)
    val away = a.wide / unit * 0.5f + 0.9f
    return when (page) {
        0 -> listOf(photo(3, -0.62f, -0.50f, 0.78f, -17f, 0), photo(4, 0.58f, -0.52f, 0.80f, 14f, 1), photo(1, -0.66f, 0.40f, 0.82f, 12f, 2), photo(2, 0.66f, 0.34f, 0.80f, -13f, 3), photo(5, 0.10f, 0.52f, 0.76f, 21f, 4), photo(0, 0.02f, -0.06f, 0.86f, -5f, 5), prop(R.drawable.prop_camera, 0.86f, 0.86f, 0.52f, 10f, 6))
        1 -> listOf(photo(3, -away, -0.9f, 0.78f, -30f, 0), photo(4, away, -0.7f, 0.80f, 26f, 1), photo(5, -away, 0.8f, 0.76f, 40f, 2), photo(1, -0.66f, 0.02f, 0.84f, -7f, 3), photo(2, 0.66f, 0.00f, 0.84f, 7f, 4), photo(0, 0f, 0.14f, 0.92f, 0.8f, 5), prop(R.drawable.prop_bunny, -0.80f, 0.74f, 0.56f, -8f, 6))
        2 -> listOf(photo(1, -away, -0.6f, 0.84f, -24f, 0), photo(2, away, 0.7f, 0.84f, 28f, 1), photo(0, -0.50f, -0.10f, 0.96f, -5f, 2), photo(4, 0.52f, 0.12f, 0.96f, 4.5f, 3), prop(R.drawable.prop_rosette, 0.02f, 0.76f, 0.44f, -6f, 4))
        else -> listOf(photo(4, 0.24f, -0.44f, 0.80f, 11f, 0), photo(0, -0.16f, -0.50f, 0.86f, -6f, 1), prop(R.drawable.prop_envelope, 0f, 0.26f, 1.30f, -3f, 2), prop(R.drawable.prop_rattle, 0.92f, 0.62f, 0.46f, 24f, 3))
    }
}
