# Task 297: 設定の初回読み込みの再試行と「ホームのまま使う」の記憶(3.1.1-beta2)

最初に `tasks/RULES.md` を読み、従う。次に `AGENTS.md`。
git のコミット・リセット・ブランチ操作はしない。adb は使わない(実機確認は司令塔)。ブランチ `feat/stability-311`(Task 296 の後)。

## 背景(2026-12-09、ユーザー合意。Codex 相談 `.codex-bak/ask-20261209-110526-63009/` の D・F)
**挙げたこと以外は変えない**。

### D. 設定の初回の読み込みが IOException で失敗すると、同じプロセスでは戻らない
- `AppGraph.collectConfig`: 最初の値が届く前に `IOException` になると `configError=true` で終わり、設定は `null` のまま(ホーム・パネルの主要部分が出ない、自動オープンも待ち続ける)。
- 直す: **最初の値をまだ出していない**ときの `IOException` に限り、500 ms 待って `source()` からもう1回だけ収集する。成功したら設定と `EdgeStripService.applyGesture` を反映し、`configError` を false に戻す。2回とも失敗したら今までどおり `configError=true` で終わる。値を一度出した後の `IOException` と `CancellationException` の扱いは変えない。
- これは Task 037a の「再試行しない」の仕様の変更(ユーザー合意)。`AppGraphConfigTest` の「再試行しない」を固定する期待値は、「初回は1回だけ再試行する」を確かめる形に書き換えてよい。他の期待値は変えない。
- テスト(`AppGraphConfigTest`): ① 初回だけ失敗 → 2回目で設定・`configError=false` ② 2回続けて失敗 → 試行は2回で止まり `configError=true` ③ 値を出した後の失敗では再試行せず、最後の設定を保つ。

### F. 「ホームのまま使う」を選んだことがメモリにしかない
- 今: `BootSequence.stayHome()` の選択と `AppGraph.bootHandled` はプロセスの中だけ。最後のセット番号は残るので、端末の起動から 180 秒以内に本体のプロセスが作り直されると、同じ起動の中でカウントダウンがまた始まる。
- 直す: `split/StockLauncherWarmup.kt` の `AndroidStockLauncherWarmupState` が持つ `bootId` と同じ `SharedPreferences` を使い、「ホームを選んだ起動 ID」のキーを1つ足す。`BootSequence.stayHome()` が利用者の操作を受け付けたとき(カウントダウン中・開いている途中)だけ記録する。`BootSequence.start()` は、記録した ID が今の `bootId` と同じなら、開かずに `StayedHome` で終える。安全モードでのスキップや時間切れは記録しない。最後のセット番号は書き換えない。
- `BootSequence` に渡す形は既存の依存の渡し方に合わせる(小さな関数か、既存の状態インターフェースに1つ足す)。
- テスト: ① カウントダウン中に選ぶ → 同じ保存先から作り直しても開かない、番号は 0 でない ② 起動 ID が変わると、同じ番号で普通にカウントダウンが始まる ③ 開いている途中に選び、ホームへ戻る前に作り直しても開かない。

## 作る・変えるファイル(これ以外は変えない)
- `app/src/main/java/com/gt8d/launcher/AppGraph.kt`
- `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`
- `app/src/main/java/com/gt8d/launcher/split/StockLauncherWarmup.kt`
- テスト: `app/src/test/java/com/gt8d/launcher/config/AppGraphConfigTest.kt`、`.../boot/BootSequenceTest.kt`、`.../boot/BootRunnerIntegrationTest.kt`、`.../split/StockLauncherWarmupTest.kt`

## 使ってよいコマンド(書かれたとおりに)
- `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.config.*' --tests 'com.gt8d.launcher.boot.*' --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.ui.home.*'`

## Review Focus
- D の再試行は初回だけ・1回だけ。F の記録は利用者の操作のときだけ。

## 報告
変えたこと、実行したコマンドと件数・失敗数、**決めたこと**。
