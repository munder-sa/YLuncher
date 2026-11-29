最初に tasks/RULES.md を読み、従う。

# Task 280: 現在地の天気と 60 分の雨予報を取得する部分(画面は作らない)

## 背景
- ユーザーの要望(2026-11-29): ホームとパネルの時計の右に、現在地の天気(アイコンだけ)・気温・湿度、この先 60 分の雨の予報を出す。表示の決まりは `docs/design/ui-compact/proposal.md` の「時計の右に置く現在地の天気」(A 案)。**天気名の文字は出さない**(アイコンだけ)。
- この Task はデータの取得と整形だけ。画面・権限の要求・設定画面・`AppGraph` への組み込みは次の Task で行う。新しい package `com.gt8d.launcher.weather` に閉じる。
- 使ってよいライブラリは既存の OkHttp 5 と kotlinx.serialization(json)、テストは mockwebserver3。依存の追加はしない。

## データ源
1. 天気・気温・湿度: Open-Meteo `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,weather_code,is_day&timezone=auto`。鍵は要らない。
2. 雨の予報: Yahoo! 気象情報 API `https://map.yahooapis.jp/weather/V1/place?coordinates={lon},{lat}&appid={clientId}&output=json&interval=10`(経度,緯度の順)。応答の `Feature[0].Property.WeatherList.Weather[]` に `Type`(`observation` / `forecast`)・`Date`(YYYYMMDDHHMI)・`Rainfall`(mm/h)。実測1件+予測6件(10〜60分先)を使う。
- 送る座標は**小数第2位に丸める**(約 1km)。
- Client ID は**コードに書かない**。呼ぶ側が文字列で渡す(保存場所と入力は次の Task)。空なら Yahoo! は呼ばずに「欠測」。
- Yahoo! の結果はためない(規約でキャッシュ禁止)。毎回取り直す前提でよい。Open-Meteo の結果も、このクラスでは保持しない(取り直しの間隔は次の Task)。
- どちらも基底 URL をコンストラクタで差し替えられるようにする(テスト用)。タイムアウトは接続・読み取りとも 10 秒。

## 作るもの(`app/src/main/java/com/gt8d/launcher/weather/`)
1. `WeatherModels.kt`
   - `CurrentWeather(icon: WeatherIcon?, temperatureC: Double?, humidityPercent: Int?)` — null は「-」で出す欠測。
   - `enum class WeatherIcon` — proposal の「現在の天気とアイコン」の表のまとまり(晴れ/おおむね晴れ/晴れ時々曇り/曇り/霧/霧雨/雨/雪/にわか雨/にわか雪/雷雨/ひょうを伴う雷雨。着氷性の区別と昼夜も表のとおり)。`fun weatherIconFor(wmoCode: Int, isDay: Boolean): WeatherIcon?`(未知のコードは null)。
   - `RainOutlook` — proposal の「この先60分の雨」の表の5通り: `StartsIn(minutes)`、`StopsIn(minutes)`、`AllHour`(60分先まで雨)、`None`(雨の予報なし)、`Unknown`(欠測)。6時点の値(バー用、mm/h、欠測なし時だけ)も持つ。
   - `fun rainOutlookOf(nowMmH: Double?, nextMmH: List<Double?>): RainOutlook` — 0.1 mm/h 以上を「雨あり」。実測か6時点のどれかが欠測(null・件数が6でない・負の値・NaN)なら `Unknown`。最初に判定が変わる時点の分(10〜60)を返す。
2. `OpenMeteoClient.kt` — `suspend fun fetch(lat: Double, lon: Double): CurrentWeather`。HTTP エラー・時間切れ・JSON の崩れ・項目の欠け → 欠けた項目だけ null(全部取れなければ全部 null)。例外を外に出さない。
3. `YahooRainClient.kt` — `suspend fun fetch(lat: Double, lon: Double, clientId: String): RainOutlook`。Client ID 空・HTTP エラー(400/503 など)・時間切れ・JSON の崩れ → `Unknown`。`Date` の並びで実測と10〜60分先を決める(応答の順番に頼らない)。例外を外に出さない。
4. `CoordinateRounding.kt`(または上のどれかの中) — 小数第2位への丸め。

## テスト(`app/src/test/java/com/gt8d/launcher/weather/`)
- `WeatherModelsTest.kt`: WMO の各まとまりの代表コードと昼夜、未知のコード → null。`rainOutlookOf` の5通り(proposal のモックの値: 雨が近い `0 → 0,0.1,0.8,1.2,0.4,0` は StartsIn(20)、雨が止む `1.4 → 0.6,0,0,0,0,0` は StopsIn(20) など)、0.1 ちょうどの境界、欠測の各種。
- `OpenMeteoClientTest.kt`(mockwebserver3): 正常、項目の欠け、500、JSON の崩れ。送った座標が丸められていること。
- `YahooRainClientTest.kt`(mockwebserver3): 正常(順番を入れ替えた応答でも正しい)、Client ID 空で呼ばない、400、503、JSON の崩れ、件数不足。`coordinates` が「経度,緯度」の順で丸められていること。

## 作るファイル(これ以外は触らない)
- create: `app/src/main/java/com/gt8d/launcher/weather/WeatherModels.kt`
- create: `app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt`
- create: `app/src/main/java/com/gt8d/launcher/weather/YahooRainClient.kt`
- create: `app/src/main/java/com/gt8d/launcher/weather/CoordinateRounding.kt`(作らないなら報告に書く)
- create: `app/src/test/java/com/gt8d/launcher/weather/WeatherModelsTest.kt`
- create: `app/src/test/java/com/gt8d/launcher/weather/OpenMeteoClientTest.kt`
- create: `app/src/test/java/com/gt8d/launcher/weather/YahooRainClientTest.kt`

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.gt8d.launcher.weather.*'`

## 報告
作ったもの、テスト結果(件数・失敗数)、決めたこと。
