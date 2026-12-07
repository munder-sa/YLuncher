# Task 294: system シェルで自分を守る3つ(権限の自動復旧・失敗時の記録・純正ランチャーの固まりの回復)(v3.1.0-beta1)

最初に `tasks/RULES.md` を読み、従う。次に `AGENTS.md`。
委譲先: Claude サブエージェント(Sonnet)。Codex はメーカーの system シェル(`com.suding.main.ACTION_EXECUTE_SH`)を使う実装を断ったため(AGENTS.md の司令塔の節)。
git のコミット・リセット・ブランチ操作はしない。adb は使わない(実機確認は司令塔)。ブランチ `feat/self-care`(司令塔が作成済み)。

## 背景(2026-12-08、ユーザー合意: メモ `system-shell-capabilities` の 1・2・6)
- シェルは既存の `split/DirectSplitClient`(`BroadcastDirectSplitClient.send(script)`、`isAvailable()`)で送る。uid 1000、SELinux は system_app(この端末は permissive)。結果は返らない。
- 実機で確かめたこと(uid 1000 のシェル): `logcat -d` 可、`screencap -p` 可、`/data/system/` の下に `mkdir`・書き込み可、`appops get/set` 可、`settings get/put secure` 可。`debuggerd` は「root is required」で不可。`cmd notification allow_listener` は permission denied で不可。
- 更新(インストール)の後、YLuncher のユーザー補助(`PipWatcherService`)が外れていた(2026-12-08 に実機で確認、手で戻した)。

## A. 権限の自動復旧
- `settings/Permissions.kt` の `AndroidPermissionChecker` を使う。対象は Notification・Overlay・UsageAccess・Accessibility・Bluetooth(Home と Browser は対象外)。
- **一度でも付いていた権限だけを戻す**(利用者が自分で外したものを勝手に戻さないため、「戻してよい」と覚えるのは、付いているのを見たとき)。覚えた一覧は小さなファイルかプリファレンスに保存する(既存の保存の仕方に合わせる)。外したことを利用者が意図したかは区別できないが、個人用なので「見たことのある権限は戻す」でよい。
- 起動のたびに(`LauncherApp.onCreate` の後、メインスレッドを止めないよう数秒後に1回)確かめ、付いている権限は「戻してよい」に足し、「戻してよい」なのに外れている権限があれば、1本のシェル文字列で戻す。
  - Notification: `settings get secure enabled_notification_listeners` を読み、`com.gt8d.launcher/com.gt8d.launcher.media.MediaListenerService` が無ければ `:` でつないで `settings put`(他のアプリの値を消さない。空なら単独で)。
  - Overlay: `appops set com.gt8d.launcher SYSTEM_ALERT_WINDOW allow`
  - UsageAccess: `appops set com.gt8d.launcher GET_USAGE_STATS allow`
  - Accessibility: `settings get secure enabled_accessibility_services` を読み、`com.gt8d.launcher/com.gt8d.launcher.pip.PipWatcherService` が無ければ `:` でつないで `settings put`、続けて `settings put secure accessibility_enabled 1`。
  - Bluetooth: `pm grant com.gt8d.launcher android.permission.BLUETOOTH_CONNECT`
- シェル文字列は固定の文字列だけで作る(外からの値を埋め込まない)。作る部分は純粋関数にしてテストする。
- 送った後(数秒後)にもう一度確かめ、`DiagLog` に1行(`restore wanted=... missing=... after=...`)。
- carsyso が無いとき(`isAvailable()` が偽)は何もしない。

## B. 失敗したときの記録を端末に残す
- 次のときに、記録を取るシェル文字列を送る: Direct の結果が `fail`(理由も)、Direct の期限切れ、`sysui_restarted`、`SetRunner` の分割の失敗(`handleLaunchFailure` に進んだとき)。
- 保存先 `/data/system/yl_diag/<yyyyMMdd-HHmmss>-<理由>/`(理由は `[a-z_]` だけに直す)。中身: `logcat.txt`(`logcat -d -b main,system,crash -t 4000`)、`stack.txt`(`am stack list`)、`wmshell.txt`(`dumpsys activity service com.android.systemui/.SystemUIService WMShell`)、`screen.png`(`screencap -p`)。
- 古いものから消して最大 10 件。60 秒に1回まで(それより短い間隔の失敗は記録しない)。
- 取得はシェルで裏で行い、分割の流れを待たせない。Direct の分割のロック(`/data/system/yl_split.lock`)とは別に動いてよい。
- `DiagLog` に1行(`diag saved reason=...`)。
- 取り出し方(司令塔が adb で `/data/system/yl_diag` を pull)は docs に書かなくてよい。

