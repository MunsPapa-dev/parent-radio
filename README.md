# 📻 우리집 라디오 (parents-radio)

부모님이 쓰시기 편한 **가족 전용 안드로이드 라디오 앱**입니다.
광고·팝업·로그인이 전혀 없고, 큰 글씨와 큰 버튼 하나로 KBS · MBC · SBS의 지상파 라디오 9개 채널을 들을 수 있습니다.

- 화면 하나에 모든 기능 (지금 듣는 방송 + 큰 재생/멈춤 버튼 + 취침 예약 + 채널 9개)
- 잠금 화면·알림창·이어폰 버튼으로 재생/멈춤 가능 (백그라운드 재생)
- 전화가 오거나 이어폰을 빼면 자동으로 멈춤
- 취침 예약: 끄기 / 30분 / 60분 (화면을 꺼도 동작)
- 마지막으로 들은 방송을 기억해서, 앱을 다시 열면 그 방송을 큰 버튼 하나로 이어 듣기
- 인터넷이 끊기거나 방송에 연결이 안 되면 큰 글씨의 한국어 안내 + "다시 시도" 버튼

---

## v1.2.0 새 기능 (2026-12-25)

- **노래를 꾹 누르면 메뉴가 열려요**: 노래 제목을 길게 누르면 큰 글씨 메뉴 창이 뜹니다.
  - **⭐ 애창곡 등록 / 해제** — 애창곡으로 표시해 두고 모아 듣기
  - **🔁 1곡 반복재생 / 끄기** — 그 노래 한 곡만 계속 되풀이 (지금 듣는 노래 카드의 `🔁 1곡 반복 중` 표시를 눌러도 꺼져요)
  - **🙈 듣지 않기 / 🔊 다시 듣기** — 파일은 그대로 두고 재생만 되지 않게 함 (목록에는 흐리게 `듣지 않기` 표시로 남음)
  - **🗑 삭제** — 확인 창을 거쳐 노래 파일을 휴대폰에서 완전히 삭제
- **`⭐ 애창곡` 버튼**: `전체 재생` · `랜덤 재생` 옆에 추가 — 애창곡으로 등록한 곡만 모아서 재생합니다.
- `전체 재생` · `랜덤 재생` · `애창곡` 재생에서는 **듣지 않기**로 설정한 노래가 자동으로 빠집니다. 듣지 않기로 한 노래를 짧게 누르면 재생되지 않고 안내가 나와요.

---

## v1.1.0 새 기능 (2026-12-25)

- **`라디오` | `트로트` 탭**: 화면 위의 큰 탭 버튼으로 오가요.
- **트로트(내 노래) 탭**: 휴대폰에 저장된 노래를 검색·가수별로 찾고 **전체 재생**·**랜덤 재생**·이전/다음 곡으로 들어요. 인터넷 없이 재생(0 MB)되고 백그라운드·잠금화면·전화 일시정지·취침 예약이 라디오와 똑같이 동작해요.
- **음악 내려받기**: 트로트 탭의 **음악 내려받기** 버튼에서
  - ① 구글 드라이브 공유 링크(또는 ZIP 주소)를 음악팩으로 등록해 **모두 내려받기** / **받기**
  - ② 휴대폰에 받아 둔 ZIP 파일을 골라 추가(**ZIP 파일에서 추가**)
  - ③ 저장된 곡 수·용량 확인, 확인을 거친 **전체 삭제**
- **업데이트 확인**: 위쪽 **업데이트 확인** 버튼을 누르면 GitHub의 최신 릴리스와 비교해 최신 버전이면 안내만, 새 버전이 있으면 앱에서 바로 내려받아 설치 화면으로 넘겨요.

> 음악 파일은 저작권 보호 대상이라 GitHub 저장소/APK에는 포함되지 않습니다. 가족이 음악팩 주소를 등록하거나 ZIP 파일을 넣어 주세요.
> 노래는 앱 전용 폴더(`Android/data/com.moonyeonsig.parentsradio/files/Music/우리집라디오`)에 저장돼 저장소 권한 없이 동작합니다.
> 최신 릴리스: https://github.com/MunsPapa-dev/parent-radio/releases/latest

---

## 1. 포함된 채널 (9개)

