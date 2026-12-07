# Task 293: 直接分割(R → S → Vendor)を SetRunner に組み込む(v3.0.0-beta1)

最初に `tasks/RULES.md` を読み、従う。次に `AGENTS.md`、設計書 `docs/superpowers/plans/2026-12-07-v3-direct-split.md`、実験の記録 `docs/superpowers/spikes/direct-split.md` の末尾2節(「逆向きに作って入れ替え1回」「RecentsActivity」)を読む。
委譲先: Claude サブエージェント(Sonnet)。Codex は system シェルを使う実装を断ったため(AGENTS.md の司令塔の節)。
git のコミット・リセット・ブランチ操作はしない。adb は使わない(実機確認は司令塔)。

## 目的
設計書の「構成」4〜6 を実装する。分割の方式に `SplitMode.Direct` を足し、Direct の中で次の順に試す。
- **R**(主): 純正 RecentsActivity 経路。シェル文字列で setprop → `am start -f 0x10008000 -n com.android.launcher3/com.android.quickstep.RecentsActivity --es setting_key_split_screen_l <左pkg> --es setting_key_split_screen_r <右pkg>` → 結果を待って報告。
- **S**(予備1): 既存の `DirectSplitScript.build`(逆向きに作って入れ替え1回)。
- **Vendor**(予備2): 今の純正の方式(既存の `d.vendor`、暖機を含む既存の流れ)。

## 決めたこと(変えない)
1. Direct を使うのは `DirectSplitClient.isAvailable()` が真のとき。偽なら今までどおり(`SplitModeSelector` の既存の判断)。
2. 次の方式へ回すのは結果が `not_run` のときだけ。同じ要求で R→S→Vendor と各1回まで。`fail` と期限切れ(結果が来ない)では次の方式を自動で動かさず、既存の失敗の扱い(`handleLaunchFailure` 相当: 全画面で開いてお知らせ、幕は fail)にする。理由: 分割が二重に走ると SystemUI が落ちる。
3. **R を使ってよい組の条件**(Kotlin 側で送る前に判断する。満たさなければ最初から S):
   - 左右とも、そのパッケージに LAUNCHER の Activity がある(`PackageManager.getLaunchIntentForPackage(pkg)?.component != null`)。ない組を R に渡すと純正ランチャーが落ちる(GT8D の YouTube・設定で実機確認済み)。
   - 起動したい Activity が、そのパッケージの LAUNCHER の Activity と同じ(リダイレクト先や、パネル=YLuncher/パネルホストの専用 Activity などは R では開けないので S)。
   - `com.android.launcher3` が入っている。
4. R のシェル文字列は `DirectSplitScript` に関数を足して作る(例 `buildRecents(leftPkg, rightPkg, ratio, requestId): String?`)。既存の S と同じ決まりを守る:
   - パッケージ名は `[A-Za-z0-9._]` だけ、要求 ID は `[A-Za-z0-9-]+` だけ。合わなければ null(シェルの注入を防ぐ)。
   - prop は元の値を読んでおき、結果を報告する前に必ず戻す(S の `rep()` と同じ)。
   - 比率の値は純正と同じ `SplitRatio.vendorValue`(R は逆向きにしない)。目標の左の幅は `targetLeftWidth(ratio)`。
   - 流れ: SystemUI の pid を記録 → setprop → `am start ...`(出力に `Error`/`Exception` があれば `not_run reason=recents_start_error`)→ 最大 8 秒、0.1 秒ごとに `am stack list` で左パッケージのタスクが `bounds=[0,0][T,` になり、右パッケージも見える状態になるのを待つ(来なければ `fail reason=recents_timeout`)→ 待ち状態がおさまるのを S と同じ `waitidle` で確かめる(だめなら `fail reason=idle_timeout_recents`)→ 幅 T・仕切りの枠 dv == T−28・pid が同じかを確かめ `ok done`(違えば S と同じ理由名で fail)。
   - 分割中でも解除しない(純正が組み替える。実機確認済み)。
   - 結果の報告は S と同じ `am broadcast -n com.gt8d.launcher/.split.DirectSplitResultReceiver --es id ... --es result ... --es reason ... --ei left ...`。
