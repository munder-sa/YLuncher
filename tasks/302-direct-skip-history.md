最初に `tasks/RULES.md` を読み、従う。

# Task 302 直接分割で不要な初回履歴照会を省く

SetRunner.launchSet の foregroundPkgsSince(startMs) を必要な監視経路まで遅らせる。Direct の通常成功では起動前の履歴走査を0回にする。既存のアプリ欠落・単独起動・AppPair・Vendor（Direct の NotRun からの移行を含む）では監視判定前に必要な初回照会を1回に保ち、直前の照会失敗からの回復・時計補正を維持。Direct の失敗や遅いリダイレクトで監視が必要な箇所も確認。非同期化は次の Task。状態を操作間で共有しない。
SetRunnerTest に実際の照会数、失敗後の Vendor 移行、権限なしの退行防止テストを追加。実装は必要最小限。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt
app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*'

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