| # | 방송사 | 채널 | 주파수(서울·수도권 기준) | 스트림 받아오는 곳 |
|---|--------|------|--------------------------|--------------------|
| 1 | KBS | KBS 제1라디오 | 97.3 MHz | KBS 온에어 API (`channel_code=21`) |
| 2 | KBS | KBS 제2라디오 (해피FM) | 106.1 MHz | KBS 온에어 API (`channel_code=22`) |
| 3 | KBS | KBS 클래식FM | 93.1 MHz | KBS 온에어 API (`channel_code=24`) |
| 4 | KBS | KBS 쿨FM | 89.1 MHz | KBS 온에어 API (`channel_code=25`) |
| 5 | MBC | MBC 표준FM | 95.9 MHz | MBC mini API (`channel=sfm`) |
| 6 | MBC | MBC FM4U | 91.9 MHz | MBC mini API (`channel=mfm`) |
| 7 | MBC | MBC 올댓뮤직 | 인터넷 전용(DMB) | MBC mini API (`channel=chm`) |
| 8 | SBS | SBS 러브FM | 103.5 MHz | SBS 온에어 API (`lovepc/lovefm`) |
| 9 | SBS | SBS 파워FM | 107.7 MHz | SBS 온에어 API (`powerpc/powerfm`) |

> 스트림 주소에는 방송사가 발급한 임시 토큰이 들어 있어 오래 저장하면 만료됩니다.
> 그래서 앱은 **재생을 시작할 때마다** 방송사 API를 호출해 새 주소를 받아옵니다.
> (KBS는 JSON의 `channel_item[0].service_url`, MBC·SBS는 평문으로 `.m3u8` 주소가 돌아옵니다.)

주파수는 화면에 참고용으로 보여 주는 값이며(서울·수도권 기준), 실제 재생은 인터넷 스트림으로 이뤄지므로 전국 어디서나 같은 방송을 들을 수 있습니다.
(MBC 올댓뮤직은 FM 주파수가 없는 인터넷·DMB 전용 채널입니다.)

---

## 2. 프로젝트 구성

```
parents-radio/
├── .github/workflows/build-apk.yml     # GitHub Actions 로 APK 자동 빌드
├── build.gradle.kts                    # 루트 Gradle 설정
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml              # 라이브러리·버전 모음
│   └── wrapper/gradle-wrapper.properties  # Gradle 8.9
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/moonyeonsig/parentsradio/
│       │   ├── MainActivity.kt                 # 화면 진입점 (Compose)
│       │   ├── data/
│       │   │   ├── RadioChannel.kt             # 채널 모델
│       │   │   ├── RadioChannels.kt            # 채널 9개 목록
│       │   │   ├── StreamUrlResolver.kt        # 방송사 API → .m3u8 주소 받아오기
│       │   │   └── LastChannelStore.kt         # 마지막 채널 SharedPreferences 저장
│       │   ├── playback/
│       │   │   ├── RadioStateStore.kt          # 화면·서비스 공용 상태(StateFlow)
│       │   │   └── RadioPlaybackService.kt     # MediaSessionService + ExoPlayer + 취침 예약
│       │   └── ui/
│       │       ├── RadioViewModel.kt
│       │       ├── RadioScreen.kt              # 큰 글씨 고대비 Compose 화면
│       │       └── theme/ (Color.kt, Theme.kt)
│       └── res/
│           ├── drawable/ (아이콘, 런처 아이콘)
│           ├── mipmap-anydpi-v26/ (적응형 런처 아이콘)
│           └── values/ (strings.xml, colors.xml, themes.xml)
├── tools/check_streams.py              # 9개 채널 스트림 상태 확인 스크립트
└── README.md
```

### 사용 기술

- Kotlin 2.0.21 · Jetpack Compose (BOM 2024.12.01) · Material 3
- Media3 ExoPlayer 1.5.1 (`media3-exoplayer`, `media3-exoplayer-hls`, `media3-session`, `media3-ui`)
- Android Gradle Plugin 8.7.3 · Gradle 8.9 · JDK 17
- `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26` (Android 8.0 이상)
- 네트워크는 표준 `HttpURLConnection` + `org.json` 만 사용 (OkHttp 등 추가 의존성 없음)

---

## 3. 방법 A — GitHub Actions로 Android Studio 없이 APK 만들기

컴퓨터에 개발 도구가 없어도, 브라우저만으로 APK 파일을 만들 수 있습니다.

1. **GitHub 계정**으로 github.com에 로그인하고, **New repository**를 눌러 새 저장소를 만듭니다.
   - 이름 예: `parents-radio`
   - 공개(Public)로 만드는 것을 권장합니다. (비공개(Private)도 무료 사용 한도 안에서 동작합니다.)
   - "Add a README file" 등 다른 항목은 체크하지 않아도 됩니다.
