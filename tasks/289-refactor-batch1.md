最初に tasks/RULES.md を読み、従う。

# Task 289: リファクタリング第1弾(挙動を変えない小さな整理)

すべて**挙動を変えない**整理。テストの期待値は変えない(関数の呼び方が変わるだけの書き換えは可、内容は同じに保つ)。下の6項目以外には手を入れない。

## 1. 再生位置の計算を1本にする
`app/src/main/java/com/gt8d/launcher/media/NowPlaying.kt` の `fun positionAt(s: SessionSnapshot, nowMs: Long): Long`(88行付近)の本体を `= s.toNowPlaying().positionAt(nowMs)` にする。関数とシグネチャは残す(テストが呼ぶ)。`NowPlaying.positionAt` は変えない。
- `toNowPlaying()` は `durationMs` が 0 以下なら null にするので、上限の扱いは同じになる。違いを見つけたら止めて報告する。

## 2. 2つの APK の版を1か所にする
- ルートの `gradle.properties` に `ylVersionCode=87` と `ylVersionName=2.3.12` を足す。
- `app/build.gradle.kts` と `panelhost/build.gradle.kts` の `versionCode` / `versionName` を、その2つの値から読む(`providers.gradleProperty("ylVersionCode").get().toInt()` など。無ければビルドが失敗する形)。値は今と同じ 87 / 2.3.12。

## 3. OkHttp の版をバージョンカタログへ
`gradle/libs.versions.toml` の `[versions]` に `okhttp = "5.3.2"`、`[libraries]` に `okhttp`(com.squareup.okhttp3:okhttp)、`okhttp-mockwebserver3`(mockwebserver3)、`okhttp-tls`(okhttp-tls)を足し、`app/build.gradle.kts` の3か所の文字列指定を `libs.…` に置き換える。依存の中身は変えない。

## 4. SetRunner のセット番号の保存を1か所にする
`app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`: `currentIndex` の private setter で `_currentIndex.value = value` の後に `d.lastIndex.lastSetIndex = value` も行い、`currentIndex = …` の直後にある `d.lastIndex.lastSetIndex = …` の5行(235・256・315・449・1051行付近)を消す。
- 初期値(プロパティ初期化子)は setter を通らないので、起動時に保存しないことは今と同じ。この前提が崩れていたら止めて報告する。
- `currentIndex` への代入で、保存を伴わないものが他にあれば、変えずに止めて報告する。

## 5. DailyButton を外す
`app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt` の `DailyButton`(151行付近)を削除し、呼び出し6か所を `SettingsButton(...)` の直接呼び出しにする。`enabled` と `kind` は**名前付き引数**で渡す(順番が違うため)。

## 6. リンク設定のブラウザ問い合わせを1回にする
- `app/src/main/java/com/gt8d/launcher/link/BrowserChooser.kt`: `installedBrowsers(pm: PackageManager, handlers: List<ResolveInfo> = <今と同じ queryIntentActivities>)` のように、問い合わせ結果を引数で受けられるようにする(既定値で今と同じ動き)。
- `app/src/main/java/com/gt8d/launcher/settings/LinkScreen.kt`: `handlers` を先に1回だけ問い合わせ、`BrowserChooser.installedBrowsers(pm, handlers)` に渡す。ラベル・アイコンの取り方は変えない。

## 変えてよいファイル
- write: `gradle.properties`
- write: `gradle/libs.versions.toml`
- write: `app/build.gradle.kts`
- write: `panelhost/build.gradle.kts`
- write: `app/src/main/java/com/gt8d/launcher/media/NowPlaying.kt`
- write: `app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`
- write: `app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt`
- write: `app/src/main/java/com/gt8d/launcher/link/BrowserChooser.kt`
- write: `app/src/main/java/com/gt8d/launcher/settings/LinkScreen.kt`

テストファイルは変えない(変えないと通らない場合は止めて報告)。

## 検証(この順に、書かれたとおり実行)
1. `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.*' --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.settings.*' --tests 'com.gt8d.launcher.link.*'`
2. `/home/munde/tools/gradle-run.sh :app:assembleDebug :panelhost:assembleDebug`

報告には、各コマンドの成功/失敗とテスト件数・失敗件数を書く。
