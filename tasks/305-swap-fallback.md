最初に `tasks/RULES.md` を読み、従う。

# Task 305 S方式の開始後に別方式を重ねない

DirectSplitScript の S が分割解除や起動指示を出した後の未確定結果（exit_not_idle、split_still_active、start_right/left、targets_not_fullscreen、idle_timeout_before_split、task_unknown_to_shell）を受けた時の DirectSplitRunner の判断を改善。wire の not_run と理由は維持し、S で指示送信後のものだけを区別。必要なら exitSplitScreen が実際に呼ばれない分岐を別理由で表現。R から S、S が実行できない事前失敗、送信失敗は従来どおり。既存の確定 fail・期限・SystemUI 保護を維持。
新たな未確定結果で Vendor 移行、元アプリの全画面での開き直し、失敗回数加算、勝手なホーム遷移や再生復帰をしない。幕と待機と登録を確実に片付け、分割失敗の既存通知、リンクの既存フォールバック（最大1回）、保留中の次の明示操作と取消・ホーム優先は維持。隠れた再試行や新しい待機を作らない。既存のテストを保ち、各理由、未実行と開始後、リンク、取消と遅着、次の要求、失敗数・単独起動なしの検証を追加。
本体と中継共通の版を 3.1.2-beta3 / 103 に更新。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/split/DirectSplitRunner.kt
app/src/main/java/com/gt8d/launcher/split/DirectSplitScript.kt
app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt
app/src/test/java/com/gt8d/launcher/split/DirectSplitRunnerTest.kt
app/src/test/java/com/gt8d/launcher/split/DirectSplitScriptTest.kt
app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt
gradle.properties

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.split.*'

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
