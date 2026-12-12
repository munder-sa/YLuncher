最初に `tasks/RULES.md` を読み、従う。

# Task 312 パネルの再生時間と表示中の購読テスト

計画 docs/superpowers/plans/2026-12-12-refactoring-candidates.md を参照。

## Global Constraints / Review Focus

B2 のみ。PanelScreen で再生情報(StateFlow)と経過時刻をテストから注入できる最小の構成にし、本番既定は既存と同一。末尾ラムダ互換と500ms更新、STARTED/停止/再表示と曲変更を保つ。3つのテストで MediaWatcher._nowPlaying のリフレクション書き換えを廃止し、インスタンスごとの入力を使う。PanelVisibilityTest の実画面と期待内容は維持し、停止中は更新せず再表示で最新へ追従する条件を小さいテストでも独立に検証。AppNotIdleException の原因は断定しない。待ち時間の延長・条件の緩和禁止。実画面の単独と下記3クラス一括で実行。

指示した範囲で既存の見た目・操作、分割・リンク・保存の仕様を維持する。テスト名・期待値・検証強度を維持する。依存追加、Git 更新、実機操作、外部送信はしない。対象テストの実行結果と決めたことを日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/PanelPlaybackPosition.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/PanelVisibilityTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/InitialIconPreparationTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/PanelScreenTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.PanelVisibilityTest.panelPositionAndMediaCollection_stopThenSyncLatestWhileOnlyStarted'
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.PanelVisibilityTest' --tests 'com.gt8d.launcher.ui.panel.PanelScreenTest' --tests 'com.gt8d.launcher.ui.panel.InitialIconPreparationTest'
