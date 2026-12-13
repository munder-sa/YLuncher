# YLuncher

**帰り道、何を聴こう。**

車に乗ったら、いつものセットをひと押し。左でプレイリストを眺めていると、右のボードに「20分後に雨」。純正ナビに道案内を任せて、GT8Dの画面を音楽と天気に使う。そんな日のためのランチャーです。

**[v4.0.2 を入手](https://github.com/munder-sa/YLuncher/releases/tag/v4.0.2-release)**　·　[ブラウザで試す](docs/README.md#ブラウザで試す)　·　[導入と更新](docs/install.md)　·　[画面ガイド](docs/board.md)　·　[変更履歴](docs/CHANGELOG.md)

<picture>
  <source media="(prefers-reduced-motion: reduce) and (max-width: 600px)" srcset="docs/site/img/journey/dusk-normal.webp">
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/site/img/journey/cover.webp">
  <source media="(max-width: 600px)" srcset="docs/site/img/journey/board.webp">
  <img src="docs/site/img/journey/drive.webp" alt="雨の予報を確認して「夕凪」を再生。ジャケットを広げて歌詞を開くと、次の曲「雨あがり」でも歌詞の表示が続きます。">
</picture>

「夕凪」をかけると、雨量グラフが引いてプレイヤーが現れます。気になった一節は、プレイリストを開いたまま隣で確認。そのまま曲を送れば、次の歌詞も同じ場所に。

[5つの場面を静止画で見る](docs/board.md#帰り道に一曲)　·　[曲を続けて送ったとき](docs/board.md#曲を続けて送ったとき)　·　[再生中も雨を見たいとき](docs/board.md#曲を聴く間も雨を見る)

> GT8D（Android 15）向けです。ボードはv4.0.0にサンプルデータを表示したものです。風景は紹介用のイメージです。

## v4の新しいパネル

**設定 → パネルとホーム → 新しいパネル** をオンにし、片側にパネルを置いたセットを開きます。新規導入時とv3からの更新時はオフです。v4からの更新では、選んだ表示と配置を引き継ぎます。

| こんなとき | ボードの使い方 |
| --- | --- |
| 出発前に、この先の雨を見ておきたい | [日付と気温の下に、横長の雨量グラフを置く](docs/board.md#日付と天気の下に雨量グラフを置く)。待機中は最大2枠×2段です。 |
| 音楽を聴きながら歌詞を追いたい | [歌詞をオン](docs/install.md#歌詞表示)にして、プレイヤーを拡大。歌詞がある曲で吹き出しを押します。 |
| 休憩中にミュージックビデオを見たい | [映像はアプリ、再生操作はボード](docs/board.md#音楽と動画を操作する)。操作ボタンの下には、上段に選んだものが残ります。 |
| 別のアプリを開きたい | [アプリとセットのタブ](docs/board.md#アプリとセットを切り替える)から選べます。登録したアプリが先頭に並び、残りは縦にスクロールできます。 |

## ホームと画面セット

ふだんは音楽アプリとボード、休憩中は動画アプリとボード。「設定 → 画面セット」で左右のアプリやパネル、分割比率を決めておくと、次からはホームのセットを押すだけです。最後に使ったセットを起動時に自動で開くこともできます。

![ホーム左側のセットを選びながら、右側で「夕凪」を再生](docs/site/img/journey/home.webp)

横広のホームでは、時計と天気は左側に、音楽は右側に。ウィジェットの配置は分割画面で編集します。

<details>
<summary>画面端での切り替え、リンク、小窓、地図、分割の復旧</summary>

- **切り替え**　画面端の取っ手からセットやホームに移動できます。ドックには通信状態と、手動で選んだアプリや直近7日間によく使ったアプリが並びます。[ジェスチャとドックの使い方](docs/board.md#画面端とドックの操作)
- **リンクと小窓**　既定のブラウザをYLuncherにすると、リンクを隣のブラウザで開けます。小窓（PiP）の検出を有効にすると、対応アプリを分割に戻せます。
- **マップ**　Driving Mode Launcherをセットに登録すると、分割画面でGoogle マップのフリードライブを開けます。
- **分割と復旧**　「使用状況へのアクセス」を許可すると、左右に目的のアプリが並んだかを確認してから切り替えの幕を外します。分割の失敗が続く場合は、設定の「許可のチェック」で分割方式を確認できます。端末内には直前の正常な設定を1世代保存します。

</details>

## 導入と更新

**v4.0.2** では、曲の途中に広告が入っても、吹き出しを押し直す必要はありません。アプリが広告と知らせている間はジャケットを表示し、曲に戻ると見つかった歌詞を同じ場所に表示します。[動画を見ているときや、ホームと分割で曲が違うとき](docs/board.md#歌詞がジャケットに切り替わったら)の動きも見直しました。

[v4.0.2 の配布ページ](https://github.com/munder-sa/YLuncher/releases/tag/v4.0.2-release)から **本体・中継の両APKと `SHA256SUMS.txt`** を同じフォルダに保存します。ADBでGT8Dに接続し、そのフォルダで実行します。

```sh
sha256sum -c SHA256SUMS.txt &&
adb install -r YLuncher-4.0.2.apk &&
adb install -r YLuncher-panel-4.0.2.apk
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

[実機の場面テスト](docs/install.md#8-場面テスト開発用)　·　[テストスクリプト](scripts/device-scenarios.sh)　·　[資料一覧・設計・実測と過去の資料](docs/README.md)

自分のGT8Dで使うために開発している個人プロジェクトです。
