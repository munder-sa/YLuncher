# GT8Dの分割画面で上端36pxを使う

2026-12-14〜15（JST）・Task 446〜449。GT8DのAndroid 15（API 35）、1920×954px、238dpi、YLuncherと中継はv4.1.0（127）。卓上で、PCから初めて上端の高さを変えたときの記録。補助アプリで自動化した後の結果は[GT8Dシステム補助の実機検証](../../../GT8D-IPv6-Guard/docs/verification.md)を参照。

**分割したYouTubeの一覧が画面の上端から始まる。** OSのステータスバーの高さを24dpから0dpに変更した。右パネルの5Gに重なっていたピンも消えた。セットの切り替えとホーム・設定の往復を経ても、画面の上端を使えた。[36pxに戻す手順](../../../tools/gt8d-status-height/README.md)も用意した。

![左列はセット3のYouTubeの左上、右列はセット2の通信カード。下段では一覧が36px上がり、5Gの上のピンも消えている](../../../GT8D-IPv6-Guard/docs/height-comparison.png)

左列と右列は別のセットで撮影した実機の切り出し。上下は同じ座標・同じ倍率。YouTubeの左上390×106pxで、変更前の下70行と変更後の上70行の27,300画素はすべて一致した。パネル右上136×150pxの差分は211画素。変わった範囲は実機のx=1849〜1864、y=7〜27で、従来の位置情報アイコンの範囲と一致した。

## どう変わったか

セット3は左YouTube Morphe（21.35.448、幅1152px）、右Google マップ（幅753px）。マップは全条件で先頭の行から描画した。YouTubeの一覧は左上のロゴだけでなく、x=24〜1127で色が横一色でなくなる最初の行も照合した。

| 条件 | OSが確保した高さ | YouTubeの一覧開始 | 最初の描画変化 | OSのタッチ領域 |
| --- | ---: | ---: | ---: | --- |
| 開始時と各試験の解除後 | 36px | y=36 | y=53 | y=0〜35 |
| 20dpを15秒試験 | 30px | y=30 | y=47 | y=0〜29 |
| 0dpを15秒試験 | 0px | y=0 | y=17 | 空 |
| 0dpでホーム・設定・分割を往復後 | 0px | y=0 | y=17 | 空 |

17pxはYouTube自身のツールバー内の余白。映像の縦横比による帯や、個々のアプリが独自に入れる余白まで消す処理はしていない。動画の再生は行っていない。

- Androidの `MAIN` と `LAUNCHER` の条件で見つかるアプリとYLuncher本体・中継を重複排除した57パッケージで `cmd overlay lookup` を実行。標準の高さと横向きで解決した高さの両方が、変更前は57/57件で24dp、変更後は57/57件で0dpだった。実際に57件すべてを起動したわけではない。
- ホーム、マップ＋右パネル、YouTube＋マップ、Android設定（既存の設定画面に復帰）で `dumpsys window displays` の `statusBars` は `[0,0][0,0]`。分割で `FORCE_CONSUMING` は残るが、アプリに確保させる面積がゼロになった。上部バーのウィンドウ自体はシステムに存在する。
- 本体上のタップはホームのx=1815と右パネルのx=1826、投影先は右パネルのx=1826。縦は0・18・35px。押下中に `dumpsys input` の入力先を照合した。3条件で各3回、計9/9回がYLuncherに届いた。メニューは右パネルではy=18で開き、y=35で閉じた。ホームではy=35で開き、y=48で閉じた。ボタンの外側の余白を押してもボタンの動作は起きない。
- 右パネルのx=1460でy=4から下に引いたところ、通知欄は本体と投影先とも開かなかった。途中の入力先は本体で `StatusBar`、投影先ではパネルだった。**上端からのドラッグがすべてアプリに届くとはいえない。** ADBの `cmd statusbar expand-notifications` と `cmd statusbar collapse` で開閉できた。通知の本文は収録していない。

## 0dpにしてもピンだけ残った理由を切り分ける

最初の0dp適用後、ウィンドウ管理上の高さは0px、タッチ領域は空だった。ただし `dumpsys input` には高さ36pxの枠が残り、通信カードの画像も変更前と全画素が一致した。通知欄の開閉だけではピンが残った。

いったん36pxに戻し、カメラ・マイクを使用していないことを確認。直前の描画からピンを外すため、数秒間だけ `system-icons` を指定した。その間に高さを0dpにして、すぐに `none` で指定を解除した。位置情報の使用状態がオンのままでもピンが消え、通知欄を開閉しても再表示されなかった。高さの設定だけを有効にした状態で `mDisabled1` と `mDisabled2` はともにゼロ。ピンが消えても位置情報へのアクセスは止まらない。

## 試験と復旧

1. 保存しないAndroid 15エミュレータで、解像度・密度・切り欠きなしの状態をそろえ、36pxを再現。30pxを10秒、0pxを12秒試し、両方とも36pxに復帰した。不正な引数、未登録での解除、登録の上書き、有効中の登録解除はいずれも拒否。試験用登録と一時ファイルを取り除き、エミュレータを終了した。
2. GT8Dで、ADBの実行を終えた後も端末側の処理で3秒後に高さを照会できることを確認。15秒の各試験では先に端末側で自動解除を準備して有効化した。読み取り値と実際の表示が両方とも36pxに戻り、20dpの登録解除後は元の一覧のハッシュも一致した。無線を強制切断する試験はしていない。
3. 実機に0dpを適用し、端末全体の高さ、ピン、タッチ、通知欄の代替操作、投影とホーム復帰を確認。開始時と同じセット3の左YouTube一覧、右マップ、6対4に戻した。入力フォーカスはYouTubeからマップに移った。左右の入れ替えは自動保存を伴うため繰り返していない。
4. `logcat` のクラッシュ・ANR、SystemUI、system_server、元のランチャーのプロセスID、YLuncherの設定本体・1世代バックアップ、Morphe設定の照合値、OSの抑制指定、音声再生を確認した。試験中のクラッシュ・ANRは0件で、プロセスIDは変化なし。設定の照合値は維持され、Apple Musicは一時停止、再生中の音声0件。常駐アプリや新しいAPKは導入していない。