5. Kotlin 側の期限: R は 12 秒、S は 15 秒(送った時刻から)。期限切れ後に遅れて届いた結果は無視する(`DirectSplitPending.cancel`)。取消(`cancelOpening`)のときも cancel する。
6. `SetRunner`: Direct のときは、結果が `ok` で届くまで幕を外さない(`useCurtain` のときは幕を出して待つ。起動直後の経路(`openForBoot`、useCurtain=false)でも、Direct のときは幕を使う)。`ok` のあとの処理(幕を外す・リンク・Maps・パネル保存・成功の記録)は、既存の Vendor の成功後の流れ(`waitBoth` の完了側)をできるだけそのまま使う。Direct では純正ランチャーの暖機(`stockLauncherWarmup`)はしない。Vendor に回したときは既存の流れ(暖機を含む)。
7. 版: `gradle.properties` を `ylVersionCode=91`、`ylVersionName=3.0.0-beta1`。panelhost の版がこのファイルから来ていない場合は報告する(揃える)。
8. 定数(12 秒・15 秒・8 秒・フラグ 0x10008000・launcher3 の名前・extra 名)は名前を付けてまとめ、根拠を一行コメントで書く(実機の値)。

## Global Constraints
- 作り・変えるのは下の「対象ファイル」だけ。どうしても他が要るなら、変えずに報告する。
- 既存の Vendor・AppPair・LeftOnly の動きと既存テストを壊さない(Direct が使えない端末では今までと同じ)。
- テストは関係するところだけ足す。広げない。
- 抽象化を増やしすぎない(既存の `SplitLauncher` / `DirectSplitClient` / `DirectSplitPending` を使う)。

## 対象ファイル
- 更新: `app/src/main/java/com/gt8d/launcher/split/DirectSplitScript.kt`, `app/src/main/java/com/gt8d/launcher/split/SplitModeSelector.kt`, `app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`, `app/src/main/java/com/gt8d/launcher/AppGraph.kt`, `gradle.properties`, `app/src/test/java/com/gt8d/launcher/split/DirectSplitScriptTest.kt`, `app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt`
- 新規(必要なら): `app/src/main/java/com/gt8d/launcher/split/DirectSplitRunner.kt`(R→S の選択・送信・期限・結果の受け渡し)、`app/src/test/java/com/gt8d/launcher/split/DirectSplitRunnerTest.kt`
- 必要なら更新: `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`, `app/src/test/java/com/gt8d/launcher/boot/BootSequenceTest.kt`, `app/src/test/java/com/gt8d/launcher/boot/BootRunnerIntegrationTest.kt`, `app/src/main/java/com/gt8d/launcher/split/DirectSplitResultReceiver.kt`

## テストで確かめること
- `buildRecents`: 不正な名前・ID で null。比率ごとの setprop 値と目標幅 T・dv 値。フラグと extra 名。prop を戻してから報告すること。
- R を使う条件: LAUNCHER なし/起動先が違う/launcher3 なし → S。
- 結果ごとの流れ: R ok → 成功。R not_run → S。S not_run → Vendor。R fail・期限切れ → Vendor を動かさず失敗の扱い。遅着の無視。取消。
- Direct のときは ok まで幕を外さない。起動直後の経路でも幕を使う。Direct が使えないときは今までと同じ(既存テストが通る)。

## コマンド(このまま実行する)
- `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.boot.*' --tests 'com.gt8d.launcher.link.*'`
- `/home/munde/tools/gradle-run.sh :app:assembleDebug`

## Review Focus(司令塔が見る)
- fail・期限切れで次の方式が動かないこと(二重の分割をしない)。
- シェル文字列への埋め込みの検証。prop を必ず戻すこと。
- 幕を外す時刻(ok の前に外さない)。取消・遅着。
- 既存の Vendor の流れ(暖機・呼び直し)を変えていないこと。

## 報告
変えたファイルの一覧、決めたこと(上の決まりに書いていない判断)、テストとビルドの結果(件数・失敗)、残したこと。

