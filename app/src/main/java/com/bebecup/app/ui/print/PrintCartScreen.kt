package com.bebecup.app.ui.print

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.BabyPhoto
import com.bebecup.app.domain.profile.BabyAge
import com.bebecup.app.ui.components.EmptyState
import com.bebecup.app.ui.components.MissingPhotosCard
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.Minus
import com.bebecup.app.ui.kit.PhotoPrint
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.QuiltPage
import com.bebecup.app.ui.kit.WoodButton
import com.bebecup.app.ui.kit.crooked
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.UiScreen
import kotlinx.coroutines.launch

/** 인화지 크기(인치)와 세로로 놓았을 때의 가로/세로 */
private val PRINT_SIZES = listOf("3x5" to 3f / 5f, "4x6" to 4f / 6f, "5x7" to 5f / 7f, "8x10" to 8f / 10f)
private const val ZZIXX_URL = "https://www.zzixx.com/"

/**
 * 인화함: photos kept for printing later. "인화하러 보내기" opens the system
 * share sheet so the parent picks the print app/site; BebeCup itself uploads
 * nothing.
 */
@Composable
fun PrintCartView(viewModel: BabyCupViewModel, cartPhotos: List<BabyPhoto>) {
    val context = LocalContext.current; val scope = rememberCoroutineScope()
    var preparing by remember { mutableStateOf(false) }; var message by remember { mutableStateOf<String?>(null) }; var confirmClear by remember { mutableStateOf(false) }
    LaunchedEffect(cartPhotos) { viewModel.findMissingPhotos(cartPhotos) }

    fun send() {
        preparing = true
        scope.launch {
            val prepared = PrintShare.prepare(context, cartPhotos); preparing = false
            if (prepared.uris.isEmpty()) { message = "사진을 열 수 없어 보낼 수 없어요. 사진첩에서 지워졌는지 확인해 주세요."; return@launch }
            if (prepared.skipped > 0) message = "열 수 없는 사진 ${prepared.skipped}장은 빼고 보냈어요."
            try { context.startActivity(PrintShare.shareIntent(prepared.uris, PrintShare.summary(prepared.photos))) } catch (e: ActivityNotFoundException) { message = "사진을 받을 수 있는 앱이 없어요." }
        }
    }

    QuiltPage(
        "print_cart_view", "인화함", { viewModel.navigateBack() }, if (cartPhotos.isEmpty()) null else "${cartPhotos.size}장 · 모두 ${cartPhotos.sumOf { it.printQuantity }}매",
        trailing = { if (cartPhotos.isNotEmpty()) PlainButton("비우기", { confirmClear = true }, style = onQuilt(MaterialTheme.typography.labelMedium)) },
        bottom = if (cartPhotos.isEmpty()) null else ({ FeltButton(if (preparing) "사진을 준비하고 있어요" else "인화하러 보내기", ::send, Modifier.fillMaxWidth().testTag("share_print_button"), enabled = !preparing, icon = Icons.Default.Share) }),
        spacing = 22.dp,
    ) {
        if (cartPhotos.isEmpty()) {
            item(key = "empty") { EmptyState(R.drawable.prop_envelope, "인화함이 비어 있어요", "월드컵에서 뽑은 사진이나 보관함 사진을 담아 두었다가 한 번에 인화하러 보내요.", turn = 5f) { FeltButton("보관함에서 고르기", { viewModel.navigateTo(UiScreen.BestBox) }) } }
            return@QuiltPage
        }
        if (viewModel.missingPhotoIds.isNotEmpty()) item(key = "missing") { MissingPhotosCard(viewModel.missingPhotoIds.size, viewModel::removeMissingPhotos) }
        items(cartPhotos, key = { it.id }) { photo ->
            PrintItem(photo, viewModel.ageOf(photo), { viewModel.updatePrintCartItem(photo, it, photo.printQuantity) }, { viewModel.updatePrintCartItem(photo, photo.printSize, it) }, { viewModel.removeFromPrintCart(photo) })
        }
        item(key = "where") {
            Column(Modifier.measured(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("고른 인화 앱이나 메신저로 사진을 넘겨 드려요.\n베베컵이 직접 올리지는 않아요.", style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                PlainButton("인화 사이트 찍스 열기", { try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ZZIXX_URL))) } catch (e: ActivityNotFoundException) { message = "브라우저를 열 수 없어요." } }, color = MaterialTheme.colorScheme.primary, style = onQuilt(MaterialTheme.typography.labelMedium))
            }
        }
    }

    message?.let { Ask(null, { message = null }, "확인", { message = null }, no = null) { Text(it) } }
    if (confirmClear) Ask("인화함을 비울까요?", { confirmClear = false }, "비우기", { viewModel.clearPrintCart(); confirmClear = false }) { Text("인화함 목록만 비워요. 사진과 보관함은 그대로예요.") }
}

/** 인화할 사진 한 장. 고른 크기에 맞춰 사진의 모양도 바뀐다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrintItem(photo: BabyPhoto, age: BabyAge?, onSize: (String) -> Unit, onQuantity: (Int) -> Unit, onRemove: () -> Unit) = Row(Modifier.measured(), Arrangement.spacedBy(18.dp), Alignment.CenterVertically) {
    var lying by remember(photo.id) { mutableStateOf(false) } // 가로로 찍은 사진은 종이도 눕힌다
    val paper = PRINT_SIZES.firstOrNull { it.first == photo.printSize }?.second ?: (4f / 6f); val shape by animateFloatAsState(if (lying) 1f / paper else paper, label = "paper"); val big by animateFloatAsState(when (photo.printSize) { "3x5" -> 0.80f; "4x6" -> 0.88f; "5x7" -> 0.94f; else -> 1f }, label = "size")
    Box(Modifier.width(132.dp), Alignment.Center) {
        if (photo.printQuantity > 1) PhotoPrint(photo.uriString, Modifier.width(128.dp * big), crooked(photo.id + 7, 4f) + 4f, shape, border = 6.dp)
        PhotoPrint(photo.uriString, Modifier.width(128.dp * big), crooked(photo.id), shape, border = 6.dp, lift = 4.dp, onShape = { lying = it > 1.05f })
    }
    Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
        if (age != null) Text(age.longLabel, Modifier.testTag("print_item_age"), style = onQuilt(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.onBackground)
        FlowRow(Modifier.widthIn(max = 300.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = if (LocalConfiguration.current.screenWidthDp < 430) 2 else 4) { PRINT_SIZES.forEach { (size, _) -> ClothTag(size, size == photo.printSize, { onSize(size) }) } }
        Row(verticalAlignment = Alignment.CenterVertically) {
            WoodButton(Minus, "한 장 줄이기", { onQuantity(photo.printQuantity - 1) }, side = 40.dp, enabled = photo.printQuantity > 1)
            Text("${photo.printQuantity}매", Modifier.width(56.dp), style = onQuilt(MaterialTheme.typography.titleMedium), color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
            WoodButton(Icons.Default.Add, "한 장 늘리기", { onQuantity(photo.printQuantity + 1) }, side = 40.dp, enabled = photo.printQuantity < 99)
        }
        PlainButton("인화함에서 빼기", onRemove, Modifier.padding(start = 0.dp), MaterialTheme.colorScheme.onSurfaceVariant, onQuilt(MaterialTheme.typography.labelSmall))
    }
}
