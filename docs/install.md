# YLuncher 導入手順（GT8D）

[README](../README.md) ／ [ボードの使い方](board.md) ／ [変更履歴](CHANGELOG.md) ／ [資料一覧](README.md)

**v4.1.0（版127）**　GT8DのAndroid 15（API 35、1920×954）で確認しています。分割にはGT8Dのメーカー機能を使います。インストールや設定変更は停車中に行ってください。

| 目的 | 進め方 |
| --- | --- |
| 初めて入れる | [接続](#1-前提と接続) → [配布ファイル](#2-配布ファイルとビルド) → [インストール](#3-インストール更新) → [初回設定](#4-初回の設定) |
| 上書き更新する | [配布ファイル](#2-配布ファイルとビルド) → [インストール](#3-インストール更新) → [更新後の確認](#更新した後に確かめること) |
| 導入前にボードを試す | [帰り道に一曲](board.md#帰り道に一曲) と [ブラウザで動く無音のデモ](README.md#ブラウザで試す) |
| v4のボードを使う | [新しいパネルをオンにする](#新しいパネル) → [ウィジェットを配置する](board.md#日付と天気の下に雨量グラフを置く) |
| 困ったとき | [よくあること](#7-よくあること) ／ [元に戻す・削除する](#9-元に戻す削除する) |

### GT8Dの上端の余白をなくす・IPv6を設定する

別アプリの [GT8Dシステム補助 2.0.0](https://github.com/munder-sa/YLuncher/releases/tag/gt8d-system-guard-v2.0.0-release) を使います。YLuncherの動作には必須ではありません。既存の「GT8D IPv6補助」には同じ署名で上書きできます。本体とパネル中継はそのまま使えます。

「ステータスバーを隠す」は端末全体に反映され、上端から通知欄を開けなくなる場合があります。停車中または卓上で、[導入と標準の高さへの戻し方](../GT8D-IPv6-Guard/README.md)を確認してから操作してください。

## 1. 前提と接続

配布版を使う場合、PC側で必要なのはADBとSHA-256の照合手段です。以下はWindowsのADBをWSLから呼ぶ例です。LinuxやmacOSでADBを使う場合は `adb.exe` を `adb` に読み替えてください。

USBデバッグで接続するか、GT8Dでワイヤレスデバッグを有効にします。初めて無線でつなぐ場合は「ペア設定コードによるデバイスのペア設定」を開き、ペア設定用のアドレスを `adb.exe pair` に指定します。コードは自分のPC上の入力欄にだけ入力します。ペア設定済みならこの操作は不要です。

接続にはワイヤレスデバッグのメイン画面の「IPアドレスとポート」を使います。下の例のプレースホルダーを端末の表示に置き換えてください。USB接続では `devices -l` だけ実行します。

```sh
adb.exe connect "IPアドレス:接続ポート"
adb.exe devices -l
```

GT8Dが `device` と表示されることを確認します。複数台が出る場合は各コマンドの `adb.exe` の後に `-s "対象端末のシリアル"` を追加します。GT8Dの再起動後はワイヤレスデバッグの有効状態と接続ポートを確認し直してください。

<a id="2-ビルド"></a>

## 2. 配布ファイルとビルド

### 配布版を使う場合

ビルドは不要です。[v4.1.0 のリリースページ](https://github.com/munder-sa/YLuncher/releases/tag/v4.1.0-release) の「Assets」から以下の3ファイルを同じフォルダに保存し、[インストール](#3-インストール更新)へ進みます。

| ファイル | パッケージ名 | 用途 |
| --- | --- | --- |
| [YLuncher-4.1.0.apk](https://github.com/munder-sa/YLuncher/releases/download/v4.1.0-release/YLuncher-4.1.0.apk) | `com.gt8d.launcher` | 本体「YLuncher」。ホーム、設定、分割の制御 |
| [YLuncher-panel-4.1.0.apk](https://github.com/munder-sa/YLuncher/releases/download/v4.1.0-release/YLuncher-panel-4.1.0.apk) | `com.gt8d.launcher.panel` | 中継「YLuncher パネル」。分割の片側にパネルを置く |
| [SHA256SUMS.txt](https://github.com/munder-sa/YLuncher/releases/download/v4.1.0-release/SHA256SUMS.txt) | — | 本体と中継のSHA-256照合用 |

### 自分でビルドする場合

JDK 17とAndroid SDK 35を用意し、リポジトリ直下で実行します。Windowsでは `./gradlew` を `gradlew.bat` に読み替えます。

```sh
./gradlew :app:assembleRelease :panelhost:assembleRelease
```

- 本体は `app/build/outputs/apk/release/app-release.apk`、中継は `panelhost/build/outputs/apk/release/panelhost-release.apk` に出力されます。
- 本体と中継は**同じ鍵**で署名します。`keystore.properties` がない場合はローカルのdebug鍵が使われます。署名鍵やこのファイルはGitに含めません。インストール済みのアプリと署名が異なると上書きできません。
- 両方の版はルートの [gradle.properties](../gradle.properties) の `ylVersionCode` と `ylVersionName` で決まります。実機確認用の版は `<次の正式版>-betaN` とします。
- [開発用の場面テスト](#8-場面テスト開発用)にはdebug版（`./gradlew assembleDebug`）が必要です。

## 3. インストール・更新

中継は本体が定義する権限を使います。新規導入も上書き更新も **本体 → 中継** の順で両方を入れてください。

配布版は3ファイルを保存したフォルダで実行します。下のコマンドは、両APKの照合に成功するとインストールに進みます。照合に失敗した場合はファイル名と対象版を確認し、配布ページから取得し直してください。

```sh
sha256sum -c SHA256SUMS.txt &&
adb.exe install -r YLuncher-4.1.0.apk &&
adb.exe install -r YLuncher-panel-4.1.0.apk
```

自分でビルドした場合は、リポジトリ直下でインストールします。以下はWSLのパスをWindows用に変換する例です。WSL以外では各APKのパスを直接指定します。

```sh
adb.exe install -r "$(wslpath -w "$PWD/app/build/outputs/apk/release/app-release.apk")" &&
adb.exe install -r "$(wslpath -w "$PWD/panelhost/build/outputs/apk/release/panelhost-release.apk")"
```

本体・中継とも `Success` が出たことを確認します。同じ署名で上書きすると、設定と保存済みのApple Musicの接続を引き継げます。

<details>
<summary>設定の自動バックアップと復旧</summary>

アプリ内の `config.last-good.json` に正常な設定を1世代保存します。初回の読み込み時に有効な退避がなければ作成し、設定変更時に変更前の内容を保存します。`config.json` が破損した場合は原本を `config.bak.json` に退避し、正常なバックアップがあれば復旧します。設定のリセット時は退避も初期化します。アプリのデータを消去すると退避も消えます。

</details>

### 更新した後に確かめること

まず両パッケージの版を確認します。どちらも `versionName=4.1.0`、`versionCode=127` なら更新完了です。途中で失敗したらエラーを確認し、残った旧版の更新を済ませます。

```sh
adb.exe shell dumpsys package com.gt8d.launcher | grep -E 'versionName=|versionCode='
adb.exe shell dumpsys package com.gt8d.launcher.panel | grep -E 'versionName=|versionCode='
```

YLuncherを開き、数秒後に「設定 → 許可のチェック」を確認します。メーカーのシステム機能（carsyso）が使える場合、以前に付けた通知へのアクセス・他のアプリの上に表示・使用状況へのアクセス・ユーザー補助・Bluetoothの復元を試みます。外れたままのものは、次の表で必要な許可を付け直します。強制停止後はユーザー補助も確認してください。

**v3から更新した方へ**　従来の表示が続くのは正常です。「設定 → パネルとホーム → 新しいパネル」をオンにするとボードを使えます。

**v4から更新した方へ**　選んだ表示・タブ・配置を引き継ぎます。更新のためにアプリを削除したり、データを消したりする必要はありません。新しいパネルの下端は左から「ボード」「アプリ」「セット」のアイコンです。v4.1で加わった「曲の色」と「動きを減らす」は、どちらも初期設定でオフです。

## 4. 初回の設定

ドック下端の9点の「アプリ一覧」を長押しします。アプリ一覧上部の「設定」ボタンからも開けます。**設定 → 許可のチェック** に不足している許可と、各設定画面への入口が並びます。

| # | 許可 | 用途 | adb で行う場合 |
|---|---|---|---|
| 1 | 通知へのアクセス | ミニプレイヤー・歌詞(再生中の曲を知る) | `cmd notification allow_listener com.gt8d.launcher/com.gt8d.launcher.media.MediaListenerService` |
| 2 | 使用状況へのアクセス | 分割の左右がそろったかの判定、よく使うアプリ | `appops set com.gt8d.launcher GET_USAGE_STATS allow` |
| 3 | 他のアプリの上に表示 | 画面両端の取っ手・切り替えの幕・失敗の通知帯 | `appops set com.gt8d.launcher SYSTEM_ALERT_WINDOW allow` |
| 4 | 通知の表示 | 常駐通知「YLuncher 動作中」 | `pm grant com.gt8d.launcher android.permission.POST_NOTIFICATIONS` |
| 5 | Bluetooth 接続 | ドックの Bluetooth 状態表示 | `pm grant com.gt8d.launcher android.permission.BLUETOOTH_CONNECT` |
| 6 | 既定のホーム | YLuncher をホームにする | `cmd role add-role-holder android.app.role.HOME com.gt8d.launcher 0` |
| 7 | ユーザー補助(PiP の判定)※任意 | 小窓(PiP)再生中のアプリをパネルから開いたとき、分割に組み直す。画面の内容は読まない | 下記 |
| 8 | 既定のブラウザ※任意 | リンクを分割で開く。実際に表示するブラウザは設定「リンクの行き先」で選ぶ(既定 Chrome) | `cmd role add-role-holder android.app.role.BROWSER com.gt8d.launcher 0` |
| 9 | 位置情報(おおよそ)※任意 | ホームとパネルの天気・気温・湿度・雨の予報（現在地）。設定 →「天気」の「許可する」でも付けられる | `pm grant com.gt8d.launcher android.permission.ACCESS_COARSE_LOCATION` |

ADBを使う場合は、表のコマンドを `adb.exe shell` に続けて実行します。

初めてホームに設定する場合はAndroidの既定のホームアプリで「YLuncher」を選びます。ユーザー補助を使う場合は、Androidの設定で「YLuncher(PiP の判定)」だけを有効にします。ほかのユーザー補助サービスはそのまま残してください。

## 5. 動作の確認

- [ ] ホームボタンで YLuncher のホームが出る。
- [ ] セットのカードから分割で開く（初期のセット1は左にYouTube、右にパネル）。
- [ ] 画面両端の取っ手を内側にスワイプするとセットが切り替わる。
- [ ] 音楽アプリで再生するとミニプレイヤーに曲名が出る。
- [ ] 新しいパネルを使う場合は、分割画面で「ボード」「アプリ」「セット」を切り替えられる。ドック上端の通信表示を押して「設定」を開ける。
- [ ] YLuncherを既定のブラウザにした場合は、分割中のアプリからリンクを開くと、隣にブラウザが開く。

## 6. 機能ごとの設定

### 新しいパネル

1. **設定 → パネルとホーム → 新しいパネル** をオンにします。初期設定はオフです。
2. ホームで片側にパネルを置いたセットを開き、下端の左にある「ボード」タブで鉛筆を押します。新しい組み合わせは「設定 → 画面セット → セットを追加」から作れます。
3. 枠を選び、「天気」「カレンダー」「降雨予報」「天気＋降雨」から選んで「完了」を押します。「取消」なら保存せずに戻ります。

待機時は「2枠」で上下に最大2枠ずつ、「下段横長」で上に2枠・下に横長1枠を置けます。「横長」は1段だけです。再生情報がある間は上段のウィジェットがプレイヤーの下に移り、下段は設定を残したまま隠れます。横広のホーム右側は再生専用です。

- [選曲前に大きな雨量グラフを見る](board.md#日付と天気の下に雨量グラフを置く)
- [再生中にも気温と雨量を残す](board.md#曲を聴く間も雨を見る)
- [音楽・動画をボードから操作する](board.md#音楽と動画を操作する)

### 曲の色と動き

横広のホームや分割ボードで、ドック上端の電波やWi-Fiのマークを押してみてください。音楽の曲情報がそろうと「曲の色」を選べます。「動きを減らす」は、再生情報がないときや動画の表示中、または分割の「アプリ」「セット」タブで選べます。どちらも **設定 → パネルとホーム** からいつでも変更できます（新しいパネルがオンの場合）。[表示例と操作](board.md#通信表示から選ぶ)

### リンクを隣に開く

Androidの既定のブラウザにYLuncherを設定し、「設定 → リンクの行き先」で「ブラウザで分割」を選びます。「開くブラウザ」で実際に表示するブラウザを選びます。分割せずに表示したい場合は「全画面で開く」を選びます。

### 歌詞表示

横広のホーム、または分割ボードの音楽を拡大した画面で、歌詞ボタンを押してジャケットと歌詞を切り替えます。曲の情報がそろっているときは、通信表示から「歌詞」を選ぶと分割の通常表示から直接歌詞を開けます。歌詞表示は既定でオフです。オンの間だけ、取得先に応じて曲のカタログID・曲名・アーティスト・アルバム名・長さを歌詞の取得に使います。オフの間は歌詞を取得しません。

複数のアプリを同時に再生しているときは、分割ボードに表示中の曲を優先して歌詞を探します。ホームが別の曲を表示しているときは、ホームの曲名とジャケットを残します。

アプリが広告と通知した内容や、Apple Musicのミュージックビデオなど動画と判別できたものは歌詞検索に使いません。広告の情報が届かない場合や、VLCなどで音楽と動画を区別できない場合は、従来どおり曲名とアーティスト名がそろうと検索することがあります。[歌詞がジャケットに切り替わったら](board.md#歌詞がジャケットに切り替わったら)

接続済みのApple Musicの単語同期歌詞、[AMLL TTML DB](https://github.com/amll-dev/amll-ttml-db)、[LRCLIB](https://lrclib.net/)の同期歌詞、LRCLIBの平文の順に探します。

### Apple Music の歌詞に接続する(任意)

1. 「設定」の「音楽」から「Apple Music の歌詞」→「Apple Musicにログイン」を選びます。
2. YLuncher内の画面でAppleにログインし、「このアカウントで接続」を押します。
3. 「接続済み」と「この端末に保存済み」の表示を確認します。

接続情報は端末内に暗号化して保存し、同じ署名での更新や端末の再起動後に復元します。パスワードやWeb用トークンをチャットやログに貼らないでください。同じ画面から手動入力もできます。接続を解除するときは、YLuncher内のWebログイン情報も消すか選べます。認証が無効になったら再ログインしてください。

### 天気(任意)

ホームでは時計の右に、現在地の天気・気温・湿度と、この先60分の雨の予報が出ます。ボードの「天気」は気温と湿度の2行、「天気＋降雨」は今日のアイコン1つとこの先60分の雨です。[ウィジェットの表示例](board.md#ウィジェットを選ぶ)もご覧ください。

1. 「設定 → 天気」の「許可する」で、おおよその位置情報を許可します。天気だけならここまでで使えます。
2. 雨の予報を使う場合は [Yahoo!デベロッパーネットワーク](https://e.developer.yahoo.co.jp/dashboard/) で発行したClient IDを入力して「保存」を押します。「消去」で削除できます。保存先は端末内のアプリ専用領域で、バックアップ・端末の移行・ログには含めません。

ホームやパネルが見えている間に取得します。新しい分割パネルでは、ボードの表示中に見えている段で天気や雨を使う場合に取得します。

| 情報 | 取得元 | 更新の目安 |
| --- | --- | --- |
| 天気・気温・湿度、日別の天気 | [Open-Meteo](https://open-meteo.com/) | 30分ごと、または5km以上移動したとき |
| 10分刻みの降雨予報 | [Web Services by Yahoo! JAPAN](https://developer.yahoo.co.jp/sitemap/) | 10分ごと |

位置情報は緯度・経度を小数第2位に丸めて各サービスに送ります。降雨予報のリクエストには保存したClient IDも使います。取得に失敗したときは1分後に再試行します。

### 自作のショートカットのアプリを分割で開く

起動するとすぐ別のアプリを開いて自分は閉じるアプリ(例: 自作の GPT Live)は、そのままでは分割の片側に置けない。そのアプリの `AndroidManifest.xml` のランチャーの Activity に次の `<meta-data>` を書くと、YLuncher は**行き先のアプリを分割に置き、分割ができてから1回だけリンクを送る**。

```xml
<activity android:name=".LauncherActivity" android:exported="true" ...>
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
    <!-- 必須: 分割に実際に置くアプリ -->
    <meta-data android:name="com.gt8d.launcher.split.PACKAGE" android:value="com.openai.chatgpt" />
    <!-- 任意: 分割ができてから送る先(パッケージ/クラス) -->
    <meta-data android:name="com.gt8d.launcher.split.COMPONENT" android:value="com.openai.chatgpt/com.openai.chatgpt.MainActivity" />
    <!-- 任意: 送るリンク(ACTION_VIEW の data) -->
    <meta-data android:name="com.gt8d.launcher.split.URI" android:value="https://chat.com/?mode=voice" />
</activity>
```

- `PACKAGE` だけなら、行き先のアプリを分割に置くだけ。
- `COMPONENT` は、行き先の**本体の画面**にする。中継の画面(ChatGPT なら `ChatGptDeeplinkActivity`)に送ると、行き先が冷えているとき分割の外に全画面で出ることがある。
- 行き先が入っていない・`PACKAGE` が自分自身・左右の行き先が同じ、のどれかなら、今までどおりそのアプリ自身で開く。
- 全画面で開くとき(ホームの段など)は、そのアプリ自身を開く。
- 送れたかは、診断ログ(タグ `GT8D`)の `redirect target=… sent=true` で分かる。

## 7. よくあること

| 症状 | 確認すること |
| --- | --- |
| 更新後も従来の表示が出る | 本体と中継を両方更新し、[新しいパネル](#新しいパネル)をオンにします。 |
| 曲の色が白いまま | [曲の色](#曲の色と動き)をオンにします。曲やジャケットの情報がない場合や、使える色がない場合は白のままです。 |
| 下段が見えない、鉛筆がない | 再生情報が残っている間は下段が隠れます。横広のホームで編集する場合は先にパネルを含むセットを開きます。[配置の違い](board.md#日付と天気の下に雨量グラフを置く)を参照してください。 |
| ミニプレイヤーに曲が出ない | 音楽アプリで一度再生し、「通知へのアクセス」を確認します。必要に応じて許可をオフからオンに切り替えて再接続します。アプリによっては操作用の情報が届きません。 |
| 曲送りのあと、シークやお気に入りが使えない | 操作先を確認中です。同名曲などで曲を区別できないときは、音楽アプリで操作してください。[曲を続けて送ったとき](board.md#曲を続けて送ったとき) |
| 「雨予報不明」や「—」が出る | 位置情報と通信状態を確認します。降雨予報にはYahoo! JAPANのClient IDも必要です。「雨の予報なし」は、この先60分に降雨を見込まない場合の表示です。 |
| 分割できず全画面で開く | 設定 → 許可のチェック → 分割の方式を確認します。分割に対応するアプリを選び、必要に応じて「メーカー方式に戻す」を押します。 |
| 起動直後に設定画面が黒い | 一度ホームに戻って設定を開き直します。原因は未特定です。 |
| ADBがつながらない | GT8Dのワイヤレスデバッグを有効にし、接続ポートを再確認します。ペア設定用ポートとは異なります。 |
| 上書き時に署名エラーが出る | 元の版と同じ鍵で署名したAPKを用意します。アンインストールやアプリデータの消去で端末内の設定とバックアップが消えるため、先に署名を確認してください。 |

分割に失敗したときの記録は、端末の `/data/system/yl_diag/<日時>-<理由>/` に最大10件残ります。必要に応じて `adb.exe pull /data/system/yl_diag` で取得できます。診断記録にはログやタスク一覧、画面の画像が含まれるため、共有前に個人情報を確認してください。

## 8. 場面テスト(開発用)

debug 版の本体・中継が必要(release 版には場面テスト用の受け口 `DebugPanelReceiver` が無い)。セット1を「左 YouTube | 右 パネル」にし、Chrome・YouTube・Apple Music・Google マップを入れておく。

[場面テストスクリプト](../scripts/device-scenarios.sh)は端末の設定と表示を一時的に変更し、ログや画面を保存します。対象のGT8Dのシリアルを指定し、必要な場面を選んで実行してください。

```sh
export ADB="adb.exe -s 対象端末のシリアル"
bash scripts/device-scenarios.sh --only set_cancel_cold
bash scripts/device-scenarios.sh --only set_cancel_thenOpen
```

`--only` で絞った場合も前提場面は実行されます。全場面を通す場合は引数を省き、YLuncherを既定のホームにした場面も含めるときは `--with-ylauncher-home` を指定します。

- 実行前に設定を退避し、終了時(途中失敗を含む)に戻す。結果は `build/device-scenarios/<日時>-<PID>/summary.md`。`cleanup FAIL` があれば設定の復元に失敗しているので、報告に出る退避ファイルを確かめる。
- 分割を呼び出すときは、GT8Dのメーカー機能（carsyso）やメーカーの分割入口を使用します。実測条件は[分割の検証記録](performance/2026-12-12-speed-stability.md)と[新パネルの比較](performance/2026-12-12-v4-panel.md)を参照してください。

## 9. 元に戻す・削除する

- **純正のホームに戻す**には、「設定 → 純正ランチャーに戻す」を開き、純正のホームを選びます。ADBを使う場合は次のコマンドを実行します。

  ```sh
  adb.exe shell cmd role add-role-holder android.app.role.HOME com.android.launcher3 0
  ```

- **従来のパネルに戻す**には、設定 →「パネルとホーム」→「新しいパネル」をオフにします。v4のまま配置を保持できます。
- **前の版に戻す**場合は、端末がダウングレードを許可しているときに限り、同じ署名の旧版 APK を本体 → 中継の順に `install -r -d` で上書きする。v2.x〜v4.1.0 は設定の形式が同じ版3。旧版で設定を保存し直すと、その版で扱えない項目（v4.0.xでは曲の色と動きを減らす設定、v3以前では新パネルの選択・タブ・配置など）が失われることがあります。v1.0 まで戻す場合は [archive/install-v1.0.md §9](archive/install-v1.0.md#9-v15-から-v10-に戻す) に従う。
- **削除する**場合は純正のホームに戻し、既定のブラウザも確認してから、**中継 → 本体**の順にアンインストールします。アプリ内の設定も消える。

  ```sh
  adb.exe uninstall com.gt8d.launcher.panel &&
  adb.exe uninstall com.gt8d.launcher
  ```
