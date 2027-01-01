package com.bebecup.app.ui.children

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.children.ChildEntity
import com.bebecup.app.data.children.FaceInPhoto
import com.bebecup.app.data.children.FamilyFaces
import com.bebecup.app.domain.profile.CalendarDate
import com.bebecup.app.ui.components.ChildProfileDialog
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.Hoop
import com.bebecup.app.ui.kit.QuiltPage
import com.bebecup.app.ui.kit.WoodButton
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.FaceIdState
import kotlin.math.min

/**
 * 우리 아이들: each child's name and birthday, and the faces 베베컵 found but
 * cannot put a name to yet. Naming a group teaches it that child's face.
 * 얼굴은 나무 수틀에 끼워 둔다.
 */
@Composable
fun ChildrenScreen(viewModel: BabyCupViewModel, bestPhotos: List<BabyPhoto>) {
    var adding by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf<ChildEntity?>(null) }
    /** Faces to name as the child being added (from a group's "새 아이"). */
    var addingFor by remember { mutableStateOf<List<Long>>(emptyList()) }
    LaunchedEffect(Unit) { viewModel.refreshFaceGroups() }
    val settled = viewModel.faceIdState == FaceIdState.READY && !viewModel.faceIdBusy; val groups = viewModel.faceGroups

    QuiltPage("children_view", "우리 아이들", { viewModel.navigateBack() }, if (viewModel.children.isEmpty()) null else "${viewModel.children.size}명", spacing = 20.dp) {
        if (!settled) item(key = "face_id") { FaceIdCard(viewModel) }
        items(viewModel.children, key = { "child_${it.id}" }) { child -> ChildRow(viewModel, child, viewModel.photosOf(bestPhotos, child.id).size) { editing = child } }
        item(key = "add") { GauzeButton(if (viewModel.children.isEmpty()) "아이 추가하기" else "아이 한 명 더 추가하기", { addingFor = emptyList(); adding = true }, Modifier.measured().testTag("add_child_btn")) }
        if (groups.isNotEmpty()) {
            item(key = "groups_title") {
                Column(Modifier.measured().padding(top = 8.dp), Arrangement.spacedBy(2.dp)) {
                    Text("누구인지 알려 주세요", style = onQuilt(MaterialTheme.typography.titleLarge), color = MaterialTheme.colorScheme.onBackground)
                    Text("사진에서 찾은 얼굴이에요. 한 번 알려 주시면 다음부터는 알아서 나눠요.", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(groups, key = { "group_${it.faceIds.first()}" }) { group -> FaceGroup(group, viewModel.children, { viewModel.nameFaces(group.faceIds, it.id) }, { addingFor = group.faceIds; adding = true }, { viewModel.nameFaces(group.faceIds, null) }) }
        } else if (settled) item(key = "groups_empty") { Text("지금은 물어볼 얼굴이 없어요. 새 사진을 정리하다가 모르는 얼굴이 보이면 여기서 여쭤볼게요.", Modifier.measured(), style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (settled) item(key = "face_id_ready") { FaceIdCard(viewModel) }
    }

    if (adding) ChildProfileDialog("아이 추가", "", "", onSave = { name, birth -> viewModel.addChild(name, birth, addingFor); adding = false }, onDismiss = { adding = false })
    editing?.let { child -> ChildProfileDialog("아이 정보", child.name, child.birthDate, onSave = { name, birth -> viewModel.updateChild(child.id, name, birth); editing = null }, onDismiss = { editing = null }, onDelete = { viewModel.deleteChild(child.id); editing = null }) }
}

@Composable
private fun ChildRow(viewModel: BabyCupViewModel, child: ChildEntity, photoCount: Int, onEdit: () -> Unit) {
    val face by produceState<FaceInPhoto?>(null, child.id, viewModel.photoChildren) { value = viewModel.faceOf(child) }; val birth = CalendarDate.parse(child.birthDate)
    Row(Modifier.measured().testTag("child_row_${child.id}"), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Hoop(92.dp) { val shown = face; if (shown != null) FaceCrop(shown.uriString, shown.face, 77.dp) else InitialAvatar(child.name, 77.dp) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(child.name, style = onQuilt(MaterialTheme.typography.headlineSmall), color = MaterialTheme.colorScheme.onBackground)
            if (birth != null) Text("${birth.year}년 ${birth.month}월 ${birth.day}일생", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("보관한 사진 ${photoCount}장", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        WoodButton(Icons.Default.Edit, "${child.name} 정보 고치기", onEdit, Modifier.testTag("child_edit_${child.id}"))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaceGroup(group: FamilyFaces.Group, children: List<ChildEntity>, onChild: (ChildEntity) -> Unit, onNewChild: () -> Unit, onNotChild: () -> Unit) = GauzePanel(Modifier.measured().testTag("face_group"), spacing = 12.dp) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 수틀 하나가 52dp씩 차지한다. 다 못 보이면 "+N"이 들어갈 자리를 남긴다.
        val room = ((maxWidth - 10.dp) / 52.dp).toInt().coerceIn(1, MAX_FACES_SHOWN); val shown = if (group.faces.size <= room) group.faces.size else min(room, ((maxWidth - 66.dp) / 52.dp).toInt().coerceAtLeast(1))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy((-10).dp), Alignment.CenterVertically) {
            group.faces.take(shown).forEach { Hoop(62.dp) { FaceCrop(it.uriString, it.face, 52.dp) } }
            if (group.faces.size > shown) Text("+${group.faces.size - shown}", Modifier.padding(start = 20.dp), style = MaterialTheme.typography.labelMedium)
        }
    }
    Text("사진 ${group.photoCount}장에 나온 얼굴이에요. 누구예요?", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        children.forEach { child -> ClothTag(child.name, false, { onChild(child) }, Modifier.testTag("group_child_${child.id}")) }
        ClothTag(if (children.isEmpty()) "우리 아이예요 (이름 붙이기)" else "다른 아이예요", false, onNewChild, Modifier.testTag("group_new_child"))
        ClothTag("아이가 아니에요", false, onNotChild, Modifier.testTag("group_not_child"))
    }
}

private const val MAX_FACES_SHOWN = 5
