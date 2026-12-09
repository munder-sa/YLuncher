# Task 295: 安定化の小さな修正7つ(v3.1.1-beta1)

最初に `tasks/RULES.md` を読み、従う。次に `AGENTS.md`。
git のコミット・リセット・ブランチ操作はしない。adb は使わない(実機確認は司令塔)。ブランチ `feat/stability-311`(司令塔が作成済み)。

## 背景(2026-12-09、ユーザー合意)
v3.1.0 を Codex(相談担当)が読んで挙げた安定化の案のうち、小さく効く7つ。司令塔がコードで確かめた。各項目は独立している。**挙げたこと以外は変えない**(リファクタ・名前の変更・整形をしない)。

## 1. 途中のホームキーの印を、セットを開くたびに消す(`sets/SetRunner.kt`)
- 今: `homeNoted = false` は `openSet` の PiP の分岐(`if (pinned.isEmpty()) { launch(); return }` の後)にしかない。PiP を含まないセットでは消えず、前のセットで純正 launcher3 が送った HOME の印が残る → 次のセットが失敗したとき `failureAfterHomeStaysHome()` が真になり、全画面への退避も通知も出ず取消の扱いになる。
- 直す: `openSet` の中で、`pinned` の判定より前(`fun launch()` の定義より前)に `homeNoted = false` を置く。PiP の分岐にある既存の行は残してよい(重複は無害)。
- テスト(`SetRunnerTest`): セットA を開く途中に `onHomeIntent()`(自前の HOME の無視時間の外)→ A は成功。続けて PiP を含まないセットB を開き、B は分割に失敗(ホームが見えている状態)→ B で全画面の開き直しと失敗の通知が各1回あること。既存の単発のテスト(`homeNoted` 関係)の書き方に合わせる。

## 2. 最後のセット番号と安全モードを壊れない書き方にする
- `config/LastSetIndexStore.kt` の `LastSetIndexFile`: `android.util.AtomicFile` で読み書きする(`apps/LaunchLog.kt` の書き方に合わせる)。読み: ファイルも退避もなければ `null`、`readFully()` を文字列にして `trim().toInt()`(数でなければ今までどおり `NumberFormatException`)。書き: `startWrite` → 書く → `finishWrite`、例外なら `failWrite` して投げ直す。
- `safety/SafetyGuard.kt` の `load`/`save`: 同じく `AtomicFile` にする。形式(JSON)と、読めないときに既定値を返す動きは変えない。
- `sets/SetRunner.kt` の `currentIndex` の setter: `d.lastIndex.lastSetIndex = value` が例外を投げても、その回の画面の操作(セットを開く・ホームへ戻る)は続ける。`try { … } catch (e: Exception) { DiagLog.d("SetRunner", "last index save failed: ${e.javaClass.simpleName}") }`。`_currentIndex.value` の更新は保存より先のまま。`LastSetIndexStore` 自身が例外を呼び元へ返す動き(既存テスト)は変えない。
- テスト: `LastSetIndexStoreTest` に「`AtomicFile` で書いた値を新しいインスタンスで読める」「書き込み途中に失敗(`startWrite` の後で例外)したら前の値が読める」相当を1〜2件(実ファイルは JUnit の `TemporaryFolder` など、既存テストのやり方に合わせる)。`SafetyGuardTest` に「保存した fallback=true が読める」1件(既存に同等があれば足さない)。`SetRunnerTest` に「保存が例外を投げてもセットが1回開く」1件。

## 3. 分割ロックの古い持ち主を、同じ起動のものだけ止める(`split/DirectSplitScript.kt` の `HELPERS`)
- 今: ロック `/data/system/yl_split.lock/pid` に PID だけを書き、そのプロセスが生きていれば `kill` する。分割の途中で電源が切れるとロックが残り(`/data/system` は消えない)、次の起動で同じ PID の別の(uid 1000 の)プロセスを止めうる。
- 直す: `pid` ファイルに `"$$ <起動ID>"` を1行で書く。起動 ID は `cat /proc/sys/kernel/random/boot_id`(実機で uid 不問で読めることを司令塔が確認済み、例 `014d257c-6901-4137-8140-da889fe30649`)。スクリプトの先頭近く(HELPERS の中、`getlock` より前)で1回読んで変数 `BID` に入れる。
- `getlock` の判定: ファイルの1語目を PID、2語目を起動 ID として読む。**起動 ID が `BID` と同じで、かつ PID が生きている**ときだけ、今までどおり1回 `kill`。それ以外(起動 ID が違う・無い(古い形式)・PID が死んでいる)で中身があれば、今までどおりロックを消す(`kill` はしない)。`gl_n -ge 3` で消す既存の扱いは残す。待ちの回数(15回・0.1 秒)は変えない。
- テスト(`DirectSplitScriptTest`): 生成した文字列に `boot_id` の読み込みがあること、`pid` に起動 ID も書くこと、`kill` が起動 ID の一致を条件にしていることを、既存のテストの書き方(文字列の確認)で確かめる。シェルの実行はしない。

