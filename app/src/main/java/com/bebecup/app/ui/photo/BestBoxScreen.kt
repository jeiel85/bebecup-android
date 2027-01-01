package com.bebecup.app.ui.photo

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.data.children.ChildEntity
import com.bebecup.app.domain.profile.BabyAge
import com.bebecup.app.ui.children.ChildNamesBadge
import com.bebecup.app.ui.children.PhotoChildrenDialog
import com.bebecup.app.ui.components.EmptyState
import com.bebecup.app.ui.components.MissingPhotosCard
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.PageTitle
import com.bebecup.app.ui.kit.PhotoPeek
import com.bebecup.app.ui.kit.PhotoPrint
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.Prop
import com.bebecup.app.ui.kit.QuiltGround
import com.bebecup.app.ui.kit.crooked
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.pagePadding
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.FaceIdState
import com.bebecup.app.ui.viewmodel.UiScreen
import androidx.compose.ui.graphics.Color

/** 보관함: 골라 둔 사진을 이불에 펼쳐 놓았다. 사진을 누르면 집어 들어 크게 보고, 거기서 인화함에 담거나 뺀다. */
@Composable
fun BestBoxScreen(viewModel: BabyCupViewModel, bestPhotos: List<BabyPhoto>, printCartPhotos: List<BabyPhoto>) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = MAX_PICK)) { uris -> viewModel.addPickedPhotos(uris) }
    val printIds = printCartPhotos.map { it.id }.toSet(); val children = viewModel.children
    var whoPhoto by remember { mutableStateOf<BabyPhoto?>(null) }; var held by rememberSaveable { mutableStateOf<Int?>(null) }
    var childFilter by rememberSaveable { mutableStateOf<Long?>(null) }; val filter = childFilter?.takeIf { id -> children.any { it.id == id } }
    val shown = viewModel.photosOf(bestPhotos, filter); val anyAge = shown.any { viewModel.ageOf(it) != null }
    LaunchedEffect(bestPhotos, printCartPhotos) { viewModel.findMissingPhotos(bestPhotos + printCartPhotos) }

    QuiltGround(Modifier.testTag("best_box_view")) {
        LazyVerticalGrid(GridCells.Adaptive(if (LocalConfiguration.current.screenWidthDp >= 600) 146.dp else 96.dp), Modifier.fillMaxSize(), contentPadding = pagePadding(side = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            wide("title") { PageTitle("보관함", { viewModel.navigateBack() }, if (bestPhotos.isEmpty()) null else "${bestPhotos.size}장") }
            wide("actions") {
                Row(Modifier.measured(), Arrangement.spacedBy(12.dp)) {
                    GauzeButton("사진첩에서 담기", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f).testTag("pick_photos_button"))
                    FeltButton("월드컵 하기", { viewModel.openWorldCup() }, Modifier.weight(1f), enabled = bestPhotos.size >= 2)
                }
            }
            if (children.size >= 2 && bestPhotos.isNotEmpty()) wide("filter") {
                LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { ClothTag("모두", filter == null, { childFilter = null }) }
                    items(children, key = { it.id }) { child -> ClothTag(child.name, filter == child.id, { childFilter = child.id }, Modifier.testTag("best_filter_${child.id}")) }
                }
            }
            if (viewModel.missingPhotoIds.isNotEmpty()) wide("missing") { MissingPhotosCard(viewModel.missingPhotoIds.size, viewModel::removeMissingPhotos) }
            if (bestPhotos.isEmpty()) wide("empty") {
                EmptyState(R.drawable.prop_keepbox, "아직 보관한 사진이 없어요", "추천에서 마음에 드는 사진을 고르거나 사진첩에서 직접 담아 주세요.") { FeltButton("베베컵 추천 받기", { viewModel.navigateTo(UiScreen.AiScanSetup) }) }
            }
            items(shown, key = { it.id }) { photo -> Kept(photo, viewModel.ageOf(photo), anyAge, if (children.size >= 2) viewModel.childrenIn(photo) else emptyList(), photo.id in printIds) { held = photo.id } }
        }
        bestPhotos.firstOrNull { it.id == held }?.let { photo ->
            val inPrints = photo.id in printIds
            PhotoPeek(photo.uriString, viewModel.ageOf(photo)?.longLabel, { held = null }) {
                FeltButton(if (inPrints) "인화함에 담겨 있어요" else "인화함에 담기", { viewModel.addToPrintCart(photo) }, Modifier.fillMaxWidth(), enabled = !inPrints)
                if (children.isNotEmpty() || viewModel.faceIdState == FaceIdState.READY) GauzeButton("누구 사진인지 보기", { whoPhoto = photo }, Modifier.fillMaxWidth())
                PlainButton("보관함에서 빼기", { held = null; viewModel.removeFromBest(photo) }, color = Color(0xFFFBF5E8))
            }
        }
    }
    whoPhoto?.let { photo -> PhotoChildrenDialog(viewModel = viewModel, photo = photo, onDismiss = { whoPhoto = null }) }
}

/** 한 줄을 다 차지하는 칸 */
private fun androidx.compose.foundation.lazy.grid.LazyGridScope.wide(key: String, content: @Composable () -> Unit) = item(key, span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.fillMaxWidth(), Alignment.Center) { content() } }

@Composable
private fun Kept(photo: BabyPhoto, age: BabyAge?, notes: Boolean, children: List<ChildEntity>, inPrints: Boolean, onClick: () -> Unit) =
    Box(Modifier.testTag("peek_${photo.id}").clickable(null, null, onClickLabel = "크게 보기", role = Role.Button, onClick = onClick)) {
        PhotoPrint(photo.uriString, Modifier.fillMaxWidth(), crooked(photo.id), 0.86f, if (notes) age?.shortLabel.orEmpty() else null) { ChildNamesBadge(children, Modifier.align(Alignment.BottomStart).padding(4.dp)) }
        if (photo.winsCount > 0) Prop(R.drawable.prop_rosette, Modifier.align(Alignment.TopStart).offset((-7).dp, (-9).dp).size(38.dp).semantics { contentDescription = "월드컵 ${photo.winsCount}번 우승" }, -12f)
        if (inPrints) Prop(R.drawable.prop_envelope, Modifier.align(Alignment.TopEnd).offset(6.dp, (-7).dp).size(34.dp).semantics { contentDescription = "인화함에 담김" }, 10f)
    }

private const val MAX_PICK = 30
