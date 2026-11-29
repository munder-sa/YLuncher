最初に tasks/RULES.md を読み、従う。

# Task 283: 時計の右に現在地の天気・気温・湿度・60 分の雨予報を出す

## 背景
- ユーザーの要望と決定(2026-11-29): 時計の右(A 案。ホームは日付の右、分割のパネルは時計の右)に、**天気のアイコン(文字なし)・気温・湿度・この先 60 分の雨予報**を出す。**取れないものは、その値の場所に「-」だけ**(理由を問わない。アイコンの場所も「-」)。取れた値は出したまま。
- 見た目と寸法の正: `docs/design/ui-compact/proposal.md` の「時計の右に置く現在地の天気」の **A 列**(天気枠の高さ 64、天気アイコン 28、気温 22sp、湿度 18sp、予報文 18sp、しずく・予報アイコン 18、現在値の下に予報文)、アイコンの形の表(WMO のまとまり)、雨予報の文の表(「N分後から雨」「あとN分で止む」「60分先まで雨」「雨の予報なし」)、`mock.html#a`。**A 案は 6 本のバーなし**。天気名の文字は出さない(読み上げ用の contentDescription には天気名を入れる)。
- 取得部分は Task 280 で済み: `com.gt8d.launcher.weather` の `OpenMeteoClient`、`YahooRainClient`、`CurrentWeather`、`WeatherIcon`、`RainOutlook`、`roundedCoordinate`。これを使う。

## 仕様
1. **位置**: 権限は `ACCESS_COARSE_LOCATION` だけ(Manifest に追加)。`LocationManager` の最後の位置(fused・network・passive のうち新しいもの)を使う。位置がなければ全部「-」。
2. **取り直し**: 画面(ホームかパネル)が見えている間だけ動かす(既存の `ui/lifecycle/VisibleUiLifecycle.kt` の仕組みに合わせる)。Yahoo! の雨予報は 10 分ごと(結果はためない。規約)。Open-Meteo は 30 分ごと、または前回の位置から 5km 以上動いたとき。見えるようになった時点で古ければすぐ取る。取得は IO で、画面を止めない。
3. **状態**: `WeatherRepository`(新規)が `StateFlow` で `CurrentWeather` と `RainOutlook` を出す。`AppGraph` に1つ持たせる。ホームとパネルの両方がそれを表示する。
4. **表示**: 新規の `WeatherBadge` composable(アイコンは Compose の `ImageVector`/`Canvas` で描く。形と色はモックの表のとおり、色だけに頼らない)。ホームは `HomeClockHeader` の日付の右、パネルは `PanelContent` の時計の右。入りきらない幅では天気を出さず時計を優先する(時計は削らない)。
5. **Client ID**: 設定に「天気」の画面を足す(`SettingsRoute.Weather`、ルートの一覧に「天気」)。中身:
   - Yahoo! の Client ID の入力欄(パスワード風に伏せ字、保存ボタン、消去ボタン)。保存先は**アプリ専用の SharedPreferences(`weather_secrets`)だけ**。ログ・設定の書き出し(`ConfigCodec`)・クラッシュ報告に出さない。コードに既定値を書かない。
   - 位置情報の許可の状態と「許可する」ボタン(`ActivityResultContracts.RequestPermission` で `ACCESS_COARSE_LOCATION`)。
   - 画面の最下部にクレジット「Web Services by Yahoo! JAPAN」を、`https://developer.yahoo.co.jp/sitemap/` へのリンクとして出す(文言・リンクは変えない。極端に小さくしない: 本文と同じ 20sp でよい)。
6. 位置の許可がないときは、`MissingPermission` に足して警告を出すことは**しない**(天気は任意の機能。表示は「-」になるだけ)。
7. 使われなくなった `app/src/main/java/com/gt8d/launcher/ui/panel/SetAddIcon.kt` は、他で使っていなければ中身を空にせず**そのまま**残す(削除は別途)。

## 作る/変えるファイル(これ以外は触らない)
- create: `app/src/main/java/com/gt8d/launcher/weather/WeatherRepository.kt`
- create: `app/src/main/java/com/gt8d/launcher/weather/WeatherSecrets.kt`
- create: `app/src/main/java/com/gt8d/launcher/ui/home/WeatherBadge.kt`
- create: `app/src/main/java/com/gt8d/launcher/settings/WeatherScreen.kt`
- write: `app/src/main/AndroidManifest.xml`
- write: `app/src/main/java/com/gt8d/launcher/AppGraph.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeClockHeader.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelContent.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt`
- write: `app/src/main/java/com/gt8d/launcher/settings/SettingsNav.kt`
- write: `app/src/main/java/com/gt8d/launcher/settings/SettingsScreen.kt`
- テスト:
  - create: `app/src/test/java/com/gt8d/launcher/weather/WeatherRepositoryTest.kt`(取り直しの間隔・5km・見えていない間は取らない・位置なしで全部欠測・Client ID 空で Yahoo! を呼ばない。時計と位置と2つのクライアントは差し替えて使う)
  - create: `app/src/test/java/com/gt8d/launcher/ui/home/WeatherBadgeTest.kt`(天気モックの5場面: 晴れ・雨が近い・雨が止む・雨の予報だけ取れない・すべて取れない。「-」の出方、天気名の文字が出ないこと、contentDescription)
  - create: `app/src/test/java/com/gt8d/launcher/settings/WeatherScreenTest.kt`(保存・消去・伏せ字・クレジットの文言とリンク)
  - write(必要な所だけ): `app/src/test/java/com/gt8d/launcher/ui/home/HomeClockHeaderTest.kt`、`app/src/test/java/com/gt8d/launcher/ui/panel/PanelContentTest.kt`、`app/src/test/java/com/gt8d/launcher/ui/panel/PanelScreenTest.kt`、`app/src/test/java/com/gt8d/launcher/ui/layout/LayoutMatrixTest.kt`、`app/src/test/java/com/gt8d/launcher/settings/SettingsScreenTest.kt`、`app/src/test/java/com/gt8d/launcher/settings/SettingsNavTest.kt`
- 1920x954・238dpi でホーム・分割とも、天気を足しても時計・日付・ドックがはみ出さないことを `LayoutMatrixTest` で確かめる。

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.*' --tests 'com.gt8d.launcher.weather.*' --tests 'com.gt8d.launcher.settings.*'`

## 報告
作ったもの・変えたこと、テスト結果(件数・失敗数)、決めたこと。