## 4. 比率の書き戻しをロックの持ち主だけにする(`split/DirectSplitScript.kt` の `HELPERS`)
- 今: `rep` は持ち主かどうかに関係なく `setprop persist.splitscreen.percent "{ORIG}"` する。ロックを取れなかった側(`rep fail busy`)も書くので、別の要求が途中(S は一時的に逆向きの比率にしている)のときに比率を書き換える。逆に、S が `kill`(TERM)で止められると、trap はロックを外すだけで、逆向きの比率が `persist` に残る。
- 直す: `rep` の `setprop` を `HAVE=1` のときだけにする。TERM/INT の trap(`trap 'unlock; exit 1' INT TERM`)は、`HAVE=1` なら `setprop persist.splitscreen.percent "{ORIG}"` してから `unlock` する。どちらも `unlock` より前に書き戻す(ロックを渡した後に古い持ち主が書かないため)。
- テスト(`DirectSplitScriptTest`): `rep` の `setprop` が `HAVE` の条件付きであること、trap に `{ORIG}` の書き戻しが入ること(置き換え後の値で)を文字列で確認。

## 5. launcher3 の固まりの判定と回復を、確かなときだけにする
- (a) `split/DirectSplitScript.kt` の `RECENTS_BODY` の時間切れの行: 今は `logcat … | grep -q toggleSplitScreen` が偽なら `launcher_stuck`。logcat 自体が失敗しても `launcher_stuck` になる。直す: logcat の出力を変数に取り、**logcat の終了コードが 0 で、かつ** `toggleSplitScreen` を含まないときだけ `launcher_stuck`。logcat が失敗したら `recents_timeout`。
- (b) `selfcare/DiagCapture.kt` の `script`: 今は記録(数秒かかる)の後に `kill $(pidof com.android.launcher3)` で、その時点の PID を取り直す(記録中に launcher3 が自分で再起動していると、正常な新しいプロセスを止める)。直す: `kill` するときは、裏のシェルの**最初**(記録より前)に `LP=$(pidof com.android.launcher3)` を取り、記録の後に `[ -n "$LP" ] && [ "$(pidof com.android.launcher3)" = "$LP" ] && kill $LP`。`kill` しないときは `LP` を取らない(今の文字列を変えない)。
- テスト: `DirectSplitScriptTest`(終了コードを見ること)、`DiagCaptureTest`(`LP` を記録より前に取り、一致したときだけ kill する文字列)。
- `DirectSplitRunnerTest.kt:164` 付近は `kill $(pidof com.android.launcher3)` を期待している。これは仕様の変更なので、新しい形(PID が一致したときだけ `kill $LP`)を確かめる期待値に書き換えてよい(司令塔の承認済み。2026-12-09)。それ以外のテストの期待値は変えない。

## 6. 重ね表示の権限が戻ったら、端の帯を付け直す(`selfcare/PermissionRestorer.kt`・`AppGraph.kt`)
- 今: 権限が外れた状態で起動すると端の帯は付かない(`EdgeStripService.ensureStripsAttached` が戻る)。`PermissionRestorer` が数秒後に重ね表示を戻しても、確かめてログに書くだけで、帯は次にサービスが開始されるまで付かない。
- 直す: `PermissionRestorer` のコンストラクタに `onOverlayRestored: () -> Unit = {}` を足す(既存の呼び出しとテストを壊さない既定値)。`VERIFY_DELAY_MS` 後の確認で、`PermissionItem.Overlay` が `missing` にあって今は付いているなら1回呼ぶ。`AppGraph.startSelfCare` では `{ EdgeStripService.ensureRunning(app) }` を渡す(安全モードの確認は `ensureRunning` が持っている。`onStartCommand` が `ensureStripsAttached` を呼ぶ)。
- テスト(`PermissionRestorerTest`): 重ね表示が外れていて確認時に戻っていれば1回呼ぶ、戻っていなければ呼ばない、重ね表示が missing でなければ呼ばない。

