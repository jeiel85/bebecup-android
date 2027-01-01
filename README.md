<div align="center">

<img src="fastlane/metadata/android/ko-KR/images/featureGraphic/featureGraphic.png" alt="누빔 이불 위에 놓인 아기 사진들. 베베컵, 아기 사진 월드컵" width="820" />

# 베베컵 · Bebecup

쌓인 아기 사진에서 베스트를 추리고, 가족이 월드컵으로 한 장을 뽑아 인화까지 이어 주는 Android 앱
*Find the best of your baby photos, then pick one together.*

[웹사이트](https://jeiel85.github.io/bebecup-android/) ·
[내려받기](https://github.com/jeiel85/bebecup-android/releases/latest) ·
[개인정보처리방침](https://jeiel85.github.io/bebecup-android/privacy/) ·
[변경 기록](CHANGELOG.md)

</div>

## 무엇을 하나요

1. **쌓이면 알립니다.** 살펴보지 않은 사진이 스무 장을 넘거나 새 달이 되면 알립니다. 사진은 열어 보지 않고 수만 셉니다.
2. **먼저 추립니다.** 흔들리거나 눈을 감은 사진, 비슷하게 여러 장 찍은 사진을 빼고 후보를 고릅니다. 보관함에 담을지는 부모가 정합니다.
3. **가족이 뽑습니다.** 두 장씩 겨루는 4강·8강·16강 월드컵으로 한 장을 남깁니다. 아이가 둘 이상이면 얼굴로 나누어 아이별로 열 수 있습니다(선택 기능).
4. **인화로 이어집니다.** 뽑은 사진의 크기와 장수를 정해 두었다가 원하는 인화 앱이나 사이트로 보냅니다. 베베컵이 사진을 올리거나 주문하지는 않습니다.

사진은 기기 안에서만 살펴봅니다. 광고·분석·추적 SDK가 없고, 예시 사진을 보관함에 넣지 않습니다.

## 화면

<p>
  <img src="fastlane/metadata/android/ko-KR/images/phoneScreenshots/1_duel_day.png" alt="두 사진이 겨루는 월드컵" width="200" />
  <img src="fastlane/metadata/android/ko-KR/images/phoneScreenshots/2_home_day.png" alt="첫 화면" width="200" />
  <img src="fastlane/metadata/android/ko-KR/images/phoneScreenshots/3_result_day.png" alt="추천 후보" width="200" />
  <img src="fastlane/metadata/android/ko-KR/images/phoneScreenshots/8_duel_later_night.png" alt="어두운 화면의 월드컵" width="200" />
</p>

화면과 스토어 그림에 나오는 아기는 모두 삽화입니다.

## 기술

| 항목 | 내용 |
| --- | --- |
| 언어·UI | Kotlin, Jetpack Compose, Material 3 |
| 사진과 이불 | OpenGL ES 3.0(`TextureView`). 셰이더는 `app/src/main/assets/blanket`, 쓸 수 없는 기기에서는 Compose Canvas로 같은 장면을 그립니다 |
| 저장 | Room, SharedPreferences |
| 사진 살펴보기 | Google ML Kit 얼굴 인식, TensorFlow Lite(SFace, 선택 기능) |
| 백그라운드 | WorkManager |
| 시험 | JUnit, Robolectric, Roborazzi |
| `applicationId` | `com.bebecup.app` (시험판은 `.debug`가 붙습니다) |
| `minSdk` / `targetSdk` | 24 (Android 7.0) / 36 |

버전은 [`app/build.gradle.kts`](app/build.gradle.kts)와 [CHANGELOG.md](CHANGELOG.md)에서 봅니다.

### 이불 위의 장면

- `ui/blanket` — 장면. `DuelScene`(월드컵)과 `LooseScene`(늘어놓은 사진)이 화면 스레드에서 자리와 움직임을 셈하고, 값만 담은 `Frame`을 `BlanketRenderer`에 넘깁니다.
- `ui/kit` — 천·펠트·나무로 된 단추와 판, 인화 사진.
- `tools/blanket` — 이불·천·소품·아이콘 그림을 만들고, 앱과 같은 셰이더로 장면을 PC에서 그려 보는 도구(`preview.py`).

## 빌드

[Android Studio](https://developer.android.com/studio)에서 이 디렉터리를 열어 import한 뒤 에뮬레이터나 실제 기기로 실행합니다.

배포 채널마다 빌드가 다릅니다(`play`: Google Play AAB, `github`: GitHub Releases APK). 서명 키가 달라 서로 덮어 설치할 수 없습니다.

```bash
# Debug
./gradlew :app:assemblePlayDebug      # 또는 :app:assembleGithubDebug

# Unsigned release (검증용)
./gradlew :app:bundlePlayRelease :app:assembleGithubRelease

# Play 업로드용 AAB를 dist/에 준비 (태그 vX.Y.Z 릴리스 워크플로가 서명한 산출물)
scripts/play-bundle.sh X.Y.Z
```

### 릴리스와 Play 업로드

태그 `vX.Y.Z`를 푸시하면 `Android Build` 워크플로가 GitHub Release를 만들고, 이어서 `play-alpha` 작업이 Play AAB를 **비공개 테스트 - Alpha**에 올립니다. 이 작업은 GitHub 환경 `play`에서 돌아 Actions 화면에서 승인해야 시작합니다. 점검(dry run)이나 다시 올리기는 수동 실행 전용 `Play Release (manual)` 워크플로(`play-release.yml`)로 하며, 태그 푸시로는 돌지 않아 같은 버전이 두 번 올라가지 않습니다. 태그로 CI가 올린 버전은 로컬 스크립트나 Play Console에서 다시 올리지 않습니다. 자세한 절차는 [docs/RELEASE.md](docs/RELEASE.md)의 "자동 업로드"를 참고하세요.

### 릴리즈 서명

채널마다 키가 다릅니다. Play 빌드는 `release-signing.properties`의 `BEBECUP_RELEASE_*`(Play 업로드 키), GitHub APK는 `.keystore/github-release-signing.properties`의 `BEBECUP_GITHUB_*`로 서명합니다. 자세한 절차는 [docs/RELEASE.md](docs/RELEASE.md)를 참고하세요.

```properties
BEBECUP_GITHUB_STORE_FILE=.keystore/bebecup-github-release.p12
BEBECUP_GITHUB_STORE_PASSWORD=...
BEBECUP_GITHUB_KEY_ALIAS=bebecup-github
BEBECUP_GITHUB_KEY_PASSWORD=...
```

> `.keystore/`와 `release-signing.properties`는 `.gitignore`로 커밋이 차단됩니다.

## 디렉터리 구조

```
.
├── app/                       # Android 앱 모듈 (Compose)
├── docs/
│   ├── index.html             # 소개 페이지(GitHub Pages)
│   ├── assets/                # 소개 페이지의 그림과 글꼴
│   ├── privacy/index.html     # 개인정보처리방침 (공개 URL)
│   ├── RELEASE.md             # 릴리즈 서명/제출 절차
│   ├── PLAY_CONSOLE_INITIAL_REGISTRATION.md
│   └── PRIVACY_POLICY_DRAFT.md
├── fastlane/metadata/android/ # Play Console 메타데이터 (ko-KR, en-US)
│   ├── ko-KR/ ...
│   └── en-US/ ...
├── fastlane/scripts/          # Play Store 그림을 만드는 스크립트
├── tools/blanket/             # 이불·천·소품·아이콘 그림 도구와 셰이더 미리보기
└── .keystore/                 # 업로드 키스토어 (gitignored)
```

## 개인정보 보호

베베컵은 사진 파일, 사진 URI, 얼굴 인식 결과, 얼굴 특징값, 아이 정보, 위치 정보, 연락처, 계정 정보를 **외부로 전송하지 않습니다**. 아이 얼굴 구분을 켜면 얼굴 구분 모델 파일(약 10MB)을 GitHub 릴리스에서 한 번 받습니다. 얼굴 인식에 쓰는 Google ML Kit은 기능 성능·사용 지표(기기 모델, 앱 버전, 처리 시간 등)를 Google에 보낼 수 있습니다. 자세한 사항은 [개인정보처리방침](https://jeiel85.github.io/bebecup-android/privacy/)에 정리되어 있습니다.

## 글꼴

[SUITE](https://sun.fo/suite/)와 [개구](https://fonts.google.com/specimen/Gaegu)를 씁니다. 둘 다 SIL Open Font License 1.1이며 전문은 `app/src/main/assets/licenses`에 있습니다.

## 문의

- 개발자: **Yongeun Park**
- 이메일: <pedaiah85@gmail.com>

---

<sub>© 2026–2027 Yongeun Park. 모든 권리 보유. 베베컵 · Bebecup is an unaffiliated personal project.</sub>
