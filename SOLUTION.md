# SOLUTION (스포일러)

> 이 문서는 ANR 원인과 트레이스 해석을 설명합니다. 분석 과제로 배포할 때는 제외하세요.

## 시나리오

```
Storefront(main thread)
   └─ Binder ─▶ Orders(binder thread)
                   └─ Binder ─▶ Ledger(binder thread)
                                   └─ synchronized(gate)  ← 진입 불가
                                                ▲
                                   ledger-indexer 스레드가 gate를 점유한 채
                                   영구 대기(release latch가 절대 countDown되지 않음)
```

1. **Storefront**: `MainActivity.onSubmit()`이 **메인 스레드에서** `IOrderService.submitOrder()`(동기 Binder 호출)를 실행 → 메인 스레드가 transaction 완료까지 블록.
2. **Orders**: `OrderService.submitOrder()`(binder 스레드)가 다시 동기 Binder로 `ILedgerService.appendEntry()` 호출 → binder 스레드 블록.
3. **Ledger**: `LedgerStore.append()`이 `synchronized(gate)` 진입을 시도. 그러나 `LedgerService.onCreate()`에서 시작된 `ledger-indexer` 스레드가 이미 `gate` 모니터를 잡고 `release.await()`로 영구 대기 중 → binder 스레드가 모니터 획득 불가.

연쇄적으로 Storefront 메인 스레드가 5초 이상 블록되어 **ANR**이 발생합니다.

## 항상 재현되는 이유

- `LedgerStore.startMaintenance()`는 `acquired.await()`로 **락이 실제로 잡힌 뒤에야** `onCreate`가 반환됨. 즉 어떤 Binder 호출이 오더라도 모니터는 이미 점유된 상태 → 경쟁 조건 없음.
- `release` latch는 어디서도 `countDown()` 되지 않음 → 모니터 영구 점유.
- 어떤 스레드도 죽지 않으므로 세 프로세스 전부 살아있는 채로 덤프에 잡힘.

## 트레이스에서 볼 4개의 스레드

| 프로세스               | 스레드            | 상태                                                        |
|------------------------|-------------------|-------------------------------------------------------------|
| com.example.storefront | `main`            | `BinderProxy.transactNative` 대기 (Native, waiting)         |
| com.example.orders     | `Binder:*`        | `BinderProxy.transactNative` 대기                           |
| com.example.ledger     | `Binder:*`        | `Blocked`, `waiting to lock <gate> held by "ledger-indexer"`|
| com.example.ledger     | `ledger-indexer`  | `gate` 모니터 보유, `CountDownLatch.await` (WAITING)        |

트레이스에서 `held by thread N` → 그 N번 스레드(ledger-indexer)를 따라가면 근본 원인(모니터를 잡고 놓지 않는 스레드)에 도달합니다.

## 근본 원인 / 수정 방향

- 원인: Ledger 내부에서 장시간(여기선 무한) 모니터를 점유하는 작업과, Binder 요청 처리 경로가 **같은 락**을 공유.
- 일반적 수정: (a) 락 보유 시간 단축, (b) Binder 처리 경로에서 락 회피 또는 `tryLock(timeout)` 사용, (c) 무거운 작업을 락 밖으로 이동, (d) Storefront가 메인 스레드가 아닌 워커 스레드에서 Binder 호출(이건 증상 완화일 뿐 근본 원인 아님).
