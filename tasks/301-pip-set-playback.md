最初に `tasks/RULES.md` を読み、従う。

# Task 301 再生中の小窓からセットを開く際の再突入防止

docs/performance/2026-12-12-speed-stability.md の「YouTube Morphe の小窓」。再生中にセット1を開くと解除後に再び PiP になり分割失敗。一時停止した場合と PanelActivity.relaunchPip 経由は成功。セットでも分割の間だけ対象を一時停止して成功時に戻すことをユーザー承認済み。

## 仕様
- 通常の登録セットの起動（自動オープンを含む）で、既存の PiP 検出対象のうち実際に小窓のアプリだけ、expand の前に MediaWatcher.pauseIfPlaying を使う。SetRunnerDeps の末尾にテスト可能な既定値付き関数を加え AppGraph で本番用を渡す。openForLink と reopenWithApp は対象外。パネル側の既存操作と二重にしない。
- pause が true のパッケージだけをこの要求内で保持。両側の分割成功確定時（Direct も Vendor も waitBoth の onBothReady）に MediaWatcher.playPackage で同じ対象だけ1回再開。引数やクロージャで要求に閉じ、別の要求に持ち越さない。別セットやホームへの切替が既に保留なら再開しない。開始時に停止中、失敗、単独起動、取消、期限切れ、差し替え、古い結果では再開しない。メディア操作例外が起動や幕の片付けを妨げないようにする。実機で一時停止の成否と再開が追えるよう PiP 対象のみ既存のログに最小限追加。
- 既存の PiP 解消待機（100msごと、上限1500ms）を使う。固定の待ち時間は加えない。PiPなしの経路を遅くしない。本体と中継共通の版を 3.1.2-beta2 / 102 に。
- SetRunnerTest の既存環境を再利用し、再生中の pause→expand→分割成功→1回だけ再開、元から停止中、PiPなし、取消・別セット・失敗時に再開しないことを検証。Direct と Vendor とも成功経路を検証。既存テストを弱めない。

## Global Constraints / Review Focus
変更は下記のみ。新しい依存・常駐・UI変更・タイマー追加なし。Task 296 の起動と取消の守り、Task 300 の分割処理、リンク、PiP非対象の再生を保つ。実機は司令塔が担当。Git操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt
app/src/main/java/com/gt8d/launcher/AppGraph.kt
app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt
gradle.properties

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' :app:assembleRelease :panelhost:assembleRelease

実装後に1回実行、失敗を直した場合のみ再実行。結果件数・決めたことを日本語で報告。
