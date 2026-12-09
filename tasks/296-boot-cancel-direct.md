# Task 296: 起動の期限と取消後の遅着を Direct でも正しく閉じる(3.1.1-beta2)

最初に `tasks/RULES.md` を読み、従う。次に `AGENTS.md`。
git のコミット・リセット・ブランチ操作はしない。adb は使わない(実機確認は司令塔)。ブランチ `feat/stability-311`。

## 背景(2026-12-09、ユーザー合意。Codex 相談 `.codex-bak/ask-20261209-110526-63008/` の A・B、司令塔がコードで確認済み)
**挙げたこと以外は変えない**(リファクタ・名前の変更・整形をしない)。

### A. 起動の 13 秒の期限が Direct に効かない
- `BootSequence` は開始から 13 秒で `onTimeout()` → `goHome` → `SetRunner.abortBootToHome(timedOut)` を呼ぶ。
- Direct が使えると、`openSet` の `launch()` が `launchSet(..., useCurtain || directUsable, ...)` と幕を出す形に変え、`launchSet` の中で `openingForBoot = !useCurtain` が偽になる。そのため `abortBootToHome` の先頭 `if (_opening.value != null && !openingForBoot) return` で何もせず戻り、後から届いた `ok` で分割が出る(起動側は `boot_timeout` や `StayedHome` を記録済み)。
- 直す:
  1. 「起動の要求か」を幕の有無と別に持つ。`launchSet` に元の起動かどうか(`openSet` が受けた `useCurtain` の否定)を渡し、`openingForBoot` はそれで決める。PiP 待ちの分岐(`openingForBoot = !useCurtain`)は今も元の値なのでそのまま。
  2. `abortBootToHome` で、起動の要求が開いている途中で幕が出ている(Direct の)ときは、幕の取消と同じ道(`cancelOpening()` → `onCurtainHidden(HideReason.Cancelled)`。Direct の `onLate` 付きの取消と cancel guard が動く)を通してから、今までの後処理(番号をホームに、`startHomeSelf` など)をする。ホームへ戻す呼び出しが二重にならないようにする(どちらか1回)。
  3. 古い起動の期限や古い結果が、その後に利用者が手で開いたセットを閉じないこと(既存の operation 世代・`guardDirectId` の照合を使う)。

### B. 取消後の遅着の期限と保留の登録
- 今: `startCancelGuard` は Direct のとき期限 `cancelledAt + RECENTS_DEADLINE_MS + SWAP_DEADLINE_MS`(40 秒)を持つが、期限の確認はポーリングの中だけ。ホームへ2回戻すとポーリングを止めるので、期限で `stopCancelGuard()` されず、40 秒を過ぎて届いた結果でも `onDirectLateResult` がホームへ戻す。
- 今: `DirectSplitRunner.run` の取消は `DirectSplitPending.replace(id, onLate)` するだけで、結果が来なければ登録が残る。また差し替え先は `onLate` そのもので、取消後に届いた `fail`/`sysui_restarted*` が方式の停止(`recentsStopped`/`swapStopped`)に入らない。
- 直す:
  1. `SetRunner`: Direct の cancel guard には、ポーリングと別に期限のタイマーを1つ置き、期限で `stopCancelGuard()`(`stopCancelGuard` はこのタイマーも消す)。`onDirectLateResult` でも `now < guardDeadlineMs` を確かめ、過ぎていれば何もしない。
  2. `DirectSplitRunner`: 取消で `onLate` に差し替えるとき、(a) 差し替え先は「`sysui_restarted` で始まる `fail` なら、その要求の方式(R か S)を停止にしてログ」→ `onLate(r)` の順にする(通常の受信と同じ判定。`diag.capture` はしない)。(b) `scheduler` で `RECENTS_DEADLINE_MS + SWAP_DEADLINE_MS` 後に `DirectSplitPending.cancel(id)` を1回予約する。
  3. 既存の「取消後 6 秒で届いた ok では1回ホームへ戻す」動きは保つ。

## テスト(足すもの。既存の期待値は変えない。変える必要があれば RULES の 2 で止まる)
- `BootRunnerIntegrationTest` または `SetRunnerTest`(既存の起動 + Direct のテストの書き方に合わせる):
  - A1: 起動で Direct が途中のまま 13 秒 → ホームへ1回、番号 0、そのあと遅れて `ok` が届いてもホームに戻る(分割のまま残らない)・成功として数えない。
  - A2: 開いている途中に「ホームのまま使う」→ 13 秒 → `StayedHome`、遅れた `ok` でもホームに戻る。
  - A3: 起動の取消の後に利用者がセットを手で開くと、古い期限・古い結果でそのセットが閉じない。
- `SetRunnerTest`:
  - B1: Direct を取消 → guard がホームへ2回戻した後 → 取消から 41 秒で遅着 → ホームへ戻さない。
- `DirectSplitRunnerTest`:
  - B2: 取消して結果が来ない → 期限の後は `DirectSplitPending.deliver(id, …)` が false。
  - B3: 取消の後、期限内に `fail sysui_restarted` が届く → `onLate` が1回呼ばれ、次の `run` でその方式は使われない。

## 作る・変えるファイル(これ以外は変えない)
- `app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt`
- `app/src/main/java/com/gt8d/launcher/split/DirectSplitRunner.kt`
- `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`(必要なときだけ)
- `app/src/main/java/com/gt8d/launcher/AppGraph.kt`(必要なときだけ)
- テスト: `app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt`、`.../split/DirectSplitRunnerTest.kt`、`.../boot/BootRunnerIntegrationTest.kt`、`.../boot/BootSequenceTest.kt`

## 版
`gradle.properties` を `ylVersionCode=98`、`ylVersionName=3.1.1-beta2`。

## 使ってよいコマンド(書かれたとおりに)
- `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.boot.*'`

## Review Focus
- ホームへ戻す呼び出しの回数(二重にしない)、古い世代の結果・タイマーが新しい操作に効かないこと。
- `stopCancelGuard` で期限のタイマーも必ず消える。

## 報告
変えたこと、実行したコマンドと件数・失敗数、**決めたこと**。

## 追加1(2026-12-09、司令塔・実機の結果から): 時間切れでは Direct を取り消さない
- 実機(3.1.1-beta2、再起動直後): 起動のオープンを 12:14:14 に開始。冷えた組で Direct が 12 秒を超え、13 秒の期限(12:14:26)で `abortBootToHome(timedOut=true)` が幕を取り消し、分割に失敗した(`left_width_mismatch`)。v3.1.0 では取り消さず、遅れて分割できていた。時間切れのときに遅れて分割が出るのは、利用者に望ましい動き。
- 直す: `SetRunner.abortBootToHome` で、Direct の幕が出ている(起動の要求が開いている途中)とき、
  - `timedOut == true`(時間切れ)なら**何もせず戻る**(`requestRewarmOnTimeout()` も呼ばない。Direct は最後まで続き、結果は通常どおり処理される)。
  - `timedOut == false`(利用者が開いている途中に「ホームのまま使う」を押した後の期限)なら、今の実装どおり `cancelOpening()` で取り消す。
- テスト: A1(時間切れ → ホームへ・番号 0)の期待値は、この仕様の変更に合わせて「時間切れでは取り消さず、遅れた `ok` で分割のまま・ホームへ戻さない」に書き換えてよい(司令塔承認)。A2・A3 と B のテストは変えない。
- 流すのは「使ってよいコマンド」のテストだけ。版は変えない(3.1.1-beta2 のまま。司令塔が beta3 にする)。
