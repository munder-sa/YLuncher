最初に `tasks/RULES.md` を読み、従う。

# Task 326 天気・カレンダー・降雨予報の2枠と横長表示

別worktreeのTask325が config に enum class BoardWidget { Weather, Calendar, Rain, Empty }、data class BoardLayout(val wide: Boolean = false, val left: BoardWidget = BoardWidget.Weather, val right: BoardWidget = BoardWidget.Calendar, val single: BoardWidget = BoardWidget.Weather)、そのメンバー fun swapped(): BoardLayout と fun place(rightSlot: Boolean, widget: BoardWidget): BoardLayout（wide時はsingleのみ。通常は対向と同じ非Emptyを選ぶと左右交換）、val needsWeather: Boolean、LauncherConfig.boardLayout: BoardLayout を追加する。Task326 が BoardWidgets(date, weather, idle, height, layout: BoardLayout = BoardLayout(), onAdd: (rightSlot: Boolean) -> Unit = {}, time: java.time.LocalDateTime = date.atStartOfDay()) に拡張する。他担当が用意する型・関数をこちらで定義しない。統合前はビルド不要。 Task325は weather.CurrentWeather.hourly: List<HourlyTemperature>（time: java.time.LocalDateTime, temperatureC: Double?）を追加。Task327 が BoardWidgets に実時刻・保存済み配置・空き枠の onAdd を渡す。BoardClock のシグネチャ維持。

BoardWidgets を上記の通り実装。左右は等幅、横長はsingleを全幅。既定配置のβ1のタグ、動作とテストを厳守。Empty は「＋ 追加」クリックで onAdd（横長はfalse）。天気とカレンダーはタップ動作なし。天気と降雨の並置では天気側の雨予報とYahooクレジット重複を避ける。日付・曜日は維持、横長は左に月日曜日、右に日曜始まり当月の月間カレンダーで今日を強調。低い音楽枠は読みやすい今週の帯へ縮退。天気横長は今の天気アイコンと気温等＋timeより先の3時間刻みの正時（0,3,6,…）4点の時刻と気温。日付またぎを扱い、予報なしは現況と欠損を示す。Open-Meteo出典小さく表示。
降雨予報は既存 RainOutlook の5状態を読みやすい要約にし、10分ごと60分先の6本の強度棒を正確に、横長は時刻差の目盛と単位 mm/h を表示。0の雨を降雨と描かない。Unknown・不正は降雨なしとせず欠損。Yahoo出典維持、グラフに読み上げ。非タップ。高さと文字に応じ二次情報を整理、既存のスクロールと大文字対応を維持。通常のGT8Dで枠の下に飛び出さないように。追加テストで交換、空、横長3種、時刻と日付境界、雨の5状態・棒と欠損、狭い枠・大文字を検証。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、旧タイマー案を撤回し3種類＋2枠／横長を採用。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D 約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardCalendar.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardTilesTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
