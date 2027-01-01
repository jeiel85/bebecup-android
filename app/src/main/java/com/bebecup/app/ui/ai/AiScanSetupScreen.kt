package com.bebecup.app.ui.ai

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bebecup.app.R
import com.bebecup.app.data.media.PhotoAccess
import com.bebecup.app.data.prefs.BebecupPrefs
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.Prop
import com.bebecup.app.ui.kit.QuiltColumn
import com.bebecup.app.ui.kit.ToggleRow
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.viewmodel.BabyCupViewModel

/** ① 정리하기: choose which photos BebeCup looks at, then start the on-device pass. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiScanSetupScreen(viewModel: BabyCupViewModel) {
    val context = LocalContext.current; var showPermissionRationale by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ -> if (PhotoAccess.canReadPhotos(context)) viewModel.startAiCuration() else showPermissionRationale = true }
    fun launchScan() { if (PhotoAccess.canReadPhotos(context)) viewModel.startAiCuration() else permissionLauncher.launch(PhotoAccess.requestPermissions) }

    QuiltColumn("ai_scan_setup_view", "베스트 골라보기", { viewModel.navigateBack() }, bottom = { FeltButton("베베컵에게 맡기기", ::launchScan, Modifier.fillMaxWidth().testTag("start_ai_curation_btn"), enabled = !viewModel.aiIsScanning) }, spacing = 20.dp) {
        Row(Modifier.measured(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Text("흔들리거나 눈 감은 사진은 빼고 후보를 추려 드려요. 마지막에 고르는 사람은 부모예요.", Modifier.weight(1f), style = onQuilt(MaterialTheme.typography.bodyLarge), color = MaterialTheme.colorScheme.onBackground)
            Prop(R.drawable.prop_camera, Modifier.size(138.dp, 124.dp), 7f)
        }
        Column(Modifier.measured(), Arrangement.spacedBy(8.dp)) {
            Text("어느 사진을 볼까요?", style = onQuilt(MaterialTheme.typography.titleLarge), color = MaterialTheme.colorScheme.onBackground)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((days, label) in listOf(BebecupPrefs.SCAN_SINCE_LAST_REVIEW to if (viewModel.lastReviewedAtMillis > 0L) "지난 정리 이후" else "최근 2주", 7 to "최근 7일", 30 to "최근 30일")) ClothTag(label, viewModel.aiScanRangeDays == days, { viewModel.updateScanRangeDays(days) })
            }
        }
        GauzePanel(Modifier.measured(), PaddingValues(horizontal = 22.dp, vertical = 14.dp), spacing = 4.dp) { CurationToggles(viewModel) }
        Text("사진은 이 기기 안에서만 살펴봐요. 밖으로 나가지 않아요.", Modifier.padding(horizontal = 8.dp), style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
    if (showPermissionRationale) Ask("사진을 볼 수 있게 허용해 주세요", { showPermissionRationale = false }, "확인", { showPermissionRationale = false }, no = null) { Text("최근 사진을 이 기기 안에서만 살펴봐요. 사진은 밖으로 나가지 않아요. 허용하지 않아도 보관함의 '사진첩에서 담기'로 직접 고를 수 있어요.") }
}

/** 고르는 기준 세 가지. 맡기기 전 화면과 설정에서 함께 쓴다. */
@Composable
fun CurationToggles(viewModel: BabyCupViewModel) {
    ToggleRow("자는 사진도 좋은 사진으로 보기", viewModel.aiSleepingModeEnabled, onChange = viewModel::updateSleepingMode)
    ToggleRow("비슷한 사진은 한 장만 추천", viewModel.aiSimilarOnly, onChange = viewModel::updateSimilarOnly)
    ToggleRow("흔들린 사진은 추천에서 빼기", viewModel.aiExcludeBlurry, onChange = viewModel::updateExcludeBlurry)
}
