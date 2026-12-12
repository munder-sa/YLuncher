最初に `tasks/RULES.md` を読み、従う。

# Task 343 統合後のアイコン反映とテスト同期

新規テスト BoardPanelBindingTest.firstAppsFrameLaunchesExactComponentsWhileIconsArePendingAndSkipsExcludedEntries の225行、blocked.complete直後のimage().assertIsDisplayedで失敗（95件中1件のみ）。XMLを確認し、テストで実際にカタログに画像が到着してCompose画面に反映されることを確認・同期してから表示・寸法を検証する。親のテストにあるSnapshot.sendApplyNotifications、rule.waitUntilなども参考にし、条件・検査を弱めず、固定sleepや期待値の変更不可。実装側に原因があればBoardAppsGridの範囲で直す。アイコンを待たずアプリを起動でき、取得後の実アイコンが58dpで表示されることが要件。他のテスト変更禁止。別途BoardCombinedForecast.kt:140 の「bars && values != null」の後半が常にtrueとの警告があるため、冗長なnull判定のみ省く（barsでスマートキャスト可能）。他の変更はしない。指定のコマンドでこのテストクラスを実行する。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストと期待値の変更や検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardAppsGrid.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCombinedForecast.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest'
