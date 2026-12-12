最初に `tasks/RULES.md` を読み、従う。

# Task 328 ボード編集と天気・カレンダー・降雨の統合検証

Task 325〜327 の統合対象を以下のリストで検査する。合意内容は docs/superpowers/plans/2026-12-13-v4-board-widgets.md 。司令塔が codex-verify で本体と中継の全テストと assembleDebug、次いで両方の assembleRelease とGT8Dでの場面確認を行う。修正の委譲は問題ごとに指示書と allow を分ける。この指示書で追加の実装はしない。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、旧タイマー案を撤回し3種類＋2枠／横長を採用。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D 約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
write app/src/main/java/com/gt8d/launcher/weather/WeatherModels.kt
write app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt
write gradle.properties
create app/src/test/java/com/gt8d/launcher/config/BoardLayoutTest.kt
create app/src/test/java/com/gt8d/launcher/weather/HourlyTemperatureTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardCalendar.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardTilesTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
