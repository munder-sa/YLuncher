# v3.0.0 直接分割(WMShell splitscreen)設計と作業の分け方

2026-12-07 作成。根拠は `docs/superpowers/spikes/direct-split.md`(実機実験)。ブランチ `feat/direct-split`。

## 目的
純正の分割(SplitActivity → 純正ランチャーへの合図)は、起動直後や純正ランチャーが固まったときに失敗する。SystemUI の WMShell に直接頼む方式を主にし、純正の方式は予備に残す。

## 決めたこと(ユーザー合意 2026-12-06〜07)
- 個人用アプリなので、メーカーの system シェル(`com.suding.main.ACTION_EXECUTE_SH`)を使ってよい。予備(Vendor)は残す。
- **3段の方式(2026-12-07 合意)**: 主=純正 RecentsActivity 経路(R)、予備1=逆向きに作って入れ替え1回(S、Task 292)、予備2=今の純正の方式(Vendor)。タッチでの補正はやめた(SystemUI が落ちた)。
- 幕は、直接の方式(R・S)の結果が `ok` で届くまで外さない(案1)。起動直後も幕を使う。
- 将来、常駐の補助プロセス(案2)を足せる作りにする(送る部分は `DirectSplitClient` の裏)。
- 版は 3.0.0。実機確認は 3.0.0-beta1(versionCode 91)。
- 実装は Sonnet 5.5 のサブエージェントに委譲する(2026-12-07 ユーザー指示)。

## 実機で確かめた事実(GT8D、画面 1920×954)
- 送り方: `sendBroadcast(Intent("com.suding.main.ACTION_EXECUTE_SH").setPackage("com.carsyso.main").putExtra("cmd", <シェル文字列>))`。uid 1000(system)で `sh -c` 相当に実行される。結果は返らない。
- 分割の命令: `dumpsys activity service com.android.systemui/.SystemUIService WMShell splitscreen moveToSideStage <taskId> <0=左|1=右>`。分割中ではない全画面のタスクを、もう1つの全画面タスクと並べる。
- **SystemUI が落ちる条件**: すでに分割中のタスクや、存在しないタスクを `moveToSideStage` に渡すと SystemUI が再起動する。送る前に、`am stack list` で対象が存在して全画面(`bounds=[0,0][1920,954]`)であることを確かめる。分割中なら先に `exitSplitScreen <分割中の taskId>` で解除する。
- 比率: 分割の前に `setprop persist.splitscreen.percent <左>:<右>`(例 `2:3`)。左の幅 = 1920 × 左/(左+右)(2:3 で 768)。右は 左の幅+15 から。
- 手順(実験の `tools/direct-split/probe.sh` の `split`): 分割中なら解除 → `am start -n <左>` → `am start -n <右>` → 両方が全画面で現れるまで最大 4 秒待つ → `moveToSideStage <左の taskId> 0`。
- 起動先は `am start -n <パッケージ>/<Activity>`(Apple Music は `-p` では解決しない。LAUNCHER の Activity を使う)。

### 主: 純正 RecentsActivity 経路(R)
- 送る命令(system シェルから。launcher3 は uid 1000 なので非公開の Activity も開ける):
  `setprop persist.splitscreen.percent <比率>` のあと
  `am start -f 0x10008000 -n com.android.launcher3/com.android.quickstep.RecentsActivity --es setting_key_split_screen_l <左pkg> --es setting_key_split_screen_r <右pkg>`
- 純正の `startTasks` を通るので、比率・つまみが純正と同じ。起動済みなら 0.5〜0.65 秒、冷えた Chrome で 4.2 秒。分割中に別の組を頼んでも、そのまま組み替わる(解除しない)。
- フラグ `0x10008000`(NEW_TASK|CLEAR_TASK)は必須(ないと前回の依頼の再実行や履歴画面の居残り)。
- **LAUNCHER の Activity がないパッケージを渡すと launcher3 が落ちる**(GT8D の YouTube・設定)。送る前に YLuncher 側で確かめる。
- パッケージ名で頼むので、起動したい Activity がそのパッケージの LAUNCHER の Activity と違う組(パネル=YLuncher の PanelActivity、Maps のフリードライブの転送先など)は使えない → S へ。
- ドラッグの起点が中央に残るのは純正の方式も同じ(純正の癖。直さない)。

