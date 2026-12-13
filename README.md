# YLuncher

GT8D（Android 15）向けの車載ランチャーです。左右のアプリやパネル、分割比率を「画面セット」に保存して、ホームからひと押しで呼び出せます。

**[v4.0.0 をダウンロード](https://github.com/munder-sa/YLuncher/releases/tag/v4.0.0-release)**　·　[導入と更新](docs/install.md)　·　[ボードの使い方](docs/board.md)　·　[変更履歴](docs/CHANGELOG.md)　·　[資料一覧](docs/README.md)

## v4の新しいパネル

**設定 → パネルとホーム → 新しいパネル** をオンにして、片側にパネルを置いたセットを開きます。新規導入時とv3からの更新時はオフです。v4のβ版で選んだ表示と配置はそのまま使えます。

| 待機 | 音楽 | 動画 |
| --- | --- | --- |
| ![日付と天気の下に横長の降雨予報](docs/site/img/v4/idle.png) | ![上にミニプレイヤー、下に日付と天気](docs/site/img/v4/music.png) | ![動画の再生操作と、その下に日付と天気](docs/site/img/v4/video.png) |

分割画面のパネル側だけを抜き出した表示例です。画像はv4.0.0の画面にサンプルデータを入れて作成しました。

- **ボード**の鉛筆から、天気・カレンダー・降雨予報・天気＋降雨を配置できます。待機時は最大2枠×2段。下段だけ横長にもできます。
- **音楽や動画**の再生情報が届くと、プレイヤーの下に上段のウィジェットが並びます。待機に戻ると下段が再び現れます。同じ音楽アプリでは、曲を送っても通常・拡大・歌詞の選択を保ちます。
- **アプリ**には登録したものを先頭に、起動できるアプリをすべて表示します。幅に合わせて列数が変わり、縦にスクロールできます。**セット**からは別の組み合わせを開けます。

[配置の手順と各画面を見る](docs/board.md)　·　[ウィジェット編集を試す](docs/design/yluncher-widget-editor.html)（HTMLを保存してブラウザで開きます）　·　[紹介ページの開き方](docs/README.md#ブラウザで試す)

## ホームと画面セット

![横広のホーム。左側に時計、天気、画面セットとアプリ。右側に音楽プレイヤー](docs/site/img/v4/home.png)

横広のホームは、左側に時計や天気、セット、よく使うアプリをまとめ、右側を再生専用にしています。ウィジェットの編集は分割画面で行います。

- **画面セット**　「設定 → 画面セット」で左右のアプリと比率を保存します。パネルは左右どちらにも置けます。起動後は最後に使ったセットを自動で開けます。
- **切り替え**　画面端の取っ手からセットやホームに移動できます。ドックには通信状態と、手動で選んだアプリや直近7日間によく使ったアプリが並びます。[ジェスチャとドックの使い方](docs/board.md#画面端とドックの操作)
- **リンクと小窓**　既定のブラウザをYLuncherにすると、リンクを隣のブラウザで開けます。小窓（PiP）の検出を有効にすると、対応アプリを分割に戻せます。
- **マップ**　Driving Mode Launcherをセットに登録すると、分割画面でGoogle マップのフリードライブを開けます。
- **分割と復旧**　「使用状況へのアクセス」を許可すると、左右に目的のアプリが並んだかを確認してから切り替えの幕を外します。分割の失敗が続く場合は、設定の「許可のチェック」で分割方式を確認できます。端末内には直前の正常な設定を1世代保存します。

## 導入と更新

[v4.0.0 の配布ページ](https://github.com/munder-sa/YLuncher/releases/tag/v4.0.0-release)から **本体・中継の両APKと `SHA256SUMS.txt`** を同じフォルダに保存します。ADBでGT8Dに接続し、そのフォルダで実行します。

```sh
sha256sum -c SHA256SUMS.txt &&
adb install -r YLuncher-4.0.0.apk &&
adb install -r YLuncher-panel-4.0.0.apk
```

本体がホームと分割を制御し、中継がパネルを分割の片側に開きます。両方を同じ版にそろえてください。初回はYLuncherを既定のホームに設定し、**設定 → 許可のチェック** で使用状況・通知へのアクセス、ほかのアプリの上への表示などを確認します。

設定はドック下端の9点の「アプリ一覧」を長押しすると開けます。[接続と初回設定、更新後の確認、純正ホームに戻す手順](docs/install.md)をまとめています。

## 歌詞・天気と通信

- **歌詞**は初期設定でオフです。オンの間、取得先に応じて曲のカタログIDや曲名・アーティスト・アルバム名・長さを送ります。接続済みのApple Music、[AMLL TTML DB](https://github.com/amll-dev/amll-ttml-db)、[LRCLIB](https://lrclib.net/)の順で探します。同期歌詞を提供してくださる皆さんに感謝します。[歌詞を設定する](docs/install.md#歌詞表示)
- **天気**はおおよその位置情報を使います。現在の天気・気温・湿度と今日の予報は [Open-Meteo](https://open-meteo.com/)、この先60分の降雨予報は [Web Services by Yahoo! JAPAN](https://developer.yahoo.co.jp/sitemap/) を利用します。雨の予報にはYahoo! JAPANのClient IDが必要です。[天気を設定する](docs/install.md#天気任意)

## よくある質問

<details>
<summary>更新してもボードが出ない</summary>

「設定 → パネルとホーム → 新しいパネル」をオンにし、片側がパネルのセットで「ボード」を選びます。横広のホームにはウィジェットや鉛筆が出ません。従来の表示に戻すときは同じスイッチをオフにします。

</details>

<details>
<summary>曲名や操作ボタンが出ない</summary>

「通知へのアクセス」を確認し、再生アプリで一度再生します。操作の種類はアプリや作品によって変わります。[アプリごとの表示例](docs/board.md#音楽と動画を操作する)もご覧ください。

</details>

<details>
<summary>分割できない、または純正のホームに戻したい</summary>

分割に失敗するときは「許可のチェック」と、アプリの分割対応を確認します。純正ホームには「設定 → 純正ランチャーに戻す」から切り替えられます。[トラブル対処](docs/install.md#7-よくあること)

</details>

## 開発者向け

| モジュール | パッケージ | 役割 |
| --- | --- | --- |
| `:app` | `com.gt8d.launcher` | ホーム、設定、分割の制御 |
| `:panelhost` | `com.gt8d.launcher.panel` | パネルの中継 |

JDK 17・Android SDK 35を使用します。Kotlin、Jetpack Compose（Material 3）、DataStore、kotlinx.serialization、Robolectricのバージョンは[依存関係の一覧](gradle/libs.versions.toml)を参照してください。本体と中継の版は[gradle.properties](gradle.properties)でそろえます。

```sh
./gradlew test assembleDebug
./gradlew :app:assembleRelease :panelhost:assembleRelease
```

署名鍵と `keystore.properties` はGitに含めません。ファイルがない場合はローカルのdebug鍵を使うため、異なる鍵で署名した配布版への上書きはできません。

[実機の場面テスト](docs/install.md#8-場面テスト開発用)　·　[テストスクリプト](scripts/device-scenarios.sh)　·　[設計・実測と過去の資料](docs/README.md)

自分のGT8Dで使うために開発している個人プロジェクトです。
