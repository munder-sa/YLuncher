最初に `tasks/RULES.md` を読み、従う。

# Task 360 β9 統合検証

単独 BoardWidget.Weather は上下段・横長・音楽・動画・待機すべて、現在の天気アイコン＋気温、水滴アイコン＋湿度の2行。board_weather 内に等幅のアイコンを左、その右に数値を左揃え、行ごとに縦中心を揃えて2行をひとまとまりで中央配置。気温は boardDegrees の値（例 -2℃）、湿度は例 67%、欠損値は個別に —。Text に従来の contentDescription（気温-2℃、湿度67%、気温不明、湿度不明）。board_weather_icon の contentDescription は weatherName(icon)（天気不明等）、board_humidity_icon は装飾。天気名、湿度ラベル、降雨要約・Yahoo出典を単独天気内に表示しない。Open-Meteo は表示中の「天気＋降雨」(Forecast)に出典がある時のみ単独天気側で重複を省き、それ以外は既存の小さな出典を下に残す。降雨専用・天気＋降雨・ホームは変えない。

357〜359を統合する司令塔の照合専用。追加編集なし。司令塔の検証コマンドは次のとおり。

`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' :app:assembleRelease :panelhost:assembleRelease`

## Global Constraints / Review Focus

2026-12-13 β9で分割ボードの単独の天気ウィジェットを天気アイコン＋気温、水滴＋湿度の2行にする。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。ユーザーがtasks/RULES.md第4項の例外を明示承認。単独天気の旧仕様（天気名や雨や湿度ラベルを文字表示、再生中に湿度非表示と関連する配置）だけ新仕様の検証に置き換える。条件とテスト数を減らさない。欠損・はみ出し・降雨専用・音楽・操作など他の既存検証を維持する。検証を緩めない。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
write gradle.properties
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardWidgetsTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardTilesTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardCombinedForecastTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
