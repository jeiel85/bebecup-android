package com.bebecup.app.ui.children

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bebecup.app.ai.faceid.FaceIdModelStore
import com.bebecup.app.ui.kit.Ask
import com.bebecup.app.ui.kit.Beads
import com.bebecup.app.ui.kit.Caption
import com.bebecup.app.ui.kit.FeltButton
import com.bebecup.app.ui.kit.GauzePanel
import com.bebecup.app.ui.kit.PlainButton
import com.bebecup.app.ui.kit.measured
import com.bebecup.app.ui.viewmodel.BabyCupViewModel
import com.bebecup.app.ui.viewmodel.FaceIdState
import java.util.Locale

/** "9.9MB" for the face-ID model download. */
val FACE_ID_MODEL_SIZE_LABEL: String = String.format(Locale.ROOT, "%.1fMB", FaceIdModelStore.SIZE_BYTES / 1_000_000.0)

/** 아이 얼굴 구분: whether the model is here, the download, and turning it off. Shown in 설정 and on 우리 아이들. */
@Composable
fun FaceIdCard(viewModel: BabyCupViewModel, modifier: Modifier = Modifier) {
    var confirmingDelete by remember { mutableStateOf(false) }; val state = viewModel.faceIdState; val idle = !viewModel.faceIdBusy && !viewModel.aiIsScanning
    GauzePanel(modifier.measured().testTag("face_id_card")) {
        Text("아이 얼굴 구분", style = MaterialTheme.typography.titleMedium)
        val status = when (state) {
            FaceIdState.NOT_INSTALLED -> "아이가 둘 이상이면 켜 주세요. 사진마다 어느 아이인지 나눠서, 아이별로 월드컵을 열 수 있어요."
            FaceIdState.DOWNLOADING -> viewModel.faceIdProgress?.let { "받는 중이에요 ${(it * 100).toInt()}%" } ?: "받는 중이에요"
            FaceIdState.READY -> if (viewModel.faceIdBusy) "보관한 사진에서 얼굴을 살펴보는 중이에요" else "켜져 있어요."
            FaceIdState.FAILED -> "받지 못했어요. 인터넷에 연결한 뒤 다시 받아 주세요."
            FaceIdState.UNAVAILABLE -> "이 기기에서는 얼굴 구분을 실행하지 못했어요. Google Play 서비스를 업데이트한 뒤 다시 시도해 주세요."
        }
        Text(status, Modifier.testTag("face_id_status"), style = MaterialTheme.typography.bodyMedium)
        if (state == FaceIdState.DOWNLOADING) Beads(viewModel.faceIdProgress) else if (state == FaceIdState.READY && viewModel.faceIdBusy) Beads(null)
        when (state) {
            FaceIdState.NOT_INSTALLED, FaceIdState.FAILED -> FeltButton(if (state == FaceIdState.FAILED) "다시 받기" else "켜기 (${FACE_ID_MODEL_SIZE_LABEL} 받기)", { viewModel.downloadFaceIdModel() }, Modifier.fillMaxWidth().testTag("face_id_download_btn"))
            FaceIdState.UNAVAILABLE -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { FeltButton("다시 시도", { viewModel.retryFaceId() }, Modifier.fillMaxWidth()); PlainButton("받은 파일 지우기", { confirmingDelete = true }, color = MaterialTheme.colorScheme.onSurfaceVariant, enabled = idle) }
            FaceIdState.READY -> PlainButton("끄고 받은 파일 지우기", { confirmingDelete = true }, Modifier.align(Alignment.End).testTag("face_id_delete_btn"), MaterialTheme.colorScheme.onSurfaceVariant, enabled = idle)
            FaceIdState.DOWNLOADING -> Unit
        }
        Caption("얼굴 구분은 이 기기 안에서만 해요. 사진과 얼굴 정보는 밖으로 보내지 않아요. 받는 파일은 OpenCV의 SFace 얼굴 구분 모델이에요. 닮은 형제자매는 헷갈릴 수 있어서, 확실하지 않은 얼굴은 누구인지 물어봐요.")
    }
    if (confirmingDelete) Ask("아이 얼굴 구분을 끌까요?", { confirmingDelete = false }, "끄기", { confirmingDelete = false; viewModel.deleteFaceIdModel() }) {
        Text("받은 파일(${FACE_ID_MODEL_SIZE_LABEL})을 지워요. 지금까지 나눈 사진과 아이 이름은 그대로 남고, 새 사진은 다시 켤 때까지 나누지 않아요. 얼굴 정보까지 지우려면 설정의 개인정보에서 분석 데이터를 지워 주세요.")
    }
}
