package com.bebecup.app.ui.tournament

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.domain.monthly.MonthlyCup
import com.bebecup.app.domain.tournament.TournamentEngine
import com.bebecup.app.ui.blanket.LooseBlanket
import com.bebecup.app.ui.blanket.SceneSpace
import com.bebecup.app.ui.blanket.follows
import com.bebecup.app.ui.blanket.rememberLooseTable
import com.bebecup.app.ui.blanket.scatter
import com.bebecup.app.ui.components.EmptyState
import com.bebecup.app.ui.kit.Beads
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.Foot
import com.bebecup.app.ui.kit.PageTitle
import com.bebecup.app.ui.kit.QuiltColumn
import com.bebecup.app.ui.kit.QuiltGround
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.kit.pagePadding
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen
import kotlinx.coroutines.delay

private const val LOADING_SPINNER_DELAY_MILLIS = 300L

/**
 * Pick which photos compete and the bracket size. Entrants are the most
 * recently saved photos in the 보관함, or — for a 이달의 월드컵 — the saved
 * photos taken in one month, whose winner is kept as that month's photo.
 * With siblings every cup is one child's ([BabyCupViewModel.cupsPerChild]).
 * 고른 대로 겨룰 사진들이 이불 위에 펼쳐진다.
 */
@Composable
fun WorldCupSetupView(viewModel: BabyCupViewModel, bestPhotos: List<BabyPhoto>) {
    val tournaments by viewModel.tournaments.collectAsState()
    // On a cold start (e.g. from a reminder) whether there are siblings is not known yet.
    // Usually that takes a moment; a spinner only appears if it doesn't, so a fast device never flickers.
    if (!viewModel.childrenLoaded) {
        var slow by remember { mutableStateOf(false) }; LaunchedEffect(Unit) { delay(LOADING_SPINNER_DELAY_MILLIS); slow = true }
        return QuiltGround(Modifier.testTag("worldcup_setup_loading")) { if (slow) Beads(null, Modifier.align(Alignment.Center).width(240.dp)) }
    }
    val perChild = viewModel.cupsPerChild
    // Whose cup: only children with at least two saved photos can have one.
    val childChoices = viewModel.children.map { it to viewModel.photosOf(bestPhotos, it.id).size }.filter { it.second >= 2 }
    val childId = viewModel.worldCupChildId?.takeIf { id -> childChoices.any { it.first.id == id } } ?: viewModel.defaultCupChild(bestPhotos, viewModel.worldCupMonth, tournaments)
    // Keep the child the screen opened on: picking a month later must not switch whose cup it is.
    LaunchedEffect(perChild, childId) { if (perChild && childId != null && viewModel.worldCupChildId != childId) viewModel.selectWorldCupChild(childId) }
    val childName = childChoices.firstOrNull { it.first.id == childId }?.first?.name
    val childPhotos = viewModel.photosOf(bestPhotos, childId); val months = remember(childPhotos) { MonthlyCup.months(childPhotos.map { it.takenDate }) }
    // A month that no longer has enough photos (e.g. from an old reminder) falls back to "최근".
    val month = viewModel.worldCupMonth?.takeIf { key -> months.any { it.key == key } }
    val pool = remember(childPhotos, month) { viewModel.worldCupPool(childPhotos, month, childId) }
    val sizes = TournamentEngine.availableSizes(pool.size); var selected by rememberSaveable(sizes) { mutableIntStateOf(sizes.lastOrNull() ?: 0) }
    val title = childName?.let { "$it 이상형 월드컵" } ?: if (perChild) "이상형 월드컵" else "가족 이상형 월드컵"

    if (perChild && childId == null) return QuiltColumn("world_cup_setup_view", title, { viewModel.navigateBack() }) {
        // Siblings, but no child has two saved photos known to be theirs yet.
        EmptyState(R.drawable.prop_rosette, "아이별로 월드컵을 열어요", "형제끼리 겨루지 않도록 아이마다 따로 해요. '아이 얼굴 구분'을 켜고 누구 사진인지 알려 주시면, 아이마다 보관한 사진이 2장 이상일 때 열 수 있어요.", turn = 8f) { FeltButton("우리 아이들", { viewModel.navigateTo(UiScreen.Children) }, Modifier.testTag("cup_needs_children")) }
    }
    if (sizes.isEmpty()) return QuiltColumn("world_cup_setup_view", title, { viewModel.navigateBack() }) {
        EmptyState(R.drawable.prop_rosette, "보관한 사진이 2장 있어야 해요", "베베컵 추천에서 보관하거나 사진첩에서 직접 담은 뒤에 열 수 있어요.", turn = 8f) { FeltButton("베스트 골라보기", { viewModel.navigateTo(UiScreen.AiScanSetup) }) }
    }

    val table = rememberLooseTable(); val entrants = pool.take(selected).map { it.uriString }; val around = pagePadding(); val dir = LocalLayoutDirection.current; var foot by remember { mutableIntStateOf(0) }
    LooseBlanket(table, entrants, side = if (selected > 4) 420 else 700, things = { scatter(entrants, it) }) {
        Column(
            Modifier.fillMaxSize().testTag("world_cup_setup_view").follows(table).verticalScroll(rememberScrollState()).padding(PaddingValues(around.calculateStartPadding(dir), around.calculateTopPadding(), around.calculateEndPadding(dir), with(LocalDensity.current) { foot.toDp() } + 12.dp)),
            Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally,
        ) {
            PageTitle(title, { viewModel.navigateBack() })
            SceneSpace(table, Modifier.fillMaxWidth().height((LocalConfiguration.current.screenHeightDp * 0.36f).coerceIn(190f, 460f).dp))
            val label = month?.let { viewModel.monthLabel(it) }; val whose = childName?.let { "$it 사진" } ?: "사진"
            Text(if (label == null) "최근에 보관한 $whose ${selected}장이 둘씩 겨뤄요." else "${label}에 찍은 $whose ${selected}장이 둘씩 겨뤄요.\n뽑힌 사진은 ${label}의 ${whose}으로 우승 사진첩에 남아요.", Modifier.measured().testTag("world_cup_setup_description"), style = onQuilt(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Choices("몇 강으로 할까요?") { items(sizes) { size -> ClothTag("${size}강", size == selected, { selected = size }, Modifier.testTag("bracket_size_$size")) } }
            if (perChild || (childChoices.isNotEmpty() && childChoices.single().second < bestPhotos.size)) Choices("누구의 월드컵인가요?") {
                // One child: their cup or the family's over every photo. Siblings: no shared cup.
                if (!perChild) item { ClothTag("모두 · ${bestPhotos.size}장", childId == null, { viewModel.selectWorldCupChild(null) }, Modifier.testTag("cup_child_all")) }
                items(childChoices, key = { it.first.id }) { (child, count) -> ClothTag("${child.name} · ${count}장", childId == child.id, { viewModel.selectWorldCupChild(child.id) }, Modifier.testTag("cup_child_${child.id}")) }
            }
            if (months.isNotEmpty()) Choices("어떤 사진으로 할까요?") {
                item { ClothTag("최근 보관", month == null, { viewModel.selectWorldCupMonth(null) }, Modifier.testTag("cup_month_recent")) }
                items(months, key = { it.key }) { m -> ClothTag("${viewModel.monthLabel(m.key)} · ${m.photoCount}장", month == m.key, { viewModel.selectWorldCupMonth(m.key) }, Modifier.testTag("cup_month_${m.key}")) }
            }
        }
        Foot({ foot = it }) { FeltButton("월드컵 시작", { viewModel.startWorldCup(selected, month, childId) }, Modifier.fillMaxWidth().testTag("start_worldcup_button")) }
    }
}

/** 물음 하나와 옆으로 미는 이름표들 */
@Composable
private fun Choices(question: String, tags: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) = Column(Modifier.measured(), Arrangement.spacedBy(6.dp)) {
    Text(question, style = onQuilt(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.onBackground)
    Box(Modifier.fillMaxWidth()) { LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 20.dp, bottom = 6.dp), content = tags) }
}
