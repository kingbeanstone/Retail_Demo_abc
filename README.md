# RetailDemo

세 개의 독립 앱으로 구성된 샘플입니다. 각 모듈은 별도의 APK / 프로세스로 설치됩니다.

| 모듈    | applicationId           | 라벨       | 역할                                   |
|---------|-------------------------|------------|----------------------------------------|
| app_a   | com.example.storefront  | Storefront | UI. Submit 버튼이 있는 화면            |
| app_b   | com.example.orders      | Orders     | `OrderService` (Binder)                |
| app_c   | com.example.ledger      | Ledger     | `LedgerService` (Binder)               |

앱 간 통신은 AIDL Binder로 이루어집니다: Storefront → Orders → Ledger.

## 빌드

Android Studio에서 `RetailDemo` 폴더를 열면 Gradle wrapper(8.7)가 자동으로 구성됩니다.
CLI로 빌드하려면 Gradle 8.7 설치 후:

```bash
gradle :app_a:assembleDebug :app_b:assembleDebug :app_c:assembleDebug
```

## 설치 & 실행

세 APK를 모두 설치한 뒤, **Ledger → Orders → Storefront 순서로 한 번씩 실행**합니다.
(서비스 프로세스를 활성화하기 위함)

```bash
adb install -r app_c/build/outputs/apk/debug/app_c-debug.apk
adb install -r app_b/build/outputs/apk/debug/app_b-debug.apk
adb install -r app_a/build/outputs/apk/debug/app_a-debug.apk

adb shell monkey -p com.example.ledger -c android.intent.category.LAUNCHER 1
adb shell monkey -p com.example.orders -c android.intent.category.LAUNCHER 1
adb shell monkey -p com.example.storefront -c android.intent.category.LAUNCHER 1
```

Storefront에서 **Submit** 버튼을 누르면 됩니다.

## 진단 자료 수집

ANR이 발생하면 트레이스를 수집하세요. 세 프로세스 모두 살아있는 상태로 캡처됩니다.

```bash
adb shell ps -A | grep -E "storefront|orders|ledger"   # 세 PID 확인
adb pull /data/anr/traces.txt ./traces.txt              # (권한 필요 시 bugreport 사용)
adb bugreport bugreport.zip
```

> 시나리오 동작 원리와 트레이스 해석은 `SOLUTION.md` 참고. 분석 과제로 배포할 때는
> 이 파일을 제외하세요.
