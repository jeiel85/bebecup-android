package com.bebecup.app.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.TournamentRecord
import com.bebecup.app.ui.blanket.Area
import com.bebecup.app.ui.blanket.LooseBlanket
import com.bebecup.app.ui.blanket.Pictures
import com.bebecup.app.ui.blanket.SceneSpace
import com.bebecup.app.ui.blanket.Thing
import com.bebecup.app.ui.blanket.follows
import com.bebecup.app.ui.blanket.rememberLooseTable
import com.bebecup.app.ui.components.ChildProfileDialog
import com.bebecup.app.ui.components.Note
import com.bebecup.app.ui.components.UpdateBannerContent
import com.bebecup.app.ui.components.rememberNudgeOptIn
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.PhotoPrint
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.Prop
import com.bebecup.app.ui.kit.SmallLabel
import com.bebecup.app.ui.kit.WoodButton
import com.bebecup.app.ui.kit.crooked
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.kit.pagePadding
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen
import com.bebecup.app.update.UpdateChannel
import kotlin.math.min

/**
 * 홈. 이불 위에 가장 최근에 담은 사진들이 흩어져 있고, 그 아래에 지금 할 일 하나(쌓인 사진 고르기)와
 * 세 소품 ① 보관함 ② 월드컵 ③ 인화함이 놓여 있다.
 */
@Composable
fun DashboardView(viewModel: BabyCupViewModel, bestPhotos: List<BabyPhoto>, printCartPhotos: List<BabyPhoto>, tournaments: List<TournamentRecord>) {
    val updateBanner = UpdateChannel.rememberBanner(); var editingProfile by remember { mutableStateOf(false) }
    val table = rememberLooseTable(); val newest = bestPhotos.take(3).map { it.uriString }; val tall = heroHeight()

    LooseBlanket(table, newest, things = { hero(newest, it) }) {
        LazyColumn(Modifier.fillMaxSize().follows(table).testTag("dashboard_view"), contentPadding = pagePadding(), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            item(key = "title") { HomeTitle(viewModel.agesToday().takeIf { it.isNotEmpty() }?.joinToString(" · ", prefix = "오늘 ") { (child, age) -> "${child.name} ${age.longLabel}" }) { viewModel.navigateTo(UiScreen.Settings) } }
            item(key = "hero") { SceneSpace(table, Modifier.fillMaxWidth().height(tall)) { if (!it.startsWith("prop")) viewModel.navigateTo(UiScreen.BestBox) } }
            item(key = "nudge") { Nudge(viewModel) }
            item(key = "places") { Places(bestPhotos.size, tournaments.size, printCartPhotos.size, { viewModel.navigateTo(UiScreen.BestBox) }, { viewModel.openWorldCup() }, { viewModel.navigateTo(UiScreen.PrintCart) }) }
            if (updateBanner != null) item(key = "update") { UpdateBannerContent(updateBanner.onOpen, updateBanner.onDismiss, title = updateBanner.title, subtitle = updateBanner.subtitle) }
            viewModel.pendingMonthlyCup(bestPhotos, tournaments)?.let { due ->
                item(key = "monthly_cup") {
                    val label = viewModel.monthLabel(due.month.key); val whose = viewModel.children.firstOrNull { it.id == due.childId }?.name?.let { "$it " }.orEmpty()
                    Note("monthly_cup_card", "${label}의 ${whose}월드컵", "${label}에 찍어 보관한 ${whose}사진 ${due.month.photoCount}장 가운데 ${label}의 ${whose}사진을 뽑아요.", "${label} ${whose}월드컵 열기", { viewModel.openWorldCup(due.month.key, due.childId) }, "건너뛰기", { viewModel.skipMonthlyCup(due.month.key) }, "monthly_cup_open", "monthly_cup_skip")
                }
            }
            if (viewModel.showFaceNamingPrompt) item(key = "face_naming") {
                Note("face_naming_prompt", "누구인지 알려 주세요", "사진에서 얼굴 ${viewModel.faceGroups.size}명을 찾았어요. 이름을 알려 주면 아이별로 사진을 나눠요.", "알려 주기", { viewModel.navigateTo(UiScreen.Children) }, "나중에", { viewModel.dismissFaceNaming() }, "face_naming_open")
            }
            if (viewModel.children.none { it.birthDate.isNotBlank() } && !viewModel.babyProfilePromptDismissed && bestPhotos.isNotEmpty()) item(key = "birthday") {
                // With several children, each birthday is entered on 우리 아이들.
                Note("baby_profile_prompt", "아기 생일을 알려 주세요", "사진마다 몇 개월 때인지 적어 드려요. 생일은 이 기기 안에만 저장돼요.", "입력하기", { if (viewModel.children.size >= 2) viewModel.navigateTo(UiScreen.Children) else editingProfile = true }, "다음에", { viewModel.dismissBabyProfilePrompt() }, "baby_profile_prompt_enter")
            }
            if (bestPhotos.isNotEmpty()) item(key = "kept") { Kept(viewModel, bestPhotos) }
            item(key = "history") { PlainButton(if (tournaments.isEmpty()) "우승 사진첩" else "우승 사진첩 · 월드컵 ${tournaments.size}번", { viewModel.navigateTo(UiScreen.TournamentHistoryList) }, style = onQuilt(MaterialTheme.typography.labelMedium)) }
        }
    }
    if (editingProfile) {
        // One child without a birthday yet: ask for theirs. Otherwise start the first child.
        val child = viewModel.children.singleOrNull()
        ChildProfileDialog("아이 정보", child?.name ?: "", child?.birthDate ?: "", onSave = { name, birthDate -> if (child != null) viewModel.updateChild(child.id, name, birthDate) else viewModel.addChild(name, birthDate); editingProfile = false }, onDismiss = { editingProfile = false })
    }
}

