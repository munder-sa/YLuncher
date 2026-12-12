最初に `tasks/RULES.md` を読み、従う。

# Task 304 履歴読み取りをメインスレッドから外す

計画4に沿い、まずリンクと単独起動、続いて SetRunner と StockLauncherWarmup の残存する同期履歴走査を除く。既存 ForegroundWatcher.prepareRead → ForegroundPoll（本番 AsyncForegroundRead、テスト Immediate）→ main で commitRead を再利用。時刻補正・権限・所有者・操作世代・期限・取消・破棄を照合してから反映。古い結果/失敗を正常な空履歴扱いしない。多重ポーリングを避け、遅着でも再試行や幕が取り残されない。既存のテスト用差し替えと実環境で同じ処理にし、同期読み取りに戻す逃げ道を加えない。
- LinkEntryActivity は受信時の前面・配置・時刻を保持、履歴が不要なら照会なし。設定待ち1.5秒、既定ブラウザ、左右、別アプリの介入、再生成・破棄と VIEW 最大1回を保つ。履歴の競合は安全な経路へ。
- SetRunner は Task302 の Direct 起動前0回と監視回復を維持。単独起動、取消後のガード、Maps、初回監視、再要求とタイムアウト時の進捗も対象。同期判断が必要な時は該当要求の監視結果の利用等を検討、進捗不明のとき再要求で二重起動しない。StockLauncherWarmup も終了後の古い読み取りを反映しない。期限は延ばさない。
- 関連テストに遅着・取消・競合・権限変更・破棄・再開を追加、既存の順序と回数の保証を保持。コード量を抑え、難しい場合は安全に完了した範囲と残存箇所を明示する。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt
app/src/main/java/com/gt8d/launcher/foreground/ForegroundWatcher.kt
app/src/main/java/com/gt8d/launcher/link/LinkEntryActivity.kt
app/src/main/java/com/gt8d/launcher/split/StockLauncherWarmup.kt
app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt
app/src/test/java/com/gt8d/launcher/sets/SetRunnerAsyncPollTest.kt
app/src/test/java/com/gt8d/launcher/foreground/ForegroundWatcherTest.kt
app/src/test/java/com/gt8d/launcher/link/LinkEntryActivityTest.kt
app/src/test/java/com/gt8d/launcher/split/StockLauncherWarmupTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.foreground.*' --tests 'com.gt8d.launcher.link.*' --tests 'com.gt8d.launcher.split.*'

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
