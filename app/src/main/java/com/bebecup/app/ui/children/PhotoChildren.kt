package com.bebecup.app.ui.children

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.children.ChildEntity
import com.bebecup.app.data.children.FaceInPhoto
import com.bebecup.app.data.children.FaceState
import com.bebecup.app.ui.components.ChildProfileDialog
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.Beads
import com.bebecup.app.ui.kit.Caption
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.Hoop
import com.bebecup.app.ui.kit.SmallLabel
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.FaceIdState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The children found in a photo, as a small label laid over it ("하린 · 도윤"). */
@Composable
fun ChildNamesBadge(children: List<ChildEntity>, modifier: Modifier = Modifier) {
    if (children.isNotEmpty()) SmallLabel(modifier) { Text(children.joinToString(" · ") { it.name }, Modifier.testTag("child_names_badge"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/**
 * "누구 사진이에요?": each face found in [photo], and whose it is. Picking a name
 * fixes it (the app never changes it again) and teaches the app that face.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoChildrenDialog(viewModel: BabyCupViewModel, photo: BabyPhoto, onDismiss: () -> Unit) {
    var faces by remember { mutableStateOf<List<FaceInPhoto>?>(null) }; var addingFor by remember { mutableStateOf<Long?>(null) }; val scope = rememberCoroutineScope()
    LaunchedEffect(photo.id) { faces = viewModel.facesIn(photo) }
    // The change itself runs in the ViewModel, so closing the dialog cannot cut it short.
    fun after(change: Job) { scope.launch { change.join(); faces = viewModel.facesIn(photo) } }

    Ask("누구 사진이에요?", onDismiss, null, no = "닫기") {
        val found = faces
        when {
            found == null -> Beads(null)
            found.isEmpty() -> Text(
                when {
                    viewModel.faceIdState != FaceIdState.READY -> "설정에서 '아이 얼굴 구분'을 켜면 사진마다 어느 아이인지 나눠 드려요."
                    photo.faceIdVersion == 0 -> "아직 이 사진의 얼굴을 살펴보지 못했어요. 잠시 뒤 다시 열어 주세요."
                    else -> "얼굴을 또렷하게 찾지 못한 사진이에요. 옆모습이거나 얼굴이 작으면 그럴 수 있어요."
                },
            )
            else -> {
                found.forEach { item ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Hoop(72.dp) { FaceCrop(item.uriString, item.face, 60.dp) }; val decided = item.face.state != FaceState.UNKNOWN
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            viewModel.children.forEach { child -> ClothTag(child.name, decided && item.face.childId == child.id, { after(viewModel.nameFaces(listOf(item.face.id), child.id)) }, Modifier.testTag("face_${item.face.id}_child_${child.id}")) }
                            ClothTag("새 아이", false, { addingFor = item.face.id })
                            ClothTag("아이 아님", decided && item.face.childId == null, { after(viewModel.nameFaces(listOf(item.face.id), null)) }, Modifier.testTag("face_${item.face.id}_not_child"))
                        }
                    }
                }
                Caption("고른 이름은 베베컵이 바꾸지 않아요. 이 얼굴로 다른 사진도 다시 나눠 드려요.")
            }
        }
    }
    addingFor?.let { faceId -> ChildProfileDialog("아이 추가", "", "", onSave = { name, birth -> after(viewModel.addChild(name, birth, listOf(faceId))); addingFor = null }, onDismiss = { addingFor = null }) }
}
