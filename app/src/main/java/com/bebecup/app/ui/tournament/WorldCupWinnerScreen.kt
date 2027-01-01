package com.bebecup.app.ui.tournament

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.ui.blanket.Body
import com.bebecup.app.ui.blanket.LooseBlanket
import com.bebecup.app.ui.blanket.Pictures
import com.bebecup.app.ui.blanket.SceneSpace
import com.bebecup.app.ui.blanket.Thing
import com.bebecup.app.ui.blanket.follows
import com.bebecup.app.ui.blanket.rememberLooseTable
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.kit.pagePadding
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen

/** 뽑힌 한 장: 사진이 볕 한가운데에 내려앉고, 토끼가 뒤에서 고개를 내밀고, 귀퉁이에 리본이 달린다. */
@Composable
fun WorldCupWinnerCelebrationView(viewModel: BabyCupViewModel, winner: BabyPhoto, bracketSize: Int, monthKey: String?, childName: String?, inPrintCart: Boolean) {
    val table = rememberLooseTable(); val config = LocalConfiguration.current
    LooseBlanket(table, winner.uriString, side = 1400, things = { a ->
        val shape = shapeOf(winner.uriString); val wide = Body.fit(a.wide - 76f * a.dp, a.tall * 0.75f, shape); val high = wide / shape; val cy = a.y(0.99f) - high / 2f - 12f * a.dp
        shine(a.mid, cy, 1f)
        val peek = (wide * 0.44f).coerceAtMost(150f * a.dp); val rose = (wide * 0.40f).coerceIn(84f * a.dp, 150f * a.dp)
        listOf(
            Thing("bunny", Pictures.key(R.drawable.prop_bunnypeek), a.mid - wide * 0.20f, cy - high / 2f - peek * 0.30f, peek, -4f, 0, prop = true),
            Thing("winner", winner.uriString, a.mid, cy, wide, -1.6f, 1), Thing("rosette", Pictures.key(R.drawable.prop_rosette), a.mid + wide * 0.43f, cy + high * 0.44f, rose, 9f, 2, prop = true),
        )
    }) {
        Column(Modifier.fillMaxSize().testTag("world_cup_winner_view").follows(table).verticalScroll(rememberScrollState()).padding(pagePadding(top = 4.dp)), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            SceneSpace(table, Modifier.fillMaxWidth().height((config.screenHeightDp * 0.56f).coerceIn(220f, 760f).dp).semantics { contentDescription = if (winner.uriString in table.pictures.lost) "열 수 없는 사진" else "아기 사진" })
            Text(
                monthKey?.let { "${viewModel.monthLabel(it)}의 ${childName?.let { name -> "$name " }.orEmpty()}사진!" } ?: "${bracketSize}강 우승!",
                Modifier.padding(top = 18.dp).testTag("winner_title"), style = onQuilt(MaterialTheme.typography.displaySmall), color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
            )
            viewModel.ageOf(winner)?.let { age -> Text("${age.longLabel} 때 사진", Modifier.testTag("winner_age"), style = onQuilt(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.onBackground) }
            viewModel.aiMatchForWinner(winner.id)?.let { same -> Text(if (same) "베베컵이 첫째로 추천한 사진이에요" else "베베컵이 첫째로 추천한 사진은 다른 사진이었어요", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
            Column(Modifier.padding(top = 12.dp).widthIn(max = 420.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                FeltButton(if (inPrintCart) "인화함에 담았어요" else "인화함에 담기", { viewModel.addToPrintCart(winner) }, Modifier.fillMaxWidth().testTag("winner_add_to_print_button"), enabled = !inPrintCart)
                GauzeButton("인화함 보기", { viewModel.navigateTo(UiScreen.PrintCart) }, Modifier.fillMaxWidth()); PlainButton("홈으로", { viewModel.navigateHome() }, style = onQuilt(MaterialTheme.typography.labelMedium))
            }
        }
    }
}
