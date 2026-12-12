最初に `tasks/RULES.md` を読み、従う。

# Task 315 パネル中継の再生成後も開き直しの制限を維持

計画 docs/superpowers/plans/2026-12-12-refactoring-candidates.md を参照。

## Global Constraints / Review Focus

Task 314 の新規テストを司令塔が実行し、9件中 fourthRelaunch_afterRecreation_blockedAtTenSeconds のみ失敗。追加修正はユーザー承認済み。PanelHostActivity の lastRelaunchAtMs を relaunchCount と同様に保存・復元。従来のキーがない Bundle での互換性、elapsedRealtime 使用、上限3回、直近から10秒ちょうどは抑止・10秒超ならリセットという条件、RESULT_OK で終了する仕様を保つ。既存と新規のテストには触れない。前のタスクの未コミット差分には一切触れない。

指示した範囲で既存の見た目・操作、分割・リンク・保存の仕様を維持する。テスト名・期待値・検証強度を維持する。依存追加、Git 更新、実機操作、外部送信はしない。対象テストの実行結果と決めたことを日本語で報告。

## 変更できるファイル
write panelhost/src/main/java/com/gt8d/launcher/panelhost/PanelHostActivity.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :panelhost:testDebugUnitTest --tests 'com.gt8d.launcher.panelhost.PanelHostActivityTest'
