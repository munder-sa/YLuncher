# YLuncher

GT8D（Android 15）のための、車載向けカスタムランチャー。v3.1.2。
**いつもの左右の組み合わせを、ひと押しで。確実に、純正と同じ仕上がりで開きます。**

![ホーム：画面セットも音楽も、ここから。](docs/site/img/home.png)

| アプリとパネル | セット表示 |
| --- | --- |
| ![アプリとパネル](docs/site/img/set-panel.png) | ![セット表示](docs/site/img/panel-sets.png) |
| 左に YouTube、右に必要な操作をまとめて。 | パネルから次の組み合わせを選ぶ。 |
| **アプリ一覧** | **設定** |
| ![アプリ一覧](docs/site/img/app-list.png) | ![設定](docs/site/img/settings.png) |
| アプリを選び、編集や設定へ。 | 画面セットや操作を、自分に合わせる。 |

## 安定して動く

v3 で分割の仕組みを作り直し、「開かない」「崩れる」をなくしました。

- **確実に分割する**：エンジンをかけた直後でも、しばらく使っていなかったアプリでも、セットはそのまま分割で開きます。
- **純正と同じ仕上がり**：比率も仕切りの位置も、純正の分割と同じです。レイアウトが崩れません。
- **速い**：使っているアプリなら約3秒で、左右がそろいます。
- **途中を見せない**：分割がそろうまで幕で隠し、そろったところで見せます。途中でホームを押しても、中途半端な画面は残りません。
- **うまくいかなくても止まらない**：方法を3段に用意していて、1つが使えなければ次の方法で開きます。システムの画面を巻き込んで落とさないよう、命令を送る前に状態を確かめます。
- **自分で直す**：
  - アプリの更新などで外れた許可（通知へのアクセス・ユーザー補助など）は、次の起動で自動的に戻します。
  - 純正ランチャーが固まって分割を受け付けないときは、自動で立て直します。
  - 失敗したときの様子を端末に記録するので、あとから原因を追えます。

## できること