## 追加(2026-12-07、司令塔): 幕の安全タイマー
実装の報告で、準備中の幕の安全タイマー(5.5 秒)が Direct の結果より先に切れることが分かった。
- `CurtainController.showPreparing` に安全タイマーの長さを渡せる引数を足す(既定は今の 5500、既存の呼び出しは変えない)。
- Direct のときは `DirectSplitScript.RECENTS_DEADLINE_MS + SWAP_DEADLINE_MS + 1000` を渡す(R の期限と S の期限の合計に余裕。名前付き定数にする)。
- テスト: CurtainController(長さを渡すとその時刻まで外れない)、SetRunner(Direct で 5.5 秒を過ぎても ok まで幕が外れない)。
- 更新してよいファイルに `CurtainController.kt` と `CurtainControllerTest.kt` を足した(allow も同じ)。

## 追加2(2026-12-07、司令塔): 実機の結果から
3.0.0-beta1 の実機で、別の組で分割中にセット 5 を開いたとき、分割は約1秒で正しくできたのに、結果が 12.1 秒後(R の期限の直後)に届き、失敗の扱い(全画面で開き直し)になった。同じ場面の2回目以降は 1.8 秒で ok。原因の候補: R の待ちのループの `row` が見えていない古いタスクを拾う/ループが回数で区切られていて1回 約0.2 秒かかる(80 回で約 17 秒)。
- R の待ちのループ: 左右とも `visible=true` の行だけを見る。回数ではなく時間で区切る(mksh の `$SECONDS` で 8 秒。実機で使えることを確認済み)。
- `RECENTS_DEADLINE_MS` を 25 秒にする(スクリプトの最悪の所要時間=待ち 8 秒+waitidle より長く。期限切れの後に分割が完了すると、全画面の開き直しとぶつかるため)。幕の安全タイマーは既存の式のまま(R+S+1 秒)。
- `DirectSplitResultReceiver` は、受け取った結果(id・result・reason・left)と、保留中の要求に一致したかを `DiagLog` に1行で出す(期限切れの後に届いた結果の理由を、実機で読めるようにする)。
- テストは、上の変更に合わせて直す・足す(待ちのループの文字列、期限の値、受信のログは不要)。

## 追加3(2026-12-07、司令塔): S で SystemUI が落ちた
実機: 分割中(Morphe|moviLink)にホームへ戻り、パネルのセット 1 を開くと S が走り、SystemUI が `IllegalArgumentException: Unknown taskId4933`(`SplitScreenController.moveToStage`)で落ちた。原因:
1. ホームが前にあると分割のタスクは `visible=false` なので、S の「分割中なら解除」(`visible=true` の行だけを見る)が何もしない。分割は裏で生きたまま、分割の一員(Morphe)を `am start` して分割が戻り、その最中に `moveToSideStage` を送った。
2. 新しく起動したタスク(パネル)を、WMShell がまだ知らないうちに `moveToSideStage` に渡した。
直し方(S のスクリプト):
- 分割中かどうかは `ws | grep -q "isSplitActive=true"` で見る(WMShell の dump に出る。実機で確認)。分割中なら、`am stack list` の全タスク(visible を問わない)から `bounds=[0,0][1920,954]` でも `[0,0][0,0]` でもない最初の taskId を選んで `exitSplitScreen` → `waitidle` → もう一度 `isSplitActive=false` を確かめる(まだ真なら `not_run split_still_active`)。
- 両方が全画面で揃ったあと、`moveToSideStage` の前に `waitidle`(だめなら `not_run idle_timeout_before_split`)。
- テストを合わせる。

## 追加4(2026-12-07、司令塔): SystemUI を落とさない守り(ユーザー合意)
1. **S: 命令の直前に、WMShell がそのタスクを知っているか確かめる。** `moveToSideStage <R>` の直前(waitidle の後)に `ws | grep -qE "task=<R> listener="`(WMShell の dump の ShellTaskOrganizer の行。例 `#8 task=4936 listener=...`。数字の後ろが空白であることを確かめ、4933 が 49330 に当たらないように)。無ければ `not_run task_unknown_to_shell`。
2. **R・S とも、同時に1本だけ走らせる(ロック)。**
   - ロックは `mkdir /data/system/yl_split.lock`(定数。uid 1000 が書ける場所。mkdir は原子的)。中に自分の pid を書く(`echo §§ > .../pid`)。終わるときは必ず消す(`trap` で EXIT・INT・TERM。`rep` の後も)。
   - 取れなかったら: 中の pid のプロセスが生きていれば `kill` して(取り消された古い依頼の残り。Kotlin 側は同時に1つしか依頼しないので、残っているのは古いものだけ)、最大 1 秒待って消えたらロックを取り直す。pid が死んでいる・読めないなら古いロックとして消して取り直す。取り直せなければ `fail busy`(not_run にしない。次の方式が重なって走らないように)。
   - ロックを取った後、前の依頼が途中で止まったかもしれないので、S は今の流れどおり分割中なら解除から始める(追加3)。R は `waitidle` を1回してから始める(だめなら `not_run idle_timeout_start`)。