2. 새 저장소 화면에서 **Add file → Upload files** 를 누르고,
   이 폴더(`parents-radio`)의 **안에 있는 모든 파일과 폴더**(`app`, `gradle`, `.github`, `build.gradle.kts` 등)를 끌어다 놓습니다.
   - ⚠️ 맨 바깥의 `parents-radio` 폴더 자체가 아니라, **그 안의 내용물**을 올려야 합니다.
   - 숨김 폴더 `.github` 가 업로드에 빠지지 않도록 주의하세요. (빠지면 Actions 탭에 워크플로가 나타나지 않습니다.)
   - 브라우저에서 숨김 폴더가 보이지 않으면, "choose your files" 로 파일을 고르거나 아래 git 명령을 이용하세요.
     ```bash
     cd parents-radio
     git init
     git add -A
     git commit -m "우리집 라디오 첫 버전"
     git branch -M main
     git remote add origin https://github.com/<내아이디>/parents-radio.git
     git push -u origin main
     ```
3. 업로드가 끝나면 **Actions** 탭 → 왼쪽의 **Build Debug APK** → **Run workflow** 를 눌러 실행합니다.
   (그냥 파일을 올리기만 해도 자동으로 한 번 실행됩니다.)
4. 2~5분쯤 기다린 뒤, 초록색 체크가 뜬 실행 결과 페이지의 맨 아래 **Artifacts** 에서
   **`parents-radio-debug-apk`** 를 클릭해 내려받습니다. (zip 파일로 받아집니다.)
5. zip 압축을 풀면 안에 **`app-debug.apk`** 가 들어 있습니다. 이 파일이 설치용 APK입니다.

> **다시 빌드했을 때 업데이트가 되나요?**
> 워크플로가 debug 서명 키를 캐시하도록 되어 있어서, 같은 저장소에서 다시 빌드한 APK는
> 기존 앱 위에 그대로 덮어 설치(업데이트)됩니다. (캐시가 사라진 경우에는 기존 앱을 지우고 새로 설치하면 됩니다.)

---

## 4. 방법 B — Android Studio에서 직접 열어서 APK 만들기

1. **Android Studio** (Ladybug 2024.2.1 이상 권장)를 설치하고 실행합니다.
2. **Open** 을 눌러 이 `parents-radio` 폴더를 선택합니다.
   - 처음 열면 Gradle 8.9와 라이브러리를 인터넷에서 내려받느라 몇 분 걸릴 수 있습니다. (인터넷 필요)
   - JDK는 Android Studio에 포함된 JDK 17을 그대로 씁니다.
3. 위쪽에 Gradle Sync가 끝나면 메뉴에서 **Build → Build App Bundle(s) / APK(s) → Build APK(s)** 를 누릅니다.
4. 오른쪽 아래 알림에 **"APK(s) generated successfully"** 가 뜨면 **locate** 를 클릭합니다.
   - 파일 위치: `app/build/outputs/apk/debug/app-debug.apk`
5. (선택) 부모님 휴대폰을 USB로 연결하고 위쪽 ▶(Run) 버튼을 누르면 바로 설치·실행됩니다.

> **참고 — `gradlew` 파일이 없는 이유**
> 이 저장소에는 바이너리 파일인 `gradle-wrapper.jar` 는 포함하지 않고 `gradle/wrapper/gradle-wrapper.properties` 만 들어 있습니다.
> Android Studio는 이 설정 파일을 읽어 Gradle 8.9를 자동으로 준비하므로 그대로 열면 됩니다.
> 명령줄에서 `./gradlew` 를 쓰고 싶다면 프로젝트 폴더에서 `gradle wrapper --gradle-version 8.9` 를 한 번 실행해 wrapper를 만들면 됩니다.
> GitHub Actions 워크플로도 `gradle/actions/setup-gradle` 로 Gradle 8.9를 설치해 `gradle assembleDebug` 를 실행합니다.

---

## 5. 부모님 휴대폰에 설치하기 (Android 8.0 이상)

1. **APK 파일을 휴대폰으로 옮깁니다.**
   - 예: 구글 드라이브·네이버 MYBOX에 올려 링크를 보내거나, USB 케이블로 복사
   - 카카오톡은 APK 파일 전송을 막아 둔 경우가 있어요. 문자/드라이브 링크를 이용하세요.