- **画面セット**：左右のアプリ・比率・パネルの位置をまとめて保存し、ひと押しで再現します。仕切りのダブルタップで入れ替えた左右も覚えます。
- **起動したら、いつもの画面**：車の起動後、最後に使ったセットを自動で開きます。
- **リンクは隣に開く**：今のアプリを残したまま、外部ブラウザを分割の反対側に開きます。
- **パネル**：時計・天気・ミニプレイヤー・アイコン・ドックを狭い幅にまとめ、左右どちらにも置けます。アプリとセットの表示を切り替えられます。
- **端のジェスチャ**：どのアプリを使っていても、画面の端から次・前のセットやホームへ移動できます。端の帯を縦になぞると、車側（純正の画面）に切り替わります。
- **ミニプレイヤーと歌詞**：
  - ホームとパネルに再生中の曲を表示します。ジャケットから再生アプリを開いたり、お気に入りに登録したりできます。
  - 背景はジャケットの色を拾い、アルバムごとの色味になります。
  - 歌詞は Apple Music の単語ごとに光る歌詞に対応しています（設定で Apple にログイン）。Apple から取れない曲は [AMLL TTML DB](https://github.com/amll-dev/amll-ttml-db) → [LRCLIB](https://lrclib.net) の順に探します。AMLL TTML DB の歌詞を作ってくださっている皆さんに感謝します。
  - 歌詞表示をオンにした間だけ、取得元に応じて再生中の曲の情報（カタログ曲 ID・曲名・アーティスト・アルバム名・長さ）を送ります。オフ（既定）の間は歌詞を取得しません。
- **天気と雨の予報**：時計の右に、現在地の天気・気温・湿度と、この先60分の雨の予報（「20分後に雨がふります」など）を出します。天気は [Open-Meteo](https://open-meteo.com/)、雨の予報は Yahoo! JAPAN の気象情報 API を使っています（[Web Services by Yahoo! JAPAN](https://developer.yahoo.co.jp/sitemap/)）。
- **ドックのステータス**：SIM の電波と回線の種類、Wi-Fi、Bluetooth を表示します。
- **よく使うアプリが自動でドックに**：直近7日間の使い方から、よく使うアプリをドックに並べます。
- **マップはフリードライブで**：Driving Mode Launcher をセットに入れると、分割のままマップを運転用の画面で開きます。
- **小窓（PiP）も分割へ**：小窓で再生中のアプリも、セットを開くときに小窓を解いて分割に並べます。

## 使い方の流れ

1. **設定でセットを作る**：左右のアプリと比率を選び、いつもの組み合わせを保存します。
2. **セットを呼び出す**：ホームのカードを押すか、端のジェスチャで呼び出します。
3. **リンクやアプリは隣に開く**：今の画面を使いながら、もう片方の画面へ開きます。

## 導入

動作環境は GT8D・Android 15 です。最新の APK は [Releases](https://github.com/munder-sa/YLuncher/releases/latest) にあります。本体 → 中継（panel）の順にインストールし、YLuncher を既定のホームにします。

```sh
adb install -r YLuncher-3.1.2.apk
adb install -r YLuncher-panel-3.1.2.apk
adb shell cmd notification allow_listener com.gt8d.launcher/com.gt8d.launcher.media.MediaListenerService
adb shell cmd role add-role-holder android.app.role.HOME com.gt8d.launcher 0
```

初回は「使用状況へのアクセス」「通知へのアクセス」「ほかのアプリの上に表示」「通知」を許可してください。一度許可すれば、更新で外れても次の起動で自動的に戻ります。

小窓（PiP）を分割に戻すには、設定 → ユーザー補助 → 「YLuncher(PiP の判定)」を有効にします（任意。画面の内容は読み取りません）。天気は任意で、位置情報（おおよそ）の許可と、設定の「天気」での設定が要ります。

詳しくは [導入手順](docs/install.md) を、版ごとの変更は [更新履歴](docs/CHANGELOG.md) を参照してください。

## よくある質問

<details>
<summary>なぜアプリが2つあるの？</summary>

パネルを独立したアプリ（中継）にして、その中でパネルを開くことで、パネルを分割の片側に安定して置けます。

</details>

<details>
<summary>音楽が表示されない</summary>

通知へのアクセスが外れている可能性があります。YLuncher を開き直すと自動で戻ります。戻らないときは、設定の「許可のチェック」から許可してください。

</details>

<details>
<summary>分割が失敗したら？</summary>

幕が閉じて知らせが出ます。もう一度押してください。続くときは、設定の「許可のチェック」を確認してください。

</details>

<details>
<summary>純正のホームに戻したい</summary>

設定の「純正ランチャーに戻す」を選んでください。

</details>

## 開発者向け

### 構成

| モジュール | パッケージ | 役割 |
| --- | --- | --- |
| `:app` | `com.gt8d.launcher` | ランチャー本体 |
| `:panelhost` | `com.gt8d.launcher.panel` | パネルを開く中継アプリ |

### 使っている技術

- Kotlin 2.1.0、Android Gradle Plugin（AGP）8.7.3
- Jetpack Compose（Material 3）
- DataStore + kotlinx.serialization
- Robolectric による JVM テスト
- minSdk 35（Android 15）

### ビルドとテスト

JVM テストと debug 版のビルド：

```sh
./gradlew test assembleDebug
```

release 版のビルド：

```sh
./gradlew assembleRelease
```

リリースの署名には、Git に含めない `keystore.properties` を使います。署名鍵も Git に含めません。`keystore.properties` がない場合は、debug の署名鍵が使われます。

### 実機の場面テスト

[scripts/device-scenarios.sh](scripts/device-scenarios.sh) を使います。デバッグ版が必要で、セット1は「左 YouTube・右 パネル」にします。

```sh
bash scripts/device-scenarios.sh --only set_cancel_cold
bash scripts/device-scenarios.sh --only set_cancel_thenOpen
```

準備と確認内容は [導入手順 §8](docs/install.md#8-場面テスト開発用) を参照してください。紹介ページは [docs/site/index.html](docs/site/index.html) です。

自分用のプロジェクトです。
