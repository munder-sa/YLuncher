最初に `tasks/RULES.md` を読み、従う。

# Task 338 天気＋降雨の統合検証

Task335〜337の許可対象を一本化する。司令塔が差分照合と `codex-verify tasks/338-forecast-integration.md`、両APKのReleaseビルド、実機での上書きと表示確認を担当する。追加実装には別の指示書を使う。時間別アイコン、降雨6点、欠損・不明、最小枠での収まり、配置の保存と読み戻し、ホームと分割の共用を確認。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストと期待値の変更や検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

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

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
