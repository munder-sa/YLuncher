最初に `tasks/RULES.md` を読み、従う。

# Task 347 β6 統合検証専用

Task 344〜346 の日別天気取得・アイコン1つと下段の降雨予報・待機と動画の小型化を合わせて照合。司令塔が .codex.conf のテストとデバッグビルドで検証する。権限と通信頻度、編集・現在値・保存・ホーム・再生操作・文字拡大時の表示と日跨ぎに注意する。

## Global Constraints / Review Focus

2026-12-13 β6で今日の天気1個と時間別降雨だけの小型ウィジェットに変更する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「5つの天気アイコンと時間別の気温・天気取得」「カードを下端まで伸ばす」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt
write app/src/main/java/com/gt8d/launcher/weather/WeatherModels.kt
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
write app/src/test/java/com/gt8d/launcher/weather/HourlyIconsTest.kt
write app/src/test/java/com/gt8d/launcher/weather/HourlyTemperatureTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCombinedForecast.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardCombinedForecastTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardTilesTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCalendar.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