@Composable
private fun heroHeight(): Dp { val c = LocalConfiguration.current; return (c.screenHeightDp * 0.36f).coerceIn(210f, 400f).dp }

/** 최근에 담은 사진 석 장까지와 소품을 흩어 놓는다. 사진이 없으면 소품만 놓는다. */
private fun hero(photos: List<String>, area: Area): List<Thing> {
    val w = area.wide; val top = area.top; val tall = area.tall
    val side = min(w * 0.46f, tall * 0.66f); val mid = w / 2f; val spread = min(w / 2f - side * 0.55f, side * 0.95f)
    fun prop(name: String, id: Int, x: Float, y: Float, wide: Float, turn: Float, layer: Int) = Thing("prop$name", Pictures.key(id), x, top + tall * y, wide, turn, layer, prop = true)
    if (photos.isEmpty()) return listOf(
        prop("camera", R.drawable.prop_camera, mid - spread * 0.95f, 0.33f, side * 0.62f, -14f, 0), prop("bunny", R.drawable.prop_bunny, mid + side * 0.06f, 0.50f, side * 0.74f, 6f, 1),
        prop("socks", R.drawable.prop_socks, mid + spread * 1.02f, 0.28f, side * 0.48f, 12f, 0), prop("rattle", R.drawable.prop_rattle, mid + spread * 0.98f, 0.80f, side * 0.44f, -20f, 2),
    )
    val spots = when (photos.size) { 1 -> listOf(Triple(-0.28f, 0.50f, -4f)); 2 -> listOf(Triple(0.42f, 0.56f, 6f), Triple(-0.58f, 0.44f, -6f)); else -> listOf(Triple(0.05f, 0.56f, 2.5f), Triple(-0.92f, 0.42f, -8f), Triple(0.98f, 0.40f, 8f)) }
    val prints = photos.mapIndexed { i, uri -> val (x, y, turn) = spots[i]; Thing(uri, uri, mid + spread * x, top + tall * y, side * (if (i == 0) 0.96f else 0.84f), turn, 10 - i) }
    return if (photos.size == 1) prints + prop("bunny", R.drawable.prop_bunny, mid + spread * 0.85f, 0.52f, side * 0.62f, 14f, 11) else prints + prop("rattle", R.drawable.prop_rattle, mid - spread * (if (photos.size == 2) 0.1f else 0.55f), 0.90f, side * 0.34f, -24f, 12)
}