3. **SystemUI が落ちたら、その方式を自動で止める。**
   - スクリプト: `rep` の中で、結果が ok 以外かつ SystemUI の pid が P0 と違えば、結果を `fail`・理由を `sysui_restarted` に置き換える(どの失敗の道でも、落ちたことが分かるように)。P0 はスクリプトの最初に記録する(R・S とも)。
   - Kotlin: 理由が `sysui_restarted` の結果を受けたら、その方式(R か S)を、YLuncher のプロセスが生きている間は使わない(メモリ上の印でよい。保存しない)。R が止まれば最初から S、S も止まれば Direct を使わず既存の Vendor の流れ。`DiagLog` に1行出す。
4. **パネルホストは R を使う。** `DirectSplitRunner` の R の条件から、`OwnPackages.PANEL_HOST` を外す(パネルホストには LAUNCHER の Activity `PanelHostActivity` が1つだけある)。YLuncher 本体(`OwnPackages.MAIN`)は今までどおり R に渡さない。
- テスト: 1〜3 のスクリプト文字列(task の確認・ロック・trap・rep の置き換え)、3 の Kotlin(sysui_restarted で R が止まり次から S、S も止まれば Vendor)、4(パネルホストの組が R になる)。

## 追加5(2026-12-07、司令塔): ホームボタンも取消にする(ユーザー合意 A)
実機: 分割の最終確認の最中にホームボタンを押すと、スクリプトが `fail left_width_mismatch` を返し、左のアプリが全画面で開き直されて「分割で開けませんでした」と出た。ユーザーの決定: **幕が出ている間(セットを開いている途中)にホームボタンが押されたら、幕の「ホームへ戻る」と同じ取消として扱い、ホームに留まる。** 方式(Direct・Vendor)は問わない。
- `HomeActivity`(singleTask)に `onNewIntent` を足す。ACTION_MAIN かつ CATEGORY_HOME の intent が来たら `AppGraph.runner` の新しい入口(例 `onHomeIntent()`)を呼ぶ。開いている途中でなければ何もしない(今の動きを変えない)。
- `SetRunner` の入口は、開いている途中(幕が出ている、または `_opening.value != null`)なら `cancelOpening()` と同じ流れにする(既存の取消の後処理 = `startHome` と cancel guard をそのまま使う。取消の後に遅れて届いた Direct の結果は、今の取消と同じく無視される)。
- **YLuncher 自身が出す HOME と区別する**: `SetRunner` は開いている途中に自分で `d.startHome()` を呼ぶことがある(`fallbackHome` など)。自分で `startHome` を呼んだ時刻を覚え、その後 1.5 秒以内の HOME の intent は取消にしない(名前付き定数)。起動直後(BootSequence)の最初のホーム表示は onCreate なので対象外だが、起動の流れの中で `startHome` を呼ぶ道も同じ規則で守られることを確かめる。
- `DiagLog` に1行(例 `home intent -> cancel` / `home intent ignored self`)。
- 版: `gradle.properties` を `ylVersionCode=92`、`ylVersionName=3.0.0-beta2`(panelhost も同じ値を読む)。
- テスト(SetRunnerTest): 開いている途中の HOME で取消になる(幕が Cancelled、ホームに留まり、遅着の ok/fail で全画面の開き直しをしない)/自分の startHome の直後の HOME は取消にしない/開いていないときの HOME は何もしない。HomeActivity のテストは足さなくてよい。
- 更新してよいファイルに `app/src/main/java/com/gt8d/launcher/ui/home/HomeActivity.kt` を足した(allow も同じ)。

