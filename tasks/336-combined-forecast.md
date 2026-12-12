最初に `tasks/RULES.md` を読み、従う。

# Task 336 天気＋降雨の統合ウィジェット

ユーザー要望「天気予報ウィジェットと降雨予報ウィジェットを統合したい　天気予報はアイコンのみ降雨予報を下段に収まるように（文字は入らなければ無しでもいい）」。新しい1枠にまとめ、既存の天気単体と雨単体は残す。

並行担当の契約（このworktreeには未実装だが以下の通り統合する。これらは編集しない） Task335が HourlyTemperature(time, temperatureC, icon: WeatherIcon? = null) に拡張、Task337が BoardWidget.Forecast を追加。こちらでBoardWidgetsのwhenにForecastの分岐を実装。外枠のtestTagは board_forecast。BoardWidgetsに渡される領域で2枠の左右どちらでも横長でも使う。画面の左右ドックでも向きは同じ。BoardWidgets内のIntrinsicSizeに注意。統合枠は余計に高さを伸ばさず、上下段を明確に揃える。既存の単体表示は従来通り（隣にForecastがあるときWeatherの雨要約は重複させない）。

- 上段は「現在＋次の3時間区切りから3時間間隔4件」の天気を横一列、時系列で等間隔、気象状態は色付きアイコンだけ。天気名・気温・湿度の文字は描かない。予報の判別に必要な「今」「9時」等の短い時刻目盛だけは余裕がある時に小さく添え、狭ければ省略。今のアイコンの強弱や背景で予報と区別。既存BoardHourlyと同じ時刻計算と既存アイコン・色変換を共用。日跨ぎや欠測でずらさず不明を区別。時刻、天気、温度は読み上げで分かるようにする。
- 下段は10分刻み60分先までの降雨グラフ。既存のvalidOutlook、線形の棒・色、要約、単位と説明を再利用し、不正や不明はゼロと区別。降雨なしの時は間延びした大きな空白を避け、降雨なし/不明が見て分かる。高さと幅に応じて雨の要約、時刻目盛、数値を省略し、棒とアイコンを最優先する。2種類の出典は残し、最下部に重ならないように配置。極端な値や狭い領域での折返し・はみ出しやクリップを避ける。横長の大きい枠（実機390×389dp）では余白を生かしアイコンを大きめに、音楽の横長や2枠の片側（最小幅156dp程度・高さ116dp）でも下段まで収める。枠内で縦スクロール不要にする。
- 新規Composeテストで上下関係、日跨ぎ・欠測、6点の雨、無降雨・不明、ホーム相当や左右枠と横長、高さ116dp、幅320dp文字1.3倍の収まり、既存単体との並置を検証。統合時に同名タグが曖昧にならないようにする。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストと期待値の変更や検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardCombinedForecast.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardCombinedForecastTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
