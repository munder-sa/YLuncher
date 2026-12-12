最初に `tasks/RULES.md` を読み、従う。

# Task 325 配置の保存形式と時間別気温

他担当向けの契約を厳守。config で @Serializable enum class BoardWidget { Weather, Calendar, Rain, Empty } と @Serializable data class BoardLayout(val wide: Boolean = false, val left: BoardWidget = BoardWidget.Weather, val right: BoardWidget = BoardWidget.Calendar, val single: BoardWidget = BoardWidget.Weather) を定義。LauncherConfig.boardLayout: BoardLayout = BoardLayout() は既定時に書かない。他担当が参照する public メンバー fun swapped(): BoardLayout（左右だけ交換）、fun place(rightSlot: Boolean, widget: BoardWidget): BoardLayout（wideならsingleのみ。通常は指定した枠、反対と同じ非Emptyなら左右交換）、val needsWeather: Boolean（表示中の枠にWeatherかRain）を実装。両方空きや横長空き可。旧設定や不正型、未知値は ConfigCodec でこの項目内だけ復旧し、正しい反対枠を維持、不正枠は既定値が重複するならEmpty、両方有効の重複は左優先。保存と復元、後方互換、壊れた項目と編集操作をテスト。gradle.properties の共通版のみ 4.0.0-beta2、108 へ。

weather に data class HourlyTemperature(val time: java.time.LocalDateTime, val temperatureC: Double?) と CurrentWeather の末尾に val hourly: List<HourlyTemperature> = emptyList() を追加。OpenMeteoClient の既存リクエストに hourly=temperature_2m と forecast_hours=14 を追加（timezone=auto維持）。hourly.time と hourly.temperature_2m 配列を同じ添字で取得し ISO現地日時と有効な数値を返す。値の欠損はnullで時刻保持、配列不整合・時刻不正等は安全に無効化し既存currentを絶対に壊さない。全current欠損は既存の再試行を変えない。UI側が現在時刻より先の3時間刻みの正時4件を選ぶ。通信回数・送信先・権限を増やさない。MockWebServerで正常、日付またぎ、不正、欠損、リクエスト内容と回数を検証。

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

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