## 追加6(2026-12-07、司令塔): Direct の取消の後、分割が遅れて完成するのを見逃す
実機(3.0.0-beta2): セット1(冷えた YouTube Morphe|パネル、R)を開いて 1 秒後にホームボタン → `home intent -> cancel` → cancel guard が 1 回ホームへ戻した(+1.8 秒)。その後 cancel guard の期限(`CANCEL_GUARD_MS`=5 秒)が切れ、+6.7 秒にスクリプトの結果 `ok`(`matched=false`)が届いたときには分割が前に出たままだった。R は `am start` の時点で純正ランチャーに分割を渡しているので、スクリプトを止めても分割は遅れて完成する。幕の「ホームへ戻る」の取消も同じ。
- Direct の依頼中に取消したときは、cancel guard を **その依頼の結果が届くまで、または Direct の期限まで**続ける(5 秒で切らない)。
- 取り消した依頼の結果(遅着。今は `matched=false` で捨てている)が届いたら、ホームが前でなければ 1 回 `startHomeSelf()` してから guard を終える(guard の戻し回数の上限とは別枠)。結果が届かず期限が来たら、今の guard の終わり方と同じ。
- 取消後に別のセットを開いたら、今までどおり guard を止める(新しい依頼を邪魔しない)。遅着の結果は新しい依頼の id と一致しないので、新しい依頼の扱いは変えない。
- Vendor の取消は今のまま。
- `DiagLog` に1行(例 `cancel guard direct result=<result> home=<true/false>`)。
- テスト(SetRunnerTest、必要なら DirectSplitRunnerTest): 取消の 6 秒後に遅着の ok が届くとホームへ戻す/取消後に別のセットを開くと遅着の結果で何もしない/結果が来ずに期限が来たら終わる。
- 版は 3.0.0-beta2 のまま。

## 追加7(2026-12-07、司令塔): システムが出すホームの起動を、ホームボタンと取り違えない
実機(3.0.0 の候補): 冷えたパネルの組(セット1)を開くと、タップの 4.6 秒後に、誰も押していないのにシステムからホームの起動(`START u0 {act=MAIN cat=[HOME] flg=0x10000100 ... (has extras)}`)が届き、`home intent -> cancel` で取消になった(純正の RecentsActivity が閉じるときなど)。
- Android はホームキーからの起動に `android.intent.extra.FROM_HOME_KEY`=true を付ける(WindowManagerPolicy.EXTRA_FROM_HOME_KEY。この端末の services.jar にも文字列がある)。`HomeActivity.onNewIntent` は、この extra が true のときだけ `AppGraph.runner.onHomeIntent()` を呼ぶ(文字列は名前付き定数)。
- 確認のため、`onNewIntent` で HOME の intent を受けたら `DiagLog` に1行(extras のキーの一覧と FROM_HOME_KEY の値)を出す。
- 版: `gradle.properties` は司令塔が 3.0.0-beta3(版93)にした。触らない。
- テストは足さなくてよい(HomeActivity の変更だけ)。SetRunner は変えない。