## C. 純正ランチャー(launcher3)の固まりからの回復
- 背景: launcher3 の main スレッドがロックの相互待ちで固まると、ホームと単独のアプリは動くのに分割(R)だけ動かない(メモ `launcher3-deadlock`、2026-11-10 に一度)。`debuggerd` は使えないので、R のスクリプトで判定する。
- R のスクリプト(`DirectSplitScript` の `RECENTS_BODY`): `am start` の直前に時刻の目印を取り(例 `logcat -d -t 1` の最後の行の時刻、または `date` で `MM-DD HH:MM:SS.mmm` 形式)、`recents_timeout` に進むときに、その時刻以降の `logcat -d -s RecentsActivity:D` に `toggleSplitScreen` が1行も無ければ、理由を `launcher_stuck` にする(`fail`。それ以外は今までどおり `recents_timeout`)。実装しやすい確実な方法を選んでよい。ログのタグと文言は実機のもの: `D RecentsActivity: toggleSplitScreen....`。
- Kotlin(`DirectSplitRunner` または `SetRunner`): 理由 `launcher_stuck` を受けたら、`kill $(pidof com.android.launcher3)` をシェルで送り(launcher3 は自動で再起動する)、`DiagLog` に1行。今回の依頼は今までどおり失敗の扱い(全画面で開き直し)。同じプロセスの中で回復の kill は 10 分に1回まで。
- B の記録は kill の前に取る(固まった状態を残すため)。

## 版
`gradle.properties` を `ylVersionCode=95`、`ylVersionName=3.1.0-beta1`(panelhost も同じ値を読む)。

## 作る・変えるファイル
- 新規: `app/src/main/java/com/gt8d/launcher/selfcare/PermissionRestorer.kt`、`app/src/main/java/com/gt8d/launcher/selfcare/DiagCapture.kt`、`app/src/test/java/com/gt8d/launcher/selfcare/PermissionRestorerTest.kt`、`app/src/test/java/com/gt8d/launcher/selfcare/DiagCaptureTest.kt`
- 更新: `LauncherApp.kt`、`AppGraph.kt`、`sets/SetRunner.kt`、`split/DirectSplitRunner.kt`、`split/DirectSplitScript.kt`、`settings/Permissions.kt`(必要なら)、`gradle.properties`、`app/src/test/java/com/gt8d/launcher/split/DirectSplitScriptTest.kt`、`app/src/test/java/com/gt8d/launcher/split/DirectSplitRunnerTest.kt`、`app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt`
- これ以外が必要なら、変えずに報告する。

## テスト
- 狭く: `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.selfcare.*' --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.sets.*'`
- ビルド: `/home/munde/tools/gradle-run.sh :app:assembleDebug`
- テストの中身: A の文字列(戻す一覧ごとの命令、既存の値をつなぐ、覚えた権限だけ戻す)、B の文字列(保存先・最大 10 件・理由の文字の制限)と 60 秒の制限、C の文字列(`launcher_stuck` の判定)と kill の 10 分の制限、Direct の失敗で B と C が呼ばれること。

## Review Focus(司令塔が見る点)
- シェルへの埋め込みは固定の文字列か、文字を制限した値だけか。
- 他のアプリの設定値(通知リスナー・ユーザー補助の一覧)を消さないか。
- 分割の流れを待たせないか、失敗の扱い(全画面の開き直し・ホームに留まる)を変えていないか。
- SystemUI に触る命令を増やしていないか(dumpsys の読み取りだけ)。

## 報告
日本語で: 変えたファイル、決めたこと(上に書いていない判断)、テストとビルドの結果(件数・失敗)、残したこと。

## 追加1(2026-12-08、司令塔): `settings put` は uid 1000 のシェルで失敗する
実機: シェルの `settings put secure enabled_accessibility_services ...` は `NullPointerException`(`SettingsProvider.mutateSecureSetting` → `getCallingPackage`、uid 1000 にパッケージが決まらない)で rc=255。`settings get` と `appops set` は動く(使用状況の許可は実機で戻った)。
直し方:
- `app/src/main/AndroidManifest.xml` に `<uses-permission android:name="android.permission.WRITE_SECURE_SETTINGS" tools:ignore="ProtectedPermissions" />` を足す(tools の名前空間が無ければ足す)。
- A のシェル文字列から、Notification と Accessibility の `settings put` の部分を除き、代わりに `pm grant com.gt8d.launcher android.permission.WRITE_SECURE_SETTINGS` を入れる(Notification か Accessibility が外れているときだけ)。
- シェルを送った後(既存の確認の前、例えば 2 秒後)、アプリの中で `checkSelfPermission(WRITE_SECURE_SETTINGS)` が許可なら、`Settings.Secure` の `enabled_notification_listeners` / `enabled_accessibility_services` を読み、自分の ComponentName(flattenToString)が無ければ `:` でつないで `putString`(他のアプリの値を消さない、空なら単独)。Accessibility のときは `accessibility_enabled` を `1` に。許可が無ければ何もしない(ログ)。
- 書く部分は小さな関数に分け、値のつなぎ方をテストする(既存の値あり・空・null・既に入っている)。
- 更新してよいファイルに `app/src/main/AndroidManifest.xml` を足した(allow も同じ)。
