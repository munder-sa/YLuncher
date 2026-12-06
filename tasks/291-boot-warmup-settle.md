最初に tasks/RULES.md を読み、従う。

# Task 291: 起動直後は、純正ランチャーの準備を長めに待ってから分割を頼む

## 背景(2026-12-06 の実機ログ `build/device-logs/boot-20261206-2201.txt`)
端末の起動直後、前回のセットを自動で開くと毎回失敗する。
- 22:01:56.963 暖機で launcher3 を起動 → 57.128 UsageEvents で launcher3 の再開を観測 → `SETTLE_MS`(300ms)後の 57.506 に暖機完了 → 57.507 純正分割を要求
- 58.433 `SplitActivity` が `ACTION_OPEN_SPLIT_TWO_SCREEN` を送信
- しかし launcher3 の Activity が受信を登録したのは **59.386**(`SLauncher onCreate registerReceiver`)、`onResume` は 59.492。合図は失われ、`Launcher onReceive … split.two.screen` は出ない(成功時は送信の直後に出る)。
- つまり起動直後は、UsageEvents の再開から実際に受け取れるまで約2.3秒かかる。

## やること(起動直後の自動オープンだけを変える。手動のセット切替・幕あり・リンク・PiP は今と同じ)
1. `app/src/main/java/com/gt8d/launcher/split/StockLauncherWarmup.kt`
   - `start` に、待ち時間を呼び出し側から渡せる引数を足す: `settleMs: Long = SETTLE_MS`, `limitMs: Long = LIMIT_MS`(既定値で今と同じ動き)。今の `SETTLE_MS` / `LIMIT_MS` の使用箇所をこの引数に置き換える。
   - 起動用の定数を足す: `BOOT_SETTLE_MS = 2500L`、`BOOT_LIMIT_MS = 3500L`(一行コメントで根拠: 実機で再開の観測から受信登録まで約2.3秒、2026-12-06)。
2. `app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`(635行付近)
   - `d.stockLauncherWarmup.start(...)` で、起動直後の経路(`useCurtain == false`。`openingForBoot = !useCurtain` と同じ判定)のときだけ `settleMs = StockLauncherWarmup.BOOT_SETTLE_MS, limitMs = StockLauncherWarmup.BOOT_LIMIT_MS` を渡す。幕ありの経路は今のまま(引数を渡さない)。
3. `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`
   - 待ちが最大約2.6秒延びるので、起動全体の上限 `BOOT_LIMIT_MS` を `10000L` → `13000L` にする。3秒のカウントダウン・`POLL_MS` は変えない。
   - `SetRunner.BOOT_CLEAR_MS`(10秒)は分割要求からの計測なので変えない。そう読めない箇所があれば止めて報告する。

## テスト
- `StockLauncherWarmupTest` に足す: ①既定の引数では今と同じ(300ms で完了)②`settleMs=2500, limitMs=3500` を渡すと、再開を観測してから 2500ms たつまで `onFinished` が呼ばれず、その後に呼ばれる ③再開が観測されないときは `limitMs` で `timeout` 完了。
- `SetRunnerTest` か `BootRunnerIntegrationTest` に1件: 起動直後の経路では暖機の完了(=分割の要求)が再開観測の 2500ms 後、幕ありの経路では今どおり 300ms 後。既存の仕組み(FakeScheduler など)を使う。
- 既存テストで、**起動の上限 10 秒**・**起動直後の暖機 300ms**・**起動直後の暖機の上限 1500ms**、およびそれらから計算した時刻(例: カウントダウン込みで 4,500ms に分割を要求 → 6,500ms)を数値で書いていて、仕様の変更により落ちるものは、新しい値(13 秒・2500ms・3500ms と、それに応じた時刻)に合わせてよい(2026-12-06 の差し戻しでの決定。例: `vendor_firstRequestInBootWarms_allEntryPoints` の起動経路、`warmupAndSplit_completeBeforeOriginalBootDeadline`)。手動・リンク・幕ありの経路の期待値は変えない。その場合は、テスト名と変えた値を報告に1件ずつ並べる。それ以外の理由で期待値を変えない。

## 変えてよいファイル
- write: `app/src/main/java/com/gt8d/launcher/split/StockLauncherWarmup.kt`
- write: `app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`
- write: `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`
- write: `app/src/test/java/com/gt8d/launcher/split/StockLauncherWarmupTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/boot/BootSequenceTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/boot/BootRunnerIntegrationTest.kt`

## 検証(書かれたとおり実行)
`/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.boot.*' --tests 'com.gt8d.launcher.link.*'`

報告には、成功/失敗とテスト件数・失敗件数を書く。