## 追加8(2026-12-07、司令塔): ホームボタンは「記録」にする(追加5を改める。ユーザー合意 案1)
実機: 冷えたアプリの組では、純正ランチャー(launcher3)自身が分割の途中で本物のホームキーを送る(ログ `split: sendKeyCode KEYCODE_HOME`、`SplitScreenManager` の右→左の起動の後)。YLuncher に届く HOME の intent は、利用者のホームボタンと区別できない(`FROM_HOME_KEY`=true も同じ)。追加5の「HOME=取消」では、押していないのに取消になる。
決定(案1):
- `SetRunner.onHomeIntent()` は取消をしない。開いている途中(今と同じ条件、自分の startHome の後 1.5 秒は今までどおり無視)なら、その開き方に「ホームが押された」印を付けて `DiagLog`(`home intent noted`)に出すだけ。印は新しいセットを開くたびに消す。
- 分割ができた(ok/Ready)ときは、印があっても今までどおり(分割を出す)。
- 分割できなかったとき(Direct の Fail・期限切れ、Vendor の失敗・幕の Safety など、全画面の開き直しや「分割で開けませんでした」の通知に進むすべての道): 印があり、かつ `d.homeVisible()` が真なら、全画面の開き直し・通知・失敗の数えをせず、取消と同じ扱い(ホームに留まる。既存の取消の後処理を使ってよい)にする。`DiagLog` に1行(`failure after home -> stay home`)。印がない、またはホームが前でなければ今までどおり。
- `HomeActivity.onNewIntent`: 追加7の `FROM_HOME_KEY` での絞り込みはやめ(区別に使えないため)、HOME の intent なら `onHomeIntent()` を呼ぶ。ログの1行は残す(extras はキーの一覧が読める形で、例 `keySet().joinToString()`)。
- 追加6(Direct の取消後に結果が届くまで見張る)は、幕の「ホームへ戻る」の取消のために残す。
- テスト(SetRunnerTest): 追加5のテストを新しい決まりに直す(弱めるのではなく仕様の変更。コメントで理由を書く)。途中の HOME の後に ok → 分割が完了扱い/途中の HOME の後に Fail でホームが前 → 開き直さず通知も出さない/途中の HOME の後に Fail でホームが前でない → 今までどおり開き直す/HOME なしの Fail → 今までどおり。
- 版は司令塔が管理(gradle.properties は 3.0.0-beta3 のまま。触らない)。

## 追加9(2026-12-07、司令塔): 左の幅が空だと結果が届かない
実機: 冷えたパネルの組を開いて 1 秒後にホームボタン → R の待ちが 8 秒で切れて `rep fail recents_timeout "$(lw)"` に進んだが、ホームが前なので `lw` が空になり、`am broadcast ... --ei left ""` が数値でないため失敗して結果が届かず、Kotlin は 25 秒の期限まで待った。
- `rep` の中で左の幅を `"${3:-0}"`(シェルでは § の書き方で)にする(空なら 0)。どの呼び出しから来ても数値になるように1か所で。
- DirectSplitScriptTest に、rep が空の幅を 0 にすることの確認を足す(文字列の確認でよい)。

## 追加10(2026-12-08、司令塔): 一番下が別のパッケージになったタスクを、R の前に消す
Codex の調査(純正 launcher3 の dexdump): `SplitScreenManager` は `getTasks(20,false)` を走査し、**`baseActivity`(タスクの一番下の Activity)のパッケージ**が左右の指定と一致する最初のタスクを使う。見つからない側は `getLaunchIntentForPackage` で起動し(1.8 秒刻み)、HOME を送ってから再検索、片方でも無ければ `---launchTasks one task is null` で諦める。
実機: パネル中継(`com.gt8d.launcher.panel`)が強制停止される(更新のインストールを含む)と、パネルのタスクの一番下の `PanelHostActivity` だけが消え、一番下が本体の `com.gt8d.launcher/.ui.panel.PanelActivity` になる(`dumpsys activity activities` の `Hist  #0`)。その後は launcher3 がパネルを起動しても同じ壊れたタスクが前に出るだけで見つからず、R が毎回 `recents_timeout` になる。壊れたタスクを `am stack remove <taskId>` で消すと、次から ok(冷えた YouTube でも 5〜7 秒)。
- R のスクリプト(`RECENTS_BODY`)で、ロックを取った後・`waitidle` の前に、左右それぞれのパッケージについて: `am stack list` でそのパッケージの行(`taskId=N: <pkg>/`)のタスクを全部拾い、`dumpsys activity activities` でそのタスク(`t<N>}`)の `Hist  #0` の Activity のパッケージを読み、指定のパッケージと違えば `am stack remove <N>`(1つでも消したら、その後の `waitidle` はそのまま使う)。`DiagLog` は不要(スクリプト側)。
- `dumpsys activity activities` は1回だけ取ってシェル変数に入れて使う(重い)。
- 文字列への埋め込みは既存の安全な値(パッケージ名)だけ。
- DirectSplitScriptTest に、R のスクリプトに上の処理(`Hist  #0`・`am stack remove`)が入ることの確認を足す。
- S と Kotlin 側は変えない。版は司令塔が管理(触らない)。
