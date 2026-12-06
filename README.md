# NowStation Android (지금역)

지하철에서 **지금 무슨 역인지**를 잠금화면과 상태 표시줄에 보여 주는 앱입니다.
타는 역과 내릴 역을 고르고 시작하면 끝입니다. 열차를 놓쳐도, 열차가 역 사이에 멈춰도, 갈아타도 실제 운행 그대로 따라가고, 내릴 역 직전에 다른 앱 위로 알려 줍니다.

탄 열차를 찾는 판단은 서버가 합니다 → [NowStation-Server](https://github.com/sinadsl1457/NowStation-Server)(전체 구조도와 판단 원리).
iOS 버전 → [NowStation-iOS](https://github.com/sinadsl1457/NowStation-iOS)(같은 화면·판단 규칙, 개인 테스트용).
앱은 서버가 따라간 결과를 **앱을 보지 않아도** 잠금화면·상태 표시줄 알림으로 보여 줍니다.

**Google Play 출시:** [지금역 - 지하철 현재역 알림](https://play.google.com/store/apps/details?id=com.taektoy.nowstation)(프로덕션, 대한민국)

<p align="center"><img src="docs/demo/nowstation-demo.gif" width="300" alt="태평에서 강남까지: 역 고르기, 들어오는 열차 고르기, 한티에서 갈아타기 띠, 선릉에서 2호선, 역삼에서 내릴 준비, 강남 도착"></p>
<p align="center"><sub>태평 → 강남(선릉에서 2호선 환승). 퇴근 시간 <b>합성</b> 열차 데이터(<code>make_rush_hour.py</code>)를 재생 서버로 흘려 에뮬레이터에서 찍은 장면(29분 → 43초 요약, <a href="docs/demo/nowstation-demo.mp4">mp4</a>)</sub></p>

| 홈 | 다가오는 열차 고르기 | 내릴 역 직전 | 다른 화면 위로 | 잠긴 폰 |
|---|---|---|---|---|
| <img src="docs/screenshots/home.png" width="160"> | <img src="docs/screenshots/riding.png" width="160"> | <img src="docs/screenshots/alight.png" width="160"> | <img src="docs/screenshots/popup.png" width="160"> | <img src="docs/screenshots/lockscreen.png" width="160"> |

| 처음 실행 | 가이드 1 | 가이드 2 | 가이드 3 | 가이드 4 |
|---|---|---|---|---|
| <img src="docs/demo/first-run.gif" width="160" alt="시작 화면 아이콘이 홈의 노선 그림으로 바뀌며 홈이 자리 잡고, 가이드 4장이 올라온다"> | <img src="docs/screenshots/guide-1.png" width="160"> | <img src="docs/screenshots/guide-2.png" width="160"> | <img src="docs/screenshots/guide-3.png" width="160"> | <img src="docs/screenshots/guide-4.png" width="160"> |

<sub>앱을 처음 켜면 시작 화면의 아이콘이 홈 머리의 노선 그림으로 바뀌며 홈이 자리 잡고(약 1.25초, 코드로 그림), 가이드 4장이 올라옵니다. 알림 권한은 마지막 장 버튼에서 묻고, 가이드는 홈 오른쪽 위 ? 로 다시 봅니다(<a href="docs/demo/first-run.mp4">mp4</a>, 에뮬레이터).</sub>

**실제 지하철 시험(2026-11-20):** 같은 서버·규칙의 iOS 앱으로 수인분당선 야탑 → 복정, 복정 → 모란을 타 보고 이번 역·남은 정거장·한 정거장 전 알림·도착이 실제와 맞는 타이밍에 바뀌는 것을 확인했습니다(서버 로그로 확인). Android는 녹화 재생 + 에뮬레이터로 확인했습니다.

**두 번째 실제 탑승(2026-12-02, 태평 ↔ 미금):** 붐비는 열차에서 앉아 영상을 보며 탔더니 폰 가속도 센서가 출발 16번 중 하나도 맞게 잡지 못했고, 폰을 만진 순간을 출발로 보내 "이매에 서 있는데 이번 역 서현"이 두 번 떴습니다. 그래서 탑승 중 센서를 끄고 판단을 공공 데이터만으로 하게 바꿨습니다(아래 "한계").

## 기능

| 기능 | 내용 |
|---|---|
| 탑승 따라가기 | 전광판처럼 들어오는 열차를 골라 따라가며 이번 역·남은 정거장, 갈아탈 역·내릴 역 알림. 노선: 2호선·3호선(2026-11-27 추가)·수인분당선·신분당선 |
| 타는 역 기본값 = 가까운 역(2026-12-03) | 앱을 켤 때 "타는 역"이 비어 있으면 내 위치에서 1km 안의 가장 가까운 역으로 조용히 채운다. "타는 역" 옆 **내 위치**를 누르면 지금 있는 곳으로 다시 잡고 아래에 "타는 역을 홍대입구로 바꿨어요"를 띄운다. 이름 아래 "내 위치에서 83m". 위치는 폰 안에서만 쓰고 서버로 보내지 않는다 |
| 역마다 조용한 배너(2026-11-28) | 가로로 영상을 보면 상태 표시줄 칩이 안 보여서, 이번 역이 바뀔 때 소리·진동 없이 "이번 역 서울숲 / 홍대입구까지 13정거장"을 2.5초 띄운다(타는 역·갈아탈 역에서는 안 띄움. 12-04: 골라 둔 열차가 아직 타는 역에 오기 전이면 안 띄움) |
| 신도림행은 대림에서 갈아타기(2026-12-06) | 합정 쪽으로 가는데 신도림행이 오면 노선도에 "신도림행"으로 보여 주고 골라 둔다. 구로디지털단지에서 "다음 역 대림에서 내려 다음 열차로 갈아타세요", 대림에 오면 합정 방면 다음 열차를 골라 둔다(기사 안내와 같음). 신도림·대림에서 내리면 그대로 간다. 토요일 자정 선릉 → 합정에서 신도림행만 들어와 노선도가 텅 비었던 것을 고침 |
| 출발 예약(2026-11-24~26) | 나갈 시각과 경로를 저장하면 미리 알림 시각(5·10·15·20분 전)부터 나갈 시각까지 거꾸로 세는 카드. "탑승 시작"을 누르면 그 경로로 바로 시작. 한 번 또는 요일 반복, 재부팅 뒤에도 다시 걸림 |
| 설정(2026-11-21) | 모두 앱 안에서: 알림 스위치(갈아타기·내릴 역·진동·역마다 조용히), 사용법 다시 보기, 문의하기(서버로 보냄), 개인정보처리방침, 라이선스 |
| 처음 실행 | 런치 애니메이션 → 가이드 4장. 마지막 장 "허용하고 시작하기"에서 알림과 위치를 함께 묻는다 |

**AI와 함께 개발하며 방향을 바꾼 일:** AI가 처음 내놓은 "센서로 탄 열차 찾기"가 실제 지하철에서 실패해, 개발자가 같은 일을 하는 앱을 참고해 시나리오와 핵심 로직을 전면 수정했습니다(전광판처럼 고르고 고른 열차를 따라가기). 자세한 두 사례는 [서버 README](https://github.com/sinadsl1457/NowStation-Server#ai와-함께-개발하며-방향을-바꾼-일).

## 기술적으로 신경 쓴 부분

| 문제 | 해결 |
|---|---|
| 가까운 역을 고르려면 위치가 필요하지만, 위치를 서버로 보내고 싶지 않음 | 서버는 역 좌표만 주고(`/api/stations`), 거리 계산은 폰 안에서(1km 안 가장 가까운 역). 위치는 모든 위치 제공자에 동시에 새로 묻고(10초), 못 받을 때만 2분 안의 값을 씀(옛 값을 먼저 쓰면 이동한 뒤 눌러도 옛 역이 잡힘) |
| 홈 화면이 사라져도, 폰을 다시 켜도 예약 알림은 울려야 함 | `@Singleton Reservations`가 목록(한 키 JSON)과 `AlarmManager.setAlarmClock`을 함께 맞추고 재부팅·시각 변경 뒤 다시 건다. 알림이나 "알람 및 리마인더" 권한이 꺼져 있으면 저장 자체를 막음(알람만 울리고 카드가 안 뜨는 예약을 만들지 않게) |
| 가속도 센서는 속도가 **바뀌는 순간**만 느껴서, 일정하게 달리는 열차와 멈춘 열차를 구분하지 못함 | 상태를 재지 않고 **사건만** 잡음: 4초 넘게 이어지는 가속 = 출발, 출발과 반대 방향 감속이 끝남 = 도착. **실제 탑승에서 맞지 않아 2026-12-02부터 꺼 둠**(`USE_MOTION = false`) |
| 걷기·폰 만지기·폰 돌리기가 출발로 잡히면 엉뚱한 열차에 붙음 | 큰 흔들림이 있는 동안은 판단하지 않고, 중력 방향이 20° 넘게 바뀌면(폰을 돌림) 다시 기준을 잡음. 합성 신호 테스트로 고정(걷기 2Hz, 2초 덜컹임, 폰 눕히기) |
| 사용자는 앱을 보지 않음(YouTube, 카톡, 잠긴 폰) | 포그라운드 서비스가 5초마다 갱신, 탑승 중 CPU 깨워 두기. 알림 채널을 둘로: 진행 중(조용히 계속 바뀜) / 내릴 역(한 번, 다른 앱 위로 팝업). Android 16 **Live Update**로 상태 표시줄 칩·잠금화면 맨 위 |
| 지하철은 무음 모드가 많음 | 내릴 역 진동을 **알람 용도**로 냄(알림 용도 진동은 무음이면 꺼짐) |
| 지하에서 연결이 끊김 | 마지막 역을 그대로 두고 "연결 끊김" 표시. 못 보낸 움직임은 쌓았다가 연결되면 한꺼번에(갱신과 센서가 겹쳐도 같은 것을 두 번 보내지 않게 `Mutex`) |
| 화면이 사라져도 탑승은 계속돼야 함 | 탑승 상태를 화면 ViewModel이 아니라 `@Singleton RideTracker`가 갖고, 화면·서비스·알림이 같은 `StateFlow`를 봄 |
| 실기기 없음 | 판단 규칙은 순수 Kotlin(합성 신호 단위 테스트). 화면·알림은 서버 재생 모드 + `adb emu sensor`로 실제 녹화 시각에 맞춰 센서를 넣고, 화면 글자·시스템 알림 글자·진동 기록을 자동 대조 |

## 구조

```
app/src/main/java/com/nowstation/app/
├ MainActivity.kt          탑승 중이면 탑승 화면, 아니면 홈
├ core/                    결과·오류 타입, 네트워크(Retrofit), 테마, 런치 애니메이션
├ station/                 역 검색 + 홈 화면 + 가까운 역 고르기(폰 위치). 상태는 홈 ViewModel이 갖고 화면과 함께 사라짐
├ settings/                설정(알림 스위치, 문의하기, 개인정보처리방침 웹뷰, 라이선스)
├ guide/                   처음 실행 가이드 4장. 홈과 따로 생기고 사라져서 따로 둠
├ schedule/                출발 예약. 홈이 사라져도 알람·재부팅 뒤까지 살아야 해서 @Singleton Reservations
│  ├ domain/                다음 알림 시각(순수 Kotlin, 서울 시각 고정), 반복 요일 표시
│  ├ data/                  폰 안 저장(한 키 JSON, 서버로 보내지 않음)
│  ├ alarm/                 AlarmManager, 계속 떠 있는 예약 카드, 재부팅 뒤 다시 걸기
│  └ ui/                    예약 시트, 시계판, 홈 예약 목록·전체 목록
└ ride/                    진행 중인 탑승. 화면이 사라져도 계속돼서 @Singleton이 가짐
   ├ domain/RideTracker.kt   앱 전체가 같이 보는 탑승 상태
   ├ data/                   서버 탑승 API
   ├ motion/                 가속도 → 출발·도착 사건(순수 Kotlin). 지금은 꺼 둠, 다시 시도할 때를 위해 남김
   ├ service/                포그라운드 서비스(갱신·진동·CPU 깨우기) + 알림(Live Update·하차 팝업·역마다 조용한 배너)
   └ ui/                     탑승 화면, 화면·알림 공용 문구(RideTexts)
```
- 의존 방향: `ui → domain ← data`. domain은 Android를 모른다(시간은 주입한 `Clock`).
- ViewModel은 Context를 모른다. 서비스 시작은 `RideServiceLauncher` 인터페이스로.

## 기술 스택

Kotlin · Jetpack Compose(Material 3) · Coroutines/Flow · Hilt · Retrofit + kotlinx.serialization · OkHttp · LocationManagerCompat · AlarmManager · Foreground Service · NotificationCompat(Live Update) · JUnit4 + kotlinx-coroutines-test · MockWebServer

## 테스트

- 단위 테스트 93개(2026-12-06 전부 통과): 탑승 상태(RideTracker), 내릴 역 알림 시점, 역마다 조용한 배너 규칙(타기 전 열차는 안 띄움), 화면·알림 문구(대림에서 갈아타기), 저장소(MockWebServer), 홈 ViewModel, 노선도·열차 바꾸기, 출발 예약(다음 알림 시각·반복 요일·화면), 가까운 역 고르기(1km, 좌표 없는 역 건너뛰기), 조사 "로/으로", 문의하기, 움직임 판단(합성 신호, 꺼 둔 코드)
- 화면: 에뮬레이터를 adb로 눌러 확인. 가까운 역은 `adb emu geo fix`로 태평(172m) → 홍대(홍대입구 83m) 이동, 권한 거절 시 "설정 열기"
- 에뮬레이터 시연(서버 `scripts/demo/run_scenario.py`): 앱 화면 / YouTube를 보는 중 / 잠긴 폰에서 각 3/3, 환승·지하 끊김 5/5

```bash
./gradlew testDebugUnitTest
```

## CI/CD (GitHub Actions → Google Play)

```
push(모든 브랜치) ─→ [CI] 단위 테스트 → 개발용 빌드 → 정식 빌드(R8) 확인          .github/workflows/android.yml

태그 v* 또는 버튼 ─→ [CD] 단위 테스트 → versionCode 자동 → 업로드 키로 서명 → 서명 확인   .github/workflows/release.yml
                       → Google Play Developer API로 테스트 트랙에 업로드(R8 mapping, 출시 노트 포함)
```

| 결정 | 이유 |
|---|---|
| **versionCode = main의 커밋 수** | Play는 같은 번호를 다시 받지 않는다. 손으로 올리다 번호가 겹쳐 거절당하던 문제를 없앰. 내 컴퓨터·GitHub 어디서 빌드해도 같은 번호 |
| 서명 값은 GitHub 비밀값에만 | 업로드 키·비밀번호는 저장소에 없다. 빌드할 때만 꺼내 쓰고, 실제 앱 서명 키는 Google이 보관(Play 앱 서명) |
| **서비스 계정은 이 앱의 출시 권한만** | 회사 개발자 계정이라 다른 앱이 있다. 계정 전체가 아니라 지금역 하나, 출시 권한만 줘서 키가 새도 다른 앱은 건드릴 수 없게 |
| 별도 Google Cloud 프로젝트 | Play API·서비스 계정을 다른 프로젝트와 섞지 않음 |
| 출시 노트는 실행할 때 입력 | 비우면 마지막 커밋 제목이 들어가는데, 커밋 제목은 개발 메모라 프로덕션 사용자에게 보이면 안 됨. 500자 넘으면 업로드 전에 멈춤 |
| R8 mapping 같이 업로드 | 줄여진 코드 이름 때문에 읽을 수 없는 비정상 종료 보고서를 Play Console에서 원래 이름으로 |
| 첫 심사 전에는 초안(draft) | Play는 첫 심사를 통과하기 전의 앱에 바로 출시하는 릴리스를 API로 만들 수 없게 한다(실제로 거절당해 선택지로 추가) |

```bash
git tag v0.1.30 && git push origin v0.1.30     # 비공개 테스트 트랙에 바로 출시
# 또는 Actions → "Android Play 배포" → Run workflow(트랙: alpha·internal·production, 상태: completed·draft)
```

## 실행

```bash
# 서버: NowStation-Server에서 ./gradlew bootRun (또는 배포 서버)
./gradlew installDebug                                   # 서버 주소: local.properties의 API_BASE_URL, 없으면 10.0.2.2:8080(에뮬레이터에서 본 내 컴퓨터)
./gradlew installDebug -PAPI_BASE_URL=http://10.0.2.2:8080/   # 잠깐 다른 서버로(시연용 재생 서버 등)
```
- 배포 서버(AWS EC2)는 https(Caddy + Let's Encrypt)입니다. 앱은 http를 내 컴퓨터(10.0.2.2·localhost)에만 허용하고(`res/xml/network_security_config.xml`), 정식(release) 빌드는 서버 주소가 https가 아니면 빌드가 멈춥니다.
- minSdk 26, targetSdk 36. Live Update는 Android 16 이상에서만 보이고, 그 아래에서는 일반 진행 중 알림입니다.

## 한계

- **탑승 중 가속도 센서는 꺼 두었습니다(2026-12-02).** 폰을 손에 들고 영상을 보면 출발을 잡지 못하고, 폰을 만진 순간을 출발로 잡았습니다. 공공 데이터가 30초~1분 늦은 만큼 화면도 늦지만 틀리지는 않습니다. 감지 코드와 테스트는 `USE_MOTION`으로 남겨 두었습니다.
- **"내 위치" 버튼은 에뮬레이터로만 확인했습니다.** 폰에서 정확한 위치가 꺼져 있으면 몇 km씩 어긋나 "1km 안에 지원하는 역이 없어요"가 뜰 수 있습니다.
- 잠긴 폰에서 하차 팝업이 화면을 켜지는 않습니다(에뮬레이터 확인. 실기기는 "알림 오면 화면 켜기" 설정에 따름). 그래서 진동이 주 신호입니다. 화면을 강제로 켜는 전체 화면 알림은 Android 14부터 전화·알람 앱에만 허용돼 쓰지 않았습니다.