## 仕組みと次の起動

[Android 15の高さ計算](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/core/java/com/android/internal/policy/SystemBarUtils.java#L36-L48)とGT8Dの実リソースを照合。この端末は上部の切り欠きがなく、横向きの高さが縦向きの寸法を参照する。[Androidのリソースオーバーレイ](https://source.android.com/docs/core/runtime/rros)を使い、`android:dimen/status_bar_height_default` と `android:dimen/status_bar_height_portrait` の2件だけを変更した。システムイメージの変更、SystemUIの強制終了、端末の再起動はしていない。

[Androidのシェルコマンド](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/services/core/java/com/android/server/om/OverlayManagerShellCommand.java#L381-L412)から直接、寸法型の値を渡すとエミュレータで整数型の範囲外になった。[検証補助](../../../tools/gt8d-status-height/Gt8dStatusHeight.java)は、既にUID 0で実行できるGT8DのADB環境でAndroid 15の非SDKインターフェースを使用する。OverlayManagerに無効状態で登録し、`cmd overlay dump` にある対象・型・値（20dpは `dimension 0x00001401`、0dpは `dimension 0x00000001`）を確認してから有効にした。

**PCからの変更だけでは、次回の本体起動時に自動適用されない。** [Android 15標準の起動処理](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/services/core/java/com/android/server/om/OverlayManagerService.java#L283-L288)はシェルが作成した登録を削除する。GT8Dの `config_systemShell` は今回の所有元と同じ `com.android.shell`。GT8Dの電源を入れ直したときは[状態を確認し、必要なときだけ再適用](../../../tools/gt8d-status-height/README.md)する。PCツール単体の試験では、本体再起動後、投影再接続後、実車での指の操作、左にパネルを置いた場合、動画全画面、カメラ・マイク等の使用表示や新着通知は未検証。補助アプリのβ1では[再起動後の自動適用を確認した](../../../GT8D-IPv6-Guard/docs/verification.md#β1で本体を再起動した結果)。

## PCから元に戻す試験（2026-12-15）

Windowsの [GT8D-StatusBar.cmd](../../../tools/gt8d-status-height/GT8D-StatusBar.cmd) から実行した。起動時は照会だけ行う。0で終了、1で高さを無効にすると、OSの領域は36px、YouTubeの一覧はy=36、最初の描画変化はy=53に戻った。

次に検証補助で今回の無効な登録だけを取り除き、OSの一覧が試験前と一致することを確認。未登録から2を選んだ最初の試験は点灯確認で停止した。GT8Dの `dumpsys power` は276,470文字あり、外部の `printf` に1引数として渡せなかった。電源や音声の診断結果を標準入力で渡すように改めた。長い診断出力で正常時に適用できることと、音声再生中に変更前に止まることを再現テストに加えた。

再度、未登録・24dpから2を選び、0dpへの変更、YouTubeの一覧y=0、最初の描画変化y=17を確認。セット3から2に切り替えてピンが見えないことと、y=18・35で通信カードを開閉できることを確認してからセット3へ戻した。検証補助の一時ファイルと一時的なアイコン抑制は残っていない。停車中・卓上で使う[操作手順](../../../tools/gt8d-status-height/README.md)を参照。

### 検証補助をソースから用意する場合

ソースは [tools/gt8d-status-height](../../../tools/gt8d-status-height/README.md) にある。手元のZIPにはWindows用の2ファイル、DEX、手順、比較画像を同梱。Gitにはソースと手順を置き、バイナリは含めない。再ビルド時は同じJDK 17.0.21、SDK 35、Build Tools 35.0.0（D8 8.6.2-dev）を使う。D8が出力できる範囲に合わせて最小APIを34とし、実行時には35だけを受け付ける。

リポジトリのルートからWSLで次を実行する。同じソースとツールで2回作成したDEXはバイト単位で一致した。照合できない場合はツールチェーンとソースを確認する。

```sh
set -eu
export JAVA_HOME="$HOME/tools/jdk17"
sdk="$HOME/tools/android-sdk"
jar="$sdk/platforms/android-35/android.jar"
src=tools/gt8d-status-height
mkdir -p build
out=$(mktemp -d build/GT8D-StatusBar.XXXXXXXX)
tmp=$(mktemp -d)
"$JAVA_HOME/bin/javac" --release 8 -Xlint:all -Werror -classpath "$jar" -d "$tmp" "$src/Gt8dStatusHeight.java"
"$sdk/build-tools/35.0.0/d8" --lib "$jar" --min-api 34 --output "$tmp" "$tmp/Gt8dStatusHeight.class"
grep -Fx "DEX_SHA256 = \"$(sha256sum "$tmp/classes.dex" | cut -c1-64)\"" "$src/height.py"
cp "$tmp/classes.dex" "$out/Gt8dStatusHeight.dex"
cp "$src/height.py" "$src/README.md" "$out/"
sed 's/$/\r/' "$src/GT8D-StatusBar.cmd" > "$out/GT8D-StatusBar.cmd"
printf 'Windows用フォルダ %s\n' "$out"
```
