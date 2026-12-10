# MusicMateMirror

휴대전화 화면 전체를 Android Auto 차량 화면에 표시하는 미러링 전용 Android 앱입니다.

## 사용법

1. 휴대전화에서 미러링하려는 앱(예: YouTube)을 먼저 엽니다.
2. 차량 화면(Android Auto) 앱 목록에서 **화면 미러링**을 선택합니다.
3. 휴대전화에 화면 공유 승인창이 뜨면 **화면 공유**를 눌러야 합니다. 거부하면 차량 화면에 안내가 표시되며, 승인한 뒤 **다시 연결**을 누르면 다시 시도할 수 있습니다.

이 기능은 주행 중 사용을 전제로 하지 않으며, 주차 상태에서만 사용해야 합니다.

기본 상태에서는 차량 화면에 표시만 됩니다. 차량 화면에서 화면을 눌러 휴대전화를 조작하려면 휴대전화 설정 → 접근성 → 설치된 앱 → **뮤직메이트 미러**의 **화면 미러링 터치**를 켜야 합니다. 이 서비스는 터치와 뒤로·홈 동작만 전달하며 화면 내용은 읽지 않습니다. 켜지 않은 경우에도 미러링 표시 자체는 동작합니다.

APK로 직접 설치한 앱이 차량 화면에 표시되지 않으면, 휴대전화의 Android Auto 개발자 설정에서 **알 수 없는 소스**를 허용해야 할 수 있습니다. [Android Auto 테스트 앱 표시 안내](https://developer.android.com/training/cars/testing#allow-unknown-sources)

## 자동 업데이트

앱을 실행하면 이 저장소의 최신 GitHub 릴리스를 자동으로 확인합니다. 새 버전이 있으면 변경 내역을 보여 주고 APK를 자동으로 내려받아 설치 화면을 실행합니다. 설치 자체는 Android 정책상 시스템 설치 확인 화면에서 직접 눌러야 합니다. 처음 한 번은 설정에서 이 앱의 설치 허용을 켜야 할 수 있습니다. **나중에**를 누르면 그 버전은 다시 알리지 않습니다.

## 빌드

JDK 17과 Android SDK가 필요합니다. `ANDROID_HOME` 환경 변수나 `local.properties`의 `sdk.dir`로 SDK 위치를 지정합니다.

```powershell
$env:JAVA_HOME = 'C:\Android\jdk17'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug
```

APK는 `app/build/outputs/apk/debug/app-debug.apk`에 생성됩니다.

## 동작 방식

- `MirrorCarService`: Android Auto 내비게이션 템플릿의 표면을 미러 화면으로 사용합니다.
- `MirrorProjectionActivity`와 `MirrorProjectionService`: 시스템 화면 공유 승인을 받아 MediaProjection으로 기본 화면을 캡처합니다.
- `MirrorAccessibilityService`: 차량 화면 터치를 휴대전화로 전달합니다(선택 사항).