2. 휴대폰의 **내 파일** 앱에서 `app-debug.apk` 를 눌러 설치합니다.
3. 처음 설치하는 경우 **"출처를 알 수 없는 앱 설치"** 안내가 나옵니다.
   - 안내 창에서 **설정 → 허용** 을 누르거나, 설정 → 앱 → 특수 액세스 → 알 수 없는 앱 설치 → **파일 앱(또는 크롬/드라이브)** 을 켜 주세요.
4. **Google Play 프로텍트** 경고("알 수 없는 앱" 또는 "확인되지 않은 앱")가 나오면 **설치** / **무시하고 설치** 를 누릅니다.
   (직접 만든 가족용 앱이라 Play 스토어 검증을 거치지 않아서 뜨는 안내입니다.)
5. 설치가 끝나면 **열기** 를 누르고, 처음 한 번 뜨는 **알림 권한** 은 **허용** 을 눌러 주세요.
   - 허용해 주시면 잠금 화면과 알림창에서 재생/멈춤을 조작할 수 있습니다. (거부해도 재생은 됩니다.)
6. 홈 화면에 생긴 **우리집 라디오** 아이콘을 길게 눌러 홈 화면에 추가해 두면 찾기 쉬워요.

**다시 설치/업데이트할 때**: 새 `app-debug.apk` 를 같은 방식으로 누르면 덮어 설치됩니다.
"앱이 설치되지 않았습니다" 라고 나오면, 기존 **우리집 라디오** 앱을 삭제한 뒤 새로 설치해 주세요. (저장된 설정은 '마지막 채널' 하나뿐이라 지워도 부담 없습니다.)

---

## 6. 참고 사항

- **가족·개인용**으로만 사용해 주세요. 각 방송 콘텐츠의 저작권은 KBS · MBC · SBS에 있습니다.
- **방송 자체 광고(CM)**: 앱에는 광고·팝업·로그인이 전혀 없지만, 라디오 방송 내용에 포함된 방송사 자체 광고는 그대로 들립니다.
- **데이터 사용량**: 오디오 전용(영상 없음)이라 시간당 약 30~90MB 정도 사용합니다. **와이파이 연결을 권장**해요.
- **스트림 주소**: 방송사가 공개한 공식 온에어 API에서 재생할 때마다 새로 받아오며, 앱에 따로 저장하지 않습니다.
  방송사 사정으로 주소 형식이 바뀌면 재생이 안 될 수 있습니다. 그때는 컴퓨터에서 아래 명령으로 상태를 확인해 보세요.
  ```bash
  python3 tools/check_streams.py
  ```
- **잠금 화면·알림창**: 재생 중에는 알림이 계속 떠 있고, 알림의 ▶/⏸ 버튼이나 잠금 화면에서 조작할 수 있습니다.
- **전화·이어폰**: 전화가 오면 자동으로 멈추고, 통화가 끝나면 이어집니다(기기·통화 앱에 따라 다시 눌러야 할 수 있어요).
  이어폰을 빼면 자동으로 멈춥니다.
- **취침 예약**: 30분/60분을 누르면 남은 시간이 표시되고, 시간이 되면 소리만 멈춥니다.
- **개발자용 메모**: 이 저장소의 코드는 JDK 없이 작성되었습니다. APK 빌드는 위의 방법 A(GitHub Actions) 또는 방법 B(Android Studio)로 진행해 주세요.

---

## 7. 문제가 생기면

| 증상 | 해결 방법 |
|------|-----------|
| "인터넷 연결을 확인해 주세요" 가 나와요 | 와이파이 또는 모바일 데이터가 켜져 있는지 확인한 뒤 **다시 시도** 를 눌러 주세요. |
| "지금은 방송에 연결할 수 없어요" 가 나와요 | 잠시 기다렸다가 **다시 시도** 를 누르거나 다른 채널을 눌러 보세요. 방송사 점검 시간일 수 있어요. |
| 소리가 안 나요 | 휴대폰 미디어 음량을 올려 보세요. **멈추기 → 듣기** 를 다시 눌러 보세요. |
| 잠금 화면에 라디오가 안 보여요 | 설정 → 앱 → 우리집 라디오 → 알림 → **알림 허용** 을 켜 주세요. |
| APK가 설치되지 않아요 | "출처를 알 수 없는 앱 설치" 허용을 확인하고, 이전 버전이 깔려 있으면 삭제 후 다시 설치해 주세요. |
| 화면이 너무 작거나 커요 | 휴대폰 설정 → 디스플레이 → 글꼴 크기 조절이 그대로 반영됩니다. |
