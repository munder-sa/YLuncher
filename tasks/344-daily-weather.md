最初に `tasks/RULES.md` を読み、従う。

# Task 344 今日の天気を日別で取得

旧仕様の時別気温・アイコン取得を撤去。OpenMeteoClient の includeHourlyIcons は AppGraph と共に撤去し current の同じリクエストで daily=weather_code、forecast_days=2、timezone=auto を要求。hourly・forecast_hoursは送らない。https://open-meteo.com/en/docs の日別コード（その日の最も強い天候）と日付列 daily.time を確認済み。WeatherModels の HourlyTemperature を data class DailyWeather(val date: LocalDate, val icon: WeatherIcon?) に、CurrentWeather の hourly を val daily: List<DailyWeather> = emptyList() に置換。現在値の昼夜・全欠損時の再試行契約・通信先等を維持。日別は weatherIconFor(code, true)、欠測・文字列・不正値を晴れにせず日付と同じ添字で対応、無効日付は無視、後続をずらさない。既存の HourlyIconsTest.kt と HourlyTemperatureTest.kt 内を新仕様の検証へ更新（ファイルはそのまま）。要求項目・回数、年跨ぎ、異常な配列と型、昼夜と日別の独立、現在値全欠損など。UIとそのテスト側の移行は別worktreeの345が担当するので単独でコンパイル不可でよい。

## Global Constraints / Review Focus

2026-12-13 β6で今日の天気1個と時間別降雨だけの小型ウィジェットに変更する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「5つの天気アイコンと時間別の気温・天気取得」「カードを下端まで伸ばす」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt
write app/src/main/java/com/gt8d/launcher/weather/WeatherModels.kt
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
write app/src/test/java/com/gt8d/launcher/weather/HourlyIconsTest.kt
write app/src/test/java/com/gt8d/launcher/weather/HourlyTemperatureTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