## 7. 分割の成功の前に、右のアプリも確かめる(`split/DirectSplitScript.kt`)
- 今: R の最後の確認は幅・仕切り・SystemUI の PID だけ。S は左のパッケージ(`lpk`)まで。右が別のアプリのままでも `ok` になりうる。
- 直す: `RECENTS_BODY` にある `vrow` を `HELPERS` に移し(中身は同じ)、R と S の両方で、`rep ok done` の直前に「`vrow {RP}` が空でなく、その行の `bounds=` が `[0,0]` で始まらない(右側にある)」を確かめ、違えば `rep fail right_package_mismatch "$w"`。右のパッケージ `{RP}` はパネルのときも、R の待ちのループで既に `vrow {RP}` を使っているのと同じ値(実機で通っている)。
- Kotlin 側: `right_package_mismatch` は他の `fail` の理由と同じ扱いでよい(特別な処理を足さない)。
- テスト(`DirectSplitScriptTest`): R と S の両方に右の確認の行があること、`vrow` が HELPERS にあり定義が1回だけであること。

## 既存テストの期待値の更新(司令塔の承認済み、2026-12-09)
- 項目3・4・5・7は仕様の変更。`DirectSplitScriptTest`・`DiagCaptureTest`・`DirectSplitRunnerTest` で**古い仕様そのもの**を固定している期待値(PID だけのロック、比率を戻さない trap、無条件に比率を戻す `rep`、logcat の終了コードを見ないパイプ、記録の後に PID を取り直す kill、回復だけのときのスクリプト全文の一致など)は、新しい仕様を確かめる期待値に書き換えてよい。その場合、元のテストが確かめていた他の点(実行順・回数制限・注入よけなど)は残す。
- 書き換えたテストは、報告の「決めたこと」にテスト名と旧→新の期待を1行ずつ書く。項目1・2・6のテストと、上に当てはまらない期待値は変えない。これ以上の確認のために止まらない。

## 版
`gradle.properties` を `ylVersionCode=97`、`ylVersionName=3.1.1-beta1`(panelhost も同じ値を読む)。

## 作る・変えるファイル(これ以外は変えない)
- `app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`
- `app/src/main/java/com/gt8d/launcher/config/LastSetIndexStore.kt`
- `app/src/main/java/com/gt8d/launcher/safety/SafetyGuard.kt`
- `app/src/main/java/com/gt8d/launcher/split/DirectSplitScript.kt`
- `app/src/main/java/com/gt8d/launcher/selfcare/DiagCapture.kt`
- `app/src/main/java/com/gt8d/launcher/selfcare/PermissionRestorer.kt`
- `app/src/main/java/com/gt8d/launcher/AppGraph.kt`
- `gradle.properties`
- テスト: `app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt`、`.../config/LastSetIndexStoreTest.kt`、`.../safety/SafetyGuardTest.kt`、`.../split/DirectSplitScriptTest.kt`、`.../selfcare/DiagCaptureTest.kt`、`.../selfcare/PermissionRestorerTest.kt`、`.../split/DirectSplitRunnerTest.kt`(5(b) の期待値だけ)

## 使ってよいコマンド(書かれたとおりに)
- `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.selfcare.*' --tests 'com.gt8d.launcher.config.*' --tests 'com.gt8d.launcher.safety.*'`
- `/home/munde/tools/gradle-run.sh :app:assembleDebug`

## Review Focus(司令塔が見る)
- シェルの文字列: `§` → `$` の置き換えの規則を守る。mksh(Android の sh)で動く書き方だけ(配列・`[[` を使わない)。新しい外部からの値を埋め込まない。
- 1 の `homeNoted = false` の位置(PiP 待ちの途中に来た HOME は消さない)。
- 4 の書き戻しは必ず `unlock` より前。
- 既存テストを弱めない。

## 報告
変えたこと(項目ごと)、実行したコマンドと件数・失敗数、**決めたこと**。

## 追加1(2026-12-09、司令塔): ConfigRepositoryTest を Robolectric で走らせる
- 1回目の実装の後、`ConfigRepositoryTest` の `reset_restoresDefaults_keepsLastSetIndex` と `update_persists` が `Method startWrite in android.util.AtomicFile not mocked` で失敗した(普通の JVM で `android.util.AtomicFile` を通るため)。
- 直す: `app/src/test/java/com/gt8d/launcher/config/ConfigRepositoryTest.kt` のクラスに `@RunWith(RobolectricTestRunner::class)`(必要なら `@Config(sdk = [35])`。他の Robolectric のテストの書き方に合わせる)を付ける。**期待値・テストの中身は変えない**。本体のコードは変えない(実装済みの差分はそのまま)。
- 流すのは、上の「使ってよいコマンド」の1つ目(テスト)だけ。ビルドは済んでいるので流さない。
