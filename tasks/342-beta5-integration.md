最初に `tasks/RULES.md` を読み、従う。

# Task 342 β5 天気＋降雨、ホームと分割アプリの統合検証

Task335〜341の統合範囲を照合するための検証専用指示書。追加実装は別の指示書で委譲する。Task338の統合先に339・340を取り込む。共通のPanelScreen.ktは元の2993aa2を共通祖先としてgit merge-fileで機械的に統合し、競合があるときは該当箇所だけ別途委譲する。両方の仕様を維持し、分割アプリ・ホーム右側の新しい要件を優先する。

司令塔がallowと差分を照合、関連テストと `codex-verify tasks/342-beta5-integration.md`、本体・中継のリリースビルドと実機上書き、ホームのプレーヤー表示、分割時の編集と統合予報の右枠への保存、アプリタブの多段表示とスクロール、復帰を検証する。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「ホームにウィジェットを表示」「アプリは2段で横送り」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt
write app/src/main/java/com/gt8d/launcher/weather/WeatherModels.kt
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
create app/src/test/java/com/gt8d/launcher/weather/HourlyIconsTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardCombinedForecast.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardCombinedForecastTest.kt
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write gradle.properties
create app/src/test/java/com/gt8d/launcher/config/ForecastLayoutTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardLayoutTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/InitialIconPlan.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardAppsGrid.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelContentTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardIconPlanTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardAppsGridTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
