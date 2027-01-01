package com.bebecup.app.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.TournamentRecord
import com.bebecup.app.domain.monthly.MonthlyCup
import com.bebecup.app.ui.components.EmptyState
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.PageTitle
import com.bebecup.app.ui.kit.PhotoPeek
import com.bebecup.app.ui.kit.PhotoPrint
import com.bebecup.app.ui.kit.Prop
import com.bebecup.app.ui.kit.QuiltGround
import com.bebecup.app.ui.kit.crooked
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.kit.pagePadding
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 우승 사진첩: 끝난 월드컵마다 뽑힌 사진 한 장, 새것부터. 그달의 사진에는 리본을 단다. */
@Composable
fun TournamentHistoryListView(viewModel: BabyCupViewModel, tournaments: List<TournamentRecord>) {
    var held by rememberSaveable { mutableStateOf<Int?>(null) }
    // A month played twice keeps one "N월의 사진" (per child with siblings): the latest cup.
    // Without siblings a child's cup and a family cup share the month, as the home card counts it.
    val perChild = viewModel.cupsPerChild
    val titleHolders = remember(tournaments, perChild) { MonthlyCup.titleHolders(tournaments, { it.monthKey }, { if (perChild) it.childId else null }, { it.timestamp }).map { it.id }.toSet() }
    val day = remember { SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA) }
    // A child's cup names the child (while they are still registered).
    fun title(cup: TournamentRecord): String {
        val whose = viewModel.children.firstOrNull { it.id == cup.childId }?.name?.let { "$it " }.orEmpty()
        return cup.monthKey?.takeIf { cup.id in titleHolders }?.let { "${MonthlyCup.label(it, withYear = true)}의 ${whose}사진" } ?: "$whose${cup.totalParticipants}강 우승"
    }

    QuiltGround(Modifier.testTag("tournament_history_view")) {
        LazyVerticalGrid(GridCells.Adaptive(128.dp), Modifier.fillMaxSize(), contentPadding = pagePadding(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item("title", span = { GridItemSpan(maxLineSpan) }) { PageTitle("우승 사진첩", { viewModel.navigateBack() }, if (tournaments.isEmpty()) null else "월드컵 ${tournaments.size}번") }
            if (tournaments.isEmpty()) item("empty", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth(), Alignment.Center) { EmptyState(R.drawable.prop_rosette, "아직 우승 사진이 없어요", "보관함 사진으로 월드컵을 열면 뽑힌 사진이 여기에 모여요.", turn = 8f) { FeltButton("월드컵 열기", { viewModel.openWorldCup() }) } }
            }
            items(tournaments, key = { it.id }) { cup ->
                Column(Modifier.testTag("cup_title_${cup.id}").clickable(null, null, onClickLabel = "크게 보기", role = Role.Button) { held = cup.id }, Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
                    Box {
                        PhotoPrint(cup.winnerUriString, Modifier.fillMaxWidth(), crooked(cup.id, 3f), 0.92f, lift = 4.dp)
                        if (cup.id in titleHolders) Prop(R.drawable.prop_rosette, Modifier.align(Alignment.BottomEnd).offset(10.dp, 14.dp).size(62.dp), 9f)
                    }
                    Text(title(cup), Modifier.padding(top = 12.dp), style = onQuilt(MaterialTheme.typography.titleSmall), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                    Text(day.format(Date(cup.timestamp)) + if (cup.id in titleHolders) " · ${cup.totalParticipants}강" else "", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
        }
        tournaments.firstOrNull { it.id == held }?.let { PhotoPeek(it.winnerUriString, title(it), { held = null }) }
    }
}
