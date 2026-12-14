# GT8Dの上端を元の36pxに戻す

対象は、今回のGT8D（Android 15、ユーザー0）でOSの高さを変更した場合。YLuncherの更新や再インストールは不要。**端末を再起動せず、今回の指定だけを無効にできる。**

[GT8Dシステム補助](../../GT8D-IPv6-Guard/README.md) を使っている場合は、アプリの「ステータスバーを隠す」をオフにすると、次回の自動適用も止まり、36pxに戻る。すでにオフで0pxなら「標準に戻す」を押す。以下のPC操作はアプリのスイッチを変更しない。PCから復旧した場合も、次回の起動前にアプリ側の設定を確認する。

1. 停車中または卓上で、ワイヤレスデバッグかUSBでこのGT8Dに接続する。通知欄を引けない場合は、アプリ一覧の「設定」から端末の設定に進む。接続先は `adb devices -l` で確認する。
2. GT8Dだけが接続されている状態で、PCから次の1行を実行する。複数台ある場合は `adb` の直後に `-s 接続先` を加える。画面が再描画されるので、操作や再生を止めてから行う。

    ```sh
    adb shell cmd overlay disable --user 0 com.android.shell:YLuncherTop446
    ```

3. 数秒待ち、下の2行で確認する。1行目の結果が `[ ] com.android.shell:YLuncherTop446`、2行目が `24.0dip` なら復旧済み。このGT8Dの238dpiでは36pxに相当する。登録が存在しなくても、24dpで分割時の上端が36pxなら解除の追加操作は不要。

    ```sh
    adb shell cmd overlay list --user 0 android
    adb shell cmd overlay lookup --user 0 android android:dimen/status_bar_height_default
    ```

Windowsで `adb` が見つからなければ、PowerShellで各行の先頭の `adb` を `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"` に置き換える。無効化後も、以前からのアイコン表示設定やYouTubeの設定は変わらない。

## Windowsから状態を確認する

`GT8D-StatusBar.zip` をフォルダごと展開し、`GT8D-StatusBar.cmd` を開く。接続するのは対象のGT8D（Android 15）1台だけにする。最初は状態を表示するだけで、キーを選ぶまで変更しない。WindowsのPython 3とPythonランチャー、ユーザーのAndroid SDKにある `platform-tools\adb.exe` を使う。実測環境はPython 3.12。

| キー | 操作 | 使う場面 |
| --- | --- | --- |
| 0 | 終了 | 状態を確認するだけ。自動で設定は変わらない |
| 1 | 36pxへ戻す | 以前の表示に戻したい、上から通知欄を引きたい |
| 2 | 0pxを適用 | 次の起動で上端に空きが戻った |

- [Android 15標準の起動処理](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/services/core/java/com/android/server/om/OverlayManagerService.java#L283-L288)は今回のシェルの設定を取り除く。PCツールには自動起動や再設定の機能はない。GT8Dシステム補助の「ステータスバーを隠す」をオンにした実機では、[本体の起動完了通知から約20秒で0pxに戻った](../../GT8D-IPv6-Guard/docs/verification.md#β1で本体を再起動した結果)。
- 0pxでは分割中の上端から通知欄を引けない場合があり、位置情報の使用を示すピンも見えなくなる。位置情報の権限は維持される。カメラ・マイクの使用表示や新着通知については未検証。必要なら1で戻す。
- 停車中か卓上で実行し、音声・カメラ・マイクの使用を止め、画面を点灯した状態で待つ。2は、同じ高さを適用済みなら変更しない。未登録のときだけ同梱のDEXを一時転送し、PCと端末の両方で照合する。1はDEXなしで使える。
- 2で適用するときは、切り替え前に一時的に上部のアイコンを隠し、0dpに変えてから直ちに指定を外す。端末側でも9秒後に一時指定を解除する。古いピンだけが残る場合は、1で戻した後に2を実行する。
- 画面は再作成されることがある。処理が途中で終わった場合は、接続し直してまず状態を確認する。元に戻すには先頭の無効化コマンドを使う。USBでの復旧は実機で未検証。

コマンドから使うときは、同じフォルダで `py.exe -3 -I -B height.py status`、`py.exe -3 -I -B height.py restore`、`py.exe -3 -I -B height.py apply` のいずれかを指定する。

## 通知欄だけを開く場合

上端からの引き下ろしが使えないときは、接続先を確認して `adb shell cmd statusbar expand-notifications` で開き、`adb shell cmd statusbar collapse` で閉じられる。通知の内容は周囲から見えるため、画面を共有していないときに使う。

## 実装と適用範囲

- `Gt8dStatusHeight.java` はAndroid 15の管理用シェルから一時実行する検証補助。実行時に既にUID 0であることが必要で、自分で権限を取得する機能はない。YLuncherの両APKには含めない。無効化や表示の復旧にこのファイルは不要。
- 変更対象はAndroidの `status_bar_height_default` と `status_bar_height_portrait` の寸法2件。横向きの値もこの端末では後者を参照する。AndroidのOverlayManagerが設定を管理する。OSイメージやAPKは書き換えない。
- Javaの検証補助は未登録なら無効状態での新規登録、登録情報の照会、無効状態での本件の登録解除だけを扱う。有効化・無効化はPCからOSの標準コマンドで行う。GT8Dの他のOS版や別機種での利用は対象外。
