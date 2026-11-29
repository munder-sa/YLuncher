最初に tasks/RULES.md を読み、従う。

# Task 285: 天気の取得に失敗したら早めに取り直す/設定の天気の画面の文字色

## 背景(実機 2.3.11-beta4、2026-11-29)
1. アプリを再起動した直後、雨の予報は取れたが、天気・気温・湿度が「- - -」のまま。`WeatherRepository.refresh` は取得に失敗して全部欠測(`CurrentWeather(null, null, null)`、または取得側の失敗による `RainOutlook.Unknown`)でも `currentAt`/`rainAt` を進めるため、次の取り直しが 30 分/10 分先になる。
2. 設定の「天気」の画面(`settings/WeatherScreen.kt`)で、「位置情報は許可されています/いません」とクレジットのリンク「Web Services by Yahoo! JAPAN」が、暗い背景に黒っぽい文字で読めない(59・61 行目付近。色の指定がない)。

## 仕様
1. 取り直し:
   - Open-Meteo の結果が**全項目欠測**なら失敗とみなし、`currentAt`・`lastLocation` を進めない(次の 1 分の見直しで取り直す)。一部でも取れたら成功(今のまま 30 分/5km)。
   - Yahoo! の結果が `RainOutlook.Unknown` なら失敗とみなし、`rainAt`・`rainId` を進めない(次の 1 分で取り直す)。Client ID が空のときは今のまま呼ばない。
   - 失敗が続いても 1 分より短い間隔では呼ばない(今のループの 1 分の見直しに任せる)。表示は今のまま「-」。
2. 文字色: その2つの文字を、同じ設定画面の他の文字と同じ読みやすい色にする(既存の設定画面の部品・`Palette` の書き方に合わせる)。リンクは下線のままでよい。
3. 他は変えない。

## 変えるファイル
- write: `app/src/main/java/com/gt8d/launcher/weather/WeatherRepository.kt`
- write: `app/src/main/java/com/gt8d/launcher/settings/WeatherScreen.kt`
- write: `app/src/test/java/com/gt8d/launcher/weather/WeatherRepositoryTest.kt`(失敗→1分後に取り直す、成功→30分/10分は待つ、を Open-Meteo と Yahoo! それぞれで)
- write: `app/src/test/java/com/gt8d/launcher/settings/WeatherScreenTest.kt`(2つの文字の色が背景と区別できる色であること。既存の確かめ方に合わせる)

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.gt8d.launcher.weather.*' --tests 'com.gt8d.launcher.settings.*'`

## 報告
変えたこと、テスト結果(件数・失敗数)、決めたこと。
