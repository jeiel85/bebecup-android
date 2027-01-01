package com.bebecup.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.bebecup.app.BuildConfig
import com.bebecup.app.domain.nudge.NudgePolicy
import com.bebecup.app.domain.profile.CalendarDate
import com.bebecup.app.ui.ai.CurationToggles
import com.bebecup.app.ui.children.FaceIdCard
import com.bebecup.app.ui.components.rememberNudgeOptIn
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.Beads
import com.bebecup.app.ui.kit.Caption
import com.bebecup.app.ui.kit.ClothTag
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzeButton
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.QuiltColumn
import com.bebecup.app.ui.kit.ToggleRow
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.kit.onQuilt
import com.bebecup.app.ui.theme.ThemeMode
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.FaceModelState
import com.bebecup.app.ui.viewmodel.UiScreen
import com.bebecup.app.update.UpdateChannel
import com.bebecup.app.update.UpdateStatus
import com.bebecup.app.update.VersionParticles
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: BabyCupViewModel) {
    var showDeleteConfirm by remember { mutableStateOf(false) }; var deleted by remember { mutableStateOf(false) }; val optIn = rememberNudgeOptIn(viewModel)

    QuiltColumn("settings_view", "설정", { viewModel.navigateBack() }, spacing = 18.dp) {
        Section("우리 아이들") {
            val ages = viewModel.agesToday().toMap()
            if (viewModel.children.isEmpty()) Caption("이름과 생일을 알려 주시면 사진마다 몇 개월 때인지 적어 드려요. 아이가 여럿이면 아이별로 월드컵을 열 수 있어요.")
            viewModel.children.forEach { child ->
                val birth = CalendarDate.parse(child.birthDate)
                Text(listOfNotNull(child.name, birth?.let { "${it.year}년 ${it.month}월 ${it.day}일생" }, ages[child]?.let { "오늘 ${it.longLabel}" }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            }
            GauzeButton(if (viewModel.children.isEmpty()) "아이 정보 입력" else "아이 정보·얼굴 이름 고치기", { viewModel.navigateTo(UiScreen.Children) }, Modifier.fillMaxWidth().testTag("settings_baby_profile_btn"))
            Caption("이 기기 안에만 저장되고, 휴대폰의 Google 백업에 다른 앱 데이터와 함께 들어갈 수 있어요.")
        }
        FaceIdCard(viewModel)
        Section("알림") {
            ToggleRow("사진이 쌓이거나 새 달이 되면 알리기", viewModel.nudgeEnabled) { enable -> if (enable) optIn.request() else viewModel.updateNudgeEnabled(false) }
            Caption(
                if (optIn.declined.value) "알림 권한이 있어야 켤 수 있어요. 휴대폰 설정 > 앱 > 베베컵에서 허용해 주세요."
                else "확인 안 한 사진이 ${NudgePolicy.UNSORTED_THRESHOLD}장 넘게 쌓이면 ${NudgePolicy.MIN_INTERVAL_DAYS}일에 한 번까지만 알려 드려요. 매달 초에는 지난달에 찍어 보관한 사진이 2장 이상이면 이달의 월드컵을 한 번 알려 드려요. " +
                    "사진은 열어 보지 않고 수만 세요. 사진 접근이 '선택한 사진만'이면 쌓인 수를 셀 수 없어 이달의 월드컵만 알려 드려요.",
            )
        }
        Section("베스트를 고르는 기준") { CurationToggles(viewModel) }
        Section("화면") { FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) { ThemeMode.entries.forEach { mode -> ClothTag(mode.label, mode == viewModel.themeMode, { viewModel.updateThemeMode(mode) }, Modifier.testTag("settings_theme_${mode.storageKey}")) } } }
        FaceModelSection(viewModel)
        UpdateSection()
        Section("개인정보") {
            Caption("사진 분석과 아이 얼굴 구분은 모두 이 기기 안에서만 해요. 사진·분석 결과·얼굴 정보는 밖으로 나가지 않고, 광고·추적 도구도 쓰지 않아요. 얼굴 인식에 쓰는 Google ML Kit은 기능 사용 지표(기기 모델, 앱 버전 등)를 Google에 보낼 수 있어요.")
            GauzeButton("저장된 분석 데이터 모두 지우기", { showDeleteConfirm = true }, Modifier.fillMaxWidth().testTag("settings_delete_data_btn"))
            if (deleted) Caption("분석 데이터를 모두 지웠어요.")
        }
        Text("베베컵 ${BuildConfig.VERSION_NAME} · ${UpdateChannel.LABEL} 배포본\n글꼴 SUITE, 개구 (SIL Open Font License 1.1)", Modifier.measured().padding(horizontal = 8.dp), style = onQuilt(MaterialTheme.typography.bodySmall), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (showDeleteConfirm) Ask("분석 데이터를 지울까요?", { showDeleteConfirm = false }, "지우기", { viewModel.deleteAllAnalysisData(); showDeleteConfirm = false; deleted = true }) {
        Text("저장된 분석 결과·묶음·세션 기록과 얼굴 정보(어느 사진에 어느 아이가 있는지 포함)를 모두 지워요. 사진 원본과 보관함, 아이 이름과 생일은 그대로예요.")
    }
}

/**
 * Play build: the face model behind "베베컵에게 맡기기" comes from Google Play
 * services the first time, so show whether it is here and let the parent fetch
 * it now (e.g. on Wi-Fi). GitHub build: the model is inside the app.
 */
@Composable
private fun FaceModelSection(viewModel: BabyCupViewModel) {
    LaunchedEffect(Unit) { viewModel.refreshFaceModelState() }; val state = viewModel.faceModelState; val bundled = viewModel.faceModelBundled
    Section("얼굴 인식 기능") {
        val status = when (state) {
            FaceModelState.UNKNOWN, FaceModelState.CHECKING -> "확인하는 중이에요"
            FaceModelState.READY -> if (bundled) "앱에 들어 있어요. 따로 받을 필요가 없어요." else "준비됐어요."
            FaceModelState.NOT_INSTALLED -> "아직 받지 않았어요. 처음 '베베컵에게 맡기기'를 할 때 자동으로 받아요."
            FaceModelState.DOWNLOADING -> viewModel.faceModelProgress?.let { "받는 중이에요 ${(it * 100).toInt()}%" } ?: "받는 중이에요"
            FaceModelState.FAILED -> "받지 못했어요. 인터넷에 연결한 뒤 다시 받아 주세요."
            FaceModelState.UNAVAILABLE -> "Google Play 서비스를 확인할 수 없어요. Play 서비스가 없거나 꺼진 기기에서는 쓸 수 없어요."
        }
        Text(status, Modifier.testTag("settings_face_model_status"), style = MaterialTheme.typography.bodyMedium)
        if (state == FaceModelState.DOWNLOADING) Beads(viewModel.faceModelProgress)
        if (state == FaceModelState.NOT_INSTALLED || state == FaceModelState.FAILED || state == FaceModelState.UNAVAILABLE) {
            GauzeButton(if (state == FaceModelState.UNAVAILABLE) "다시 확인" else "지금 받기", { if (state == FaceModelState.UNAVAILABLE) viewModel.refreshFaceModelState() else viewModel.installFaceModelNow() }, Modifier.fillMaxWidth().testTag("settings_face_model_btn"))
        }
        Caption("Google ML Kit 얼굴 인식이에요. " + (if (bundled) "" else "앱을 작게 유지하려고 이 기능만 Google Play 서비스에서 한 번 받아요. ") + "흔들림·밝기·눈 감김·표정을 기기 안에서 판단하고, 사진은 밖으로 보내지 않아요.")
    }
}

@Composable
private fun UpdateSection() {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val status = UpdateChannel.rememberStatus(); val isPlay = UpdateChannel.LABEL == "Google Play"
    Section("앱 업데이트") {
        val line = when (status) {
            UpdateStatus.Unknown -> "지금 베베컵 ${BuildConfig.VERSION_NAME}을 쓰고 있어요."
            UpdateStatus.Checking -> "새 버전이 있는지 확인하는 중이에요"
            UpdateStatus.UpToDate -> "최신 버전(${BuildConfig.VERSION_NAME})을 쓰고 있어요."
            is UpdateStatus.CheckFailed -> status.reason
            is UpdateStatus.Available -> status.versionName?.let { "새 버전 ${VersionParticles.subject(it)} 나왔어요." } ?: "새 버전이 나왔어요."
            is UpdateStatus.Downloading -> status.progress?.let { "받는 중이에요 ${(it * 100).toInt()}%" } ?: "받는 중이에요"
            is UpdateStatus.ReadyToInstall -> "다 받았어요. '설치'를 눌러 주세요."
            is UpdateStatus.Installing -> "설치하는 중이에요. Android가 물어보면 '업데이트'를 눌러 주세요."
            is UpdateStatus.DownloadFailed -> status.reason
        }
        Text(line, Modifier.testTag("settings_update_status"), style = MaterialTheme.typography.bodyMedium)
        when (status) {
            is UpdateStatus.Available, is UpdateStatus.DownloadFailed, is UpdateStatus.ReadyToInstall ->
                FeltButton(if (status is UpdateStatus.ReadyToInstall) "설치" else if (isPlay) "Play 스토어에서 업데이트" else "업데이트 받기", { UpdateChannel.startUpdate(context) }, Modifier.fillMaxWidth().testTag("settings_update_btn"))
            is UpdateStatus.Installing -> Beads(null)
            is UpdateStatus.Downloading -> Beads(status.progress)
            else -> GauzeButton("업데이트 확인", { scope.launch { UpdateChannel.checkNow(context) } }, Modifier.fillMaxWidth().testTag("settings_update_check_btn"), enabled = status != UpdateStatus.Checking)
        }
        UpdateChannel.AutoUpdateOptions()
        Caption(UpdateChannel.SETTINGS_CAPTION)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = GauzePanel(Modifier.measured()) { Text(title, style = MaterialTheme.typography.titleMedium); content() }