@Composable
private fun HomeTitle(ages: String?, onSettings: () -> Unit) = Row(Modifier.measured(), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
        Text("베베컵", style = onQuilt(MaterialTheme.typography.headlineLarge), color = MaterialTheme.colorScheme.primary)
        Text(ages ?: "쌓인 아기 사진에서 베스트만 골라요", Modifier.testTag("home_subtitle"), style = onQuilt(MaterialTheme.typography.titleSmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    WoodButton(Icons.Default.Settings, "설정", onSettings, Modifier.testTag("goto_settings_button"))
}

/** 지금 할 일: 쌓인 사진이 몇 장인지와 고르기 단추 */
@Composable
private fun Nudge(viewModel: BabyCupViewModel) {
    val unsorted = viewModel.unsortedCount; val canRead = viewModel.canReadPhotos; val days = viewModel.daysSinceReview(); val optIn = rememberNudgeOptIn(viewModel); val done = canRead && unsorted == 0
    val title = when { !canRead -> "쌓인 아기 사진,\n먼저 추려 드려요"; unsorted == null -> "최근 사진을\n세고 있어요"; unsorted == 0 -> "모두 정리했어요"; else -> "확인 안 한 사진이\n${unsorted}장 쌓였어요" }
    val last = days?.let { if (it == 0L) "마지막 정리 오늘" else "마지막 정리 ${it}일 전" }
    val body = when { !canRead -> "갤러리를 볼 수 있게 허용하면 몇 장이 쌓였는지 알려 드려요. 사진은 기기 밖으로 나가지 않아요."; done && last != null -> "$last · 새 사진이 쌓이면 다시 알려 드려요"; last != null -> last; else -> "최근 2주 동안 찍은 사진이에요" }
    Column(Modifier.measured().testTag("nudge_hero_card"), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Text(title, style = onQuilt(MaterialTheme.typography.displaySmall), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
        Text(body, Modifier.padding(horizontal = 12.dp), style = onQuilt(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        val go = { viewModel.navigateTo(UiScreen.AiScanSetup) }; val wide = Modifier.padding(top = 6.dp).fillMaxWidth().testTag("goto_ai_curation_button")
        if (done) GauzeButton("다시 골라보기", go, wide) else FeltButton("베스트 골라보기", go, wide)
        if (!viewModel.nudgeEnabled) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (optIn.declined.value) "알림 권한이 있어야 알려 드려요" else "사진이 쌓이면 알려 드릴까요?", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            PlainButton("알림 켜기", optIn.request, Modifier.testTag("nudge_opt_in_button"), MaterialTheme.colorScheme.primary, onQuilt(MaterialTheme.typography.labelMedium))
        }
    }
}

@Composable
private fun Places(kept: Int, cups: Int, prints: Int, onKept: () -> Unit, onCup: () -> Unit, onPrint: () -> Unit) = Row(Modifier.measured(), Arrangement.spacedBy(6.dp), Alignment.Bottom) {
    Place(R.drawable.prop_keepbox, "보관함", "${kept}장", -5f, Modifier.weight(1f).testTag("goto_best_box_button"), onKept)
    Place(R.drawable.prop_rosette, "월드컵", "${cups}번", 4f, Modifier.weight(1f).testTag("goto_worldcup_button"), onCup)
    Place(R.drawable.prop_envelope, "인화함", "${prints}장", 6f, Modifier.weight(1f).testTag("goto_print_button"), onPrint)
}

/** 이불에 놓인 소품 하나. 누르면 그곳으로 간다. */
@Composable
private fun Place(prop: Int, name: String, count: String, turn: Float, modifier: Modifier, onClick: () -> Unit) {
    val touch = remember { MutableInteractionSource() }; val pressed by touch.collectIsPressedAsState()
    Column(modifier.graphicsLayer { val k = if (pressed) 0.96f else 1f; scaleX = k; scaleY = k }.clickable(touch, null, role = Role.Button, onClick = onClick).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Prop(prop, Modifier.height(122.dp).fillMaxWidth(), turn)
        SmallLabel(Modifier.padding(top = 10.dp)) { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface); Text(count, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) } }
    }
}

/** 보관함에 담은 사진을 한 줄로 늘어놓는다. */
@Composable
private fun Kept(viewModel: BabyCupViewModel, photos: List<BabyPhoto>) = Column(Modifier.measured(), Arrangement.spacedBy(10.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("보관한 사진", Modifier.weight(1f), style = onQuilt(MaterialTheme.typography.titleLarge), color = MaterialTheme.colorScheme.onBackground)
        PlainButton("모두 보기", { viewModel.navigateTo(UiScreen.BestBox) }, color = MaterialTheme.colorScheme.primary, style = onQuilt(MaterialTheme.typography.labelMedium))
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(photos.take(12), key = { _, p -> p.id }) { _, p -> PhotoPrint(p.uriString, Modifier.padding(top = 6.dp, bottom = 14.dp, start = 3.dp, end = 3.dp).width(112.dp).clickable(role = Role.Button) { viewModel.navigateTo(UiScreen.BestBox) }, crooked(p.id), 0.86f, viewModel.ageOf(p)?.shortLabel ?: "") }
    }
}
