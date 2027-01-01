package com.bebecup.app.ui.ai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.children.ChildEntity
import com.bebecup.app.domain.model.ShortlistItem
import com.bebecup.app.domain.profile.CalendarDate
import com.bebecup.app.ui.children.PhotoChildrenDialog
import com.bebecup.app.ui.components.EmptyState
import com.bebecup.app.ui.components.Note
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.Caption
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.PhotoPrint
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.QuiltPage
import com.bebecup.app.ui.kit.SmallLabel
import com.bebecup.app.ui.kit.crooked
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.FaceIdState
import com.bebecup.app.ui.viewmodel.UiScreen

/** 추천 결과: 베베컵이 고른 후보를 하나씩 보고, 담지 않을 사진을 뺀다. 뺀 사진도 지우지 않는다. */
@Composable
fun AiCurationResultScreen(viewModel: BabyCupViewModel) {
    val shortlist = viewModel.aiShortlist; val rejected = viewModel.aiRejectedItems; val approved = viewModel.aiApprovedIds.size
    var showRejected by rememberSaveable { mutableStateOf(false) }; var whoPhoto by remember { mutableStateOf<BabyPhoto?>(null) }
    // Siblings: "바로 월드컵" is one child's cup, picked here when several can have one.
    var pickCupChild by rememberSaveable { mutableStateOf(false) }
    val perChild = viewModel.cupsPerChild; val cupChoices = if (perChild) viewModel.curationCupChoices() else emptyList(); val showNames = viewModel.children.size >= 2 || viewModel.faceIdState == FaceIdState.READY
    val nothing = shortlist.isEmpty() && rejected.isEmpty()

    QuiltPage(
        "ai_curation_result_view", if (nothing) "추천 결과" else "후보 ${shortlist.size}장을 골랐어요", { viewModel.navigateHome() },
        if (nothing) null else "${viewModel.aiTotalCount}장을 살펴봤어요 · 지금 담을 사진 ${approved}장", bottom = if (nothing) null else ({
            // Save the round: approved photos go to the 보관함 (and optionally straight into a world cup).
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FeltButton(
                    when {
                        !perChild && approved >= 2 -> "${approved}장 보관하고 바로 월드컵"
                        !perChild -> "월드컵은 2장부터 할 수 있어요"
                        cupChoices.size == 1 -> "${approved}장 보관하고 ${cupChoices.single().first.name} 월드컵"
                        cupChoices.isNotEmpty() -> "${approved}장 보관하고 아이별 월드컵"
                        else -> "월드컵은 아이마다 2장부터 할 수 있어요"
                    },
                    { when { !perChild -> viewModel.saveCurationRound(thenPlay = true); cupChoices.size == 1 -> viewModel.saveCurationRound(thenPlay = true, child = cupChoices.single().first.id); else -> pickCupChild = true } },
                    Modifier.fillMaxWidth().testTag("start_worldcup_from_ai_btn"), enabled = if (perChild) cupChoices.isNotEmpty() else approved >= 2,
                )
                GauzeButton(if (approved > 0) "${approved}장 보관함에만 담기" else "담지 않고 정리 끝내기", { viewModel.saveCurationRound(thenPlay = false) }, Modifier.fillMaxWidth().testTag("save_round_button"))
            }
        }), spacing = 18.dp,
    ) {
        if (viewModel.faceGroups.isNotEmpty()) item(key = "faces") { Note("result_face_naming", "얼굴 ${viewModel.faceGroups.size}명이 누구인지 알려 주세요", "이름을 알려 주면 아이별로 사진을 나눠요.", "알려 주기", { viewModel.navigateTo(UiScreen.Children) }) }
        if (nothing) {
            item(key = "empty") {
                val none = viewModel.aiTotalCount == 0
                EmptyState(R.drawable.prop_bunny, if (none) "새로 쌓인 사진이 없어요" else "추천할 사진을 찾지 못했어요", if (none) "이 기간에는 정리할 사진이 없어요. 기간을 넓혀 볼 수도 있어요." else "얼굴이 잘 보이는 사진이 적었어요. 기간을 넓혀 다시 골라 보세요.") {
                    FeltButton("기간 바꿔 다시 골라보기", { viewModel.navigateTo(UiScreen.AiScanSetup) }); PlainButton("이번 정리는 끝내기", { viewModel.saveCurationRound(thenPlay = false) }, style = onQuilt(MaterialTheme.typography.labelMedium))
                }
            }
            return@QuiltPage
        }
        item(key = "how") {
            val how = if (shortlist.isEmpty()) "추천 기준을 넘은 사진은 없었어요. 아래에서 마음에 드는 사진을 담아 보세요." else "담지 않을 사진은 '담기'를 눌러 빼 주세요."
            Text(if (viewModel.aiClusterCount > 0) "$how 비슷한 사진 ${viewModel.aiClusterCount}묶음은 한 장씩만 골랐어요." else how, Modifier.measured(), style = onQuilt(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(shortlist, key = { "s${it.photo.id}" }) { Candidate(it, viewModel, showNames) { whoPhoto = it.photo } }
        // Left-out photos: gently phrased, never deleted (spec §11.5, §15.3). With an empty shortlist they are the only content, so always open.
        if (rejected.isNotEmpty()) {
            if (shortlist.isNotEmpty()) item(key = "rest") { PlainButton(if (showRejected) "추천하지 않은 사진 접기" else "추천하지 않은 사진 ${rejected.size}장 보기", { showRejected = !showRejected }, color = MaterialTheme.colorScheme.primary, style = onQuilt(MaterialTheme.typography.labelMedium)) }
            if (showRejected && shortlist.isNotEmpty()) item(key = "safe") { Text("추천하지 않은 사진도 지우지 않아요. 마음에 들면 '뺐어요'를 눌러 담을 수 있어요.", Modifier.measured(), style = onQuilt(MaterialTheme.typography.bodyMedium), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (showRejected || shortlist.isEmpty()) items(rejected, key = { "r${it.photo.id}" }) { Candidate(it, viewModel, showNames) { whoPhoto = it.photo } }
        }
    }

    whoPhoto?.let { photo -> PhotoChildrenDialog(viewModel = viewModel, photo = photo, onDismiss = { whoPhoto = null }) }
    if (pickCupChild) Ask("누구의 월드컵부터 할까요?", { pickCupChild = false }, null, no = "닫기") {
        Text("형제끼리 겨루지 않도록 아이마다 따로 해요. 다른 아이의 월드컵은 보관함에서 이어서 열 수 있어요.")
        cupChoices.forEach { (child, count) -> GauzeButton("${child.name} · ${count}장", { pickCupChild = false; viewModel.saveCurationRound(thenPlay = true, child = child.id) }, Modifier.fillMaxWidth().testTag("ai_cup_child_${child.id}")) }
    }
}

/** 후보 한 장: 거즈 쪽지에 비스듬히 얹은 사진과 고른 까닭. 빼면 사진이 옆으로 밀려 흐려진다. */
@Composable
private fun Candidate(item: ShortlistItem, viewModel: BabyCupViewModel, showNames: Boolean, onWho: () -> Unit) {
    val photo = item.photo; val keep = photo.id in viewModel.aiApprovedIds; val inside: List<ChildEntity> = viewModel.childrenIn(photo); val on by animateFloatAsState(if (keep) 1f else 0f, label = "keep"); val veil = MaterialTheme.colorScheme.surface
    Box(Modifier.measured()) {
        GauzePanel(Modifier.padding(start = 46.dp, top = 8.dp, bottom = 8.dp).fillMaxWidth().heightIn(min = 142.dp), PaddingValues(start = 104.dp, end = 16.dp, top = 15.dp, bottom = 9.dp), null, 3.dp) {
            val day = CalendarDate.parse(photo.takenDate)?.let { "${it.month}월 ${it.day}일" }; if (day != null) Text(day, style = MaterialTheme.typography.titleSmall)
            val why = item.aiReason?.takeIf { it.isNotBlank() }?.let(::listOf) ?: item.positiveReasons.ifEmpty { item.rejectReasons }.take(2); for (line in why) Caption(line)
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                if (showNames) PlainButton(if (inside.isEmpty()) "누구예요?" else inside.joinToString(" · ") { it.name }, onWho, Modifier.testTag("who_${photo.id}"), MaterialTheme.colorScheme.primary, MaterialTheme.typography.labelMedium)
                ClothTag(if (keep) "담기" else "뺐어요", keep, { viewModel.toggleShortlistApproval(photo.id) }, Modifier.testTag("keep_${photo.id}"))
            }
        }
        PhotoPrint(photo.uriString, Modifier.align(Alignment.CenterStart).width(136.dp).graphicsLayer { translationX = -(1f - on) * 14.dp.toPx(); rotationZ = -(1f - on) * 7f }.drawWithContent { drawContent(); drawRect(veil, alpha = 0.62f * (1f - on)) }, crooked(photo.id, 3f), 0.9f, border = 6.dp, lift = 5.dp) {
            SmallLabel(Modifier.align(Alignment.BottomEnd).padding(5.dp)) { Text(item.grade.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center) }
        }
    }
}
