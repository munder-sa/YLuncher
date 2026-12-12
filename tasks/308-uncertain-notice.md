最初に `tasks/RULES.md` を読み、従う。

# Task 308 Task 305 の未確定通知の仕様訂正

分割を再起動しない DirectOutcome.Uncertain のみ Notice.SplitUncertain（data object）を1件、文言「分割の完了を確認できませんでした」、action は NoticeAction.Home。既存の SplitFailed 文言は実際に全画面で開き直す他経路用に保持。UI の作成やデザイン変更はなく、この通知の選択だけ訂正する。
新しい仕様に基づき Task 305 で足した swapUncertain_closesImmediatelyWithoutRetryPlaybackOrFailureCountChange は新しい通知を厳密に1件検証する。NoticeTest に新しい文言・アクションの検証も追加。版変更なし、統合済みの本体と中継の確認用 release もビルド。

追加訂正（初回は270件中リンク経路の通知集計が1件失敗、他の修正済み差分は保持）。未確定のリンク経路でも新しい通知仕様を適用する。swapUncertain_linkFallsBackOnlyOnceUnlessCancelledOrHomeVisibleAfterIntent の splitUnavailableCount を使う1行を、取消・ホームは通知リストが空、それ以外は厳密に listOf(Notice.SplitUncertain) のみ、と通知の種類まで確認する比較に置き換える。件数や条件は変えずに検証を強化し、共通の集計と他の検証には触れない。上記2箇所は司令塔が明示した新仕様。今回はこのリンクの1行だけ訂正して下記コマンドで再検証。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/notice/Notice.kt
app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt
app/src/test/java/com/gt8d/launcher/notice/NoticeTest.kt
app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.notice.*' :app:assembleRelease :panelhost:assembleRelease

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
