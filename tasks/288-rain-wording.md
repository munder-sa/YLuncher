最初に tasks/RULES.md を読み、従う。

# Task 288: 雨予報の文言を変える

## やること
`app/src/main/java/com/gt8d/launcher/ui/home/WeatherBadge.kt` の雨予報の文言を、次のとおりに変える(ユーザー決定。一字一句このまま)。

| 状態 | 今 | 新 |
|---|---|---|
| `RainOutlook.StartsIn` | `${rain.minutes}分後から雨` | `${rain.minutes}分後に雨がふります` |
| `RainOutlook.StopsIn` | `あと${rain.minutes}分で止む` | `あと${rain.minutes}分で雨がやみます` |
| `RainOutlook.AllHour` | `60分先まで雨` | `1時間以上ふり続けます` |

- `RainOutlook.None`(`雨の予報なし`)と `Unknown` は変えない。アイコン・分の計算・レイアウトは変えない。
- テストの期待値を新しい文言に合わせる: `app/src/test/java/com/gt8d/launcher/ui/home/WeatherBadgeTest.kt`(87・89・92 行目付近)、`app/src/test/java/com/gt8d/launcher/ui/layout/LayoutMatrixTest.kt`(410 行目付近)。文言の置き換え以外はテストを変えない。
- 文が長くなるので、LayoutMatrixTest の「切れずに置けるか」の検査が落ちたら、レイアウトを直さずに報告して止まる。

## 変えてよいファイル
- write: `app/src/main/java/com/gt8d/launcher/ui/home/WeatherBadge.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/home/WeatherBadgeTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/layout/LayoutMatrixTest.kt`

## 検証
`/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.home.*' --tests 'com.gt8d.launcher.ui.layout.*'`