### 予備1: 逆向きに作って入れ替え1回(S、Task 292 で完成)
`DirectSplitScript.build` のとおり。約 6 秒。つまみ・起点とも正しい。

## 構成
1. `split/DirectSplitScript.kt`(純粋関数): 左右の ComponentName・比率・要求 ID から、シェル文字列を作る。
   - 状態確認(分割中なら解除、対象が全画面か)、起動、待ち、setprop、moveToSideStage、目標幅の待ち、つまみの補正、最終結果の報告。
   - 最後に結果を返す: `am broadcast -n com.gt8d.launcher/.split.DirectSplitResultReceiver --es id <要求ID> --es result <ok|not_run|fail> --es reason <...> --ei left <左の幅>`。
   - **`not_run`**(画面を何も変えていない。例: 起動先が解決しない、`moveToSideStage` の前に対象が揃わなかった)と **`fail`**(途中で失敗)を分ける。
   - 文字列への埋め込みは、パッケージ名・クラス名を `[A-Za-z0-9._$/]` に限ると確認してから(シェルの注入を防ぐ。合わなければ作らずに null)。
2. `split/DirectSplitClient.kt`: シェル文字列を送る。インターフェースにして、テストでは偽物に差し替える。将来の常駐プロセス(案2)もこの裏に置く。carsyso(`com.carsyso.main`)が入っていなければ「使えない」。
3. `split/DirectSplitResultReceiver.kt`: 結果を受け、保留中の要求 ID と一致するものだけを渡す。manifest に `exported=true` で登録する(送り手は system uid のシェル)。要求 ID はプロセスをまたいで再利用しない。
4. `SplitMode.Direct` を足し、使えるとき(carsyso がある)は最優先にする。Direct の中で R → S → Vendor の順に試す。次へ回すのは `not_run` のときだけ(同じ要求で各1回)。`fail`・無応答(期限)では次の方式を自動で動かさない(二重の分割で SystemUI を落とさないため)。R を使えない組(LAUNCHER の Activity がない・起動先がそのパッケージの LAUNCHER の Activity と違う)は、最初から S。R のシェル文字列は `DirectSplitScript` に足す(結果の報告・prop の戻しは S と同じ形)。
5. `SetRunner`: Direct のときは、結果が `ok` で届くまで幕を外さない。起動直後の経路でも、Direct のときは幕を使う。成功後の処理(幕・リンク・Maps・パネル保存)は既存のものを使う。純正ランチャーの暖機は Direct では行わない。
6. 版: `gradle.properties` を `ylVersionCode=91`、`ylVersionName=3.0.0-beta1`。

## 作業の分け方
- **Task 292(フェーズA)**: 1〜3 と、そのテスト。SetRunner には触らない。
- **Task 293(フェーズB)**: R のシェル文字列と、4〜6、SetRunner・幕・起動の統合と回帰テスト。Codex の計画(2026-12-06)のうち、取消・遅着・保留ホームの扱いを取り入れる。指示書 `tasks/293-direct-split-integration.md`。
- 実機の場面テスト(司令塔が ADB で): 手動切替(ホームから/分割中から)、冷えたアプリ、2:3・3:2・1:1、パネル左右、取消・連打、リンク、Maps、起動直後、SystemUI の再起動 0。

## テストのコマンド
- 狭く: `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*'`
- 統合後: `... --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.sets.*' --tests 'com.gt8d.launcher.boot.*' --tests 'com.gt8d.launcher.link.*'`
