# YLuncher 共有引き継ぎ

最終更新: 2026-12-15 (JST)

## 書き方の決まり

- 先頭の「今の状態」は、作業の区切りと交代の前に書き直し、見出しの日付も更新する。経過は「記録」の一番上に、日付入りの見出しで新しい節を足す。
- 「現在」「今」だけの表記はしない。「2026-12-06 時点」のように、いつ時点かを書く。過去の節の中では「当時」「その時点」と書く。
- 各節には Task・変更理由・実行コマンド・テスト件数/失敗件数・ログの場所・コミット・実機の版・未確認事項を残す。認証情報は書かない。
- 交代の手順は `AGENTS.md` の「交代」。Codex 暫定司令塔の時期(2026-11-04〜11-06)の古い記録は `docs/archive/HANDOFF-2026-11-04.md`(更新しない)。

## 今の状態(2026-12-15 時点)

- **担当: Codex 司令塔**（2026-12-12、ユーザーがこの会話で指名）。
- **GT8Dシステム補助 2.0.0（版7、2026-12-15、Task 459）**。[正式版](https://github.com/munder-sa/YLuncher/releases/tag/gt8d-system-guard-v2.0.0-release)を公開し、GT8Dのβ2に上書きした。ステータスバー非表示とIPv6補助はともにオン。セット3のYouTubeとGoogleマップは上端0pxから高さ954pxまで表示。ワイヤレスデバッグとYLuncherの設定を維持した。[使い方と戻し方](../GT8D-IPv6-Guard/README.md) ／ [検証範囲](../GT8D-IPv6-Guard/docs/verification.md)
- **YLuncher本体・パネル中継は[v4.1.0](https://github.com/munder-sa/YLuncher/releases/tag/v4.1.0-release)（版127）のまま**。GitHubのLatestもv4.1.0。2026-12-14に公開した `7638681` から両アプリの変更はない。補助アプリだけを更新できる。
- **ホームと分割の使い方（2026-12-14）**。新しいパネルの通信表示から[歌詞や曲の色](board.md#通信表示から選ぶ)を選ぶ。アプリ・セットタブ、待機や動画では「動きを減らす」。既定は白で追加設定2件ともオフ。v4の設定は上書きで引き継ぐ。[仮想端末の検証](performance/2026-12-14-v4-1-home-board.md)と[GT8Dの実測](performance/2026-12-14-v4-1-gt8d.md)で、連続操作時の描画にはばらつきあり。
- **画面の資料（2026-12-14）**。[5つの場面](board.md#帰り道に一曲)と[編集デモの使い方](README.md#ブラウザで試す)を案内。説明用の画像はβ3と架空のデータ。GitHub Pagesは操作モック専用の `gh-pages` ルートから配信し、Android用の公開とは分ける。

<details>
<summary>正式公開前の進捗と当時の保留メモ（2026-11-04〜2026-12-13）</summary>

以下は各時点の記録。β版の次の作業や実機の版は、上の正式公開後の状態を優先する。
- **4.0.0-beta11（版117、2026-12-13）**。Task 366〜368、`feat/v4-panel-redesign` の `ffd5d01`。分割ボードの動画は通常音楽と同じ上段の再生カードと下段のウィジェットに統一。GT8Dで縦横とも12pxを実測。関連127件成功。両APKを更新し、セット2の左にApple MusicのPVを全画面で一時停止、右にボードを復元。設定変更なし。次はユーザーの使用感確認。正式化・公開は別途。
- **4.0.0-beta10（版116、2026-12-13）**。Task 362〜365、`feat/v4-panel-redesign` の `4191bea`。同じ音楽アプリの曲替わりで通常・拡大ジャケット・歌詞の選択を維持。β9で再現した4件を含む関連165件成功。GT8Dは両APKともβ10。セット2の左はApple Music、右は拡大歌詞のまま1曲送り後に一時停止。設定変更なし。次は普段使いでの確認。正式化・公開は別途。
- **4.0.0-beta9（版115、2026-12-13）**。Task 357〜361、`feat/v4-panel-redesign` の `59d8814`。分割ボードの「天気」を天気アイコン＋気温と水滴＋湿度の2行に統一。関連119件成功。GT8Dは両APKともβ9。セット2の上段カレンダーと天気、下段横長の降雨専用を維持。次はユーザーの見やすさ確認。正式化・公開は別途。
- **4.0.0-beta8（版114、2026-12-13）**。Task 353〜356、`feat/v4-panel-redesign` の `7771fa2`。待機時の「下段横長」を追加。関連222件成功。GT8Dの両APKを更新し、セット2で上段のカレンダーと天気を保持、下段の「天気＋降雨」を横長に設定。次はユーザーの見やすさ確認。正式化・公開は別途。
- **4.0.0-beta7（版113、2026-12-13）**。Task 348〜352、`feat/v4-panel-redesign` の `238af97`。分割パネルの時計と鉛筆を通常音楽の位置に固定。待機時は2枠×2段に編集でき、再生情報が入ると下段が退く。関連415件成功（重複除外）。GT8Dに本体と中継を導入し、セット1の左Apple Music、右はカレンダーと天気＋降雨の1段に復帰。次はユーザーの使用感確認。正式化・公開は別途。
- **4.0.0-beta6（版112、2026-12-13）**。Task 344〜347、`feat/v4-panel-redesign` の `10e977b`。分割ボードを小型化し、「天気＋降雨」は今日のアイコン1つと直近1時間の雨に変更。関連337件成功。GT8Dに本体と中継を導入し、セット1で左Apple Music、右カレンダーと天気＋降雨に復帰。次はユーザーの見やすさ確認。正式化と公開は別途。
- **4.0.0-beta5（版111、2026-12-13）**。Task 335〜343、`feat/v4-panel-redesign` の `d82cd5f`。横広ホーム右側は再生専用。分割パネルでは「天気＋降雨」を追加し、「アプリ」を幅に応じた全件表示に変更。全5,306件成功。GT8Dに両APKを導入してホームへ復帰。分割の左枠はカレンダー、右枠は天気＋降雨。歌詞オフ。次はユーザーの使用感確認。正式化・公開は別途。
- **4.0.0-beta4（版110、2026-12-13）**。Task 334、`feat/v4-panel-redesign` の `516e807`。分割の待機・動画時の時計を旧パネルと同じ最大44spに戻した。関連56件成功。GT8Dに本体・中継を導入し、セット1の左をApple Musicに切り替え、右を横長の天気にした元の状態に復帰。次は実際の見やすさをユーザーにも確認してもらう。正式化と公開は未実施。
- **4.0.0-beta3（版109、2026-12-13）**。[横広ホーム右側](superpowers/plans/2026-12-13-v4-home-board.md)にもボードを適用し、分割とウィジェット配置を共有。Task 330〜333、`feat/v4-panel-redesign` の `58297c9`、全5,234件成功。GT8Dの本体・中継を上書きし、ホームで天気とカレンダーに復元済み。次はホームの見た目・押しやすさをユーザーにも確認してもらう。再生中の負荷と正式化・公開は別途。
- **4.0.0-beta2（版108、2026-12-13）**。ユーザー承認でタイマーを撤回し、[天気・カレンダー・降雨予報の2枠／横長](superpowers/plans/2026-12-13-v4-board-widgets.md)を実装。[操作デモ](design/yluncher-widget-editor.html)も更新。Task 325〜329、`feat/v4-panel-redesign`。GT8Dに本体・中継を導入済み。最後はセット5、右パネル6対4、天気とカレンダー。次はユーザーの見た目・押しやすさの確認。優先表示・アプリ別補正と⑤の正式化・公開は別途判断。
- **4.0.0-beta1（版107、2026-12-13）**。ローカル `feat/v4-panel-redesign`（起点 main `1c36e64`）で[計画](superpowers/plans/2026-12-12-v4-panel-redesign.md)①〜③をユーザーが一括承認。実装 `a08577a` までの全5,146件成功。本体・中継ともGT8Dへ導入し新ボードをオンにした。最後はセット5、右パネル6対4。再生中の実測とユーザーの見た目・操作感の確認が残る。main・リモート・公開版の変更なし。
- **動画・音楽判定の[実機調査](reviews/2026-12-12-panel-playback.md)（2026-12-12）**。Apple Music の通常曲と PV は独自キーで 1 と 2、Netflix と U-NEXT は本編の再生セッションあり、TVer は本編でも該当セッションなし。分割時は操作先を照合し、古いボタンを出さない。
- **パネルのデザイン検討（2026-12-12）**。純正ナビ前提の6対4の横長デモ（`docs/design/yluncher-split-board.html`）が基準。音量は左の YouTube 側に集約し、右は時計とウィジェットを拡大。右パネル単体（`docs/design/yluncher-music-board.html`）は旧案として保持。デモはローカルの未追跡ファイル。
- **前の正式版 v3.1.3（版106、2026-12-12）**。Task 317、`569de91`。GT8D に導入し、設定とセット7の保持を確認。main とタグを push し、[GitHub Release](https://github.com/munder-sa/YLuncher/releases/tag/v3.1.3-release) を公開。
- Task 310〜316 で[リファクタリング候補](superpowers/plans/2026-12-12-refactoring-candidates.md)の A・B 全9件と中継の再起動制限修正を実施。統合 `0023bea` で全5,028件成功。3.1.3-beta1 の使用感についてユーザーから「特に問題なさそうです」と報告あり。C1・C2 は次段階。
- 前の正式版は v3.1.2（版104、2026-12-12）。Task 309、`d5795d8`、タグ `v3.1.2-release`。
- **高速化・安定化の当初9項目を実装済み**。Task 299〜300 で優先度 A、Task 302〜305 で B、Task 306〜307 で C。Task 301 は再生中の PiP、Task 308 は未確定時の通知を追加修正。[計画](superpowers/plans/2026-12-12-speed-stability.md)と[実測・場面試験](performance/2026-12-12-speed-stability.md)を参照。
- **v3.0.0 の記録**(Task 293 を完了。ブランチ `feat/direct-split` は main に取り込み済み)。設計は `docs/superpowers/plans/2026-12-07-v3-direct-split.md`、指示書は `tasks/293-direct-split-integration.md`(追加1〜10)。
- **実機の版（2026-12-12 時点）**は 3.1.3（版106、本体・中継とも正式版 APK とハッシュ一致）。
- **実機の接続**: Windows の `adb.exe`。USB の adb(`-s 12345678`、2026-11-07 の節)を優先する。ワイヤレスは 2026-12-07 からルーター経由で IP が 192.168.1.13 に固定。ポートは再起動ごとに変わるので、その都度確かめる。
- **自宅の回線**: PC のホットスポット経由では一部の宛先がつながらないことがある(2026-11-29 の天気の節)。通信の失敗は、先にスマホのテザリング(5G)で再現するか確かめる。

### 未解決と次の一手(2026-12-07 時点)
- **2026-12-08 00:35〜00:55(Task 294、3.1.0-beta1)**: ユーザー合意でメモ `system-shell-capabilities` の 1・2・6 を実装(Sonnet、Codex は system シェルの実装を断るため)。uid 1000 のシェルで確かめた事実: `debuggerd` は root が必要で不可、`cmd notification allow_listener` は拒否、`settings put` は NullPointerException(呼び出し元のパッケージが決まらない)で不可、`settings get`・`appops set`・`pm grant`・`logcat -d`・`screencap`・`/data/system` への書き込みは可。そこで A は `appops`/`pm grant` と、`WRITE_SECURE_SETTINGS` を `pm grant` してアプリから `Settings.Secure` を書く形にした。実機: ユーザー補助を外して YLuncher を起動し直すと自動で戻る(`missing=[Accessibility] after=[]`)、使用状況の許可も戻る。C: launcher3 を `kill -STOP` で固めてセットを開くと `launcher_stuck` と判定、`/data/system/yl_diag/<時刻>-launcher_stuck/` に logcat・stack・wmshell・screen を保存、launcher3 を kill して自動で再起動、次の分割は ok。通知アクセスは設定の値を消しても NMS 側で保たれ、戻す処理は動かなかった(実害なし)。全テスト 4,739 件・失敗 0、ユーザーの普段使いで問題なし → v3.1.0 として公開。記録の取り出しは adb で `/data/system/yl_diag` を pull。

- **2026-12-07 23:05〜12-08 00:30(3.0.0-beta3 → 3.0.0)**: 仕上げの確認で見つけて直したこと。① 純正 launcher3 自身が冷えたアプリの分割の途中で本物のホームキーを送る(`split: sendKeyCode KEYCODE_HOME`。`FROM_HOME_KEY` も付くので区別できない)→ ホームボタン=取消(追加5)をやめ、案1(ユーザー合意): 途中の HOME は記録だけ、分割できればそのまま、失敗したときだけホームに留まる(追加7・8)。② ホームが前だと `lw` が空で `am broadcast --ei left ""` が失敗し結果が届かなかった → `rep` で `${3:-0}`(追加9)。③ launcher3 は `getTasks(20)` の `baseActivity` のパッケージで探す(Codex の dexdump 調査)。パネル中継が強制停止(更新を含む)されるとパネルのタスクの一番下が本体の PanelActivity になり見つからず、冷えた組が毎回失敗 → R の前に一番下が別パッケージのタスクを `am stack remove`(追加10)。実機: 壊れた状態から冷えた YouTube+パネルで 3/3 ok(5〜7 秒)、セット1〜6 ok、SystemUI 再起動 0。全テスト 4,721 件・失敗 0(`codex-verify tasks/293-direct-split-integration.md`)。
- **2026-12-07 22:50〜23:03(3.0.0-beta2、版92)**: ユーザー確認で、起動直後の自動オープン OK(初めて正しく開いた)、リンク・PiP・Maps のフリードライブ・見た目と操作感とも問題なし。ユーザーの決定 A(分割の途中のホームボタンも取消)を追加5・6で実装(`HomeActivity.onNewIntent` → `SetRunner.onHomeIntent`、自分の startHome の後 1.5 秒は無視。Direct の取消後は結果が届くまで最大 40 秒見張り、届いたときホームが前でなければ戻す)。実機: 1 秒後・2 秒後のホームボタンともホームに留まる、SystemUI の再起動 0、セット4・5 は ok。**1回だけ**、取消の試験の直後のセット5が押していないのに Cancelled になった(ログが残らず原因不明。同じ並びで2回再現せず。遅れて届いたホームキーの可能性)。テスト 395 件・失敗 0(split・sets・boot・link)。
- **2026-12-07 22:20〜22:35 の実機確認(3.0.0-beta1、版91、`03959ee` を上書き導入)**:
  - 起動時: メーカーの起動時ペアは動かなかった(`bootSplit2Screen` のログ 0。YLuncher がホームなので純正のホーム画面が出ないため、見込みどおり)。YLuncher の自動オープンも動かなかったが、これは最後の状態がホーム(`last_set_index.txt`=0)だったための正しい動き。**起動直後の Direct の確認は未了**。起動時ペアの prop は `persist.startup.split.switch=0`、左右とも空に戻した。
  - セット1〜6: すべて ok(幅と仕切りが正しい。3:2 は 1152/dv1124、2:3 は 768/dv740)。SystemUI(pid 2806)と launcher3(pid 3510)の再起動 0。再起動直後の冷えた状態で 3.2〜9.1 秒、温まると 2.6〜2.9 秒。パネルの組(1・3・4・6)も R を通る(ログに RecentsActivity、moveToSideStage 0。S のときは 4.8〜7.7 秒)。
  - 守り: ロック `/data/system/yl_split.lock` は書けて、終わると消える。ロックを握るダミーのプロセス(uid 1000 の `sleep 40`)を置いてセット5を押すと、そのプロセスを止めてから 2.8 秒で ok(`kill -0`・trap が mksh で動く)。幕の「ホームへ戻る」で取消すると、ホームに残る(cancel guard が働く)。
  - **未解決(ユーザーに相談)**: 分割の最終確認の最中にホームキーが押されると、スクリプトは `fail left_width_mismatch` を返し、YLuncher が左のアプリを全画面で開き直して「分割で開けませんでした」と出す。ホームキーを取消とみなすかどうか。取消の直後(0.5 秒)のセットのタップは受け付けられない(軽微)。
  - 端末の試験ファイル(`/data/local/tmp/ds`・`dt*.sh`・`split.sh`・`h.png`・`c.png`)は削除済み。
  - 回線: 2026-12-07 にルーターを導入。GT8D は 192.168.1.13(MAC アドレスで固定)。ワイヤレス adb のポートは再起動ごとに変わる(2026-12-07 22:50 時点は 38285)。
- **v3 の次の一手**: Task 293 の差分を検証してコミット → 3.0.0-beta1(版91)を実機に入れ、場面テスト(起動直後の重い状態・パネル左右・取消と連打・リンク・Maps・PiP・分割中の組み替えの繰り返し・SystemUI と launcher3 の再起動 0)→ ユーザーに見た目を確かめてもらう。常駐の補助プロセス(案2)は必要になってから。
0. (2026-12-07: v3 の直接分割が起動直後の問題もまとめて解くので、①②の修正は保留)起動直後の自動オープンが10秒で boot_timeout になる(以前から)。2026-12-06 の調査(Codex＋Claude がログで確認): 純正分割 `SplitActivity` が 22:01:58.433 に `ACTION_OPEN_SPLIT_TWO_SCREEN` を送ったが、launcher3 の Activity の `onCreate registerReceiver` は 59.386・`onResume` は 59.492 で、**受信側の準備前に送って合図が失われた**のが有力。成功時(11-02 のログ)は直後に `Launcher onReceive action:…split.two.screen` → `toggleSplit2Screen` が出るが、今回は0件。暖機は UsageEvents の launcher3 の再開(57.128)で準備完了とみなしており早すぎる。さらに `retry skipped: progress` が launcher3 の再開を進捗とみなし再要求しない。10秒は3秒のカウントダウン込み。直し方の候補: ①起動時だけ暖機の完了を遅らせる/実際の準備を待つ ②launcher3・ホームしか見えていないときは起動時だけ1回再要求。期限延長だけは不可(内側の `BOOT_CLEAR_MS` も10秒)。ログ `build/device-logs/boot-20261206-2201.txt`。ユーザーの判断待ち。リファクタ第2弾の候補は記録の「リファクタ第1弾」の節。
1. 次の実車確認(2026-12-02 に決めた2つ): ① v2.3.11 のドックが「アプリ一覧」まで収まるか・端の帯の縦なぞりで車側へ切り替わるか・天気が 5G で出るか ② C: Drive Mode Launcher の分割とフリードライブ。詳細は「実車確認の結果 (2026-11-28)」の節。
2. 雨のときの新しい雨予報の文言を実機で見る(雨の日に)。
3. aameta の常駐化(watch から FIFO で指示を流す)。実車確認の後。
4. `PanelVisibilityTest` の1件のタイミング依存(2026-11-29 より前から)を直すかは未定。
5. ホームのセットのカードと下の列の間の空きは「一旦そのまま」(ユーザー、2026-11-29)。

### 保留中の候補と運用の知見(2026-11-04 に記録。2026-12-06 時点で済んだか確かめていないものを含む)

- 性能改善の残り候補: MediaWatcher のセッションごとの更新、SetRunner の履歴照会の非同期化、利用履歴の集計頻度、非表示時のタイマー停止。2026-11-05〜06 の性能作業で済んだものがあるかもしれないので、着手前に確かめる。
- AMLL 索引の世代に応じた負キャッシュ無効化は延期中。
- テストは `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests '…'` の形で、指示書・allow に完全なコマンドを書く。Gradle は同時2本まで。同じテストを実装担当と司令塔で重ねて流さない。
- 再インストール後は通知アクセスを確かめる。ユーザー補助の既存サービス(carsyso と YLuncher)を失わないよう、変更前の状態を見る。

</details>

# 記録(新しい順)

## Task 459　GT8Dシステム補助 2.0.0 正式公開（2026-12-15）

- ユーザーの指定でβ2（版6）から正式版（版7）へ更新。YLuncher v4.1.0の公開記録 `3e29581` を起点に補助アプリとPC用復旧ツールを `b283bf6` に取り込んだ。`CODEX_MODEL=gpt-6.2-sol CODEX_REASONING_EFFORT=medium codex-run tasks/459-gt8d-guard-release-200.md` で委譲。許可したマニフェストの1行だけを変更し、版と資料を `e8e4a30` にまとめた。
- `python3 -I -B GT8D-IPv6-Guard/build.py` で署名付きAPKを作成。`javac --release 8 -Xlint:all -Werror` 成功。シェル13件、判定79件、無線デバッグ9件、起動通知8件、PCツール26件、計135件成功。失敗0。[コマンドと結果](../GT8D-IPv6-Guard/docs/verification.md#開発時の検証)。WindowsでもZIPを展開し、8ファイルのハッシュと `height.py status` の0.0dip表示を確認した。
- `adb install -r` でGT8Dの補助アプリだけを上書き。`dumpsys package`、`cmd overlay lookup`、`dumpsys window`、`ip -6 rule show`、`dumpsys jobscheduler` で版7、上端0px、対象ルール1件、更新直後の再確認後に定期確認8012だけが残ることを確認。設定本体と1世代バックアップは各々の更新前と一致した。
- `env GRADLE_OPTS='-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process -Dorg.gradle.workers.max=2' codex-verify tasks/459-gt8d-guard-release-200.md` 成功。Debug・Releaseそれぞれ本体2,874件、中継9件、計5,766件。失敗・スキップ0。XMLのテスト名をv4.1.0と全件照合した。最初のDebugでは `PanelActivityTest` のアイコン取得1件、次は `HomeBoardBindingTest` の表示待ち5件が失敗。各クラス単独で41件・15件成功。並列数を2に下げた全体検証でも成功した。コード、期待値、待ち時間は変更していない。原因は未特定。
- `git push --atomic` でmainと `gt8d-system-guard-v2.0.0-release` を `e8e4a30` にそろえ、`gh.exe release create --verify-tag --draft --latest=false` で3点を添付。下書きで本文・タグ・配布物を照合し、`gh.exe release edit --draft=false --prerelease=false --latest=false` で09:17（JST）に正式公開。Release IDは482483800。GitHub APIと未ログインの転送先でLatestはv4.1.0（ID 481265073）と確認。公開後のmain更新はこの記録のみ。
- `gh.exe release download` と未ログインの `curl` で再取得し、`cmp` と `sha256sum -c SHA256SUMS.txt` で配布元と一致。公開APK、ZIP内のAPK、実機のAPKも一致。`apksigner verify --print-certs`、`aapt2 dump badging`、`zipalign -c 4` 成功。証明書、権限、実行コード、資源、同梱スクリプトはβ2と同じ。公開ページ、3ファイル、画像2点、資料6点のHTTP 200を確認。ログと再取得物は `build/verification/gt8d-system-guard-v2.0.0/`。
- 正式版では本体を再起動していない。起動時の実機確認はβ1、上端の往復とPCからの再接続はβ2、処理中の無線デバッグ切り替えは自動テストで確認。次の通常起動で不具合が出たら、補助アプリを開く前に起動時の `height boot` と無線デバッグ設定を照合する。

## Task 439〜440　v4.1.0 正式公開と再照合（2026-12-14）

- `git merge --ff-only feat/v4-1-home-board` でmainに取り込み、`git push --atomic origin refs/heads/main refs/tags/v4.1.0-release` 成功。`git ls-remote` とGitHubで、公開時のmainとタグが `7638681529073a470623cb2a62c6806018791828` を指すことを確認。公開後のmainへの変更はこの記録のみ。タグと配布物は動かさない。
- `gh.exe release create v4.1.0-release --verify-tag --draft` で両APKとSHA256SUMS.txtだけを添付。下書きの対象コミット、タイトル、本文と3点のファイル名・容量・SHA-256が手元と一致。`gh.exe release edit v4.1.0-release --draft=false --latest` で16時47分（JST）に公開。`gh.exe api repos/munder-sa/YLuncher/releases/latest` のIDは481265073、下書き・プレリリースはfalse。
- `gh.exe release download v4.1.0-release` で再取得し、`cmp` と `sha256sum -c SHA256SUMS.txt` で配布元と一致。`aapt`、`apksigner verify --print-certs`、`zipalign -c 4` の検査も成功。GT8Dに入れた正式版の両APKと一致。未ログインの `curl` で公開ページ、最新への転送、デモ、資料4点、掲載画像4点、配布3点の計14件がHTTP 200。資料・画像・配布物のバイト列が一致。
- 公開後のコード変更なし。テストとGT8Dの確認内容は次節。検証記録は `build/verification/v4.1.0/verification.json`、公開版の再取得先は `build/verification/v4.1.0-public/`。元のデザイン作業場所の未追跡4件とGitHub Pagesの `42415e9` は変更なし。以後は実利用で連続操作時の描画のばらつきに関する報告があれば、上記のGT8D記録と比較する。

## Task 439〜440　v4.1.0の準備と検証（2026-12-14）

- ユーザーがGT8Dでのβ3確認後に正式公開を依頼。実装 `bf2d68c`、実機検証 `a90c8ea` を起点に、`codex-run tasks/439-release-410.md` で共通の版を4.1.0（127）に変更。allowと照合し、差分は `gradle.properties` の2行のみ。実装、テスト、依存、署名設定、検査設定に変更なし。
- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/439-release-410.md`。初回はクライアント切断でReleaseのテスト中に中断（143）。再開時は完了した137タスクを再利用し1タスクを実行、全検査を通過。両構成で本体2,874件と中継9件ずつ、合計5,766件成功。失敗・エラー・スキップ0。各構成のXMLでクラス・テスト名・重複数がβ3と一致。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。`aapt dump badging` と `xmltree`、`apksigner verify --print-certs`、`zipalign -c 4`、`sha256sum -c SHA256SUMS.txt` で検証。両方ともReleaseビルドでデバッグ不可。v4.0.2からの署名（Android Debug）と権限を維持し、β3のAPKとはマニフェストの版以外の内容が一致。本体のIoniconsライセンスも原本と一致。配布元は `build/releases/v4.1.0/` の本体 edbdf236…、中継 e7b78482…、照合用ファイル。
- 案内8点とサンプル24画面を更新（`11258e7`、追加でスマホ表示とモックの案内を調整）。Task 440は分離した検証場所で `codex-run tasks/440-docs-41-extra.md` と `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.DocsBoardCaptureTest'` を実行。編集・予報・設定の3件成功、失敗0。検証用コードは公開対象外。全画像は架空のデータ。資料リンク190件、Chromiumで320〜1920pxの9幅、デモの両端54タップ、画面例108選択、編集342操作を確認。モック用の `gh-pages` は変更なし。
- GT8Dの本体と中継を `adb install -r` で順に上書きし、`am start -W -n com.gt8d.launcher/.ui.home.HomeActivity` が成功。両方の版127とインストール済みAPKのSHA-256が一致。セット2、設定と1世代バックアップ、通知・ユーザー補助、既定ホーム、音量、Apple Musicの一時停止位置1,743ms、起動回数、SystemUIとlauncher3のPIDを維持。プレイヤー583,310画素とセット・アプリ部分の色を更新前後でハッシュ照合し一致。中央ボタンは220×137px。確認区間の `logcat` でクラッシュ・ANRなし。追加の音出し・端末の再起動はしていない。記録は `build/verification/v4.1.0/`。次は承認済みの公開と再ダウンロード後の照合。

## Task 410〜438　GT8Dでホームと分割をまとめて確認（2026-12-14）

- 利用者から停車中・卓上で音量も安全と確認し、再生と曲送りを含む実機操作を実施。コードは `bf2d68c`、仮想端末とビルドの記録は `1ee0788`。今回の本体・中継・テストの変更は0件。前回の `codex-verify tasks/438-quick-list-cover.md` のXMLを再集計し、各ビルド本体2,874件、中継9件、合計5,766件成功、失敗・エラー・スキップ0件。Gradleの再実行は省略した。
- GT8Dのv4.0.2（123）を先に測り、`adb install -r` で本体と中継を4.1.0-beta3（126）に直接上書き。2件成功。`dumpsys package`、`pm path`、`sha256sum` で照合し、通知アクセスとユーザー補助も維持。ホームと分割で歌詞、曲の色、設定復帰、シーク、待機を確認した。Apple Musicで1曲送り、新しい同期歌詞を表示。終了時は次の曲の冒頭で一時停止。
- [GT8Dの記録](performance/2026-12-14-v4-1-gt8d.md)。`am stack list` と `logcat -v epoch` で各版5往復、10/10成功。中央値2,792.5 → 2,803.5ms。左右それぞれ3幅、アプリ一覧5・7・8列、左右入替の自動保存2往復、編集取消を確認。元のセット2を開き直し、選択したホームに復帰。`config.json` は開始時のSHA-256と一致。SystemUIと純正ランチャーのプロセスIDを維持。端末に残る障害ログで対象クラッシュ・ANRは0件。
- `dumpsys gfxinfo com.gt8d.launcher` と `framestats` で比較。待機は30秒間0〜1フレーム、遅延0件。β3の拡大・縮小3往復は同じ通常設定で遅延判定35回と3回。「動きを減らす」でも15回と2回。ばらつきがあり、動きだけが原因かは未確定。純正フローティングボタンが時計と重なる場合あり。端末の設定、音量、常駐サービスは変更していない。
- 確認用の集計は元の作業場所の `build/verification/v4.1-ui/device-20261214/`、比較は `gt8d-review.html` と `YLuncher-4.1.0-beta3-GT8D-review.zip`（同じ `v4.1-ui/` 内）。ZIPはHTML2件と仮想の画面例78件を照合。展開してChromiumで320、390、768、1024、1360pxの全6表示と、リンク先21場面の画像を確認。作品名や実機の画面は含めなかった。
- 次は停車中に利用者から押しやすさ・見やすさ・拡大時の印象を確認。今回の実機操作では動画本編、複数アプリの同時再生、連続曲送り、端末再起動を実施していない。正式版の作成・main取り込み・Push・Releaseは対象版の合意後に行う。

## Task 410〜438　ホームと分割ボードを4.1.0-beta3で確認（2026-12-14）

- 司令塔はCodex。合意した操作モック③と実装計画（`design/board-motion` の `9809db2`）を基準に、公開版v4.0.2の `0a5a2d4` から `feat/v4-1-home-board` を作成。Web版やサンプルを製品のビルドに入れず、アプリ・テスト・版指定は指示書とallowを用意して `codex-run` に委譲した。
- **β1（124）**　Task 411〜414。選択中セットのグレーと白枠、前後の位置を変えない横長ボタン（`5dc6266`）、分割のタブ③・凡例・曜日色（`fcb16a6`）、版指定（`c612dec`）。旧テストで修正した期待値は承認済みのタブ文字と曜日色だけ。日付変更、タップ領域、購読数の検証は維持。
- **β2（125）**　Task 415〜418、420、423。分割中の表示を同一の音楽アプリに限定して復元（`8f2dc91`）。動きを減らす設定とタブ移動（`9b55a68`）、画像の確定条件と伸縮（`5ee7292`、`308c40f`）、版指定（`8830fc0`）。表示用の識別情報で誤って再生操作を有効にしない。
- **β3（126）**　Task 419、421〜422、424〜428、432、434。淡い色の抽出、初期オフ、再生ボタンとシーク経過部への適用（`9071636`、`6f5d4af`、`be746fa`）。通信表示を入口に、押した時点の曲と設定を照合し、ホームと分割の両方で開閉（`8c5c879`、`e608322`、`f8003d8`）。版指定（`7a5cfd8`）。設定の版は3のまま。新しい2項目は初期オフ、昼夜切替と画面全体の固定アクセントは追加していない。
- **撮影で見つけた問題**　メニューを開くと分割のアーティスト名や歌詞が一部見えたためTask 436で修正（`2d069d1`、関連69件成功）。アプリやセットの先頭行が残る問題はTask 438で修正（`bf2d68c`、関連38件成功）。下の行を動かさず、閉じれば元に戻る。製品側の22指示書で指定した90ファイルとGitの差分が一致。`.codex.conf` は不変。
- **全件検証**　Task 434の時点で5,760件成功。補正後の `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/438-quick-list-cover.md` は最初のRelease途中で終了コード143。残存プロセスなしを確認して再試行し、Debug・Releaseそれぞれ本体2,874件、中継9件、計5,766件成功。失敗・エラー・スキップ0件。XMLで旧テストの包含と両ビルドでの追加3件を確認。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。公開版v4.0.2と両APKの証明書・要求権限が一致し、版と整列も確認。詳細は[検証記録](performance/2026-12-14-v4-1-home-board.md)。
- **製品外の検証**　Task 410・429・431・437で `JourneyBoardCaptureTest` 最終4件成功。Task 430で試みた仮想端末の通知アクセス設定の操作は自動承認レビューが拒否。許可は変更せず、Task 433・435の別アプリで無音のデータから描画を比較した。署名済みAPKは使い捨てAVDで段階更新とv4.0.2からの直接更新を確認。テスト用コードは製品ブランチに含めない。
- **保存先**　元の作業場所 `/mnt/f/yluncher/build/verification/v4.1-ui/`。比較は `beta3-review.html` または `YLuncher-4.1.0-beta3-review.zip`、本体・中継・SHA-256は `beta3/apk/`。全件XMLは `final-*`、描画記録は `emulator-*-gfxinfo.txt`、`render-*.txt`、`qa/timing/`。検証専用ソースと指示書は `qa/test-materials.zip`。いずれもローカルのみ。
- **次の一手**　GT8Dは本体・中継ともv4.0.2（123）のまま。停車と出力先を確認してから実機で待機・音楽・歌詞の描画、セット5往復、操作感を確認する。正式版の資料更新、main取り込み・Push・GitHub Releaseは別途。

## Task 409　v4.0.2を公開し、配布ファイルと実機を照合（2026-12-14）

- `git merge --ff-only fix/v4-lyrics-target` でmainに取り込み、`git push --atomic origin refs/heads/main refs/tags/v4.0.2-release` が成功。`git ls-remote` とGitHub上のコミット情報で、公開時のmainとタグが `d570367ab6788d2fd4dc727a9352ea80bae7d939` を指すことを確認。公開後に追加するのはこの引き継ぎ文書のみ。タグは動かさない。
- `gh.exe release create v4.0.2-release --verify-tag --draft` で本体・パネル中継・SHA256SUMS.txtを添付。下書きの本文と対象コミット、配布3点の名前・サイズ・SHA-256を照合。`gh.exe release edit v4.0.2-release --draft=false --latest` で7時49分（JST）に公開。`gh.exe api repos/munder-sa/YLuncher/releases/latest` のRelease IDは480883716で、下書き・プレリリースともfalse。
- `gh.exe release download v4.0.2-release` で `build/verification/v4.0.2-public/` に再取得。`cmp` で3点すべて配布元と一致。`sha256sum -c SHA256SUMS.txt`、`apksigner verify --print-certs`、`zipalign -c 4`、`aapt dump badging` 成功。実機の両APKとも一致。公開ページと最新版への転送はHTTP 200、本文の固定リンク先の画像4点も一致した。
- 統合検証と実機の結果は次節。公開後のコード変更とテスト再実行はなし。確認結果は `build/verification/v4.0.2/verification.json`、一時画像と検証用worktreeは削除済み。既存の未追跡4ファイルは対象外。アプリが広告情報を出さない場合や音楽と動画を区別できない場合の制限は[画面ガイド](board.md#歌詞がジャケットに切り替わったら)にも記載した。

## Task 409　v4.0.2 正式版の準備と検証（2026-12-14）

- ユーザーが正式版化とmainへの取り込み、Push、GitHub Release公開を承認。`fix/v4-lyrics-target` の `39169bb` から、`codex-run tasks/409-release-402.md` で本体・パネル中継共通の `gradle.properties` を4.0.2（版123）に更新。allowと差分を照合し、アプリとテストは確認版 `0756ddc` と一致。広告、動画、ホームの挙動と再現条件はTask 401〜408を参照。
- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/409-release-402.md` の全テストとassembleDebugが初回で成功。本体2,793件・パネル中継9件をDebugとReleaseで検証し、延べ5,604件。失敗・エラー・スキップ0。テスト名はβ1と一致。v4.0.1と比べ各構成16件増、削除なし。XMLを `.codex-bak/v4-402/results-402.tar.gz` に保存。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` で配布用の両APKを作成。`unzip -tq`、`zipalign -c 4`、`apksigner verify --print-certs`、`aapt dump`、`sha256sum -c SHA256SUMS.txt` 成功。β1・v4.0.1と署名、権限、バージョン情報を除くマニフェストは同一。`build/releases/v4.0.2/` の本体02b99031…、中継9bbb3880…とSHA256SUMS.txtを配布対象とする。
- README、導入手順、ボードガイド、更新履歴、デモ等の8資料を更新。広告後の復帰と別曲のジャケット表示、未判定時の制約を案内。資料間のリンク、見出し、画像、HTML内スクリプト、APK名とハッシュを確認。画面例はv4.0.0のサンプルデータを使用。ログは `build/verification/v4.0.2/`。
- GT8Dの両APKを `adb install -r` で上書き。版123と両APKのSHA-256を照合し、`am start -W -n com.gt8d.launcher/.ui.home.HomeActivity` でホームに戻した。更新前後のプレイヤー部分529,944画素の差は0。`dumpsys package`、`dumpsys media_session`、設定ファイルのSHA-256、セット2、通知アクセス・ユーザー補助、音量、Apple Musicの一時停止位置1,783ms、SystemUI・launcher3のPIDを照合。確認区間の `logcat` でクラッシュ・ANRなし。 実機で追加の曲や動画を再生せず、広告・PV・2アプリ同時再生は自動テストで確認。端末の再起動は行っていない。次は承認済みの公開と再取得の確認。

## Task 401〜408　広告・動画・ホームの歌詞を修正し、v4.0.2-beta1を確認（2026-12-13）

- ユーザーがv4.0.1公開後に前回別件とした歌詞3項目を依頼。`f3550f1` から `fix/v4-lyrics-target` を作成。[判定条件と検証計画](superpowers/plans/2026-12-13-lyrics-selection.md)。Task 401〜407を `codex-run` で個別に委譲。変更範囲とallow、`.codex.conf`、`git diff --check` を照合。Task 403で分割動画の曲IDを確認する旧テストとの衝突に気づき、変更前に停止。Task 405で通常側の発行時に取得可否を判定し、分割の表示用データと既存テストをすべて維持した。
- `abeea1c`（Task 401〜405・407）。広告フラグ1、Apple Musicの種別2と既知の動画アプリを除外。通常の歌詞キーを経由するApple接続復元・Apple・AMLL・LRCLIBにも反映。分割は有効な操作キーのある音楽だけを優先。ホームと別曲のときはホームにジャケットを残し、実際に取得していない曲の待ち表示を出さない。分割の解除、広告終了、同じ曲への復帰で歌詞オンを引き継ぐ。広告の通知がない場合や未判定の動画の完全な判別はできない。VLC等の未判定プレイヤーは通常の歌詞を維持。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` と各指示書の `--tests` で検証。修正前はTask 401で59件中8件、402で14件中2件、407で1件中1件が失敗。修正後はメディア130件、表示106件、単独再生の広告復帰1件がすべて成功。架空のメタデータとテスト用の取得先で、広告・PVから開始した場合の取得と接続復元が0回であることを確認。2つのテストファイルは追加のみ。
- `0756ddc`（Task 406・408）。`env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/408-lyrics-beta1-integration.md` の初回は本体Release 2,793件中、変更外の `AppleLyricsOkHttpTransportTest.cancellationOnReturnDispatchWinsOverCompletedResponse` だけが復帰通知の5秒待ちで失敗。Task 324・328にも同じ記録がある。原因は未確定。テスト・タイムアウト・実装を変更せず、Task 408の `:app:testReleaseUnitTest` で対象4クラス83件を別途実行してすべて成功。その後に他ビルドと分けた全体検証で本体2,793件、中継9件をDebug・Releaseで実行し、計5,604件すべて成功、エラー・スキップ0。v4.0.1から各16件増、既存テストの欠落なし。assembleDebugも成功。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` は同一差分の別worktreeで成功。`build/releases/v4.0.2-beta1/` に本体016c827c…、中継72e5fe00…とSHA256SUMS.txt。`unzip -tq`、`zipalign -c 4`、`apksigner verify --print-certs`、`aapt dump`、`sha256sum -c SHA256SUMS.txt` で両APKの版と整合性を確認。署名と権限はv4.0.1と一致、マニフェストの変更は版だけ。初回と最終のXMLは `.codex-bak/lyrics-402/`、各コマンドと結果は `build/verification/lyrics-402/final-results.json`。
- GT8Dは両APKを `adb install -r` で更新。端末上の両方の版とSHA-256、`dumpsys package`、`dumpsys media_session`、設定ファイルのSHA-256、音量、通知アクセス・ユーザー補助、SystemUI・launcher3のPIDを更新前後で照合。選択済みのセット2（マップ＋パネル）では待機ボードを確認。`am start -W -n com.gt8d.launcher/.ui.home.HomeActivity` でホームに戻り、歌詞と一時停止位置1,783msを維持。`screencap -p` によるホームのプレイヤー右側529,944画素の比較では、更新直後・セット2往復後ともに更新前との差が0画素。確認区間の `logcat` にクラッシュやANRなし。広告・PV・2アプリ同時再生は自動テストで確認。実機の追加選曲・再生や端末再起動は行っていない。一時画像と検証用worktreeは削除済み。次は普段の使い方での確認。今回のβ版はローカルのみ。

## Task 400　v4.0.1を公開し、配布ファイルと実機を照合（2026-12-13）

- `git merge --ff-only fix/v4-board-playback` で取り込み、`git push --atomic origin refs/heads/main refs/tags/v4.0.1-release` が成功。`git ls-remote` とGitHubのコミット情報でリリース時のmainとタグが `7613055ab91fa29acc89c0e42d244af331530328` を指すことを確認。以後の公開記録は資料のみでタグは変更しない。
- `gh.exe release create v4.0.1-release --verify-tag --draft` で3点を添付。タグ・対象コミット・本文・名前・サイズ・SHA-256を照合し、`gh.exe release edit v4.0.1-release --draft=false --latest` で23時13分（JST）に正式公開。`gh.exe api repos/munder-sa/YLuncher/releases/latest` のRelease IDは480482692、下書き・プレリリースともfalse。公開HTML、最新URLの転送先、本文の固定リンクと案内画像4点の公開内容を確認。
- `gh.exe release download v4.0.1-release` で `build/verification/v4.0.1-public/` に再取得。`cmp` で3点すべてが配布元と一致。`sha256sum -c SHA256SUMS.txt`、`apksigner verify --print-certs`、`zipalign -c 4`、`aapt dump badging` 成功。GT8D上の本体24bbe9b0…、中継506a100a…も一致。テスト、APK、実機、資料、公開結果を `build/verification/v4.0.1/verification.json` に記録。検証用の一時worktreeと一時プロファイルを削除。未追跡の既存4ファイルは対象外。
- 公開用の全テスト5,572件（失敗・エラー・スキップ0）の詳細は次節。公開後はコード差分なし、再実行0件。実際の曲送りはβ1で許可された1回だけ実施。β2・正式版では音を出さず、連続送りと同時再生の競合は自動テストで検証。曲を区別できないときは時間だけで操作を許可しない。以降は普段の操作感の確認。

## Task 400　v4.0.1 正式版の検証とGT8Dへの導入（2026-12-13）

- ユーザーがβ2の作業完了後のPushとリリースを依頼。Task 372〜399の追加検証までを対象とした。公開版からの修正は `19d0a86`、`cc64fae`、`2997a81`、`6054978`。β2は `6a90263`、実機検証の記録は `14c1599`。
- `codex-run tasks/400-release-401.md` が終了0、逸脱なし。共通版の2行のみ変更、両モジュールで4.0.1、版121。`git diff --exit-code 6a90263 -- app panelhost .codex.conf` 成功。試験・配布ビルド・取り込みで `git diff --binary 0c8fb84 -- app panelhost gradle.properties .codex.conf | sha256sum` が一致。
- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/400-release-401.md` 成功。Debug・Releaseとも本体2,777件、中継9件、延べ5,572件。失敗・エラー・スキップ0。クラスとテスト名は両構成とβ2で一致し、v4.0.0から各構成75件追加、削除なし。テスト時のLog.isLoggableの警告も旧版と同数。両Debug APKを `unzip -tq` で確認。XML 374ファイルと委譲記録は `.codex-bak/v4-401/`。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。`build/releases/v4.0.1/` に両APKとSHA256SUMS.txt。`zipalign -c 4`、`apksigner verify --print-certs`、`aapt dump badging`、`aapt dump permissions`、`aapt dump xmltree`、`sha256sum -c SHA256SUMS.txt` が成功。公開済みv4.0.0と同じ署名鍵（Android Debug）でReleaseビルド、デバッグ無効。権限と版以外のマニフェストに変更なし。検証ログは `build/verification/v4.0.1/`。
- GT8Dへ本体、中継の順で `adb install -r`。端末内の両APKを `dumpsys package` とSHA-256で照合。セット2の左に地図、右に日付と天気、下段に横長の降雨グラフ。ホームに戻し、設定ハッシュ・選択セット・通知関連の許可・ユーザー補助・SystemUIとlauncher3のPIDが一致。一時停止位置1,783msを維持。導入後の対象ログでクラッシュ・ANRなし。一時画像を削除。追加の曲送り・再生・音量変更・再起動は行っていない。
- README・画面ガイド・導入手順・資料一覧・更新履歴とデモのリンクを更新。画面例の出典はv4.0.0のまま。`python3 build/verification/v4.0.1/check_docs.py` に資料8件を指定し、内部参照183件、PNG 10枚、WebP 20点と配布3点、スクリプトを確認、失敗0。Chromeの最初の計測ではスクロールバーを含む枠と実寸が異なり80件失敗。変更前のv4.0.0の保存済みデモでも同じ80件。検査内容はそのまま `--headless --hide-scrollbars --dump-dom` で実寸320〜1,920pxの12幅に合わせ、6,696項目の失敗0。幅320px未満は対象外。
- 曲を識別できない場合の保留、連続送りなど実機未確認の場面、別件の広告・動画・ホームの歌詞については直下のβ2記録を参照。次はmain・タグのPushと公開物の照合。

## Task 390〜399　曲送りが重なる場合と設定からの復帰をβ2で確認（2026-12-13）

- `fix/v4-board-playback`、β1の `ab81dfa` が起点。ユーザー承認の追加5項目。Task 390・393・395・397・399（`cc64fae`）ではキューの変更を数え、区別できた曲情報と照合する。間の曲でシークとお気に入りを有効にしない。同一セッション再登録時の読み直しで曲の先着情報を失わない。「前へ」で同じ曲の頭に戻ったときは既知のキュー・IDと曲の再通知、再生または一時停止の位置0を確認して復帰。同名でIDがなくても前後とも歌手が判明し別人なら区別する。途中で歌手が空欄でも以前の名前は比較だけに使う。
- Task 391・394（`2997a81`）。設定中は監視を停止し、同じ分割の間だけアクティビティが復元判定を保持する。シークは横移動が操作のしきい値を超えたときだけ判定。縦移動のみでは二本指操作を抑えない。Task 392（`6054978`）。`LyricsSource.selected` で取得元アプリ・検索条件を含む `LyricsKey` だけを流す。ユーザーが歌詞キーに関する比較の更新を承認。取得回数、切替、キャンセル、古い結果の拒否を維持。Task 396・398（`6a90263`）で版120と検証範囲を確定。
- Task 398を除く9件は `codex-run` で委譲し、各allowと照合。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` に各 `--tests` を指定。β1に対して曲送り71件中7件、設定・縦移動45件中3件が失敗。修正後は各71件・88件、歌詞84件が成功。追加の境界条件で76件中2件、77件中1件の失敗を再現後に修正。全コマンドと結果は `build/verification/board-401-beta2/final-results.json`、概要は同じ場所の `verification-ja.md`。
- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/398-board-beta2-integration.md` による全テストとassembleDebugが成功。本体2,777件、中継9件をDebug・Releaseで実行し、延べ5,572件、失敗・エラー・スキップ0。β1の結果と照合し各構成28件追加、削除0。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。試験・ビルド・取り込み後で対象20ファイルの差分ハッシュ一致。委譲ログとXMLは `.codex-bak/board-401-beta2/`。取込後の照合を終え一時worktreeを削除。
- 本体・中継ともβ1から `adb install -r`。GT8Dで `dumpsys package` とSHA-256を `build/releases/v4.0.1-beta2/` に照合。セット5は音楽が再生される可能性があり自動承認審査が拒否。ホームの共通シークバーを縦に動かし、一時停止位置1,783msの維持を確認。セット2の地図と分割して設定・アプリタブの往復後も待機ボードに不要な再生ボタンなし。ホームへ戻し、設定ハッシュ、選択セット、権限、SystemUIとlauncher3のPIDが一致。導入後に対象のクラッシュ・ANRの記録なし。一時画像は削除。再起動、追加の再生、曲送り、音量変更なし。連続送り、複数セッション、縦移動から二本指の切替は自動テストで確認。
- 同一名で区別できない場合や途中の曲情報が省略された場合、誤操作防止のため時間だけでは解除しない。広告・動画やホームと分割の歌詞取得先の既存課題は別件。ユーザーがこの修正のPushと正式リリースを依頼。次はTask 400。

## Task 387〜389　v4.0.1-beta1をGT8Dで検証（2026-12-13）

- Task 387、`fix/v4-board-playback` の `ab81dfa`。本体と中継を共通の版119に更新。両方ともTask 386の全5,516件成功時から本体とテストに差分なし。共通の版2行だけの変更なのでテストの再実行は0件。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。署名、権限差分なし、版、zipalign、SHA-256を確認。APKは `build/releases/v4.0.1-beta1/`、ビルド記録は `build/verification/board-401-beta1/`。
- GT8Dに両APKを `adb install -r` で上書きし、端末のSHA-256を照合。セット2の左にApple Music、右にボード。ユーザーが接続先の音量とライブラリからの選曲・1曲送り・一時停止を承認。拡大歌詞の「次へ」を1回のみ押して `input keyevent KEYCODE_MEDIA_PAUSE`。曲名と歌詞が切り替わり、拡大状態のまま次曲1,783msで一時停止。設定とアプリタブを往復し同じ曲で停止継続。設定から戻ると通常サイズに戻る。設定・選択セット2・通知関連の権限とユーザー補助、SystemUI・launcher3のPIDを照合し、最初と同じホームに復帰。導入後の対象ログ内にクラッシュ・ANRなし。音量変更・再起動なし。
- Task 388の単独JARは範囲外・移動量不足の4例を入力前に拒否。Android 15の `sendPointerSync` が自己ウィンドウ限定のため、右パネルへの送信は初回のdownで失敗し、設定は変更されなかった。JARを削除。Task 389で権限・Activityなしの一時テスト専用APKに切り替え、標準の `am instrument -w` と `UiAutomation` で右パネルに限定。範囲外の1例は入力前に拒否。保存をまたぐ二本指（左右各1回）で上段の交換と復元の両方が成功し、設定ファイルのSHA-256が元に戻った。シーク中に指を追加する左右各1回で、再生位置が2.6秒→105.8秒→6.6秒へ変化。4回ともセット2を維持。ソースと委譲ログは `.codex-bak/board-401-beta1/` 内のみ。
- 追加の5項目はユーザー承認によりTask 390以降のβ2で扱う。同名で区別できない曲は誤操作防止を優先し、時間だけで解除しない。広告・動画とホームの歌詞取得に関する既存課題は別件。連続の曲送りと複数セッションの競合は自動テストで扱い、実機で音を出す試験を繰り返さない。正式化、main取り込み、Push、リリースは未実施。

## Task 372〜386　曲送りと分割ボードの9件を再現し、別ブランチで修正（2026-12-13）

- 2026-12-13、ユーザーの指摘9件を検証し、再現できたものを別ブランチで修正する依頼。歌詞オンのときは分割ボードに表示中の音楽を優先する指定。main の `0c8fb84` から `fix/v4-board-playback` を作成し、`git diff --exit-code v4.0.0-release 0c8fb84 -- app panelhost gradle.properties` で公開版と同じ本体・中継・版を確認。修正前の検証では、別の作業場所に回帰テストだけを追加した。実装コミット `19d0a86`。
- **歌詞（指摘1・2）**。Task 373・375・380・384・385。取得時のパッケージと歌詞リクエストを結果に添えて通知する。連続する同じ結果、曲を戻した場合、前曲の取得完了が遅れる場合を区別する。歌詞取得とApple Music復元は表示中の分割ボードの音楽を優先し、非表示・編集・歌詞オフ等で解除。通常の再生先や操作先は変更しない。架空の2曲をキャッシュして検証。修正前は「なし」と同じ同期歌詞の両方で1曲目だけ成功し、2曲目で待ち続けた。Apple MusicとSpotifyの同時再生でも通常側のApple Musicが選ばれたまま、ボードのSpotifyの歌詞が出なかった。
- **再生と操作（指摘3〜5）**。Task 372・376・381・382。一時停止中の同じ曲で、未設定だったアルバム・アーティスト・長さが埋まっても表示を継続。補完後は古い操作キーを失効させる。バッファリング・接続中・広告は保留に入った時点で補間を止める。修正前は13秒から17.5秒まで進行した。キューの変更やスキップの通知が曲より先のときはシーク・お気に入りを拒否。同じセッションの再登録でも曲情報待ちを維持し、別の登録に古い操作を送らない。
- **タブと天気（指摘6・9）**。Task 375・378・379・383。タブ復帰時は同じ登録・曲・キューと相手を照合。正当な一時停止と情報補完は維持し、失効済みの別セッションは再生開始まで復元しない。非表示中に操作や購読を残さない。分割ボードの拡大で隠れた天気は購読と取得ループを終了。曲送りで拡大を維持している間も停止し、縮小で復帰。ホーム左側は従来どおり。
- **二本指操作（指摘7・8）**。Task 374・377。シークをドラッグしたとき、または編集の保存中に触れたときは、最後の指が離れるまでそのスワイプによるセット切替を抑止。保存の成功・失敗・キャンセル、指を離す順番と次のスワイプを確認。
- Task 372〜385はそれぞれの指示書を `codex-run` に渡して委譲。Task 372は出力パイプ切断で終了143。Task 376で同じ5ファイルを引き継ぎ仕上げた。ほかは終了0、各allowと照合。Task 377でComposeのAPI利用箇所だけにOptInを指定。Task 380でテスト間の歌詞更新停止を調査し、Task 384でRobolectricの終了時に保留通知を処理、Task 385で診断を撤去。既存の検証内容を維持し47件追加。委譲ログは `.codex-bak/board-401/`。
- 絞り込みは `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` と各 `--tests`。修正前の再生6件・二本指5件で全件再現。初回のタブ・天気・歌詞6件は5件失敗、同一曲の正当な一時停止は成功。終了処理をそろえた歌詞・天気4件も修正前に全件失敗。再登録3件は対策追加前の同一セッション2件で失敗し別セッションは成功。修正後の関連テストは再生81件、二本指41件、再登録を含む49件、統合時147件がそれぞれ失敗0（範囲に重複あり）。各実行の引数・件数・途中の失敗は `build/verification/board-401/focused-results.json` と同階層のXML。
- Task 386 の `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/386-board-fixes-integration.md` で、許可範囲内の本体14ファイル・テスト10ファイルと全テスト、assembleDebugを確認。本体はDebug・Release各2,749件、中継は各9件、延べ5,516件が成功し、失敗・エラー・スキップ0。公開版のXML（`.codex-bak/v4-release-tests/results-400.tar.gz`）とクラス名・テスト名を照合し、削除0、追加は各構成47件、DebugとReleaseの全件一致。`unzip -tq` で両デバッグAPKの整合性を確認。`git diff --cached --check` 成功。検証した作業場所とコミット対象の本体・中継・共通版・検証設定を `git ls-files --stage` と `sha256sum` で照合。XMLは `.codex-bak/board-401/results.tar.gz`、集計・コマンドの結果は `build/verification/board-401/`。
- **未確認と次の一手**。既知のキュー変更・スキップ通知がなく、曲を識別できる情報も変わらない状態は検出できない。切替を検出してもタイトルと識別子が同じままなら、時間で推測して操作を解禁しない。機種・アプリ固有の通知順と二本指の操作感はGT8Dでは未確認。直近の実機確認はTask 369の本体・中継とも4.0.0（118）。この作業では端末操作・版変更・main取り込み・Push・公開はしていない。実機確認へ進む場合は両方の版をそろえた次のβ版を用意する。

## Task 371　車に乗ってから次の曲を聴くまでを体験できる資料に更新（2026-12-13）

- ユーザーの希望に合わせ、純正ナビと併用する帰り道を軸に、待機中の雨量予報、再生、拡大、歌詞、曲送りをつないだ。READMEとGitHub Releaseは20秒の5場面で、狭い画面ではボードだけを大きく表示し、動きを減らす設定では静止画を表示。紹介ページは音を出さず手動で進める。鉛筆から現在の場面に合う編集例を開ける。時刻や再生位置は固定で、風景、2曲の情報、歌詞、天気は紹介用。ユーザーの画面や音源は使っていない。
- 正式タグの一時worktreeで `codex-run tasks/371-docs-v4-screens.md` に撮影を委譲。allowと差分を照合し、追加した一時テスト1ファイルだけで既存ソースの変更なし。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.JourneyBoardCaptureTest'` は1件成功、失敗・スキップ0件。歌詞を開き、「次へ」で曲を替えても拡大歌詞が続くことを検証し、ホームを含む14画面を目視した。指示書・allow・テスト・元画像・XMLはローカルの `build/verification/docs-experience-instructions/`、委譲ログは `.codex-bak/v4-docs-371/`。一時worktreeは削除済み。
- `python3 build/reports/docs-experience/check_docs.py` に資料13件を指定し、内部参照214件（見出し等86件を含む）、PNG 10枚、WebP 20点、スクリプトと配布名・ハッシュを検証。透過レイヤーを含む歌詞4枚の形式を検査に追加し、失敗0件。外部通信を無効にしたChromeの `--headless --dump-dom` で320〜1920pxの12幅、紹介ページと編集デモは6,696項目、ローカル用ZIPの展開後も6,696項目、いずれも失敗0件。検査用HTML、`verification.json`、`YLuncher-4.0.0-guide.zip` はローカルの `build/reports/docs-experience/` に保存。
- `git diff --cached --check` と `git push origin refs/heads/main` 成功。資料コミット `4404279` の43ファイルをGitHubのGitオブジェクトと照合し、公開mainのZIPはアイコンを含む44件が一致。GitHub描画後の4文書の見出し参照98件と画像参照20件、リリースの参照14件を確認。公開画像4点は `curl` と `cmp` で一致し、PC幅・スマホ幅の通常と動き低減の4通りで選択画像を確認。`gh.exe release edit v4.0.0-release --notes-file build/releases/v4.0.0/RELEASE_NOTES.md` で本文のみ更新。`gh.exe release view`、最新リリースAPIと公開HTMLで本文、正式公開の状態、添付3点のサイズとSHA-256を確認。
- GT8Dの本体・中継はTask 369で導入した4.0.0（118）を維持。今回の変更は資料のみで、実機操作、全テスト、APKの再ビルド、タグ変更、Pagesの新設は行っていない。

## Task 370　v4.0.0のREADMEと付随資料を更新（2026-12-13）

- READMEに旧パネルの画像、紹介ページにv2.3.2、操作デモにβ2の時別気温が残っていた。公開済みのv4.0.0に合わせ、[ボードの画面ガイド](board.md)と[資料一覧](README.md)を追加。ホーム、待機、音楽、動画、編集など10画面をサンプルデータで描画した。過去の仕様・検証記録は当時の内容を維持した。
- 画面出力はリリース時点の一時worktreeで `codex-run tasks/370-docs-v4-screens.md` に委譲。初回は書き込み前に終了し、同じ指示で再実行。allowと照合し、新規の一時テスト1ファイルだけで既存実装・テストへの差分なし。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.DocsBoardCaptureTest'` は9件成功、失敗・スキップ0件。10枚を目視し、原本と照合した。一時worktreeは削除済み。指示書、allow、クラス、XMLはローカルの `build/verification/docs-v4-instructions/`、委譲ログは `.codex-bak/v4-docs-370/` に保存。
- Chromeの `--headless --dump-dom` と画面キャプチャで幅320〜1920pxの12種類、紹介ページ・操作デモ584項目、ローカル用ZIP展開後586項目を確認し失敗0件。`python3 build/reports/docs-v4/check_docs.py` に更新資料13件を指定し、内部参照190件（見出し等66件を含む）、PNG、配布名・ハッシュ、JavaScriptの検査で失敗0件。検証用HTML、画面、`verification.json`、`YLuncher-4.0.0-guide.zip` はローカルの `build/reports/docs-v4/` にある。
- `git diff --cached --check`、`git push origin refs/heads/main` 成功。資料コミット `3992066` の23ファイルをGitHub上のGitオブジェクトと照合。主要4ページのGitHub描画結果で見出しリンク79件・画像参照16件を照合。`gh.exe release edit v4.0.0-release --notes-file build/releases/v4.0.0/RELEASE_NOTES.md` で画面例とガイドを追記し、`gh.exe release view` と最新リリースAPIで本文・添付3点のSHA-256・正式公開状態を再確認。掲載したPNG3枚は公開URLから取得して `cmp` で一致した。
- GT8DはTask 369の4.0.0（118）を維持。資料のみの更新で実機操作、全テストの再実行、再ビルド、タグ変更は行っていない。紹介ページとデモはローカルのChromeで確認した。GitHub Pagesの新設や外部サイトへの配信は行っていない。

## Task 369　v4.0.0の公開・配布物の照合（2026-12-13）

- `git merge --ff-only feat/v4-panel-redesign` でmainに取り込み、`git push --atomic origin refs/heads/main refs/tags/v4.0.0-release` 成功。`git ls-remote` で公開時のmainとタグがともに `c90d904` を指すことを確認。以後の公開記録は文書だけの追加コミットで、タグは固定。
- Windows版 `gh.exe release create v4.0.0-release --verify-tag --draft` で下書きを作成。本文と添付3点を照合後、`gh.exe release edit v4.0.0-release --draft=false --latest` で16:15 JSTに正式公開。`gh.exe release view` と `gh.exe api repos/munder-sa/YLuncher/releases/latest` により公開版のタグ・本文・SHA-256を確認。Release ID 480177248。下書き・プレリリースともfalse。
- `gh.exe release download v4.0.0-release` で `build/verification/v4.0.0-public/` に再取得。`sha256sum -c SHA256SUMS.txt`、`apksigner verify --print-certs`、配布元との `cmp` がすべて成功。両APKのハッシュはGT8D上のものと一致。Task 369の一時worktreeは照合とログ保存後に削除済み。全テストの内訳、GT8Dの状態、未検証の場面は次節に記録。

## Task 369　4.0.0 正式版の検証とGT8Dへの導入（2026-12-13）

- ユーザーがβ11を確認し、v4のPushとリリースを依頼。[正式版の範囲](superpowers/plans/2026-12-12-v4-panel-redesign.md)を記録。v3からの更新と新規導入では従来表示を維持し、設定 →「パネルとホーム」→「新しいパネル」から切り替える。v4βの選択は引き継ぐ。README、導入手順、変更履歴を更新。ローカルの未追跡ファイル4件は公開対象外。
- 起点 `5214029`。一時worktreeで `codex-run tasks/369-release-400.md` が終了0。共通版を117から118、4.0.0-beta11から4.0.0に変更。allowと差分を照合。`git diff --exit-code ffd5d01 -- app panelhost` でβ11と同じコードを確認。委譲ログは `.codex-bak/v4-369/`。
- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/369-release-400.md` で全テストとassembleDebugが成功。本体2,702件と中継9件をDebugとReleaseで実行し、延べ5,422件、失敗・エラー・スキップ0。両構成のテスト名が一致。XML 368ファイルは `.codex-bak/v4-release-tests/results-400.tar.gz`。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。配布物は `build/releases/v4.0.0/`。両APKで `apksigner verify --print-certs`、`aapt dump badging`、`aapt dump permissions`、`zipalign -c 4`、`sha256sum -c SHA256SUMS.txt` を確認。既存の署名設定を維持し、公開済みのv3.1.3と同じデバッグ鍵を使用。両APKはRelease構成でデバッグ無効。署名・要求権限はv3.1.3と同じ。
- GT8Dに配布用APKを `adb install -r` で本体、中継の順に上書き。`dumpsys package` と `sha256sum` で版118、4.0.0、本体8b301279…、中継53655e17…を照合。設定ファイル、通知アクセス・ユーザー補助の登録、SystemUIとlauncher3のPIDは更新前後で一致。セット2の待機時2段と横長の降雨を確認。ドックで左をApple Musicに戻し、アプリタブからボードに戻って一時停止情報を再表示。左は元のPV全画面、再生位置は20.301秒のまま。右はプレイヤー上段、ウィジェット下段、縦横12pxでβ11に一致。一時画像は削除。正式版での再起動、全アプリ・全分割比の実機再試験は未実施。

## 4.0.0-beta11　分割ボードの動画を上段に配置（2026-12-13）

- 起点 `74ddf72`、実装 `ffd5d01`。[仕様](superpowers/plans/2026-12-12-v4-panel-redesign.md)。動画だけウィジェットが上で、再生カードの上に大きな余白が残っていた。上に時計・鉛筆・タイトル・動画操作、下にウィジェットを1段配置。通常音楽と高さの計算・角丸・内側の余白・縦横8dpの間隔を共用。動画の横長カレンダーは月表示を維持する。動画では拡大・歌詞・ジャケットを出さず、操作は項目と動画区分が替わると作り直す。待機時の2段とホーム表示を維持。
- `codex-run tasks/366-video-player-first.md` と `codex-run tasks/367-video-spacing-tests.md` は終了0。ユーザーが既存2件の旧動画配置に限り検証の更新を承認。3件追加。Task 368で実装・版・テストの4ファイルと各allow、報告を照合。`git diff --cached --check` とコミット・各作業場所の `cmp` 成功。ログは `.codex-bak/v4-366/`、`.codex-bak/v4-367/`。一時worktreeは片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' :app:assembleRelease :panelhost:assembleRelease` で11クラス127件成功。失敗・エラー・スキップ0。通常音楽との座標一致、シーク・お気に入り・左右の操作有無、再生と一時停止、横長月表示、320×200dpで左ドック・文字1.3倍のスクロールを確認。XMLは `.codex-bak/v4-beta11-tests/01-board.tar.gz`。両APKのビルド・版・署名検証成功。全テストは正式化前に行う。
- GT8Dで `adb install -r` により両APKを更新し、`dumpsys package` と `sha256sum` で版・APK一致を確認。セット2を開き、ドックから左をApple Musicに復帰。一時停止中のため右は待機表示で、アプリタブからボードに戻すと動画情報が表示された。左は同じPVの全画面に戻し、`dumpsys media_session` で更新前後とも20.301秒の一時停止を確認。設定ファイルのSHA-256、SystemUI・launcher3のPIDは更新前後で一致。再起動・push・公開なし。
- `adb exec-out screencap -p` の右パネルを実測。再生カード幅580px、下段各284px、上下の間隔は51pxから12pxへ変わり横と一致。上段高556px、下段高249px。時計と鉛筆も同じ位置。比較はローカルの `build/reports/v4-panel-beta11/index.html`。全画面の一時画像は削除。実機はApple MusicのPV一時停止のみ。動画再生中の操作感、他の動画アプリの実機表示は未確認。

## 4.0.0-beta10　曲送りでもミニプレーヤーの表示を維持（2026-12-13）

- 起点 `bf50be5`、実装 `4191bea`。[仕様](superpowers/plans/2026-12-12-v4-panel-redesign.md)。拡大状態が曲の識別子で初期化されていた。同じ音楽アプリの再生が続く間は表示の選択を引き継ぎ、曲ごとにシーク・操作・歌詞を照合。歌詞オンで照合待ちの間は歌詞欄を維持し、歌詞のない曲でも設定を変えない。Androidの次・前・キュー移動通知は同じ音楽セッションなら既存の最大500msの保留を使い、その間の操作を無効化。動画、別アプリ、待機、手動縮小・戻るでは拡大を解除。
- `codex-run tasks/362-keep-player-mode.md`、`codex-run tasks/363-player-mode-tests.md`、`codex-run tasks/364-hold-music-skip.md` は終了0。拡大解除を固定した既存3件に限りユーザーが新仕様の検証に更新することを承認。テスト8件追加。Task 365で担当範囲、統合7ファイルと報告を照合。`cmp`、`git diff --cached --check` 成功。ログは `.codex-bak/v4-362/`、363、364。一時worktreeは片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' --tests 'com.gt8d.launcher.media.BoardPlayback*' --tests 'com.gt8d.launcher.media.MediaWatcherTest' :app:assembleRelease :panelhost:assembleRelease` で関連165件成功。失敗、エラー、スキップ0。両APKビルド・署名検証成功。同スクリプト・同オプションでβ9の本体に新テストだけを組み合わせ、`:app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest.expansionSurvivesItemChangeAndEndsOnRetapBackAndVideo' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest.expandedLyricsShowLoadingDuringSameTitleTrackMatchAndRespectReturnToArtwork' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest.expansionSurvivesSameTitleItemChangeButGesturesRequireOriginalSendKey' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest.bufferingCancelsDragAndKeepsExpansionOnSameOrDifferentSongRecovery'` で旧挙動による失敗4件を確認。β10で同じ4件が成功したことをXMLで照合。XMLは `.codex-bak/v4-beta10-tests/`。全テストは正式化前に行う。
- GT8Dに `adb install -r` で両APKを更新。版とSHA-256を照合。セット2を開き左をApple Musicに戻し、右のボードを拡大。元の再生待ちは1曲のみで「次へ」非対応。ユーザーが接続先の音量と選曲・1曲送り・一時停止を承認。ライブラリ内の複数曲アルバムを再生し、右の拡大歌詞表示で「次へ」を1回押して `input keyevent KEYCODE_MEDIA_PAUSE`。曲名・歌詞が切り替わり、拡大歌詞のまま。次曲の約1.8秒で一時停止を確認。設定ファイルのSHA-256、SystemUI・launcher3のPIDは更新前後で一致。実機確認用の一時画像は削除。曲戻し、自動送り、欠損や他アプリ・動画への移行は自動テストで確認。再起動・push・公開なし。

## 4.0.0-beta9　単独天気の気温と湿度（2026-12-13）

- 起点 `d58fe73`、実装 `59d8814`。[仕様](superpowers/plans/2026-12-13-v4-board-widgets.md)。ユーザーが単独天気の旧表示と配置に限り検証の更新を承認。現在の天気と気温、水滴と湿度を再生中も2行で表示。天気名・項目名は読み上げに残し、降雨情報の重複を解消。「天気＋降雨」が見えている間だけ単独天気の出典を省く。ホーム・降雨・設定・取得経路に変更なし。
- `codex-run tasks/357-weather-readings.md`、`codex-run tasks/358-weather-tile-tests.md`、`codex-run tasks/359-weather-board-tests.md` の結果をTask 360で統合。初回の文字切れ検証を受け `codex-run tasks/361-weather-text-width.md` で数値のTextの幅を実測に合わせた。4件とも終了0。各allow・統合7ファイル・差分と報告を照合。`cmp`、`git diff --cached --check` 成功。ログは `.codex-bak/v4-357/`、358、359、361。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' :app:assembleRelease :panelhost:assembleRelease` は初回119件中14件が数値のはみ出し判定で失敗。Task 361後は同じ119件すべて成功。エラー・スキップ0。XMLは `.codex-bak/v4-beta9-tests/`。両APKビルド・署名検証成功。全テストは正式化前に行う。
- GT8Dは作業開始時にセット2の下段が横長の「降雨」に変更済み。`adb install -r` で両APKを更新し、版・SHA-256を照合。ホームからセット2に戻し、上段右に雲と10℃、水滴と66%、下段にだけ「雨の予報なし」を確認。設定ファイルのSHA-256とSystemUI・launcher3のPIDは更新前後で一致。右パネルの比較はローカルの `build/reports/v4-panel-beta9/index.html`。再生中・文字拡大・読み上げ用の説明は自動テストで確認。実機での読み上げや再生操作、再起動、push・公開は行っていない。

## 4.0.0-beta8　上段2枠と下段横長（2026-12-13）

- 起点 `8aaad92`、実装 `7771fa2`。[仕様](superpowers/plans/2026-12-13-v4-board-widgets.md)。下段だけを横長で使いたいという要望に対応。待機の鉛筆から「下段横長」で下段を選択。下段左右の配置と横長の内容を別々に保存する。再生中は上段のみを編集し、下段の両形式を保持する。従来の1段横長も維持。
- `codex-run tasks/353-lower-wide-config.md`、`codex-run tasks/354-lower-wide-editor.md`、`codex-run tasks/355-lower-wide-widgets.md` の3件が終了0。Task 356で統合し、担当ごとのallowと統合8ファイルを照合。`cmp`、`git diff --cached --check` 成功。ログは `.codex-bak/v4-353/`、354、355。作業用worktreeを片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.config.*' :panelhost:assembleRelease` で設定106件、同じスクリプトとオプションで `:app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' :app:assembleRelease :panelhost:assembleRelease` を実行しボード116件成功。両APKビルド成功。失敗、エラー、スキップ0。既存テスト変更なし。XMLは `.codex-bak/v4-beta8-tests/`。全テストは正式化前に行う。
- GT8Dに `adb install -r` で両APKを上書きし、版とSHA-256を照合。セット2の右パネルで「下段横長」→「天気＋降雨」→「完了」。上段と時計の位置は変わらず下段全幅に表示。設定ファイルから追加2項目だけを除いた読取結果が更新前のハッシュと一致。SystemUIとlauncher3のPIDも同じ。右パネルの比較はローカルの `build/reports/v4-panel-beta8/index.html`。音楽・動画での横長下段のスライド、復帰と文字拡大は自動テストで確認し、実機では待機と編集を確認。再起動・push・公開なし。

## 4.0.0-beta7　時計の位置と待機中の下段（2026-12-13）

- 起点 `c0307b3`、実装 `238af97`。[仕様](superpowers/plans/2026-12-13-v4-board-widgets.md)。時計の位置が再生情報の有無で動くため、音楽の左16dp・上8dpに統一。時計行の位置と余白だけ旧検証の更新をユーザーが明示承認。再生情報がないときに2枠の下段を設定できる。両方空なら元の1段を維持。横長や再生情報ありでは下段を隠し、そこだけで必要な天気取得も停止。待機2段から再生情報ありに変わる場合のみ下段を約140msで下へ動かす。
- `codex-run tasks/348-lower-layout.md`、349-lower-editor、350-stable-clock-gridを分けて実施。351-beta7-integrationで取りまとめ、352-lower-slideで下段の動きとテストを追加。全委譲で終了0。各担当の差分とallow、統合版12ファイルと351のallowを照合。取り込み時の `cmp` と `git diff --cached --check` が成功。ログは `.codex-bak/v4-348/`、349、350、352。一時worktreeを片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` を範囲別に実行。348の `--tests 'com.gt8d.launcher.config.*'` 101件、351の `--tests 'com.gt8d.launcher.ui.panel.*'` 311件、352後の `--tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*'` 108件。重複を除く415件で失敗・エラー・スキップ0。XMLは `.codex-bak/v4-beta7-tests/`。351・352とも `:app:assembleRelease :panelhost:assembleRelease` 成功。全テストは正式化前に実施。
- GT8Dに `adb install -r` で両APK導入。版とSHA-256が一致。セット1で下段左に天気を設定し「＋追加」から下段右に雨を設定。1段、2段、Apple Musicの一時停止情報ありで時計の文字左上が同じ(1206,53)px、鉛筆も一致。タブを開き直して再生情報を表示し、YouTubeへ切替で下段復帰。最後は検証用の下段を両方外し、設定のハッシュが更新前と一致。SystemUI、launcher3のPID変化なし。比較画像はローカルの `build/reports/v4-panel-beta7/index.html`。移動途中・反転・動画は自動テストで確認。実機では音声再生せず、移動途中は未計測。再起動・push・公開なし。

## 4.0.0-beta6　分割ボードの小型化と日別天気（2026-12-13）

- 起点 `bc9fece`、実装 `10e977b`。[仕様](superpowers/plans/2026-12-13-v4-board-widgets.md)。ユーザー画像で待機中のカードが縦に伸び、時別の天気アイコンが密集していた。待機・動画のカードを時計と下端操作の間に中央配置。2枠カレンダーの数字を通常52spに縮小。天気＋降雨は当日の予報1つ、欠けたら現在値、どちらもなければ不明。単独天気でも時別気温を撤去。旧仕様に固定された大きさ・時別予報のテストに限り、新仕様への更新をユーザーが明示承認。
- 分離した作業場所で `codex-run tasks/344-daily-weather.md`、`codex-run tasks/345-single-forecast.md`、`codex-run tasks/346-compact-widgets.md`。ログは `.codex-bak/v4-344/`、345、346。344は終了1。指示書・allowの更新時刻が検査マーカーより約0.21秒新しかった。原本と両ファイルの `cmp` が一致し、events.jsonlの全操作、更新ファイル、Git差分を照合して許可した5ファイルのみの変更と確認。345と346は終了0。347のallowと本体・テスト・版の14ファイルが一致。`git diff --cached --check`、統合版と取り込み先の `cmp` 成功。作業用worktreeは片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.weather.*' --tests 'com.gt8d.launcher.ui.panel.*' --tests 'com.gt8d.launcher.ui.home.WeatherBadgeTest' :app:assembleRelease :panelhost:assembleRelease` 成功。Debug 33クラス337件、失敗・エラー・スキップ0。年越し、欠損、文字倍率1.3、低い枠、雨量6点、月間表示、動画の配置を含む。XMLは `.codex-bak/v4-beta6-tests/debug-tests.tar.gz`。変更に関係する範囲のみ。全テストは正式化前に行う。
- GT8Dで `adb install -r` を両APKに実施。版とSHA-256がビルド結果と一致。セット1を開き左をApple Musicに切替。2枠と横長の待機画面でカード高579px→262px（176dp）、両方とも天気アイコン1個。日別の傘と直近1時間の「雨の予報なし」が並ぶ場合も、ユーザー希望で文言を維持。2枠に戻した後の設定ファイルのハッシュは更新前と一致。SystemUI・launcher3のPID変化なし。比較はローカルの `build/reports/v4-panel-beta6/index.html`。雨量のある状態と動画時の実機確認は未実施。再起動、push、公開なし。

## 4.0.0-beta5　統合予報、再生専用ホーム、分割アプリ一覧（2026-12-13）

- **実装コミット `d82cd5f`**。`env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/342-beta5-integration.md` は本体Releaseテスト中に終了143。再開時はGradleが成功済みの本体Debugと中継を再利用しRelease完走。両構成それぞれ本体2,644件、中継9件、合計5,306件で失敗・スキップ0。assembleDebug 成功。初回ログと最終XML 366ファイルは `.codex-bak/v4-beta5-tests/`。取り込みと照合後に一時worktreeは片付け済み。
- 起点 `2993aa2`。ユーザーの指示で[天気＋降雨](superpowers/plans/2026-12-13-v4-board-widgets.md)を追加し、ホーム右側を再生専用に変更。分割「アプリ」は全件を利用可能幅に応じて縦に並べる。旧テストの「ホームにウィジェット表示」「アプリは2段横送り」の2仕様だけ新要件へ置き換えることをユーザーが明示承認。旧パネルと登録リスト、既存の天気・降雨単体を維持。
- `codex-run tasks/335-hourly-icons.md` で同じOpen-Meteo要求に時間別の天気コード・昼夜を追加。336-combined-forecast は現在と未来4件のアイコン＋1時間の雨。337-forecast-choice は配置保存・編集と版。338-forecast-integration で統合開始後、339-home-player-only と340-all-apps-grid を追加。339・340のPanelScreen.ktは `git merge-file` で競合なし、ホームとアプリタブの変更を確認。341-forecast-text で文字枠を確保。342-beta5-integration で検証範囲を統合、343-app-icons-ready で画像テストを修正。各委譲のログは `.codex-bak/v4-335/`、336、337、339、340、341、343。343で照合ツールが引用符を外したGradleコマンドを警告したが、events.jsonlの起動文字列3回を確認し、いずれもallowに指定した引用符付きコマンドと一致。最終差分は26ファイルが342のallowと一致、`cmp` と `git diff --cached --check` 成功。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` に `--tests` で範囲を指定。weather.* 36件成功。初期統合で設定とボードの42件中1件が旧表示への切替直後に失敗し、HomeBoardBindingTestとBoardEditorTestの17件は成功。339で設定値とUI反映の両方を待つ。BoardCombinedForecastTestとBoardTilesTestの15件中6件で「今」等の段落がはみ出し、341で修正後に統合予報6件成功。ホーム・分割の関連9クラス95件中1件で初回のアイコン表示に失敗。343ではBoardPanelBindingTestの11件中1件が2回失敗。Robolectricのテスト画像生成失敗を特定し、Bitmapから事前生成して画面への反映まで検証。修正後11件成功。失敗時のXMLは `.codex-bak/v4-beta5-tests/`。両APKは `:app:assembleRelease :panelhost:assembleRelease` 成功。
- `aapt dump badging`、`apksigner verify --print-certs` 後にWindows版ADB `install -r`。両方の `dumpsys package`、`pm path`、`sha256sum` がローカルと一致（本体aa54f671…、中継cc6b3df6…）。更新前と更新直後で歌詞設定だけオンからオフに変化（変更元は未確認）。こちらから歌詞ボタンは押さず、更新後の設定を保持。セット5で右の降雨予報を「天気＋降雨」に変更し、左カレンダーと横長の保存値は維持。6対4の右でアプリが5列、最終行へのスクロール、タブ往復後の位置保持、Apple Musicを押し左側にフォーカス、右パネルの維持を確認。ボードに戻りホームへ復帰しセット番号0。更新直後のファイルで右枠だけを置換した場合のSHA-256と最終値が一致。通知アクセス・ユーザー補助登録とSystemUI・launcher3のPIDは維持。
- 実機画像は `build/reports/v4-panel-beta5/index.html`（ローカルのみ）。実機ではApple Musicが一時停止中で雨の予報なし。雨量の棒、他の幅の列数、文字倍率、動画と待機は自動テストで確認。再生中の負荷・使用感は未確認。再起動・mainへの取り込み・push・公開はしていない。

## 4.0.0-beta4　分割パネルの時計を旧表示の大きさに戻す（2026-12-13）

- ユーザーから分割の時計が大きすぎるとの指摘。Task 334、起点 `e263733`、実装 `516e807`。待機・動画の時計は旧パネルのFitClockの既定上限44spを使い、狭い場合は縮小する。上部を鉛筆と同じ72dpに揃え、余った高さをウィジェットへ。音楽の40spとホームは維持。
- `codex-run tasks/334-split-clock.md` は逸脱なし。実装・テスト・版の5ファイルをallowと照合。差分をレビューし、取り込み先と `cmp`、`git diff --cached --check` 成功。ログとXMLは `.codex-bak/v4-334/`。一時worktreeは片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.layout.FitClockTest' --tests 'com.gt8d.launcher.ui.panel.BoardWidgetsTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.BoardEditorTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardLayoutTest' --tests 'com.gt8d.launcher.ui.panel.BoardTilesTest' :app:assembleRelease :panelhost:assembleRelease` 成功。関連56件（追加4件）、失敗・スキップ0。表示のみのため全体検証は未実施。
- `aapt dump badging`、`apksigner verify --print-certs` 後にADB `install -r` で両APKを更新。`dumpsys package`、`pm path`、`sha256sum` で一致（本体207d4fdd…、中継fe949053…）。GT8Dでセット1を開き、左側をApple Musicに戻した。6対4の待機で `exec-out screencap -p` の時刻の白い数字の高さは約133pxから47px。比較は `build/reports/v4-panel-beta4/index.html`（ローカルのみ）。横長の天気と設定ファイルのSHA-256、セット番号1、通知アクセス・ユーザー補助登録、SystemUI・launcher3のPIDを維持。動画は自動テストで確認。実機で5対5・左配置は未確認。再起動・push・公開なし。

## 4.0.0-beta3　ホーム右パネルと分割パネルの配置共有（2026-12-13）

- **実装コミット `58297c9`**。`env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/333-home-integration.md` で全体検証に成功。Debug・Releaseそれぞれ本体2,608件、中継9件で計5,234件、失敗・スキップ0。assembleDebug 成功。最終XML 358ファイルは `.codex-bak/v4-beta3-tests/results.xml.tar.gz`。一時worktreeは取り込みと照合を終えて削除済み。
- ユーザー承認で[β3の計画](superpowers/plans/2026-12-13-v4-home-board.md)を追加。β2では横広ホーム右側が旧プレーヤーのままだった。設定「新しいパネル」がオンなら分割と同じボードと配置を使う。時計は左側に集約し、音楽の拡大で歌詞を表示。編集は右側だけに限定。狭いホームとオフ時は旧表示。新たな設定キー・権限なし。
- 起点 `539e242`。別々のworktreeで `codex-run tasks/330-home-playback.md`（ホームの選択先・一時停止復元・送信の照合）、`codex-run tasks/331-home-layout.md`（時計を省いた表示とアプリ起動）、`codex-run tasks/332-home-bind.md`（配置保存・購読・版）を実行。332は初回終了143で変更前に同じ指示書で再開。全担当とも逸脱なし。ログは `.codex-bak/v4-330/`、`v4-331/`、`v4-332/`。Task 333で統合。実装・テスト・版の14ファイルが各allowと一致し、取り込み先と `cmp` で照合。`git diff --cached --check` 成功。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` に `--tests` を指定。BoardPlaybackTest 11件成功（併記したMediaSessionCacheTestは該当クラスなし）。HomeBoardLayoutTest・MusicBoardTestの途中版は18件中1件失敗。文字倍率1.3の動画で下端が3dp超過し、331最終版で動画名と配信元の高さを確保。HomeBoard*・BoardPanelBindingTest・PanelScreenTest・MusicBoardTest の62件では表示テストが通り、332途中版の保存テストのみ1件タイムアウト。332最終版ではテスト端末に地図アプリを登録し、設定解決で一覧から除外されないようにした。保存前後の検査を含むHomeBoardBindingTest 4件成功。両モジュールの `:app:assembleRelease :panelhost:assembleRelease` 成功。
- `aapt dump badging`、`apksigner verify --print-certs` で両方の版・署名を確認し、Windows版ADB `install -r` で本体→中継。`dumpsys package`、`pm path`、`sha256sum` で両APK一致（本体ba2f3a86…、中継dbadf96b…）。GT8Dの横広ホームで一時停止中のApple Music、拡大と歌詞、縮小、編集取消、右枠を降雨予報に変えて保存→セット5の6対4右側に反映→分割でカレンダーに戻してホームへ復帰。元の天気・カレンダー、セット番号0、設定ファイルのSHA-256が導入前と一致。通知アクセス・ユーザー補助登録、SystemUI・launcher3のPIDを維持。実機画像は `build/reports/v4-panel-beta3/index.html`（ローカルのみ）。
- β3の動画・待機表示、大きな文字、旧表示の切替、同時設定変更は自動テストで確認。実機では再生を開始していない。再生中の負荷、他の比率・左配置とユーザーの使用感は未確認。端末の再起動、mainへの取り込み、push、公開はしていない。

## 4.0.0-beta2　ウィジェット編集・横長表示と実機確認（2026-12-13）

- **実装コミット `cef0a0b`**。全体検証の再開後に `codex-verify tasks/328-board-integration.md` が成功。本体2,593件×2、中継9件×2の全5,204件、失敗・スキップ0。完了済みのDebugと中継はGradleの検証済み結果を使用し、Releaseを完走した。assembleDebug 成功。最終XML 354ファイルは `.codex-bak/v4-beta2-tests/results.xml.tar.gz`。一時worktreeは取り込み差分を照合して片付け済み。事前から未追跡の .mcp.json、code_artifact.md、旧HTML2件には手を加えていない。
- ユーザーが前節のタイマーを取り下げ、天気・カレンダー・降雨予報と横長表示を承認。起点 `006738a`。Task 325 で既定時に省略できる配置設定と時間別気温を追加。既存の問い合わせに14時間分を同梱。326 は等幅・横長の日付と予報表示、327 は鉛筆と空き枠から編集、完了時だけ保存、失敗時に再試行。2枠と横長の配置を独立に保持。328 は統合確認。329 は月と曜日の段落幅を確保。タイマー未搭載。
- `codex-run tasks/325-board-model.md`、`codex-run tasks/326-board-tiles.md`、`codex-run tasks/327-board-editor.md` は独立worktree、`codex-run tasks/329-calendar-width.md` は統合側。全て逸脱なし。ログは `.codex-bak/v4-325/`、`v4-326/`、`v4-327/`、`v4-329/`。Task 326 の最終調整と329は `git merge-file` で統合。アプリ・テスト・共通版の18ファイルは `tasks/328-board-integration.allow` と一致。統合検証側と `cmp` で照合。`git diff --cached --check` で指示書の空白1箇所を修正後に再検査。
- ローカルデモは `node /tmp/yl-board-b2.mjs` で Chromium 9幅、81件成功。Android は `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process` に `:app:testDebugUnitTest --tests` を付け、BoardLayoutTest と HourlyTemperatureTest 11件成功。`:app:compileDebugKotlin` 成功。BoardEditorTest・BoardWidgetsTest・MusicBoardTest の初回23件中1件が大文字の「2月」のはみ出しで失敗し、Task 329で修正。BoardTilesTest 9件成功。最終版は `:app:testDebugUnitTest` と `:app:testReleaseUnitTest` それぞれ `--tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest'` の49件ずつ全成功、`:app:assembleRelease :panelhost:assembleRelease` 成功。
- 全体検証は `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/328-board-integration.md`。初回は本体Debug 2,593件中、PanelActivityTest.settings_close_returnsToPanel で dock_applist が見つからず1件失敗。最終調整の取り込み後、同クラス単独33件と全体内の同クラスは成功。2回目は2,593件中、β1でも発生した AppleLyricsOkHttpTransportTest.cancellationOnReturnDispatchWinsOverCompletedResponse の awaitLatch がタイムアウトし1件失敗。いずれも未変更のテストで原因未確定。テストや制限時間を変更せず、他のビルドと分離。3回目はDebug全件成功後に接続が切れて終了143。初回と再検証のXMLは `.codex-bak/v4-beta2-tests/`。
- `aapt dump badging` と `apksigner verify --print-certs` で両方の版・署名を確認し Windows版ADB `install -r` で本体→中継。`dumpsys package`、`pm path`、`sha256sum` で両APK一致（本体78e083af…、中継793313c3…）。セット5で鉛筆→右を降雨へ変更→横長の天気・カレンダー・降雨を順に確認。セット2に移ると横長カレンダーが今週から月間に変わり、2枠に戻すと天気と降雨を保持。配置とセット5を元に戻し、設定の SHA-256 が導入前と一致。通知アクセス・ユーザー補助登録、SystemUI・launcher3のPIDを維持。[10回の切替実測](performance/2026-12-12-v4-panel.md)は全成功、中央値2,885.5 ms。実機の画像付き記録は `build/reports/v4-panel-beta2/index.html`（パネル範囲のみ、未追跡・外部送信なし）。
- 実機の Apple Music は一時停止中。雨なし時の表示を確認し、実際に雨が降っているときの棒は自動テストのみ。β2の実機確認は6対4の右パネル。再生中のフレーム遅延、他の比率・左配置の実機再確認と使用感は未確認。再起動・push・公開はしていない。

## ④のウィジェット編集とタイマーの提案（2026-12-13）

- Task 未採番。起点 `7340d13`、実装 `a08577a`。ユーザーの詳細案依頼に合わせ、全セット共通の2枠と15分の無音タイマーを提案。小さい音楽用タイルは残り時間を優先し、操作はパネル内にまとめる。計測中の削除は保存成功後に反映。詳細案・HTML・この記録を同じ文書コミットに収録。
- `node /tmp/yl-board-check.mjs` でローカルHTMLをヘッドレス Chromium で検証。初回の表示幅検査で枠外へのはみ出しを検出し、数字サイズに上限を設定。再検証は操作・各幅（320〜1150pxの7条件）計43件成功、失敗0。結果は端末出力、画像は一時ファイル `/tmp/yl-w-1.png`〜`3.png`。文書の差分は `git diff --cached --check` で検査。Android の変更なし、テスト実行0件、ビルド・実機操作なし。GT8D は本体・中継とも4.0.0-beta1（版107）のまま。
- 次は配置の共有、タイマーの時間・終了方法に合意後、指示書と allow を準備する。Android での保存・再生成と実機の操作感は未確認。前節のβ1再生中の確認も残る。

## 4.0.0-beta1 の導入と確認（2026-12-13）

- Task 323（`ebdc2b3`）でタイル内の段落幅を揃え、テスト側から状態更新を通知。タップ後の位置と同一曲の操作先変更も追加し、指示書指定の2クラス15件成功。Task 322（`7881710`）で新ボードを分割専用で接続。個別の再検証では489件中、並行修正前の320の9件が失敗、新規分は全件成功。両者を統合。Task 324（`a08577a`）で保留中も表示項目を維持し、シークは押下時・確定時と送信先を照合。位置やアートだけの更新ではドラッグを継続。指示書の追補は `4393610`。各 `codex-run tasks/NNN-xxx.md` の差分・allow・コマンドを照合、引用符が除去されたテスト指定の警告は原文どおり。委譲ログは `.codex-bak/v4-322/`〜`v4-324/`。
- 全体検証は Linux 側の一時 worktree で `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/324-v4-board-continuity.md`。初回は本体 release の2,564件中、変更外の AppleLyricsOkHttpTransportTest.cancellationOnReturnDispatchWinsOverCompletedResponse で awaitLatch の5秒待ちが1件失敗。コードと制限時間を変えず `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testReleaseUnitTest --tests 'com.gt8d.launcher.media.lyrics.AppleLyricsOkHttpTransportTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.media.BoardPlaybackTest'` で28件成功。全体再検証で本体2,564×2、中継9×2の計5,146件、失敗・スキップ0、assembleDebug 成功。初回の原因は未確定。最終XMLは `.codex-bak/v4-beta1-tests/results-a08577a.tar.gz`。一時 worktree は片付け済み。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。aapt、apksigner で両方の版・旧版と同じ署名を確認。Windows版ADBの `install -r` で本体→中継。dumpsys package、pm path、sha256sum で端末と一致（本体 d4a3a646…、中継 654a28c3…）。通知アクセスとユーザー補助、セット7件、旧Appsタブ、歌詞オン、直前のセット5を保持。従来表示へ戻すと config.json は旧版と完全一致。再度オンにした後も新しい項目以外は一致。設定→パネルとホーム→新しいパネルで戻せる。
- [実測](performance/2026-12-12-v4-panel.md)。全10回成功、中央値2,927→2,942 ms。GT8DでApple Musicの通常曲一時停止、歌詞付き拡大と復帰、アプリ・セット、TVerの画面とYouTube Morphe一覧の待機、左・右の約4割、5割、6割で表示と外端ドックを確認。ドックとセット追加は既存64dp、新設タブと再生操作は72dp以上。左右入替の自動保存を往復し元の状態へ復帰。SystemUIとlauncher3のPID維持。手元の画像付き記録は `build/reports/v4-panel-beta1/index.html`（未追跡、外部送信しない）。
- **残り**。音量と履歴に配慮し、β1での通常曲の再生中30秒計測、曲→PV→曲、YouTube・Netflix・TVer・U-NEXT本編の再生・操作はユーザーの再生待ち。以前の調査と自動テストは実機でのβ1の再生確認と分ける。PiP復帰、再起動後、長い曲名と操作感も未確認。再起動・push・公開なし。

## v4.0.0-beta1 の先行検証（2026-12-12〜13）

- Task 318（`a34399b`）で再生セッションと操作先を分離。nullable のコンパイルエラー修正後にメディア391件成功。分割相手確定の遅着と別アプリの広告開始の回帰テストを加えて修正し、`:app:testDebugUnitTest --tests 'com.gt8d.launcher.media.*'` 393件成功、失敗・スキップ0。引用符を除いた指定の警告は実行ログで照合。Task 318〜321 の委譲ログを `.codex-bak/v4-番号/` に保管し、差分とログを照合後に各一時 worktree を片付けた。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.BoardWidgetsTest' --tests 'com.gt8d.launcher.sets.SetRunnerTest'` は219件中9件失敗。SetRunnerTest は205件成功。文字倍率1.3で気温のテキスト幅の不一致が1件、Compose の待機が8件。Task 322 の統合初回は489件中同じ9件と画面分岐の待機1件が失敗。Task 323 で表示とテスト環境を修正、Task 324 で読込中の拡大とシークを確認する。指示書は `f5ca1ef` と追補。実機は両方3.1.3。

## v4.0.0-beta1 の実装開始と基準測定（2026-12-12）

- 計画と実測は `8ec74e1`、Task 318〜322 の指示書・allow は `4a54c91`。独立した worktree で `env CODEX_WORKTREE=1 CODEX_TIMEOUT_SEC=2400 codex-run tasks/NNN-xxx.md`。Task 320 は途中で終了143、同じ範囲で CODEX_RESUME=1 により再開。委譲ログは `.codex-bak/v4-番号/`（318は232925、319は232944、320は233051と233520、321は233553）。
- Task 319（`a091d00`）は従来の設定形式とタブを維持。新パネルは既定オフ。指示書の `:app:testDebugUnitTest` で config と settings の255件、失敗・スキップ0。ラッパーが引用符を除いたテスト指定を警告したが、実行ログのコマンド全文と照合し対象どおり。Task 321（`a08416d`）で相手を分割成功後に通知、共通版を107へ。Task 320（`5441e68`）で固定2枠とプレーヤーを追加。各変更範囲、差分、`git diff --cached --check` を確認。
- GT8D 両アプリ3.1.3（版106）。[基準測定](performance/2026-12-12-v4-panel.md)はセット3→2を5周し10/10成功。ユーザー操作でセット5の通常曲を再生し、描画統計を測定。

## v4.0.0 パネル刷新の実装計画案（2026-12-12）

- [計画案](superpowers/plans/2026-12-12-v4-panel-redesign.md)を作成。実測5場面と横長デモを基に、ホームとの分離、別セッションへの誤送信防止、旧設定の保持、従来表示への復帰、βごとの実機確認を整理。外部ウィジェットは別途検討。新規実装 Task は未採番。
- `git status -sb`、`git log -1 --oneline`、`rg`、`sed` でブランチと関連実装を確認。計画と引き継ぎのみ。アプリ変更、ビルド、テスト、実機操作、コミット、push なし。GT8D は前回確認時 v3.1.3（版106）。追加ログなし。

## v4 用ブランチの作成（2026-12-12）

- 新規実装 Task なし。`git switch -c feat/v4-panel-redesign main` で作成。`git status -sb` で切り替えと既存の未コミット作業の保持を確認。`git rev-parse --short HEAD` は `1c36e64`、`git rev-list --left-right --count main...HEAD` は 0 / 0。デモと実機調査記録は未追跡のまま。新規コミット・push なし。
- アプリ変更なしのためビルド・テスト・実機操作なし。GT8D は前回確認時 3.1.3（版106）。追加ログなし。

## U-NEXT の追加調査（2026-12-12）

- 新規実装 Task なし。main `1c36e64`、GT8D の YLuncher 3.1.3（版106）で U-NEXT 26.8.0 の本編1件を確認。下記と同じ一時ツールを U-NEXT に限定して javac、d8、adb push、app_process で実行。`dumpsys media_session`、`dumpsys audio`、`dumpsys window` 等と照合。`cmd media_session dispatch` で一時停止・再開・一時停止の3件成功、失敗0。`input keyevent KEYCODE_BACK` 後に再生セッション消失。端末の一時 jar は削除、不在確認済み。
- [実測記録](reviews/2026-12-12-panel-playback.md)に結果を追記。戻り先の画面種別、シーク、他作品、分割状態は未確認。アプリのビルド・自動テスト・インストール・新規コミット・公開はなし。

## 動画・音楽を区別する情報の実機調査（2026-12-12）

- 新規実装 Task なし。main `1c36e64`、GT8D は Android 15、YLuncher 3.1.3（版106）。`adb.exe mdns services` で再接続。ユーザー操作で4場面の再生・一時停止を測定、4場面とも観測完了。Android アプリのビルド・自動テスト・インストール・新規コミット・公開はなし。
- `dumpsys media_session`、`dumpsys audio`、`dumpsys window`、`dumpsys SurfaceFlinger --list`、`dumpsys media.resource_manager`、`logcat -d -s GT8D:D` を使用。独立した一時診断ツールを javac、d8 で作成し adb push、app_process で実行。初回はツール内の MediaServiceManager が未初期化で終了。初期化後に読取成功、GT8D の一時 jar は削除・不在確認済み。事前に音量を下げる操作を試したが取得値は前後・終了時とも 15。測定は TVer 一時停止で終了。
- ログ要約、判定案、未確認事項は[調査記録](reviews/2026-12-12-panel-playback.md)。各1作品での観測。次は実装方針の相談と、通常アプリの権限・複数作品・分割表示での再現確認。

## 横長デモの音量操作を左側に集約（2026-12-12）

- 新規実装 Task なし。ユーザーの意見を受け重複する右の音量カードを外し、左の動画に音量スライダーを追加。時計とウィジェットを大きくして再生ボタン位置を維持。旧デモの音量枠は空きに移行。
- 試作用フォルダで `node prepare.mjs` と `node export.mjs` を実行。初回のスライダー試験で初期つまみがクリック位置と重なったため、端に移動してから中央を押す手順に修正。`node split-check.mjs soundless split-board.html` と `node split-check.mjs soundlive` は各34項目成功・失敗0。`cmp` で納品物一致。検証記録は同フォルダの design-qa.md と soundless-*.png、soundlive-*.png。main は `1c36e64`、実機は前回確認時 v3.1.3（版106）。新規コミット、公開、実機操作なし。実機連携は未実装。

## YouTube とパネルの横長 HTML（2026-12-12）

- 新規実装 Task なし。YouTube 左、パネル右の 1920×954 を再現。動画再生と一時停止では小型プレーヤーを残し、音楽ではジャケット、再生なしではウィジェットを表示。動画一覧だけでは音楽から切り替えない。生成静止画と模擬再生で実データ連携なし。
- 前節と同じ試作用フォルダ `/home/munde/.codex/visualizations/2026/12/12/01a267a3-4893-7f31-adc5-c87845455040/yl-panel`。縦画面のタブ位置と単体化後のジャケット欠落を修正。`node prepare.mjs` と `node export.mjs` で生成、`node split-check.mjs checked split-board.html` と `node split-check.mjs live` は各27項目成功、失敗0。`cmp` で納品物一致。記録は design-qa.md、checked-*.png と live-*.png。main は `1c36e64`、新規コミット・公開・Android ビルド・実機操作なし。実機は前回確認時 v3.1.3（版106）。実機での自動切替は未実装。

## ミュージックボードの HTML 試作（2026-12-12）

- 新規実装 Task なし。ユーザーが案1と3を選択。純正ナビを前提に、音楽拡大、左右2枠の編集と保存、固定ドックを試作。時刻・天気・音楽・アプリ起動などはデモ。外部ウィジェット対応や実機への実装は未決定。
- 作業用フォルダ `/home/munde/.codex/visualizations/2026/12/12/01a267a3-4893-7f31-adc5-c87845455040/yl-panel`。初回の Chromium 確認で横長画面の編集位置が外れ、位置とパネル高を修正。`node check.mjs revised` で16件成功・失敗0。`node export.mjs` で単体化し `node check.mjs offline music-board.html` も16件成功・失敗0。`cmp` で納品ファイル一致。検証記録は同フォルダの design-qa.md と offline*.png。main は `1c36e64`、新規コミット・公開・Android ビルド・実機操作なし。GT8D は前回確認時 v3.1.3（版106）。

## パネルのデザイン案（2026-12-12）

- v3.1.3 公開後のアイデア出し。新規実装 Task なし。`git status -sb` と `git log -1 --oneline` で main `1c36e64` を確認。`rg` と `sed` で PanelContent、テーマ、対応比率を確認し、docs/site/img の set-panel.png と panel-sets.png を参照。6:4 の右パネルで、ウィジェット配置・セット連動・音楽の拡大表示を会話内で提案。案の選択と外部ウィジェット対応の要否は未定。
- 実機は前回確認時 v3.1.3（版106）。ビルド・テスト・実機操作なし。新規ログなし。

## Task 317 正式版 3.1.3（版106、2026-12-12）

- `git merge --ff-only refactor/settings-stability-313`、`git push --atomic origin refs/heads/main refs/tags/v3.1.3-release` 成功。`git ls-remote` で main とタグの両方が `569de91` を指すことを確認。Windows 版 `gh.exe release create --verify-tag --draft` で下書きを作成し、`gh.exe release edit v3.1.3-release --draft=false --latest` で16:46 JSTに公開。公開前後に `gh.exe release view` で本文と両 APK・SHA256SUMS.txt の SHA-256 を照合。`releases/latest` とタグの Release ID はともに 479264502、添付3件、draft・prerelease とも false。公開結果の追記は後続の文書コミットとし、タグは変更しない。
- ユーザーが正式版の導入・main とタグの push・GitHub Release を承認。`codex-run tasks/317-release-313.md` で `gradle.properties` の版2行だけを更新。allow と差分を照合し、`git diff --exit-code 0023bea -- app panelhost` で両モジュールとも検証済みの実装と一致。統合版の全テスト5,028件、失敗・スキップ0件を保存済みの4レポートで再確認。同一コードのテストは再実行していない。
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。委譲ログは `.codex-bak/20261212-164243/`。配布物は `build/releases/v3.1.3/`。`apksigner verify --print-certs`、`aapt dump badging` と `sha256sum -c SHA256SUMS.txt` で前版と同じ署名、両アプリの版、ファイルの一致を確認。
- Windows 版 adb の `install -r` で本体・中継を順に更新。`dumpsys package`、`pm path`、`sha256sum` で本体 b6d99ceb…、中継 9ee313b0… と照合。`settings get secure`、`am stack list` で通知・ユーザー補助の登録とセット7（YouTube Morphe＋moviLink）の分割保持を確認。config.json のハッシュは更新前後で一致。実機の再起動は行っていない。

## 3.1.3-beta1 のユーザー確認（2026-12-12）

- Task 310〜316 の実機確認後、ユーザーから「特に問題なさそうです」と報告。GT8D は版105。再起動後の動作については今回の報告では未確認。
- `git status -sb`、`git diff --stat 0023bea HEAD`、`git diff --stat HEAD -- app panelhost gradle.properties` で、検証済みの統合コミットから `4a160ae` までの変更は文書のみと確認。前回の5,028件成功の結果を使用し、同じ対象のテストは再実行していない。

## Task 310〜316 リファクタリング第2弾（2026-12-12、3.1.3-beta1）

- 統合後の全テストは `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/316-beta-313.md` で完了（8分23秒）。`test assembleDebug` 成功。XML 集計は本体 Debug・Release 各2,505件、中継各9件、計5,028件、失敗・エラー・スキップ0。テスト報告を `build/verification/313-beta1/test-reports-0023bea.tar.gz` に保存し、統合済みの一時 worktree と補助ブランチを整理済み。
- A・B 全9件、パネル中継の再現試験、全テスト、実機確認をユーザーが承認。C1・C2 は対象外。各タスクは `codex-run tasks/NNN-xxx.md` で委譲。並行分は別 worktree を使用。統合 `0023bea`、`git diff --check 9a7901f HEAD` 通過。36ファイルすべてが allow 内。Gradle の引用符を外した警告は events.jsonl の実行文字列を照合した。
- Task 310（A1・B1、`c25d636`）。設定は共有カタログから固定の設定先・候補名・必要なアイコンを取得する。初回・一覧更新・取得失敗時の書き込みを保護。`:app:testDebugUnitTest` の settings・apps 計278件中、新規の固定ヘッダーをスクロールする操作だけが失敗。表示を検証して直接押す形に直した後、委譲が再試験中に900秒で終了。司令塔が `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.settings.SettingsScreenTest.listsRoute_usesSharedCatalogWithoutRegisteringRadioObservers'` で1件成功。無線監視なし・再入場で一覧の再取得なしを確認。
- Task 311（A2〜A4、`0d79f5f`）。表示比率と LRC 時刻を共通化、歌詞の計算14件と描画1件を分離。指定6クラス44件成功。Task 312（B2、`004a87b`）は再生位置の時計と購読元を注入。実画面の単独1件と関連3クラス一括54件成功。過去の AppNotIdleException の原因は未特定。
- Task 313（B3〜B5、`da4282c`、`a7eb547`、`d8b0898`）。左右の帯の着脱、よく使うアプリの公開と破棄、テスト専用の同期照会を分離。Task 314 と一緒に `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :panelhost:testDebugUnitTest --tests 'com.gt8d.launcher.panelhost.PanelHostActivityTest' :app:testDebugUnitTest --tests 'com.gt8d.launcher.edge.*' --tests 'com.gt8d.launcher.apps.FrequentApps*' --tests 'com.gt8d.launcher.foreground.*' --tests 'com.gt8d.launcher.sets.*' --continue` を実施。本体359件成功、中継9件中1件失敗。
- Task 314・315（`958f5d7`）。再生成後に10秒ちょうどで4回目を抑止できないことを再現。ユーザーの追加承認で直近の再起動時刻も保存・復元。テストの期待値を変えず中継9件すべて成功。Task 310〜312・315 の対象コマンド全文は各 .allow を参照。
- Task 316（`958c3a9`）で両方を版105に設定。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。`apksigner verify --print-certs`、`aapt dump badging`、`sha256sum` で正式版と同じ証明書、版とハッシュを照合。本体 83045374…、中継 d6fa4a30…。全テスト初回は Kotlin デーモン接続待ちを jcmd で確認し、テスト開始前にクライアントだけを終了（143）。
- GT8D は Windows 版 adb の `install -r` で本体・中継を上書き。`dumpsys package`、`pm path`、`sha256sum`、`settings get secure` で両 APK の一致とユーザー補助・通知登録を確認。ホーム、設定の「パネルとホーム」、自動ドック4件・設定固定行、停止中アプリの候補、セット7組の一覧、セット1の編集とアプリ選択を開き、保存せず戻った。uiautomator はアイドル待ちに失敗し、画面を screencap で確認。一時画像は削除した。
- `logcat -s GT8D:D` と `am stack list` でセット1（YouTube Morphe＋パネル、16:34:15.162〜23.501）、元のセット7（YouTube Morphe＋moviLink、16:34:35.185〜38.257）の両方が Ready、左1152px、matched=true。更新前後と試験後の config.json の SHA-256 は一致。SystemUI・launcher3 の PID に変化なし、更新後の events・crash に対象 ANR とクラッシュなし。速度の比較と再起動試験は未実施。見た目と普段使いはユーザー確認待ち。

## v3.1.2 後のリファクタリング調査（2026-12-12）

- 依頼は候補の洗い出し。Task 309 後の main `9a7901f` で第1弾の残候補と直近の変更を照合し、候補11件に根拠・リスク・試験条件を記載した。中継の画面再生成時に再起動制限が維持されるかは未検証のため別記した。
- `git status -sb`、`git log -3 --oneline`、`git diff d5795d8 HEAD --stat`（差分は引き継ぎのみ）、`rg`、`sed`、Python で本体・中継・テストの参照と重複を調査。文書のみのローカル作業で新規 Task・コミット・ビルド・試験・実機操作なし。GT8D は前回確認時の v3.1.2（版104）。実測値や試験ログの追加なし。

## Task 309 正式版 3.1.2（版104、2026-12-12）

- ユーザーが beta3 の再起動と普段使いに問題なしと報告。GT8D のログでも 15:22:04.303 にセット5の自動オープンを要求、15:22:20.515 に Ready（16.212秒）。正式版の上書きと push・Release はユーザー承認済み。
- `git merge --ff-only feat/speed-stability-312` で main に取り込み、`git push --atomic origin refs/heads/main refs/tags/v3.1.2-release` 成功。`git ls-remote` で両方が `d5795d8` を指すことを確認。Windows 版 `gh.exe release create --verify-tag --draft` で下書きを作り、本文と両 APK・SHA256SUMS.txt の SHA-256 を照合。`gh.exe release edit v3.1.2-release --draft=false --latest` で15:29 JSTに公開。`releases/latest` とタグの Release ID はともに `479222940`、添付3件、draft・prerelease とも false。公開記録は main に後続の文書コミットで反映し、タグはそのまま。
- `codex-run tasks/309-release-312.md` で `gradle.properties` の共通版2行のみ更新。allow と差分を照合。`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` 成功。ログは `.codex-bak/20261212-152345/`。本体・中継とも beta3（`aca8c77`）からソース・テストの変更なし。同じ対象の全テストは直前の `codex-verify` で延べ4,988件、失敗・スキップ0。版更新時の再実行なし。
- `apksigner verify --print-certs` と `aapt dump badging` で署名（前版と同じ 44d8c612…7f6d）と両方の版、非デバッグ版を確認。`build/releases/v3.1.2/` に両 APK、SHA256SUMS.txt、RELEASE_NOTES.md を準備。`sha256sum -c SHA256SUMS.txt` 成功。
- Windows の `adb.exe install -r` で本体→中継の順に導入。`dumpsys package` と `pm path`・`sha256sum` で 3.1.2・版104、本体 167027b0…dee2、中継 079ad8fe…8383 の一致を確認。通知・ユーザー補助は登録あり。設定・1世代前の退避のハッシュはそれぞれ更新前と同じ。15:27 にセット5を開き、`logcat` と `am stack list` で Ready、左 Apple Music 幅1152・右パネル開始1167、SystemUI と純正ランチャーの PID 不変を確認。正式版での追加再起動なし。

## Task 302〜308（2026-12-12、3.1.2-beta3、版103）

- ユーザー承認で当初の9項目のうち残る6項目を実装。Task 299〜300 と合わせて全9項目。追加で Task 301 の PiP 対策と今回の Task 308 の通知訂正。作業ブランチ `feat/speed-stability-312` 上でレビュー・統合。正式化、main 取り込み、push、公開なし。
- 各行は `codex-run tasks/<番号と名前>.md` で委譲。303・306・307 は `env CODEX_WORKTREE=1`、304 は `env CODEX_TIMEOUT_SEC=2400` を指定。ログは `.codex-bak/20261212-<時刻>/`。分けた作業ツリーはログのコピーと照合後に片付けた。差分と各 allow の照合、git diff --check、XML または HTML の件数と結果を確認。--tests の引用符に関するラッパーの警告は events.jsonl の原文と照合した。
- 個別検証は `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest` に対象ごとに `--tests 'com.gt8d.launcher.<対象>.*'` を指定。コマンド全文は各 .allow。下表は再検証後の成功件数、失敗・スキップ0。308 のみ両 release の assemble を同時実行。

| Task | コミット | 修正と判断 | 対象 | 件数 | ログ時刻 |
|---|---|---|---|---:|---|
| 302-direct-skip-history | `03329bf` | Direct の通常成功で初回履歴照会0回。監視が必要な経路は失敗からの回復を維持 | sets | 238 | 135846 |
| 303-swap-snapshot | `f0dc6a1` | S の全画面待ち各周・最終確認を各1回に集約。右の taskId と左右を同一一覧で確認 | split | 111 | 140704 |
| 304-async-history | `3ce908e` | 前面履歴の取得・集計は IO。取消・権限・遅着を確認して反映。リンクの設定と履歴は受信から1.5秒を共有。照会失敗や競合時は選択ブラウザを全画面で開く。進捗不明時は自動再要求しない | sets, foreground, link, split | 466 | 140706 |
| 305-swap-fallback | `af80d0a` | S で指示送信後の7理由は Uncertain。別方式・全画面への再起動と失敗数加算を抑止。解除するタスクがなかった場合を区別 | sets, split | 370 | 141846 |
| 306-safety-read | `e0e63c8` | 安全判定は同じファイルで属性が変わらないときのみ再利用。記録は同期のまま。Robolectric で100回中1回読込 | safety | 11 | 141941 |
| 307-config-recovery | `6853440` | 設定変更前の正常な1世代を config.last-good.json に退避。破損時に復旧し、リセット時は退避も初期化。欠損・未対応版は従来の既定値。破損原本の退避に失敗したら原本保護を優先 | config | 77 | 141323 |
| 308-uncertain-notice | `e9cee7f` | 未確定時の全画面起動の誤表示を訂正。初回270件中1件が旧通知の集計で失敗。新仕様の通知種別と件数を厳密に確認するよう指示し再実行 | sets, notice | 270 | 142727・143214 |

- 本体と中継の確認用 APK は `:app:assembleRelease :panelhost:assembleRelease` で成功。Windows の `adb.exe install -r` と `sha256sum`、`am stack list`、`logcat`、`dumpsys activity activities`・`media_session`・`input` を照合。[実測](performance/2026-12-12-speed-stability.md)は beta2 と beta3 で各10/10成功、中央値2960.5→2901ms。ばらつきがあり高速化判定は保留。1〜6、左右パネル、リンク4場面、PiP、取消と遅着、退避の世代更新を確認。実機はセット1・右パネル・3:2、テスト動画は一時停止。config.json のハッシュは試験前と同じ。退避は試験中の左パネル設定。S の異常系は単体と mksh の模擬入力、設定破損は一時ディレクトリで検証。実機での強制障害・再起動は未実施。
- 統合後の `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify` で `test assembleDebug` が23分28秒で成功。両モジュールの `build/reports/tests/test{Debug,Release}UnitTest/index.html` を照合。本体各2,489件、中継各5件、計4,988件、失敗・スキップ0。beta1 のコンパイル待ちはこの実行方法で発生しなかった。作業前からの未追跡 `.mcp.json`・`code_artifact.md` は触れていない。

## Task 301（2026-12-12、3.1.2-beta2、版102）

- ユーザー承認で `bc93299`。小窓の再突入による分割失敗を防ぐため、登録セット（自動オープン含む）で PiP 解除前に再生中の対象だけ一時停止。要求内で対象を保持し、Direct・Vendor とも分割成功時に1回だけ再生要求。同じ番号の再要求は既存の保留判定どおり継続。取消・失敗・別セットやホームへの切替では再開しない。リンクとパネルは既存処理を維持。追加の固定待ちなし。
- `codex-run tasks/301-pip-set-playback.md` が `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.sets.*' :app:assembleRelease :panelhost:assembleRelease` を1回実行。231件（新規8件）、失敗・スキップ0、両 APK 成功。テスト XML と HTML、4ファイルの差分と allow、git diff --check を照合。コマンド警告は引用符の正規化差で `.codex-bak/20261212-134334/events.jsonl` と原文一致。
- Windows の adb で本体・中継を `install -r`、版と SHA-256 を照合。GT8D の logcat、am stack list、dumpsys activity activities・media_session・input で[再試験](performance/2026-12-12-speed-stability.md)。再生中から3/3成功。取消後の遅い失敗結果でも再開せず、停止済み・対象外・パネル経由・小窓なしも正常。セット1・右パネル・3:2・動画一時停止で終了。設定ハッシュと SystemUI・launcher3 の PID は不変。新しい ANR・クラッシュなし。beta2 は再起動と全テスト未実施。main 取り込み・push・公開なし。

## Task 299・300 の追加検証（2026-12-12 午後、3.1.2-beta1、版101）

- ユーザーの帰宅後に再起動の保留を解除。実装は `4e55dc3`・`a5a9a0f` のまま。Windows adb の mDNS 端末名で各回再接続し、GT8D ログ・am stack list・dumpsys input・am_proc_start を照合。自動オープン3/3成功（要求から12.298、13.966、14.202秒）。セット2の左パネル再オープンと左ブラウザのリンク成功。右に戻した後の config.json の SHA-256 は元と一致。詳細は[実測](performance/2026-12-12-speed-stability.md)。
- PiP 再生中の YouTube Morphe をホームからセット1で開くと、解除後に PiP へ再突入。分割失敗後に Morphe が応答なしとなり、同アプリのみ停止。診断は端末の `/data/system/yl_diag/20261212-132242-recents_timeout/`。一時停止してからセット1、またはセット2のパネルから Morphe を開けば成功。試験後は再生を止め、セット1・右パネル・比率3:2、音量は試験前と同じ15。次の候補は PanelActivity.relaunchPip と同様の一時停止を SetRunner に適用すること。元から停止中のものは再開せず、取消や次のセットへ持ち越さない。未実装。
- 全テストは `env 'ORG_GRADLE_PROJECT_kotlin.compiler.execution.strategy=in-process' codex-verify` で本体 debug 2,431件と中継 debug/release 各5件、両 assembleDebug が完了。本体 release のテスト用コンパイルで Kotlin デーモン接続待ち（jcmd で確認）となり、Gradle クライアントを終了（143、ラッパーは NG）。未完了分のみ `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testReleaseUnitTest` で完了（2,431件）。両モジュールの `build/reports/tests/test{Debug,Release}UnitTest/index.html` を照合、延べ4,872件、失敗・スキップ0。main 取り込み・公開なし。

## Task 299・300（2026-12-12、3.1.2-beta1、版101）

- ユーザーが計画の実施を承認。再起動関連は途中から保留の指示。端末操作・ログ読取・ビルド・コミット・ブランチ作成は一括承認。公開・push は未実施。
- Task 299 `4e55dc3` は保存済みの同値書き込みだけを省き、保存失敗時の再試行を維持。リンク履歴照会が不要な経路を除外。Task 300 `a5a9a0f` は R の各回と最終確認で左右を同じ一覧から調べ、異なるアプリの重なりも不一致にした。
- `codex-run tasks/299-skip-redundant-io.md` の split・link 176件、失敗/スキップ0。`codex-run tasks/300-recents-snapshot.md` は Kotlin デーモン接続待ちを jcmd で確認してテストのクライアントを終了（143、実行0件）。両方とも差分と allow 一致。コマンド警告は --tests 引用符の正規化差で events.jsonl の原文と照合。ログは `.codex-bak/20261212-093441/` と `.codex-bak/20261212-094036/`。
- 司令塔が `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*' :app:assembleRelease :panelhost:assembleRelease` で再検証。110件、失敗/スキップ0、両 APK 成功。実機で判定部分を模擬入力8例で確認。Windows の adb で本体→中継の順に install -r、版とハッシュを照合。
- [実測](performance/2026-12-12-speed-stability.md) は両版とも反復10/10、中央値2853→2835.5msで速度差の判断は保留。確認版はセット1〜6・取消と遅着・リンク3場面が正常。セット1に戻した。正式版で再起動後に OS がメモリ不足で YouTube Morphe を終了、別の切替ではパネルタスク消失。今回の修正での解消は未確認。S の移行変更と広い非同期化は根拠不足で保留。左パネル・PiP の実機確認、ユーザーの操作感、main 取り込み前の全テストは未了。既存未追跡2ファイルは変更なし。

## 高速化・安定化の計画案（2026-12-12、実装なし）

- 司令塔を Codex が担当。セット切替・起動・リンクの同期処理を追い、同じ分割状態の再保存と不要なリンク履歴照会の削減を先行候補にした。R の左アプリ最終確認と S の遷移中の再要求は別に検証する。計画案の A〜D は今回の記号。
- `git status --short --branch`、`git log -5 --oneline`、`git diff --stat origin/main..HEAD`、`rg`、`sed -n` で確認。main は 11ea0d9、origin/main より引き継ぎ 2 コミット先行。既存の未追跡 .mcp.json と code_artifact.md は未変更。今回の計画と引き継ぎは未コミット。
- 実機は 12 月 9 日に確認した v3.1.1（本体・中継とも版100）が最後。今回は実機計測・ビルドなし、テスト 0 件（失敗数は未評価）、新規ログなし。短縮幅と誤判定の再現性は未確認。

## 再起動後のナビ継続の調査(2026-12-09、実装なし・ユーザー判断で見送り)
- 実機(v3.1.1)で案内中に adb で2回再起動。**マップ自身が前の目的地の経路プレビューを復元し、「ナビ開始」1タップで再開できる**(普通の起動のとき)。
- ランチャーのセット自動オープンでは、2.5秒後の `free=1`(フリードライブ)送信でこの復元が上書きされ、目的地が消える。
- 案内の通知(channel `1_foreground_1`、category=navigation、アクション「ナビゲーションの終了」)には目的地が入らない(次の道路名・残り時間と距離だけ)。目的地はマップの `files/directions_as_changed_in_navigation.data.cs` にあるが、uid 1000 のシェルからは Permission denied。
- 実装するなら: 案内の通知で「案内中」を記録し、起動中に通知が消えたら消す → 起動時に記録が残っていれば `free=1` を送らない。2026-12-09 にユーザーが見送り(Task 299 は作っていない)。ユーザーは Drive Mode Launcher(`com.gatolabo.drivemodelauncher`)をやめ、セットに普通の Google マップを入れて使う(`MapsFreeDriveRedirects` は Drive Mode Launcher のときだけ `free=1` を送るので、コードの変更は要らない)。

## Task 296〜298 中くらいの安定化(2026-12-09、3.1.1-beta2→beta3→**正式版 3.1.1(版100)**)
- 正式版: ユーザーの普段使いで問題なし → 全テスト 4,846 件(本体 2,418×debug/release、中継 5×2)・失敗 0、`assembleRelease` 成功、実機にリリース APK を導入してハッシュ照合(本体 `69813d44…`、中継 `b5c95adb…`)、セット2 ok。
- 経緯: Codex に候補 A〜J の検証を3本並列で相談(`.codex-bak/ask-20261209-110526-*`)。ユーザーが A+B・D+F・H を選んだ。C(S の遷移中の Vendor)、E(設定の1世代バックアップ)、G(リンクの履歴照会)、I(診断の完了印)、J(権限の記憶の時期)は後回し。
- Task 296(A+B、`56b5996`): 取消後の遅着に独立した 40 秒の期限(`guardExpiryTimer`)、取消した要求の保留登録を 40 秒後に消す、取消後の `sysui_restarted` も方式の停止に入れる、起動かどうかを幕の有無と別に持つ。
- **Task 296 追加1(`3.1.1-beta3`)**: beta2 の実機で、再起動直後の冷えた組の Direct が 12 秒を超え、13 秒の期限で取り消されて自動オープンが失敗した(12:14 のログ)。v3.1.0 は取り消さずに遅れて分割できていた → 時間切れでは Direct を取り消さず最後まで待つ。取り消すのは、開いている途中に「ホームのまま使う」を押したときだけ。beta3 の再起動では 13 秒を過ぎて 17 秒で `ok`、セット1が開いた。
- Task 297(D+F): 設定の初回読み込みが IOException なら 500ms 後に1回だけ再試行。「ホームのまま使う」を押したら `stock_launcher_warmup.xml` の `stayed_home_boot_id` に起動 ID(`count:N`)を記録し、同じ起動でプロセスが作り直されても開かない。実機: 再起動→開いている途中に押す(`boot_cancel`、`count:204` を記録)→番号を 1 にして本体を kill(4510→11402、uptime 130 秒)→ カウントダウンなし。
- Task 298(H、worktree で並列、`a545ca9`): 天気は `fetchWeatherJson` が取消で `Call.cancel()`、LRCLIB は suspend 化して取消で接続とストリームを閉じ、待ちは `delay`。実機での通信の取消は未確認(普段使いで見る)。
- テスト: 各 Task の範囲(296: 352→355 件、297: 447 件、298: 352 件、いずれも失敗 0)。全テスト(`codex-verify`、追加1の前): 本体 2,417 件・中継 5 件・失敗 0、assembleDebug 成功。
- 実機(beta2/beta3): セット1〜6 ok、冷えた組の幕から取消 → ホームに留まり、遅着の fail も受け流す。SystemUI・launcher3 の再起動 0。
- 注意: 12:10 の再起動は USB の電源が抜けたため(ユーザー)。再起動ごとにワイヤレス adb のポートが変わり、mDNS では自動でつながらない。

## Task 295 安定化の小さな修正7つ(2026-12-09、3.1.1-beta1・版97、ブランチ `feat/stability-311`)
- 経緯: ユーザーの依頼で Codex(相談担当)に3観点(分割の経路/常駐と寿命/電源断と自己回復)で並列に相談し、小さく効く7つをユーザーが選んだ。残りの候補(中くらいの変更)は下の「残りの候補」。
- 変更: ① 途中のホームキーの印を `openSet` の先頭で消す(PiP のない組で前のセットの印が残り、失敗が取消の扱いになっていた) ② 最後のセット番号と `safety.json` を `AtomicFile` に、番号の保存に失敗しても画面の操作は続ける ③ 分割ロックに `PID 起動ID` を書き、同じ起動の生きた持ち主だけ kill ④ 比率の書き戻しはロックの持ち主だけ、TERM の trap でも unlock の前に戻す ⑤ logcat が読めたときだけ `launcher_stuck`、回復の kill は記録の前後で同じ launcher3 のときだけ ⑥ 重ね表示が自動で戻ったら `EdgeStripService.ensureRunning` で帯を付け直す ⑦ R・S とも成功の前に右のアプリが右側に見えているか確かめる(`right_package_mismatch`)。
- 委譲: Codex が既存テストの期待値の衝突で2回止まった → 指示書に、古い仕様を固定する期待値の更新を承認と追記。3回目で実装。`ConfigRepositoryTest` が `android.util.AtomicFile` で落ちた → 追加1で Robolectric に(Codex は 900 秒で時間切れ、変更は済んでいた)。
- テスト: `gradle-run.sh :app:testDebugUnitTest --tests sets/split/selfcare/config/safety` 415 件・失敗 0(司令塔が実行)。`:panelhost:assembleDebug :app:assembleDebug` 成功。全テストは main に入れる前に1回。
- 実機(ワイヤレス adb 192.168.1.13:38345、adb は root): セット1〜6 と組み替え 6→2→5→3 の 9 回すべて ok(右の確認もパネルの組で通る)、SystemUI・launcher3 の再起動 0。③ 前の起動の ID を書いた古いロック+生きた uid 1000 の囮 → 囮は止めずロックを片付けて ok。同じ起動 ID なら従来どおり囮を止めて ok。⑤ launcher3 を `kill -STOP` → `launcher_stuck`、`/data/system/yl_diag/20261209-110039-launcher_stuck/` に4ファイル、launcher3 は 19566→21157、次の分割 ok。⑥ 重ね表示を deny+強制停止 → マップを前にしたまま帯 0→2(ユーザー補助も一緒に戻った)。④ は実機で再現していない(文字列のテストだけ)。
- 後片付け: 囮・ロックなし、ユーザー補助・通知アクセスは元どおり、比率 2:3。
- 残りの候補(Codex の相談、未着手・未検証): 起動時の自動オープンの期限(13秒)と Direct の待ち(25秒)の食い違い、取消後の遅着結果の期限、S が遷移中に Vendor へ進む経路、設定の読み直し・1世代のバックアップ、リンクの履歴照会のメインスレッド、歌詞・天気の通信の取消、診断の完了記録と再発回数、「ホームのまま使う」の記憶。相談の全文は `.codex-bak/ask-20261209-0959*`。

## v3.0.0 直接分割の調査と Task 292 (2026-12-06〜07、ブランチ `feat/direct-split`)
- 方針(ユーザー合意): 個人用なのでメーカーの system シェル(`com.suding.main.ACTION_EXECUTE_SH`、uid 1000)も使う。大きな方式変更なので v3.0.0。Codex が断ったら Sonnet のサブエージェントへ(`b6799b9`)。
- 分かったこと: WMShell の `moveToSideStage` で直接分割すると、比率は効くが仕切りのつまみとドラッグの起点が中央に残る。位置を決める shell 命令はない。タッチでの補正は SystemUI が落ちる(DividerView の NPE など)のでやめた。`switchSplitPosition` は、待ち状態がおさまってから送れば安全で、つまみも正しくなる。
- Task 292(`a2bf4db`): `DirectSplitScript`(逆向きの比率で作り、入れ替え1回)・`DirectSplitClient`・`DirectSplitResultReceiver`。split のテスト 80 件成功。実機で生成したスクリプトを system シェルから実行して 10/10、約 6 秒。
- 純正 RecentsActivity 経路(`beb44f4`、Codex の調査から): extra `setting_key_split_screen_l/r` を付けて開くと純正の `startTasks` を通る。5 比率すべて成功、起動済みなら 0.5〜0.65 秒。LAUNCHER の Activity がないパッケージ(YouTube・設定)を渡すと launcher3 が落ちる。フラグ `0x10008000` が必須。ドラッグの起点が中央に残るのは純正の方式も同じ。
- 判断(2026-12-07、ユーザー了承): R → S → Vendor の3段(`f0355ef`)。
- 実機のメモ: 2026-12-07 00:03 ごろ再起動してワイヤレス adb は 192.168.137.200:41321。試験用のファイルが `/data/local/tmp/ds/`・`/data/local/tmp/dt*.sh`・`/data/local/tmp/split.sh` に残っている(場面テストの後に消す)。試験のあと `persist.splitscreen.percent` が 2:3 のまま。
- 道具: `tools/direct-split/`(divider-fix-*.sh・reverse-switch-test.sh・recents-test.sh)。

## リファクタ第1弾 v2.3.13 (2026-12-06、**正式版(版89)・main に push・GitHub Release**)
- 実機確認(ユーザー、2.3.13-beta1): 開く途中の取消でホームに留まる・設定のリンク・パネル/ドックのボタンは OK。起動直後の自動オープンは boot_timeout(22:01:56 openForBoot → 22:01:57.5 純正分割を呼ぶ → 22:02:04 期限切れ)。以前からの問題で、今回の変更による変化ではない。ワイヤレス adb は再起動後 192.168.137.200:40185。
- APK: `build/releases/v2.3.13/`(SHA256SUMS.txt)。
- Codex に3観点(構造/重複/テスト・性能)で相談(`codex-ask`)。全面作り直しはせず、挙動を変えない小さな整理を順に。やらない: SetRunner の一括書き換え、app と panelhost の統合、HTTP/キャッシュの共通基盤、spike の一括削除、forkEvery の解除。
- Task 289(`4b599b4`): `positionAt(SessionSnapshot)` を `toNowPlaying().positionAt` に一本化 / 版を `gradle.properties` の `ylVersionCode`・`ylVersionName` に集約 / OkHttp 3依存をバージョンカタログへ / SetRunner の `lastSetIndex` 保存を `currentIndex` の setter に集約(5か所削除) / `DailyButton` 削除 / リンク設定のブラウザ照会を1回に。対象パッケージのテスト 796 件成功。
- Task 290(`f9017fc`、worktree): `BootSequence.goHome` が `timedOut` を受け取り、`AppGraph` の `"boot_timeout"` 文字列判定を廃止。boot テスト 23 件成功(1件追加)。
- 全テスト: 4,673 件中 1 件失敗(`PanelVisibilityTest.panelPositionAndMediaCollection_stopThenSyncLatestWhileOnlyStarted`、既知のタイミング依存)。同クラス `--rerun` で成功。`assembleRelease` 両方成功。
- 実機: ワイヤレス adb 192.168.137.200:43257 で両 APK を導入、2.3.13-beta1 / 88。ユーザー補助・通知アクセスは導入前と同じ。ホームの表示とクラッシュなしを確認。起動の自動オープンは再起動が要るのでユーザー確認待ち。
- 第2弾の候補(Codex 案・未検証): SetRunner の取消後ホーム復帰監視の分離、EdgeStripService の帯ごとの状態、PanelEnvironment の無線監視の分離、AppCatalog の一覧取得の一本化、ListsScreen の不要な無線監視とアイコン取得、LyricWindowTest の 14 件を JUnit へ、PanelVisibilityTest の切り分け。

## 雨予報の文言 v2.3.12 (2026-12-02、**正式版(版87)・main に push・GitHub Release**)
- ユーザー指定の文言に変更(Task 288、`5d6115c`): `N分後に雨がふります` / `あとN分で雨がやみます` / `1時間以上ふり続けます`。「雨の予報なし」は据え置き。
- 検証: `:app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.home.*' --tests 'com.gt8d.launcher.ui.layout.*'` 848 件成功。全テスト・ベータ・実機確認はユーザー判断で省略(文言だけ)。
- APK: `build/releases/v2.3.12/`。本体 SHA-256 `e5eb9dd5…ca83`、中継 `827d3303…2366`。
- 実機: 2026-12-02 にワイヤレス adb(192.168.137.200:37091)で両 APK を導入。版 2.3.12 / 87、base.apk の SHA-256 は公開物と一致、HOME は YLuncher のまま。
- 未解決・次: 雨のときの新しい文言の見た目を実機で見る(雨の日に)。

## UI 縮小(A 案)と現在地の天気 (2026-11-29、**v2.3.11 正式版(版86)を実機に導入・main に取り込み・push・GitHub Release**)
- 背景: 実車(RAV4)の主画面 1920x954・車の想定 density 213(GT8D は 238)で右のドックが収まらなかった。DHU を実車の値にする設定 `config/gt8d_rav4.ini`(DHU のフォルダー)を作成。
- モック: Task 275〜278(Codex、Product Design `$ideate`)で `docs/design/ui-compact/mock.html`・`proposal.md`。ユーザーは **A 案(全体を約 0.9 倍)** を選択。天気は文字なしのアイコンだけ。
- 実装: Task 279(A 案の寸法)、281(スクロールのテスト2件の枠を 320dp)、282(ホームのドックからホームとセット追加、パネルからセット追加を外す。ユーザー決定)、280(Open-Meteo の天気・気温・湿度、Yahoo! 気象情報 API の 60 分雨予報の取得)、283(時計の右に天気、設定 → 天気: Client ID・位置の許可・リンク付きクレジット)、284(天気の下にクレジット 5sp。ユーザーは提供元の社員で確認済み。天気の枠は最低 64dp で中身に合わせて伸びる。`weather_secrets.xml` をバックアップ・端末移行から除外)、285(取得に失敗したら 1 分後に取り直す、設定の天気の文字色)。
- 決まり: 取れない値は理由を問わず「-」。雨は 0.1mm/h 以上。座標は小数第2位に丸めて送る。Client ID はコードに書かず、アプリ専用の SharedPreferences `weather_secrets` に保存。
- 検証: 各 Task の範囲のテストはすべて成功(UI 1,134 件、天気・設定 188 件など)。全テストは未実施(main に入れる前に1回)。実機: ドックはホーム7・分割8の操作で「アプリ一覧」まで画面内。位置の許可は adb の `pm grant` で付与、Client ID はユーザーのファイルから adb の `input text` で入力(70 文字、一時ファイルは削除)。Open-Meteo(🌙 8℃ 43%)と Yahoo!(雨の予報なし)の表示を実機で確認。
- **全テスト(2026-11-29、`codex-verify`、Task 286 の後)**: 本体 Release 2,331 件・中継 Debug/Release 5 件ずつはすべて成功。本体 Debug は `PanelVisibilityTest.panelPositionAndMediaCollection_stopThenSyncLatestWhileOnlyStarted` の1件が `AppNotIdleException`(初回描画が 10 秒の待ちを超える)。Task 287 で Codex が調べたが原因は特定できず(まとめて流すと成功)。司令塔の比較: このクラス単独で、天気の前(`693258e`)も失敗(38 秒)、天気の後(`77b15ad`)は成功(15 秒)→ **天気と無関係の、以前からのタイミング依存のテスト**。本体 Debug を `--rerun` で流し直して **2,331 件すべて成功**。
- 実機の天気: 自宅では端末が Windows のホットスポット経由で、`api.open-meteo.com`(188.40.99.226)の 443 番だけ TCP がつながらない(Windows 本体・WSL からは可、他サイトや同じ IP の 80 番は可)。18:09 には同じ経路で取れていた。**スマホのテザリングにつなぎ替えると天気・気温・湿度も問題なく出た(ユーザー確認 2026-11-29)** → 自宅の経路だけの問題。
- 正式版: ユーザー承認(2026-11-29)で 2.3.11 / 86。本体 SHA-256 `d85f109f…f8f0`、中継 `995517ca…0468`(`build/releases/v2.3.11/`)。実機の base.apk と一致、HOME・位置の許可は維持。
- 未解決・次: `PanelVisibilityTest` の1件のタイミング依存(以前から)を直すかは未定。ホームのセットのカードと下の列の間の空きは「一旦そのまま」。実車で天気(5G)を確かめる。ホームのセットのカードと下の列の間の空きは「一旦そのまま」(ユーザー)。

## 実車ログの回収と端の帯の車切替ベータ (2026-11-29)
- 実車ログ `rav4_probe_20261128_115909.log` を自宅の DHU 接続(ワイヤレスデバッグ 192.168.137.200)で回収(端末内に残置、PC 側はスクラッチのみ)。
- **車(RAV4)が申告した主画面(sink id=7)**: 1920x1080/1280x720/800x480、60fps、H.264 BP。1920x1080 では `height_margin 126`(上下 63)= 有効 1920x954(GT8D の画面と一致)、**density 213**(real_density 171)、content_insets 0。GT8D 自身の density は 238 → **車の想定より約 12% 大きく描いている**。ドックが縦に収まらない件(上の節)の一因。ドック縮小の設計で考慮する。
- **メーター(sink id=8、CLUSTER)**: 1920x1080 のみ、`height_margin 360`(有効 1920x720)、density 155、content_insets 上 236・下 96・左右 680(地図を描ける中央は約 560x388)、UI_THEME_DARK。GT8D 側は使っていない(前節のとおり)。
- Task 274(`6d00ca1`、端の帯を縦に 64dp 以上なぞると車側へ)を **2.3.11-beta1(版81)** として release ビルドし、本体・中継とも実機へ install -r(HOME・ユーザー補助は維持)。端末の density 238 → 64dp ≒ 95px。
- **実機の場面確認(adb の `input swipe`、DHU 接続)**: ホームで左の帯を下へ・右の帯を上へ → どちらも `switchToCarScreen sent=true` → `AT#CB` が送られた。分割中(PanelActivity が前面)の右の帯・全画面 YouTube の上の左の帯 → `AT#CB`。縦 40px(約 27dp)→ 送られない。内側へ 250px → 従来どおり次のセットが開き、`AT#CB` は 0 件。設定アプリの上では帯が `isVisible=false`(設定アプリがほかのアプリの重ね表示を隠すため。Task 274 とは無関係の従来の動き)。
- 未確認: 車の画面が実際に純正へ切り替わる見た目と、なぞりやすさ(ユーザーに DHU・実車で確かめてもらう)。確認後に 2.3.11 正式版・main 取り込み(全テストを1回)。

## 実車確認の結果 (2026-11-28、RAV4・有線 AA、ユーザー報告)
- **A. メーター内地図**: 有線 AA で接続し、案内なしでも**メーターは黒くならなかった**(11:58 の写真で地図が表示されている)。a0call は不要だったので押していない。carprobe の要約: `Cluster sink: YES`・`Nav status service: YES`・Display types `[MAIN, CLUSTER]`・解像度 `1920x1080 / 1280x720 / 800x480`・`NAV_FOCUS: NO`・`Video sinks` 以降は画面外。ログは端末の `/sdcard/Download/rav4_probe_20261128_115909.log`(約 10MB、未回収。端末は車内)。**メーターの地図は純正ナビのもの**(ユーザー確認: GT8D で Google マップや他のナビを起動してもメーターは変わらない)。= 有線 AA 接続中も純正の地図が残り、ブラックアウトは起きない。GT8D からメーターへの映像は出ていない(車は CLUSTER を申告しているが、GT8D 側が使っていない)。
- **B. aameta**: ユーザー評価「全く問題なし」。車の画面に曲名(intro)・アーティスト(サカナクション)・進み具合のバーが出た(12:09)。日本語の化けなし。**2026-12-02 にユーザーが「オーディオ連携は完璧に機能した」と確認 → B は全項目確認済みとして扱う**(曲送り・一時停止/再生・つなぎ直し・アプリ名を含む。項目ごとの写真や記録はない)。
- **投影の遅延**: 実車ではほとんど遅延がなく、全く気にならない(ユーザーの体感。数値は測っていない。実車確認なので adb 経由の通信は使っておらず、DHU で adb が負荷になっていた件とは条件が違う)。
- **C**: 報告なし(未実施とみる)。
- **UI の気づき**: 車の画面は下に純正のエアコンの帯が常に出るため、AA の映像の縦が狭い。右のドックは縦スクロールで、末尾の「アプリ一覧」ボタンが画面外になっていた(写真)。ユーザー提案「ドックのアイコン等をもう少し小さく」。未着手。
- 次: 端末を回収したらログを読む(車が申告した画面の大きさ・映像シンク。メーターへ AA の地図を出す余地の参考)→ ドックの縮小を設計。aameta 常駐化(上の節)もこの後。
- **次の実車確認(2026-12-02 時点)**: B は確認済みなので外し、次の2つだけ。① v2.3.11: 右のドックが「アプリ一覧」まで収まるか(ホーム・分割)、端の帯の縦なぞりで車側(純正画面)に切り替わるか・なぞりやすさ、天気・気温・湿度・雨の予報が 5G(povo)で出るか ② C(Drive Mode Launcher): セット「Apple Music | Drive Mode Launcher」がフリードライブで分割に入るか(冷えた・温かいマップ)、パネルから押してフリードライブで開くか、普通の Google マップが普通の画面で開くか。A はブラックアウトが起きないため a0call・A1/A2 は不要。

## 有線 AA へ曲名・アーティスト・アルバムを送る aameta (2026-11-19、Task 273、**DHU で曲送りの追従を確認。実車は未確認**)
- 原因: MainAiBox は `AT#CQ1..4`(変わった項目だけ)→`CQ5` を送るが、`sdAutoReverse` は CQ5 でバッファを消すだけで車へ送らない。さらに `libSdAutoReverse.so` の `MediaPlaybackStatusEndpoint::sendMsgPlaybackMeta`(0x202844)は**メッセージ番号を誤って 0x8001(再生状態)で送る**(同じライブラリの `routeMessage` は 0x8003 を曲情報として扱う)。実引数の並びは (this, 曲名, アルバム, アーティスト, s4, bytes, len, 曲長ms, 評価)。
- `tools/aameta/aameta.c`(a0call と同じ ptrace 方式、`/system` 無改造): endpoint = `*(*(*(base+0x802d60)+0xc)+0x74)`、`+4` の準備フラグを確かめ、呼ぶ間だけ 0x2029de の `movw r1,#0x8001` の imm8 を 0x03 にして(このプロセスの私有ページだけ)、呼んだら戻す。`status`/`conn`/`send`。`tools/aameta/aameta-watch.sh`: `logcat -T 1` の `reportMediaInfo duration=…`(毎回4項目そろう)を保持し、`sendCQCmd=true`(=CQ5)で一組送る。`conn`(pid:endpoint)が変わったら(初回・つなぎ直し)その時の組を送り直す。Codex は ptrace を理由に実装を断ったので、Claude が実装した。
- DHU で確認(23:23): 「背を向けて寝る癖」→次の曲「藍の意味を」。MainAiBox は CQ4 と CQ1 だけ送り、watch が 60ms 後に `藍の意味を/Leina/tulip - EP` を送った。DHU の Song が切り替わり、Album/Artist も欠けなかった。DHU の窓は UTF-8 を Latin-1 で表示する(文字化けのバイトは UTF-8 と1バイトずつ一致)。
- 副作用: 最初の試し撃ち(0x8001 のまま)で、DHU の State/Source が `STOPPED / tulip - EP` に上書きされた。純正は音声の開始/停止のときだけ再生状態を送るので、一時停止→再生では戻らない。つなぎ直しで戻るはず(未確認)。
- 常駐: **ipv6guard v1.2(版3)** の起動時ワンショット(root)で、`/data/local/tmp/aameta` と `aameta-watch.sh` があり未起動なら watch を起動する。APK SHA-256 `e527b1fc…5a374a96`、GT8D に導入済み。落とし穴3つ(実機で確認して直した): ① `pgrep -f` が自分の `sh -c` の引数(パスを含む)に一致 → `logcat -v raw -s [M]ediaInfo:D` で判定 ② `{ … } … &` は外側の sh が adb の出力を握り `LocalAdb.shell` が終わらない → 単純コマンドだけ背景へ ③ adbd の cgroup(`/uid_0/pid_<adbd>`)に残ると `ctl.stop adbd` で消える → 起動直後に `/sys/fs/cgroup/cgroup.procs` へ移る。手動の試験で、すぐ戻る・二重起動しない・`ctl.restart adbd` 後も生存、を確認。**v1.2 で無線デバッグ OFF から再起動して確認(23:57)**: 起動時ワンショットで watch が起動(cgroup `0::/`)→ adbd 停止(`listen_addrs` 空)後も生存 → 再生で `send rc=0 why=cq5`、DHU に曲情報。
- YouTube も MediaSession 経由で届く(曲名=動画名、アーティスト=チャンネル名、アルバムは空)。DHU の窓は文字列を Latin-1 で表示する(1バイト `é` は正しく、UTF-8 の `é` は `Ã©`)。日本語は DHU では原理的に化ける。実車で確認する。
- **Source 欄にアプリ名を出す(2026-11-27、実装・DHU で確認)**: `aameta source <name>` を追加(当初の `play` は下の state に置き換え)。定数 `YouTube Music`(+0x721cbb、14 バイト、直後が `send navi audio` であることを照合)を対象プロセスの私有ページで書き換える(戻さない。デーモンが入れ替われば元に戻り、watch がつなぎ直しで再設定)。`play` なら純正の再生開始と同じ引数 `(ep, 名前, 1, 0, [0,0,1])` で `sendMsgPlaybackStatus`(+0x2026dc、先頭バイト照合)を呼ぶ。watch は曲情報を送った後に `dumpsys media_session` から再生中(無ければ一時停止中)のパッケージを取り、表で名前に変換(Apple Music / YouTube Music / YouTube(Morphe 版 `app.morphe.android.youtube` 含む)/ Spotify / Amazon Music、他はパッケージ末尾)。DHU で Apple Music ⇄ YouTube の切り替えで Source が追従することをユーザーが確認。
- **再生状態と再生位置を正しく送る(2026-11-27、DHU で確認)**: `sendMsgPlaybackStatus(ep, source, 再生位置[秒], shuffle, [repeat, repeat_one, 状態])`。状態は DHU で実測して **1=STOPPED 2=PLAYING 3=PAUSED**。純正は `auto_reverse_audio_start`(+0x1f9988)で 1(=STOPPED、再生中なのに)、`_stop`(+0x1fa324)で 3 を、位置 1 秒固定で送っていた。`aameta source` がこの 2 つの blx を `nop.w` にし(戻り値は未使用、元のバイトか nop を照合)、`aameta state <1|2|3> <秒>` を追加(`play` 引数は廃止)。watch は MainAiBox の `reportMediaInfoCr======== isPlay=… position=<ms>`(毎秒)から、状態の変化・巻き戻し・再生中は毎秒(`POS_SEC=1`)に送る。1 回 0.04 秒(実時間)。ユーザーが DHU で一時停止・再生・シーク・毎秒の進みを確認。
- **次の改善(実車確認の後)**: aameta を常駐させ、watch から FIFO で指示を流す形にする。2026-11-27 時点では毎秒 aameta を起動し、`/proc` の全プロセスからデーモンを探している(1 回 0.04 秒の大半とみる、内訳は未計測)。常駐ならつなぎ直しのときだけ探し直せばよい。ptrace で主スレッドを一瞬止める点は変わらない。
- **起動時に watch が消えていた件(2026-11-27)**: 14:23 の起動でワンショットは成功したが watch が無かった。子が自分で root cgroup へ移る前に adbd が止まり、巻き込まれた競合とみた(同時刻に init の `Untracked pid … received signal 9`。ただしこの記録は watch 以外でも出るので確証ではない)。**ipv6guard v1.3(版4)**: 背景に回す前に外側のシェルごと root cgroup へ移す。APK SHA-256 `e4fd4dfc…17bb27b`、GT8D に導入。再起動後、watch が `0::/` で生存し、曲送りで曲情報と Source が出ることを確認(14:48)。端末には旧版を `/data/local/tmp/*.bak-1119` で残してある。
- **Source 欄は純正が固定で「YouTube Music」**(2026-11-27): `libSdAutoReverse.so` の `auto_reverse_audio_start` 付近に定数 `YouTube Music`(0x721cbb)、`sendMsgPlaybackStatus(const char* source, int state, bool, bool, bool, int)` は名前を引数で受ける。DHU では Apple Music 再生中も常に YouTube Music。ユーザー確認: 本物の Android Auto では車の実機にアプリ名が出る=車は Source を表示する。直すなら aameta から再生状態も実アプリ名で送る(状態を誤ると停止表示を作るので慎重に)。11-28 の実車確認の結果を見て判断。手順書は `docs/car-test-2026-11-28.md`。
- ~~未確認: 別アーティスト・別アルバムへの曲送り(アプリの切り替えでは古いアルバムが残らないことを確認)、投影の切断→再接続、実車のメーター。~~ → 2026-11-28 の実車確認と 2026-12-02 のユーザー確認(「オーディオ連携は完璧に機能した」)で確認済み。

## Drive Mode Launcher を分割の行き先で開く (2026-11-19、**v2.3.10 正式版(版80)を GT8D に導入・push・GitHub Release 公開**)

- 2.3.10-beta1 の実機確認(Claude が adb で操作): Apple Music+DML(温・冷)、DML+パネルともフリードライブのまま分割。普通のマップを止めてから開くと普通の画面。初回の1回だけ Apple Music の中身が黒かった(タブを押すと出た。4回再現せず。Apple Music 側の一時的な描画とみる)。パネルから DML を押す操作は未確認。
- 全テスト: app Debug 2,297 件中1件(`PanelActivityTest.longPressAppList_inSplit_showsSettingsInPanel`)失敗→クラス単独の --rerun で33件成功(順番依存。Release 2,294 件・panelhost 各5件は成功)。本体 SHA-256 `d1752fcc…3927`、中継 `93aab297…791e`、`build/releases/v2.3.10/`。GT8D 上で一致を確認。
- 気づき: `enabled_accessibility_services` に YLuncher が無い(carsyso だけ)。PiP 解除(Task 268)を効かせるなら有効化が要る。

- ユーザーが Play の Driving Mode Launcher(`com.gatolabo.drivemodelauncher` 2.4)を導入。APK を調べた: 画面のない LauncherActivity だけで、`google.navigation:/?free=1&mode=d&entry=fnls` の VIEW をマップに送る(ライセンス確認つき)。YLuncher の meta-data は持たない。
- **Task 272**(`33b675d`): Task 264 の「普通のマップを常にフリードライブ」をやめた(`ActivityLauncher` の `tryMapsFreeDrive` を削除)。`MapsFreeDriveRedirects` は Drive Mode Launcher だけを「マップ+フリードライブ URI」の redirect にする(GPT Live と同じ扱い。マップが無ければ null)。Task 266/268/270/271 は残し、Drive Mode Launcher で効く。関連テスト 581 件成功。全テストは正式版の前に1回。
- 実機で確かめること: セット「X | Drive Mode Launcher」(冷えた・温かいマップ)、パネルから押す、普通のマップがフリードライブにならないこと。

## Google マップをフリードライブで開く (2026-11-18、**v2.3.9 正式版(版78)を GT8D に導入・push・GitHub Release 公開済み(Latest)**)

- Task 264: マップは `google.navigation:/?free=1&mode=d&entry=fnls` の VIEW で開く(`MapsFreeDrive`)。ホーム・パネルは `AndroidActivityLauncher` で、セットは `MapsFreeDriveRedirects` の redirect で。ユーザー決定: 常に free=1(案内中に開き直すと案内が切り替わるのは許容)。
- フリードライブ中のマップは自動で PiP に入るが、GT8D では PiP の窓が見えず、ユーザー補助の窓一覧にも出ないまま分割を妨げる。**端末側で `appops set com.google.android.apps.maps PICTURE_IN_PICTURE ignore`(初期化後は再設定)**。YLuncher のユーザー補助(PiP の判定)も有効化済み。
- Task 266: 幕が Safety で閉じた後に分割が整ったら redirect を遅れて送る(10秒まで)。Task 268: セットを開く前に PiP のアプリを解く(マップには効かないが、判定できるアプリ向けに残した)。
- 冷えたマップ(起動直後など)の試行錯誤: ready 直後に送る(beta2)は5回中3回、先にフリードライブで全画面起動してから分割(Task 269、beta3)は4回中2回で、分割が解ける・黒くなるが出た。Gemini の「onNewIntent 飲み込み」説も検証したが主因ではなかった。**Task 270/271: 冷えたマップは分割 ready から2.5秒後に1回だけ送る。パネルの位置が一時 null なら最大3秒待つ**(beta5 で冷えた状態から6回中6回成功)。温かいマップは従来どおり即送る。
- 未確認: 端末を再起動した直後の自動オープン(openForBoot)での実機確認(同じ処理を通る)。
- 確認: 全テスト 2,299 件成功、2.3.9 の APK の SHA-256 を GT8D 上で照合済み。

## Apple 単語同期歌詞の INVALID 対策 (2026-11-18、v2.3.8 公開)

- 事象: 「はいよろこんで」「それもいいね」など Apple Music 本体で単語同期が出る曲が `apple result accepted=false reason=INVALID` で破棄され、LRCLIB 行単位に落ちていた。仕様はユーザー提供の指示書。
- **Task 259**(`e74fe1e`): `TtmlParser` で行の重なり・同時開始、0ms 要素、親子境界のはみ出し、同時刻の隣接単語、空白だけの span、曲長+5秒、1桁時間・4桁以上の小数秒を受理。先頭単語が行より早いときは行の開始をそれに合わせる。Invalid は固定コード(`doctype/xml/limit/time-format/element-range/word-order/beyond-duration`)。`AppleLyricsClient` の INVALID に非機密 `detail`(`json/api-errors/data-shape/ttml-missing-or-large/ttml-root/response-too-large/exception` と上記)。歌詞関連 5 クラス 83 件成功。全テストは未実行(正式版にする前に1回)。
- **Task 260**(`0eda9b9`): 2.3.8-beta1 / 71。本体 SHA-256 `3936cf86…62e6`、中継 `781a1f08…e934`、`build/releases/v2.3.8-beta1/`。実機で2曲とも `accepted=true reason=OK`(lines=61 words=313 / lines=42 words=237)、ユーザー目視で単語同期 OK。
- **正式版**: 全テスト 2,278 件中 1 件失敗(`LyricsRepositoryTest.logsAmllFailuresAndLrclibSelection` の AMLL ログ期待値 `Invalid timing-or-limit`=Task 259 の理由コード化による想定内)→ **Task 262**(`7f6c562`)で `Invalid time-format` に更新、同クラス 44 件成功。**Task 263** で 2.3.8 / 72 の release ビルド(44秒)、`7da12fa`+タグ `v2.3.8-release`(ローカル)。本体 SHA-256 `55a8ff47…ceb9`、中継 `e2bd8bb6…7606`、`build/releases/v2.3.8/`(SHA256SUMS.txt・RELEASE_NOTES.md)。実機へ install -r、版・ハッシュ一致、HOME・通知リスナー維持、正式版でも `apple result accepted=true reason=OK lines=42 words=237`。
- **公開(ユーザー承認)**: `git push origin main v2.3.8-release`(507a951→6842041)→ gh.exe で下書き → 添付3件の digest がローカルと一致 → `--draft=false --latest`。https://github.com/munder-sa/YLuncher/releases/tag/v2.3.8-release
- 同日: ipv6guard v1.1(Task 258)。下の「ipv6guard v1.1 ワンショット化」を参照。

## Apple Music のジャケット・背景色の欠落対策 (2026-11-17、**v2.3.6 正式版(版68)を GT8D に導入・push 済み**)

- 事象: GT8D 起動直後に Apple Music を再生すると、ミニプレイヤーのジャケットと背景色が欠け、別ジャケットの曲に移ると直ることがある。仕様の出典はユーザー提供の指示書(Task 244/245 のテンプレート)。
- **Task 244**(`1aedb9f`): `[Artwork] meta ...`(Bitmap の有無・DISPLAY_ICON・URI のスキームのみ、同内容は抑止)と、ジャケット未取得パッケージのメディア通知の `largeIcon` 有無だけの `[Artwork] notif ...` を追加。
- **実機ログ(beta1、再起動直後、今回は再現せず)**: Apple Music はまず `bmp=null uri=ALBUM_ART_URI:https` を送り、約0.27秒後に同じ曲で `ALBUM_ART:256x256`(+`DISPLAY_ICON`)を送る。欠けるのはこの2回目が来ない場合と推定(Media3 が URI 単位で失敗を保持)。欠けた瞬間のログは未取得。
- **Task 245**(`0c7f066`): `ArtworkBackgroundHolder.remove` で、削除した画面より古い画面しか残らないとき抽出済みの色・進行中の抽出を保つ(パネルを閉じたとき停止中のホームの古い状態で巻き戻らない)。`rememberArtworkBackground` の条件付き早期 return を廃止。
- **Task 247**(`7e76584`): Bitmap が無く http(s) の画像 URL だけが **2秒** 続いたら `ArtworkFallbackLoader` で取得して `artwork` を補う。失敗はキャッシュせず 1.5s/4s で再試行+`NetworkCallback.onAvailable` で再試行。成功 3 件を LRU 保持、8MB 上限・最大辺 512px。DISPLAY_ICON 補完・通知 largeIcon 補完は、ログ上不要なので入れていない。
- テスト: `MediaWatcherTest` 16件・`ArtworkFallbackLoaderTest` 8件・`ArtworkBackgroundTest` 22件 成功。全テストは未実行(正式版にする前に1回)。
- beta2 の実機確認でユーザーが問題なしと判断 → 全テスト成功(失敗0)→ v2.3.5(版66、タグ `v2.3.5-release`)。
- **Task 250**(v2.3.6): `NET_CAPABILITY_VALIDATED` の立ち上がり(ネットワークごとに1回)でも画像を再取得(`ValidatedNetworkTracker`)。同じ曲で画像サイズだけ変わったときは再抽出中も前の背景色を保つ(`colorsFor` は抽出完了時のみ、`imageColorsFor` は同一曲なら引き継ぐ)。通知診断の抑止を回復・通知削除・切断で解除(`NotificationArtworkDiag`)。`positionAt` は位置 -1 で 0、更新時刻が未来なら補間しない。ユーザー提供の指示書から「全画面離脱で image を消す」は `sameArtworkDoesNotReextract` と矛盾するため除外。
- **Task 252**: Task 250 の「`positionUpdatedAt <= 0` なら補間しない」は、歌詞の UI テスト(時計 0 開始)を14件壊したので取り消した。全テスト成功(失敗0)→ v2.3.6(版68、タグ `v2.3.6-release`)。
- **v2.3.6 公開(2026-11-17 13:25 JST、ユーザー承認「Pushとリリースお願い」)**: 配布物 `build/releases/v2.3.6/`(本体 `7cd94578…8022`、中継 `a6d54e3c…0728`、非debuggable、証明書 `44d8c612…7f6d` は従来と同じ、実機 base.apk と一致)。GitHub Release `v2.3.6-release` を下書きで添付し、digest 3件の一致を確かめてから公開・latest。2.3.5 は Release を作らず、2.3.6 の本文に内容を含めた。gh は Windows 版(`/mnt/c/Program Files/GitHub CLI/gh.exe`、2026-11-17 ユーザーが導入・ログイン)。
- **次の一手**: 普段使いで欠けたら `adb logcat -d -s GT8D | grep Artwork` を採取(補完が効けば `meta ... bmp=null uri=ALBUM_ART_URI:https` の約2秒後に `extract start` が出る)。補完が効いていなければ原因を追う。

## Apple Music の歌詞が行単位しかない曲の対応 / carprobe Retry ADB (2026-11-17、v2.3.7 公開)

- **Task 254(v2.3.7)**: Apple Music が行単位(単語の時刻なし)の歌詞しか持たない曲で「歌詞なし」になっていた(実機 DYGL「All Tomorrows」で確認)。優先順位を Apple 単語 → AMLL 単語 → Apple 行 → LRCLIB に。`TtmlParser.parse(allowLineSynced)` が単語なし TTML を `LineSynced` で返し(AMLL は従来どおり)、`AppleLyricsResult` に `lineSynced`/`detail` を追加。行単位は30分キャッシュ、暫定表示は一時通信失敗で消さない。非対応理由は `apple result ... detail=<code>` でログ。実機で歌詞表示を確認(`source=APPLE_LINE` のログは logcat 周回で採取できず、他経路に歌詞が無いことから Apple 行単位と判断)。
- **Task 257**: carprobe に `Retry ADB` ボタン(`!rootAvailable && !busy` のときだけ有効)。初回 `adb: NO` や Finish 後に端末再起動なしで再プローブ。静的 Handler を遅延ホルダーに移し JVM テストで純粋ヘルパーを呼べるように(実機挙動は不変)。debug APK を GT8D へ導入済み、実車確認は納車後。
- **v2.3.7 公開(2026-11-17、ユーザー承認「OKすすめて」→「OK進めて」)**: 全テスト 4,526 件成功・失敗0。版 2.3.7 / 70。配布物 `build/releases/v2.3.7/`(本体 `0b5e4626…2a26`、中継 `1d86dcc4…e377`、非debuggable、証明書 `44d8c612…7f6d`、実機 base.apk と一致)。タグ `v2.3.7-release`、GitHub Release を下書き→digest 照合→公開予定。

## メーター内地図のブラックアウトとナビ連携の事前調査 (2026-11-15)

- **【外部調査メモのファクトチェック完了(2026-11-16)】** `docs/superpowers/spikes/rav4-arene-factcheck.md`(出典は同じフォルダの `rav4-arene-sources/`)。要点: ①a0call が送る `NAV_FOCUS_NATIVE=1` / `PROJECTED=2` は open-android-auto の `.proto` と一致(APK 静的解析由来で実機の実証ではない)。Phone からの NATIVE は仕様上の「解放」なので、フォーカスを持っていない GT8D では **`native` 単発の無反応は想定内。`toggle` まで必ず試す**(手順の順序は native→toggle のまま。native だけで戻れば自動化が最も簡単になるので、切り分けのため先に試す) ②CarPlay は本物の iPhone で未案内時もメーターに地図が出る+GT8D のブリッジが `altScreen` を申告 → CarPlay モードの暗転はこれが主因とみてよい(未実測、a0call は効かない) ③AA の未案内時の挙動は未確定 → 実車で「接続直後・案内なしで黒いか」を最初に記録。ログでは `InstrumentClusterStart`(0x8001)も見る ④復活手順の note は HE PRO ULTRA の記事(GT8D ではない) ⑤P3 Pro / R15 世代の仮説は外した。実車テスト手順そのものは変更なし。

- **【A0 ツール完成・DHU 実証済み、実車テスト待ち】** `tools/a0call/a0call.c`(ptrace で実行中の `sdAutoReverse` に `sendNavFocusNotifyCmd` を 1 回呼ばせる。何も書き換えない)。`native` / `toggle [ms]` / `status`。DHU で ID 13 の送出(`NAV_FOCUS_NATIVE`、`PROJECTED` → `NATIVE`)を GT8D のログで確認、クラッシュなし・投影維持。再実験(16:13・16:18)で、DHU のコンソールは無反応、クラスターウィンドウも変化なし(黒)。DHU は「送出できること」までの実証で、車の反応は実車でしか分からない。`com.estrongs.android.pop`(ES)がログを連発して logcat が数十秒で入れ替わっていたため、ユーザー承認で `pm uninstall --user 0` した(2026-11-15 16:23、`/vendor` は未変更、戻し方は spike に記載)。削除後に連発は止まった。`a0call` は `/data/local/tmp/` に配置済み。**実車手順(接続後 5 分)は spike の「A0 ツールの実証と実車テスト手順」**: ① `logcat -c` せずに丸ごと保存 ② サービス一覧の抽出コマンド(`DISPLAY_TYPE_CLUSTER`・`navigation_status_service` の有無) ③ 黒いときは `a0call native` → 効かなければ `toggle 800`/`3000` ④ 終了後はデバッグ OFF で通常モードへ(A0 は何も書き換えていないので戻す作業なし)。A1/A2(`/system` の書き換え)は、実車で A0 が効くと確認できてから。

- **【解決・実証済み(2026-11-15 夜、Task 242)】carprobe は abstract ソケット `gt8d-ipv6-guard` 方式で a0call を root 実行できる(`/system` 無改造)。** この端末の adbd は `service.adb.listen_addrs=localabstract:gt8d-ipv6-guard` により abstract unix ソケット `@gt8d-ipv6-guard` で素の(非 TLS)adb を開く(TCP 5555 は一切 LISTEN しない)。`ro.adb.secure=0`+Permissive なので、通常アプリが `LocalSocket`(ABSTRACT, 名前 `gt8d-ipv6-guard`)で繋ぎ `CNXN`(認証なし)→`OPEN shell:` すれば root(uid=0)。ユーザーの別アプリ `GT8D-IPv6-Guard`(`local.gt8d.ipv6guard`、`/mnt/f/YLuncher/GT8D-IPv6-Guard/`、repo 外)が実証済みで、その `LocalAdb`/`Bootstrap` を手本にした。carprobe の `AdbClient` を TCP→`LocalSocket` に差し替え、**接続を先に試し未起動時のみ** `setprop service.adb.listen_addrs localabstract:gt8d-ipv6-guard`+`ctl.restart adbd` で bootstrap(ワイヤレス ADB を無用に切らない)。`INTERNET` 権限は削除。コミット `(Task 242)`。**実機で正の経路を実証**: carprobe 起動で `adb: OK (uid=0 @localabstract:gt8d-ipv6-guard)`、`Run a0call status` で `OK (exit=0)`・`Controller=efb45bb0 ready=1`、セッションログ `/sdcard/Download/rav4_probe_*.log` 作成、ホスト ADB 維持(bootstrap 不要だった=ipv6guard が毎起動 socket を立てているため)。**要件: Finish と ipv6guard の競合** — ipv6guard の `guard.sh` 監視は adbd を再起動しないが、`Bootstrap.ensure()`(起動時・15分周期ジョブ・アプリ起動時に発火)は socket が落ちていると `ctl.restart adbd` する。よって carprobe の Finish で adbd を止めても ipv6guard 有効中は再有効化される。carprobe の Finish 画面/ログにその注記を追加済み(完全停止は ipv6guard で「自動適用を停止」)。**追補(締め作業)**: Finish を自己切断に強い構成へ修正。`settings put global adb_wifi_enabled 0; adb_enabled 0` は root が要るので adbd シェル越し(実機確認済み: これらは adbd も `@gt8d-ipv6-guard` も切らない)。**`service.adb.listen_addrs ""` と `ctl.stop adbd` は、Bootstrap と同じく通常アプリから直接 `/system/bin/setprop` で叩ける**ため、ADB シェル越しではなく**アプリ側 `ProcessBuilder`(`AdbClient.setPropertyLocal`)で `listen_addrs ""`→`ctl.stop adbd` の順**に実行。こうすると adbd 停止でソケットが切れても後続処理・UI 完了判定が `EOFException`/エラーにならず綺麗に閉じる(旧実装は `ctl.stop adbd` を ADB シェル越しに叩き自己切断でエラー表示になっていた)。`listen_addrs ""` 先行で adbd 再起動時の再 open も防ぐ。cold boot 直後の自己 bootstrap の確実性のため `AdbClient.waitForSocket` の待機を 8→15 回(約3s)に延長。コード上の最終確認: ①`adbd` 完全停止(`@gt8d-ipv6-guard` 未開放)から carprobe を開くと、`connect` は即 `IOException`(ハングなし)→ `setprop listen_addrs`+`ctl.restart adbd`+最大3s リトライ→接続、で**タイムアウトで固まらず繋がる**。②Finish は `service.adb.listen_addrs ""`+`ctl.stop adbd` で確実に停止(接続断は想定どおり成功扱い)。これで a0call を**車内(host 無し)でも**動かせる(ipv6guard が socket を立てる or carprobe が自己 bootstrap)。以下の旧「不成立」記録は loopback(TCP 5555)方式についての経緯。

- **【ipv6guard の adbd ライフサイクル改修(2026-11-15 夜、投影遅延対策)】** 投影遅延の真因は `local.gt8d.ipv6guard` が起動時に `adbd` を立てて止めず、車載 USB モードで adbd が `FUNCTIONFS_BIND` リトライを回し続けること。`GT8D-IPv6-Guard/` のソースを改修(`Guard.java`/`Bootstrap.java`): ① **root 不要の事前チェック** `guardEffectiveNoRoot()`=通常アプリが `/system/bin/ip -6 rule show` を読み(uid 10208・untrusted_app・Permissive で可能)、ルール `32000: from all unreachable` があれば **adbd に一切触れず終了**(apply/status とも)。② 剥がれていたときだけ従来どおり bootstrap で adbd 起動→適用し、適用後に **自分で起こした場合のみ**(`adbdWasUp=Bootstrap.listening()` が false)かつ **`adb_wifi_enabled != 1`** のとき `setprop ctl.stop adbd`。③ 監視 `guard.sh` は PPID=1(init)で adbd 停止後も生存(実機確認)。元の署名鍵 `GT8D-IPv6-Guard/guard-signing.p12`(gitignore)+`build.ps1`(Windows PowerShell)でビルドし `install -r` 済み。**実機で確認**: ルール有り時は全トリガー(boot/job/app)が `already effective (adbd untouched)`=adbd を起こさない。ルール剥がれ時は再適用し新監視を起動。adbd が既に起動中(無線デバッグ中)なら `adbd was already running; left untouched`=停止しない(carprobe 使用中の横槍防止)。→ **carprobe の Finish 後も、ルールが残っていれば ipv6guard は adbd を再起動しない**(主眼を達成)。車内(adb_wifi!=1)での「起動→適用→即停止」は events.log に `adbd stopped (self-started, car mode)` が出る。ソース: `GT8D-IPv6-Guard/src/local/gt8d/ipv6guard/`。
- **【ipv6guard v1.1 ワンショット化(2026-11-18、Task 258、`1f7044e`)】上記 11-15 版を置き換え。** `guard.sh` 常駐ループを全廃(11-18 の実機 guard.log 15 起動分で rule 32000 は起動ごとに1回入れれば消えないと確認済み)。非 root の `rulePresentNoRoot()` でルール有りなら adbd に一切触れない。無いときだけ `Bootstrap.begin` で `listen_addrs=localabstract:gt8d-ipv6-guard`+`ctl.restart adbd`→root で `rule add` のみ→`Bootstrap.end` で `listen_addrs ""`+`ctl.stop adbd`(無線デバッグ ON なら restart、最初から待受中=carprobe 使用中なら何もしない)。旧 `/data/local/gt8d-ipv6-guard` はワンショット時に削除。**APK** v1.1/2、SHA-256 `129281dc…bdbc4440`、署名証明書 `70331f95…b337a500`(旧版と同一)、ビルドは `GT8D_GUARD_KS_PASS="$(cat ~/.gt8d_guard_kspass)" WSLENV=GT8D_GUARD_KS_PASS powershell.exe -File F:\YLuncher\GT8D-IPv6-Guard\build.ps1`。**実機で確認(無線デバッグ OFF で再起動)**: events.log に `bootstrap: configured…`→`socket ready`→`listen_addrs cleared`→`adbd stopped`→`GUARD_ONESHOT_OK`(09:57:13→14、約1秒)、以降のトリガーは `rule present (adbd untouched)`、rule 32000 有り・旧ディレクトリ消滅・`listen_addrs` 空。**→ 起動時に `@gt8d-ipv6-guard` socket は残らない。carprobe は自己 bootstrap で接続する(Task 242 で実証済み)。** **ユーザー目視(11-18)**: Apple Music「新着」即表示・DHU の High latency 警告なしで OK。起動直後に若干の遅延感あり(当時 uptime 3 分・load average 4.6〜5.4、起動直後の負荷と推定。無線デバッグ ON 中も adbd が動くので、評価はオフで)。

### 実車テスト手順(carprobe の DHU 画面だけで a0call。PC 不要)

**目的**: 実車で、メーター内地図のブラックアウト時に a0call で NAV フォーカス(ID 13)を送り、復帰するか確認する。併せて実車のサービス一覧(クラスター用シンク/ナビサービスの申告)を記録する。a0call は何も書き換えないので、終了後に戻す作業はない。

**事前準備(自宅で設定済みを確認)**:
- `RAV4 Probe`(`com.gt8d.carprobe`)導入済み。`GT8D-IPv6-Guard`(`local.gt8d.ipv6guard`)v1.1 導入済み・自動適用 ON(起動時にルールだけ入れて adbd を止める。socket は残さない。carprobe は開いたときに自分で socket を立てる)。`a0call` が `/data/local/tmp/a0call` にある。
- 実車持ち込みは**有線 AA モード(`cp_aa=2000`)**が基本方針。ワイヤレスデバッグは不要(carprobe は端末内 socket を使う)。

**車内の手順(ユーザー確定版、2026-11-16)**:

各段階で、**メーター全体の様子(地図が出ているか・黒いか・他の表示)をメモ**し、写真を撮る。carprobe の画面は操作ごとにスクリーンショット(SS)を取る。

1. **純正の状態を確かめる(GT8D は挿さない)**: 車と iPhone をテザリングで繋ぐ(**CarPlay にはしない**)。メーターに純正ナビの地図が出るかを確認する。
   - 事前に iPhone で、この車の CarPlay を無効にしておく(設定 > 一般 > CarPlay > この車)。ペアリング済みだと、テザリングや Bluetooth の接続をきっかけに無線 CarPlay が自動で始まり、その時点でメーターが黒くなることがある。
   - メーターの表示設定を地図(ナビ)にしておく。ルート案内はしない。
   - CarPlay が一瞬でも先に繋がると黒が残り、2 の結果が「有線 AA だけで黒くなったのか」区別できなくなる。黒が残っていたら、CarPlay を切ったまま純正ナビで案内を開始→終了する(note の復活手順)などで純正地図に戻してから 2 に進む。
2. **GT8D を有線 AA で繋ぎ、メーターが暗転するかを確かめる**: GT8D を USB に挿す → 起動と有線 AA の投影が安定するまで待つ。**ルート案内なし**のまま、メーターの地図が黒くなるかを記録する(ワイヤレスデバッグは不要。この時点では adbd は止まっている)。
   - **暗転しなければ**: 結果を記録して、念のため 3 の `Save Boot Log & Services`(サービス一覧の記録)だけ行い、Finish へ。
3. **暗転したら carprobe**: GT8D で **RAV4 Probe** を開き、上部が **`adb: OK (uid=0 @localabstract:gt8d-ipv6-guard)`** になることを確認(NO のときは数秒待って再度開く/ボタンを押す。carprobe は socket 未起動なら自己 bootstrap する)。次の順に押し、**それぞれ SS を取る**:
   1. `Save Boot Log & Services`(暗転した状態の記録) → SS
   2. `Run a0call status` → SS → `Save Boot Log & Services` → SS
   3. `Run a0call native` → メーターを見る → SS → `Save Boot Log & Services` → SS
      - **ここで地図が戻ったら**: 戻った時刻と、戻った状態が続くか(1 分ほど)をメモする。toggle は黒い状態から試さないと意味が無いので、USB を抜き挿しして再び黒くしてから(黒くならなければそれも記録)次へ。
   4. `toggle 800ms` → メーターを見る → SS
   5. `toggle 3000ms` → メーターを見る → SS
   6. 最後にもう一度 `Save Boot Log & Services` → SS(toggle の送信と、その後の受信の記録を残すため)
4. **終了**: `Finish & Disable ADB` を押す(adbd を止める。ipv6guard v1.1 はルールが残っている限り adbd を再起動しない)。

**ログの残り方**: `Save Boot Log & Services` は押すたびに新しいファイル `/sdcard/Download/rav4_probe_<日時>.log` を作り、全ログとサービス要約を保存する。a0call の結果は、直前に作ったファイルに追記される。自宅で全ファイルを回収する。

**要約の見方**(`Save Boot Log & Services` を押すと画面に出る): **Cluster sink YES/NO・Nav status service YES/NO・解像度一覧・NAV_FOCUS の有無**(= 実車がクラスター用シンクやナビサービスを申告しているかの肝。これで A1/A2 が効く余地があるか分かる)。**要約の追加行(Task 243、2026-11-16)**: `Video sinks: N`(映像サービスごとに `id / display_id / type / 解像度`)、`Secondary video: YES/NO`、`Nav status endpoint: exist/not found/?`、`Nav status events: N`(+最大 3 行の見本)。**読み方と誤判定の注意**: ①**`Cluster sink` ではなく `Secondary video` で判断する。** `Cluster sink` は `DISPLAY_TYPE_CLUSTER` の文字列の有無だけで、`display_type` を付けない第 2 映像シンクだと NO になる。`Secondary video` は映像サービスが 2 つ以上・`display_id` が 0 以外・MAIN 以外の type のどれかで YES(重複出力は id で除き、後の完全な方を採用)。`?` は省略された値(protobuf の初期値 0 = MAIN / display_id 0 の可能性)。②**`InstrumentClusterStart`(0x8001)と映像の第 2 チャネルは別系統。** 0x8001 は右左折メタデータ用のナビ状態サービス上の合図で、地図タイルの映像とは別。`type:32769` は入力チャネル(channelId:3)でも大量に出るので文字列検索しない。`Nav status events` は `NavigationStatusEndpoint` の受信処理の記録だけを数える(実車で受信したときのログの文言は未確認。見本の行で確かめる)。③**要約は押した時点のログから作る。** 車がメーター表示を始めた後のナビ状態の受信を見るには、黒くなった後や a0call の後にもう一度 `Save Boot Log & Services` を押す。
**ボタンの中身**: `Run a0call status` は送らずに状態だけ見る(`Controller=… ready=1` なら送れる状態)。`native` は `NAV_FOCUS_NATIVE` を 1 回送る(画面に `number=13`/`focus_type` の送出ログ=送った証拠)。`toggle` は `PROJECTED`→(待機)→`NATIVE`。GT8D はフォーカスを持っていないので、`native` だけの無反応は想定内で、toggle まで必ず試す。a0call は何も書き換えないので、終了後に戻す作業はない。

**報告してほしいこと**: ① 純正状態(1)でメーターに地図が出たか ② 有線 AA を繋いで(2)、案内なしで黒くなったか ③ native / toggle 800 / toggle 3000 のそれぞれで地図が戻ったか(戻ったなら、それが続いたか) ④ 各段階のメーターのメモと写真、carprobe の SS ⑤ 回収した `rav4_probe_*.log` 全部。要約の `Secondary video` が NO(映像は 1 つだけ)なら、車はメーター用の映像を求めていないので、黒の原因は別の所にある可能性が高い。

- **【旧経緯・参考】carprobe の loopback ADB(TCP 5555)方式は、この端末では構造的に不成立(2026-11-15 夜)。上記 abstract ソケット方式で解決済み】** 実機で決定的に確認: **(1) この端末の adbd は、どのモードでも素の TCP `:5555` を LISTEN しない。** classic モード(`adb_wifi=0`・`persist/service.adb.tcp.port=5555`・adbd は `running`)でも `ss -ltnp` で `:5555` は 0 件(0.0.0.0 にも loopback にも無し。system の別 cgroup から採取、adbd 再起動に耐えた確実な結果)。`adb_wifi=1` では TLS の一時ポートだけ、車載 USB モードでは USB FFS(`FUNCTIONFS_BIND` 待ち)に張り付く。= carprobe が繋ぐ先の `127.0.0.1:5555` は開かない(DHU でも `ECONNREFUSED` を確認)。「停止でシェルが切れただけ」ではなく構造的。**(2) ベンダーの `com.carsyso.main` の `ACTION_EXECUTE_SH`(usb-toggle 方式)は uid=1000(system)・`u:r:system_app:s0` で実行**(ブロードキャストで `id` を実証)。root ではない。a0call は root 専用の sdAutoReverse を ptrace するため system では不可。さらに system は `/system/xbin`(`drwxr-x--- root shell`、0750)に入れず `sdsu_no`(setuid root)にも到達できない(昇格経路なし)。**結論: この端末で「アプリから root」を得る手段は、USB/ワイヤレスの adb(host が必要)以外に無い。車内(host 無し)では a0call を起動できない。** 有用な副産物: `ACTION_EXECUTE_SH` は adbd と別 cgroup なので、ここから `settings put adb_wifi_enabled 0/1`+`ctl.restart adbd`+`ss` を叩けば adbd 再起動に巻き込まれず、`adb_wifi=1` への自己復帰も効く(mDNS 再広告に数十秒)。**次の判断**: 車内で a0call を動かすには root 起動の仕組みが要る → (A) 起動時に動く root サービス/デーモン(init か `/system`/`/vendor` の .rc = A1/A2 相当、要ユーザー承認・verified boot の remount)で a0call を自律実行 or トリガーファイル監視、carprobe はトリガー UI に縮小 / (B) 車内に小さな host(予備 Android+adb、SBC 等)を持ち込む / (C) ベンチ(DHU)確認のみに留める。loopback 版 carprobe の実装(`6e38286`)は技術的には正しいが、この HW では無効。方式の選択はユーザー決定待ち。詳細は spike の「carprobe — 診断結果」。

- **【carprobe = DHU 画面だけで a0call を叩く検証アプリ。loopback ADB 方式へ差し替え完了・実機導入済み(ただし上記の通りこの HW では 5555 が開かず無効)】(Task 241、2026-11-15)** 通常アプリ UID から `sdsu_no`/`su` は SELinux(su ドメイン)で拒否されたため(Task 240 の root シェル方式は不可)、`tools/carprobe` を **端末内 loopback `127.0.0.1:5555` の開発者 ADB(`ro.adb.secure=0`・認証なし)へ標準 ADB プロトコル(`CNXN`→`OPEN shell:`→`WRTE`/`CLSE`)で繋ぐ最小クライアント `AdbClient`** に差し替えた。`RootShell.java` は削除。`AndroidManifest` に `INTERNET` を追加。終了コードは `shell:` v1 に無いので末尾マーカー `__CARPROBE_EXIT__$?` で回収。コミット `6e38286`(未 push)。検証: `testDebugUnitTest` 12件成功(AdbMessageTest 8 + ServiceSummaryTest 4)、`assembleDebug` 成功、APK `tools/carprobe/build/outputs/apk/debug/YLuncherCarProbe-debug.apk` を実機へ `install -r`、`INTERNET` 付与確認。**重要な実機知見**: `adb_wifi_enabled=1`(ワイヤレスデバッグ=TLS)の間は adbd が TLS ポートだけを開き `persist.adb.tcp.port 5555` を無視する。アプリが使う 5555 を開くには **クラシック ADB モード(`adb_wifi_enabled=0`+`persist/service.adb.tcp.port=5555`+adbd 再起動)** が必要で、これは実車(ワイヤレスデバッグ不可)の本番条件そのもの。ユーザー承認(2026-11-15)で切り替え済み。この端末の classic adbd は **5555 を loopback 限定でバインド**するため、ホスト(PC)からは 5555 へ繋がらず、その時点でリモート adb は全経路(ネットワーク・USB)不通。= ネットワークに晒さない安全な状態で、端末内 `127.0.0.1:5555` は開=アプリは動く。**正の経路(`adb: OK (uid=0 @127.0.0.1:5555)` とボタン動作)の確認は DHU 画面でのタップで行う(ユーザー操作)。** `Finish & Disable ADB` ボタンは実車テスト完了時にユーザーが押す前提で、その時点では 5555 を開いたまま終える。負の経路(5555 未開放時の `ECONNREFUSED` 表示・ボタン無効化)は画面で確認済み(`/tmp/.../carprobe-241-loopback-closed.png`)。詳細は spike の「carprobe(DHU 画面用の検証アプリ)」節。

- **【クローズ撤回 → 解決策 A の掘り下げ(設計のみ、ユーザー指示)】** `Controller::sendNavFocusNotifyCmd(int)`(`0x201308`、呼び出し元なし)は ID 13 の `NavFocusRequestNotification` を作り、**引数 0 で `NAV_FOCUS_NATIVE`(1)、0 以外で `PROJECTED`(2)**。`Controller* = *(*(g+0xc)+0x9c)+0xd30`。`[this+4]` 下位バイトが 0(バージョン交渉前)だと黙って戻る。ナビのサービス申告は見ていない。フック方式は spike の「解決策 A の掘り下げ」に比較表(A0 実行中の一時呼び出し / A1 `LD_PRELOAD` / A2 バイナリパッチ)。**実機は書き換えていない**。**効く保証は無い**(GT8D は NAV フォーカスを一度も要求しておらず、NATIVE を送っても変わらない可能性が高い)。実機の書き換えは、ユーザーの承認後。先に実車のサービス一覧の記録と、A0 での効果確認を勧める。DHU の `focus nav` の実測は、コンソールでの確認待ち。

- **【クローズ】(2026-11-15、ユーザー指示)**: UI 未設置(純正画面への復帰は Dock の「Car」= `com.ds.backcar` で運用)。`VendorBridge.switchToCarScreen()` / `carHomeAvailable` は内部 API として保持(テスト済み、将来のカーテン等からの直接復帰用)。**有線 AA モード(`cp_aa=2000`)を実車持ち込みの基本方針**とする。DHU のクラスター設定での実測は、クラスター用シンクが申告されなかったため「無視する」ところまでは未確認(クラッシュ・異常なし)。未確認事項は実車でのサービス一覧の記録(spike の「クローズ記録」)。

- **追記(Task 239)**: `VendorBridge.switchToCarScreen()` / `carHomeAvailable` を実装済み(コミット済み・未 push、呼び出し元は未設置)。通常アプリからの `AT#CB` 送信を実機で確認。小アプリ `:carback` は、プリインストールの「Car」(`com.ds.backcar`)と重複するため削除した。YLuncher 内のボタンは未決。詳細は spike の「実装」節。

- **担当: Claude**。ユーザーの依頼(「code_artifact.md を読んで調査方針に従って調査。調査だけ」)で、方策書の Step 1〜4 を読み取りだけで実施。端末・アプリ・コードは変えていない。詳細は [記録](superpowers/spikes/meter-map-nav-bridge.md)。
- **Android Auto モードのデーモンは、ナビのフォーカス要求を送っていない**(`Controller::sendNavFocusNotifyCmd` は呼び出し元なし。DHU 接続の記録でも 0 件)。方策書の Phase 1(プロパティで抑止)は対象が無い。フォーカス系のプロパティも無い。
- **純正画面への切り替えは `AT#CB`**(`com.suding.main.ACTION_EXECUTE_AT_CMD`、extra `extra_at_cmd`)。デーモンが映像のフォーカスを NATIVE で要求する。AIDL の `requestSwitchOriginalMpu` は実体が空。試し撃ちは未実施(ユーザーの了承待ち)。
- **Google マップの右左折の連携は MainAiBox に実装済み**(`MapNotificationListenerService` → `AT#CW`/`AT#CX`)だが、受けるのは有線 CarPlay のデーモンだけ。実機では無効(設定 `setting_key_send_navi_info_to_car` 未設定、通知リスナー未許可)。
- ブラックアウトの原因は未確定。仮説は「車がメーターの地図枠を投影側のクラスター表示に渡し、GT8D が何も送らない」。
- **`AT#CB` の試し撃ち(ユーザー承認、12:24)**: デーモンが `VIDEO_FOCUS_REQUEST`(NATIVE)を送り、DHU が NATIVE を返して映像が止まった。切断なし(接続・USB・DHU とも維持)。`VendorBridge.switchToCarScreen()` の仕様案を記録に書いた。DHU の画面が車側の表示になることはユーザーが目視で確認。通常アプリからの送信は未確認。試し撃ちの後、DHU は車側の画面のまま(戻すのは DHU の `focus video on`)。
- **クラスターの実測は未実施**: ユーザーの再接続の連絡後も、DHU は 11:40 起動の `gt8d_1080p60.ini` のままで、GT8D 側に新しい接続の記録が無かった。DHU の `instrumentcluster = true` はナビ状態のサービスだけで、メーター用の映像シンクは `[display]` + `displaytype = cluster` が要る(`gt8d_cluster.ini` を更新済み)。
- 静的解析では、デーモンの映像シンクは display_id の一致するものだけを採用し、クラスター用のシンクには応じない見込み。CarPlay のブリッジは `altScreen`(メーターの地図対応)を自分から申告しており、CarPlay モードはブラックアウトを避けやすい構造ではない。右左折の連携は有線 CarPlay だけ。
- **次の一手**: (1) DHU を終了 → USB 抜き挿し → `-c config\gt8d_cluster.ini` で起動し、記録を読む (2) 実車ではテザリング経由のワイヤレスデバッグでサービス一覧を取る (3) `switchToCarScreen()` の実装はユーザーの指示待ち。
- 解析に使ったバイナリ・APK はスクラッチ領域(リポジトリ外)。`code_artifact.md` はユーザーのファイルで未追跡のまま。

## v2.3.4: ドックのステータスを独立カードに、SIM の電波を表示 (2026-11-10)

- **担当: Claude**。ユーザーの依頼(ステータスに SIM の電波を足す・大きくする・下の空きを使う)にモックの 4 案を出し、ユーザーが「C 案」(ステータスを別カード、2 段、30dp)と「分割時のドックも一緒に」を選んだ。モック: https://claude.ai/artifact/SwQHZ7G3VnZm5sj7QinpFr
- ブランチ `dock-status-card`。Task232(d79f934): `Dock` を「ステータスのカード 88×80dp + 間 8dp + アプリのカード(中だけスクロール)」に。上段は SIM のバー(自前の ImageVector、4 本)+ 回線の種類(5G/4G/3G/2G。`TelephonyDisplayInfo` の NR_NSA/NR_ADVANCED も 5G)、下段は Wi-Fi・BT(20→30dp)。SIM なし・機内モード・圏外を出し分け、電話機能が無ければ上段を出さない。権限は `READ_BASIC_PHONE_STATE`(通常の権限)だけ。監視は `TelephonyCallback`(SignalStrengths + DisplayInfo)で、見えている間だけ(既存の `observeVisibleRadios` と同じ寿命)。`Dock` はホームと分割のパネルで共通なので両方に効く。
- テスト(codex 実行): `ui.panel.*` 203件・`ui.layout.*` 599件、すべて成功。既存テストの期待値は変えていない(`PanelEnvironmentTest` の `host()` に既定値つき引数を足しただけ)。
- Task233(842ecea): 両 **2.3.4-beta1 / 60** を release ビルド(1分32秒)。`build/releases/v2.3.4-beta1/`(本体 `79e154c1…8935`、中継 `cbcfd536…0d4a`)。実機へ install -r 済み、`READ_BASIC_PHONE_STATE` は granted、HOME・通知リスナー・ユーザー補助は維持。本体は speed-profile に compile。
- **実機の確認(画面を撮って確認)**: ホーム・分割(セット 4、パネルが左)とも、ステータスのカードに「3 本・5G」と Wi-Fi・BT が表示された。KDDI の LTE+NR_NSA が 5G として読めている(許可画面なしで回線の種類が読めることを確認)。入れ直し直後の初回の分割だけ 4.1 秒かかって「開くのに時間がかかっています」が出たが、続く 2 回は 1.2 秒・0.5 秒で正常(`waitBoth ready`)。
- **分割中のパネルの上の帯(同日、ユーザー報告)**: 高さ 36px・`#303030`(Theme.Material のウィンドウの背景)。原因は、分割中 WindowManager がステータスバーを強制的に消費させる種類にし(AOSP `InsetsPolicy.updateSystemBars`、実機の InsetsState でも `statusBars … flags=FORCE_CONSUMING`)、標準の枠(`screen_simple.xml` の `fitsSystemWindows="true"` の LinearLayout)がそれを上の padding にしていたこと。AppCompat の枠の YouTube などは上まで描けている。
  - Task234(`enableEdgeToEdge`)は効果なし(実機で content は `0,36-` のまま)。Robolectric ではこの押し下げを再現できない(1 回目の委譲で確認)。
  - Task236(e9903e9 の親コミット): `enableEdgeToEdge` を戻し、`setContent` の直後で `android.R.id.content` の親の `fitsSystemWindows = false` + `requestApplyInsets()`。テスト 1 件追加(変更前は落ちることを確認)、PanelActivityTest 33 件成功。
  - 両 **2.3.4-beta3 / 62**(Task237、`build/releases/v2.3.4-beta3/`、本体 `60897003…00eb`、中継 `228e8a00…a0`)を実機へ。分割中のパネルの content が `0,0-1137,1080` になり、上端の色もパネルの背景になった(帯が消えた)。ホームは変化なし。
  - パネルが右の分割では、システムの右上のアイコン(Wi-Fi・4G HD・電波)がドックのステータスのカードの上端に重なった。分割中はステータスバーが強制表示(InsetsPolicy の forcedShowingTypes)でアプリからは隠せないため、ユーザー承認(「おｋ 消して」)のうえ端末の設定で消した: `adb shell settings put secure icon_blacklist clock,rotate,headset,wifi,mobile,airplane,battery`(wifi・mobile・airplane だけでは電池の「?」が出たので battery を追加。設定を書くと、メーカーの既定で隠れていた左上の時刻も出たので clock を足し、AOSP の既定の rotate・headset も残した)。ホーム・パネルが右の分割とも右上に何も出ないことを画面で確認。端末に保存され、再起動後も残る(未確認)。戻すときは `adb shell settings delete secure icon_blacklist`。アプリのコードは変えていない。
- **v2.3.4 公開(2026-11-10 11:37 JST、ユーザー承認「Pushしてリリースしましょう」)**: dock-status-card を main へ fast-forward。全テスト(test assembleDebug、24分)で app Debug/Release 各2,224件+panelhost 各5件、計4,458件成功・失敗0。Task238 で 2.3.4 / 63(b0759b2)。両APKとも非debuggable、証明書 `44d8c612…7f6d` は従来と同じ。配布物 `build/releases/v2.3.4/`(本体 `f63baa78…af6`、中継 `a60b5de6…c80`)。実機へ入れ、base.apk のハッシュ一致を確認。main とタグ `v2.3.4-release` を atomic push(ls-remote で確認)。GitHub Release ID 439881171 は下書きで添付し、digest 3件の一致を確かめてから公開、latest と一致。WSL の名前解決が断続的に失敗したので、再試行で通した(設定は変えていない)。
- **起動時に電力不足で落ちる(同日、原因を確認)**: DHU 用に PC へ USB でつないだまま起動すると、24〜30 秒おきに再起動を繰り返した。カーネルの記録に `Power-off reason: Triggered from UVLO (Under Voltage Lock Out)` と `Power-on reason: SMPL (Sudden Momentary Power Loss)`(PMIC 2 つとも)。11/8 の「USB 接続中の再起動ループ」も同じ原因とみる。起動直後の約 3 分で 147 個のプロセスが立ち上がり、load は約 8。後から入れたアプリでは 18 個(Prime Video・Netflix・Firefox・ES・Apple TV・純正 YouTube・Brave・NewPipe・ChatGPT など)。ユーザーが使わないアプリを自分で削除する。対策の本命は給電の強化(電源付きのハブなど)。YLuncher のコードの問題ではない。
- **DHU の解像度とフレームレート**: 1920×1080 の要求では地図のドラッグ中に約 19fps・遅延あり、1280×720 では約 25〜26fps・遅延なし(ユーザーの体感)。GT8D 側は要求に合わせて縮めて送るので、YLuncher の見た目は同じ。実車が要求する解像度は未確認(実車で GT8D の記録から読む)。DHU を起動し直すときは USB の抜き挿しが要り、起動も 2 回要ることがある。
- **原因の確定(ユーザーが確認)**: 電源付きの USB ハブで給電しながら PC につなぐと、PC とのハンドシェイクのときに給電が途切れて落ちる(記録の SMPL=一瞬の停電と一致)。ハブの給電をやめて PC だけにつなげば起動する。
- **投影の遅延は adb が原因(ユーザーが確認)**: USB デバッグとワイヤレスデバッグを両方オフにすると、DHU の 1920×1080・60fps(`gt8d_1080p60.ini`)でも遅延なし。オンのときの約 19fps・遅延は、デバッグを有効にした状態の影響(推定: USB の構成に adb が無いのに adbd が USB の口を開き直し続ける記録 `UsbFfs … timed out while waiting for FUNCTIONFS_BIND, trying again` が頻繁に出ていた。ワイヤレス adb の通信や、計測のための logcat・top も負荷になる)。したがって**投影の滑らかさ・遅延の評価は、デバッグをオフにして行う**。adb で測った fps は実車の目安にならない。
- **DHU で車側の画面に切り替えて戻すと遅延が増える(同日、調査)**: DHU の `focus video off` → `on` の後、DHU 自身の表示で遅延が約 170ms → 約 240ms(`High latency detected`)。DHU を閉じて USB を抜き挿しすると戻る。GT8D 側の記録(GT8D の中で logcat をファイルに書かせて取得)では、`VIDEO_FOCUS_NATIVE` で `MEDIA_MESSAGE_STOP`・エンコーダーの片付け(`Component Deinit`)、`VIDEO_FOCUS_PROJECTED` で `MEDIA_MESSAGE_START`・エンコーダーを作り直し。設定は最初の接続と同じ(H.264 High、1920×1080、`configuration_index: 0`)。画面の取り込み(SurfaceFlinger の `MirrorRoot`)も作り直されて 1 つのまま(漏れなし)。GT8D 側は正しく止めて作り直しているので、遅延の増加は DHU 側(受け取りのバッファーなど)の可能性が高い(未確定)。実車で同じ操作(純正の画面に切り替えて戻る)をして確かめる。`focus: 4` は投影のまま入力のフォーカスだけ外れた通知(映像は止まらない)。
- USB を抜き挿ししたとき、GT8D が再起動したことがある(15:23 ごろ、power-off reason は Unknown)。ワイヤレス adb も切れる。
- **(解決済み・経緯)** DHU への投影は、地図をドラッグし続けても映像のエンコードが約19fps(OMX-VENC の stats で 17.6〜20.0)。静止時は約5fps(ボールの点滅)。DHU の受け取り側(PC のデコード・返事の遅れ)か GT8D 側の上限かを切り分けるため、DHU の設定 `config/gt8d_720p.ini`(1280×720・30fps)と `config/gt8d_1080p60.ini`(1920×1080・60fps)を作った(DHU の SDK フォルダー内、リポジトリ外)。ユーザーの起動待ち。

## 車載モードでの端末全体の性能調査 (2026-11-10)

- **担当: Claude**。ユーザーの依頼で、車載モード(`…disable.wireless=0`、車には未接続、ワイヤレス adb 192.168.137.200:42271、シェルは root)の実機を読み取りだけで調べた。端末の設定・アプリ・コードは変えていない。対処は提案のみで、実行はユーザーの判断待ち。
- **事前コンパイルが効いていない**: `dumpsys package dexopt` で 239 件が `verify`(本体 2.3.3・中継・SystemUI・Apple Music・carsyso.main・Morphe・純正ランチャー)。`speed-profile` は 11 件だけ。裏のコンパイルのジョブは IDLE と DEADLINE(24時間)が満たされず、画面が常時点灯で毎回再起動するこの端末では走らない。v2.3.3 は導入後の compile を行っていない(2.3.1 のときは手動で speed-profile にした)。
- **無線のデバッグログ**: `cnss_diag -q -f`(init.target.rc の class main)が `/data/vendor/wifi/wlan_logs` へ 20 秒で約 4MB 書く(ホストドライバーが D レベル、`gEnablefwlog=1`、wpa_supplicant も `-dd`)。cnss_diag は 1 コアの約 5%。
- **待機中の負荷**: 設定画面を表示したままの 10 秒で、全体の約 12%(1 コア相当)。うち kernel+irq が約 6 割。アプリのフレーム描画は 0。
- **起動直後**: 起動から約 5 分で 181 個のプロセスが立ち上がる(broadcast 71・service 58)。Prime Video・Apple TV・Netflix・Firefox・ES・ChatGPT などが WorkManager の受信で起動。load average は 8.8。
- **表示は 30Hz の 1 モードだけ**(`persist.suding.reverse.fps=30`)。「車では 60Hz」は端末側の表示としては成り立たない。車に接続した状態では未確認。
- ランチャー本体は PSS 37MB、待機中の描画 0。codex-ask(`.codex-bak/ask-20261110-082539-5844/answer.md`)でも、30Hz 前提で削れる常時処理は無く、残りは小〜中(非表示中の歌詞取得、初回の設定読み込み、カーテンの壁紙 1920×1080)。
- その他: SELinux は Permissive、メモリ 8GB(空き約 4GB)・温度 44℃・ストレージ 18% で問題なし。
- **実施(同日、ユーザー承認「1と2を進めて」)**:
  - コンパイル: `cmd package compile -m speed-profile -f` で本体・Apple Music・Morphe・SystemUI が `speed-profile` になった。中継はプロファイルが無いため `-m speed` で `speed`。carsyso.main と純正ランチャー(launcher3)は speed-profile でも speed でも `verify` のまま(原因未調査)。/data の増加は約 148MB。戻すときは `cmd package compile --reset <パッケージ>`。
  - 起動時間(プロセスを kill して起動、イベントログの `wm_activity_launch_time`): Apple Music 1388/1238/1240ms → 915/887/892ms(約3割減)。本体は 309/254/293ms → 224〜306ms(10回、中央値 約277ms)で、差は誤差の範囲。SystemUI は再起動後から新しいコードで動く。再生中の CPU は測っていない。
  - 無線ログ: `stop vendor.cnss_diag` で停止。wlan_logs の増加は 20 秒で 1.5〜2.5MB → 0、ストレージへの書き込みは 2.3〜4.8MB → 約 0.9MB。**待機中の CPU は 90% → 89%(1コア換算)で変わらなかった**。Wi-Fi の接続は維持。再起動すると init が再び起動するため、効果は次の再起動まで。
  - 測定のためランチャーのプロセスを十数回 kill した(クラッシュ保護の記録には入らない方法)。最後は HOME 表示、通知リスナー接続を確認。
- **待機中の負荷の残り**: surfaceflinger 8.8%・composer 4.7%・crtc_commit(アプリの描画が 0 でも画面合成が毎フレーム走っている)、sdsdk816 5.7%(受信待ちの2スレッド)、audioserver 2.9%、com.sd.ball 2.1%、`loopback1.sh`・`led.sh` のループ(プロセス生成が毎秒約 15)。いずれも純正側で、誰が画面を更新させているかは未特定。
- **画面合成が回り続ける原因(同日、読み取りのみで特定)**: 純正のフローティングボール `com.sd.ball`(/system/app/FloatingBall、v1.2.5、uid 1000、persistent)。`WindowService.onCreate` が無条件に `addWindowViewWindow2()` を呼び、画面左上 (0,0) に 1×1 の窓(SurfaceFlinger のレイヤー #76)を置く。`mRefleshRunnable`(`WindowService$16.run`)が 200ms ごとに `mNaviRefleshView` の alpha を 0 と 0.2 で切り替え、自分を `postDelayed(200)` し直す。止めるのは `onDestroy` だけで、設定やプロパティによる切り替えは見つからない。
  - 実測: レイヤー #76 のフレーム数が 21 秒で 100 増(毎秒約 4.8)。6 秒の atrace で、アプリ側の描画は com.sd.ball の doFrame 30 回だけ。SurfaceFlinger は PresentDisplay 88 回(毎秒約 15)、明るさのサンプリング(RegionSampling の captureSample)60 回(毎秒約 10、GPU での描画を伴う)。サンプリングの登録元は未特定。
  - 名前(Reflesh)と動きから、画面を定期的に更新させ続けるための純正の仕掛けとみられる(投影の映像を途切れさせない目的かは未確認)。止めた場合の車への投影への影響は未検証。
  - 調べ方: APK を 1MB ずつ取り出し(一括の転送は無線で途中停止した)、SHA-256 の一致を確かめて `dexdump -d` で読んだ。端末の状態は変えていない。
- **実車なしで投影を再現できた(同日)**: Windows 本体の Android Auto Desktop Head Unit 2.0(`Sdk\extras\google\auto\desktop-head-unit.exe --usb -c config\default_1080p.ini`)に、GT8D の車載モードの画面が投影された(ユーザーが画面を確認)。GT8D は MTP 機器 `18D1:4EE1` として待ち受け、切り替え後は `18D1:2D00`。両方に Zadig で WinUSB が必要(4EE1 は「Replace Driver」)。VM(VirtualBox・WSL2)では切り替え後の再接続を拾えなかった。ワイヤレス adb は併用できる。
  - 投影中(ホームを表示して静止)の負荷: 全体で 1 コアの約 145%(未接続時は約 90%)。sdAutoReverse 13.3%、surfaceflinger 12.1%、sdsdk816 6.2%、composer 4.8%、media.codec 3.0%。com.sd.ball の 1×1 の窓は投影中も毎秒約 5 回の再描画を続けている。
- **ボールの窓の停止試験(同日、ユーザー承認「ボールを止めて」、DHU へ投影中)**: `am force-stop com.sd.ball` は効かず(プロセスが残る)。`am stopservice com.sd.ball/.WindowService` で窓 2 枚が消え、点滅が止まった(プロセスと MainSDKService は残る)。再起動で元に戻る。carsyso.main が起動元なので、途中で再び起動される可能性はある。
  - 投影中・ホーム静止の 15 秒平均(前 → 後): 全体 133% → 96〜103%(1 コア換算)、surfaceflinger 12.0 → 1.0%、composer 4.7 → 1.2%、media.codec 2.9% → 上位から消えた、sdAutoReverse 12.8 → 10.4%、com.sd.ball 2.0% → 0。msm_drm の割り込みは毎秒 38 のまま。
  - 直後にユーザーが DHU で「分割が表示されない」(カーテンに「開くのに時間がかかっています」)と報告。ボールのサービスを起動し直しても直らなかった。
  - **分割が出なかった原因は純正ランチャーのデッドロック(ボールではない)**: `debuggerd -j` で、com.android.launcher3(pid 3559、起動時からのプロセス)の main が `Launcher$21.onReceive → LauncherModel.getFactoryShortCutSize → BgDataModel.getAllHotItems` で BgDataModel のロック待ち、`launcher-loader` がそのロックを持ったまま `LoaderTask.loadWorkspaceImpl → LauncherIcons.<init> → MainThreadInitializedObject.get` で main の処理待ち、という相互待ちを確認。分割の合図 `com.android.intent.ext.main.split.two.screen`(SplitActivity が送る)は launcher3 に届いていたが処理されなかった。
  - 固まった時刻は不明(ログは 09:40 以降のみ)。候補: (a) 起動時間の測定で YLuncher を十数回 kill したこと(launcher3 は `android.intent.action.PROCESS_DIED` を受ける) (b) 起動直後から (c) ボールの停止。今日は DHU につなぐまで分割を試していない。コンパイルは、launcher3 が verify のまま・プロセスも同じだったので影響の形跡なし。
  - 復旧: `kill 3559` → launcher3 が再起動(pid 811、ロック待ち 0)。ユーザーが DHU で分割の復帰を確認。
  - **きれいな状態からの再試験**: ボール稼働中に `input tap 820 380`(セット 2)で分割 → `waitBoth ready`・`curtain hidden reason=Ready`・両タスクが multi-window。続けて `am stopservice com.sd.ball/.WindowService` で止めた状態でも、2 回とも同じく成功(launcher3 のロック待ち 0)。**ボールを止めても分割は開ける。** 見た目(分割の両側が正しく更新されるか)はユーザーの目視待ち。この時点でボールの窓は止めたまま。
  - **ユーザーの目視(DHU)**: ボール停止中でも分割の左右は正しく表示された(「完璧」)。ただし**ボールを止めると「戻る」「ホーム」の操作ができなくなる**(投影側にその機能が無く、ボールが担っている)。このため `am startservice -n com.sd.ball/.WindowService` でボールを戻した(窓 2 枚を確認)。
  - 結論: 点滅(200ms)だけを外から止める手段は無く、サービスごと止めると戻る・ホームを失う。投影中の負荷を約 3 割減らすには、YLuncher 側で戻る・ホームを代替してからボールを止める必要がある(未着手・ユーザー判断)。
  - 教訓: 純正ランチャーが固まると分割だけが出なくなる。切り分けは `debuggerd -j $(pidof com.android.launcher3) | grep "waiting to lock"`。測定で HOME のプロセスを繰り返し kill しない。
- **次の一手(ユーザーの判断待ち)**: (0) com.sd.ball を一時的に止めて SurfaceFlinger の負荷の変化を測り、車で投影への影響を確かめる (1) cnss_diag を起動のたびに止める方法 (2) 画面合成が回り続ける原因の特定 (3) 使わないアプリの整理 (4) リリース手順に導入後の compile を足すか。

## 起動が不安定なため車載モードへ戻した (2026-11-08 夜)

- ユーザーが「起動が不安定で原因がわかるまで」として、USB の adb から車載モードへ戻した(PC にはつないでいない)。以後、実機の adb は使えない前提。
- わかっていること: PC に USB でつないだまま再起動すると、約24秒おきに再起動を繰り返した。ログはシャットダウンの手順なしで途切れ、`persist.sys.boot.reason.history` は `reboot`。init(second_stage)の SIGABRT の記録もあったが、時刻が 1970 年で、今回のループとの関係は未確認。
- 車載モードに戻した後は、2.3.3 のまま安定して動いている(ユーザーが確認)。不安定は USB の adb モード(PC 接続)の側が原因とみる。2.3.3 の変更はファイル1つの読み書きと数え方だけで、本体を再起動させる処理は無い。次に USB の adb を使うときは、外して起動してからつなぐ。

## ドックの「よく使うアプリ」が入れ替わらない件 (2026-11-08)

- **担当: Claude**。原因: GT8D の本体の利用履歴(`/data/system_ce/0/usagestats`)が本体の起動のたびに消え、7日分の順位が起動後の分だけになっていた(起動直後は手動の一覧に戻る)。消える仕組み(起動直後の時計の遅れで「未来のファイル」扱いになる説)は未確認。
- Task227(4762a4e): 取得した起動を `files/launch_log.tsv` に合流して7日分を保持(AtomicFile、最大4000件)。Task229(以降のコミット): HomeActivity の RESUMED を印 `com.gt8d.launcher#home` として残し、ホームをはさんだ開き直しを1回ずつ数える(2秒未満はまとめる。パネル・中継は区切りにしない)。apps.* 101件成功。
- 実機は両 2.3.3-beta2 / 58(a09327c)。YouTube(Morphe)が 32回で1位になったことをログで確認。
- **再起動後の確認(21:48)**: 本体の利用履歴は消えた(13:20 のファイルが無くなり、新しいファイルの名前は 11-26 22:10 という未来の時刻)。起動の記録 `persist.sys.boot.reason.history` の値は `reboot,10` など 1970 年の秒数で、起動直後の時計が狂っていることも裏づけられた。ランチャーの `launch_log.tsv` は残り(410行)、再起動後も YouTube(Morphe)が 32回で1位。
- 注意: PC に USB でつないだまま再起動すると、約24秒おきに再起動を繰り返した。外して起動してからつなぐ。
- **v2.3.3 公開(2026-11-08 22:25 JST、ユーザー承認「メインにマージしてリリースして」)**: 版上げ前の全テスト(test assembleDebug、30分)で app Debug/Release 各2,191件+panelhost 各5件、計4,392件成功・失敗0。Task231 で 2.3.3 / 59(d62a73d)。両APKとも非debuggable、証明書 `44d8c612…7f6d` は従来と同じ。配布物 `build/releases/v2.3.3/`(本体 `0848a740…a5e0`、中継 `95796e9c…a2f`)。実機へ入れ、base.apk のハッシュ一致を確認。main とタグ `v2.3.3-release` を atomic push(ls-remote で確認)。GitHub Release ID 438263258 は下書きで添付し、digest 3件の一致を確かめてから公開。latest と一致。

## USB の adb での性能と音飛びの確認 (2026-11-07)

- **担当: Claude**。詳細は [記録](performance/2026-11-07-usb-audio-check.md)。Apple Music で再生しながら、A(ホームで歌詞を表示)・B(セット 2 の分割)・C(切り替え続ける)・D(8 コアを負荷で使い切る)の 4 場面を測った。**underrun と書き込みの遅れは、すべての場面で 0**。端末の CPU の負荷は、音飛びの原因にならない。
- ランチャーは、歌詞を表示したホームで 1 コアの 7.2%。CPU を多く使うのは Apple Music(23〜39%)、マップ、切り替え時の system_server。裏の YouTube が、ときどき 1 コアの 9 割を使う。
- 車での音の経路(投影サービス)と、通信(ロスレス+テザリング)による途切れは、今回の範囲外。アプリやコードの変更はない。

## 実機の接続: USB の adb (2026-11-07)

- **以後の実機操作は USB の adb を優先する。** 2026-11-07 にユーザーが USB で adb を有効にする方法を見つけた。Windows の `adb.exe devices -l` で `12345678 device product:lito model:Lito_for_arm64` を確認した。指定は `adb.exe -s 12345678`(または `-d`)。Windows 上の機器は `USB\VID_05C6&PID_90DB`(Qualcomm の診断用 USB モード、ADB Interface)。
- USB 設定は `diag,serial_cdev,rmnet,dpl,qdss,adb`(persist も同じ)。`ro.adb.secure=0` なので、許可画面は出ない。**シェルは root(uid=0, `u:r:su:s0`)**。端末の設定やシステム領域を書き換える操作は、司令塔の判断とユーザーの合意なしに行わない。
- 再起動しても USB の adb は残る(ユーザーが確認済み)。このモードのあいだ、カーモードは使えない前提で扱う。
- **カーモードへの戻し方**(ユーザーが確認済み。Windows の PowerShell で実行):
  1. `adb.exe -d shell setprop persist.sdcarplay.reverse.disable.wireless 0`
  2. `adb.exe -d shell getprop persist.sdcarplay.reverse.disable.wireless` で `0` と表示されることを確かめる
  3. `adb.exe -d reboot`
- 実機確認が終わったら、カーモードに戻すかどうかをユーザーに確認する。ワイヤレスデバッグ(192.168.137.x、再起動のたびに再有効化が必要)は予備の方法として残す。製品の機能は、これまでどおり adb なしで成り立つように設計する。

## v2.3.2 正式版の公開 (2026-11-06)

- **担当: Claude**。ユーザーが beta4 の見た目・操作感を「問題なし」と確認し、main〜Release を承認。
- 版 2.3.2 / 56(Task226)、main 7fb1842、タグ `v2.3.2-release`、GitHub Release 公開済み(添付の digest を照合)。実機は正式版 2.3.2 / 56。配布物 `build/releases/v2.3.2/`。詳細は [Task226](../tasks/226-v2.3.2-release.md)。
- 実験ブランチや worktree(下の表)は残してある。次の作業は未定(ユーザーの指示待ち)。

## beta4 の実機確認と性能候補の判定 (2026-11-06 夜)

- **担当: Claude**。接続 192.168.137.200:40725(再起動で変わる)。詳細は [作業記録の第三段階](performance/2026-11-06-followup-implementation.md#第三段階の実機確認-2026-11-06-夜司令塔-claude)。
- 前奏の同版比較(beta3 対照/候補を交互3組): CPU 中央値 8.87 → 6.17%(約30%減、3組とも改善)。
- beta4 を実機に導入、基本動作(ホーム・Apple 歌詞・最後のセット・分割・パネルのタブ切替・HOME 復帰)を確認。
- 不採用: Task219 post_mask(最大差2/255)、Task220 bands(最大差3/255、しかも bands の方が重い)、Task224 収録プロファイル(起動 178.5→172.5ms で誤差内)。本体のコードは変えていない。
- 実機は両 2.3.2-beta4 / 55 のまま。main 前の全テストは1件の失敗(Task223 の時計の変更にテストが未追従)を Task225 で直した後に 4,334件成功。
- **次の一手**: ユーザーの見た目・操作感の確認(特にパネルを開いた直後のアプリ⇔セット切替でアイコンが遅れないか)→ 2.3.2 正式版の版上げ・main 取り込み・push・Release はユーザー承認後。

## 暫定期間のレビューと指摘4件の修正、2.3.2-beta4 (2026-11-06)

- **担当: Claude**。ユーザーの依頼で、暫定司令塔の期間(v2.2.0-release 以降)の変更をレビューした。自分で Apple 認証・保存・通信と未リリースの負荷改善を読み、codex-ask 2本(Apple 関連/負荷改善)をセカンドオピニオンにした。委譲36回の記録に許可外のファイル変更として記録されたものはない。設計・実装とも全体に良好。
- **修正した4件(ユーザー承認、Task223 / 1d968bb)**: (1) Apple の再試行待機(Client/WebTokenProvider/Session)を日時から単調時計 `monotonicClock`(既定 elapsedRealtime)へ。JWT 期限・保存日時は日時のまま。(2) MediaSessionCache の snapshot 欠落時、次の通知でメタデータ/再生状態を全部読み直す(v2.3.1 の差分更新の副作用)。(3) LastSetIndexStore の I/O 失敗を固定せず次の取得で再読(数値でない場合は従来どおり0で確定)。既存テスト `failedRead_cachesDefaultButStillPersistsZero` は旧仕様の IOException 部分だけを新テストへ分離。(4) JWT 探索を正規表現から線形走査へ(`.` の無い長い入力で2乗になる問題)。指定範囲のテスト 524件成功(codex実行)。
- **記録だけにした指摘**: ログイン WebView のフォーム送信(POST)は shouldOverrideUrlLoading を通らない。表示は Apple のページだけなので実害は低いと判断。アイコンの後から読み込み(Task218)による切替直後のアイコンの一瞬の遅れは実機で見る。
- **beta4**: 両 2.3.2-beta4 / 55 を release ビルド(1m24s)。`build/perf-next/candidate-beta4/`(app 39407b84…、panel b30e92ab…、source 1d968bb)。署名は beta3 候補と同じ・非debuggable。beta3 候補(54)は比較用に残す。比較対照 control は 54 のままなので、実機で 55 を入れた後に control を入れるときは版の逆行に注意(必要なら control を 55 で作り直す)。
- **次の一手**: 帰宅後の実機で beta4 を対象に、既存の計画(同版対照との比較・場面確認→Task219/220 の GPU 比較→Task221 のプロファイル収録)を再開する。main に入れる前に全テスト(app+panelhost、Debug/Release)を1回。push・Release は承認後。

## Claude が司令塔を受領 (2026-11-06)

- **当時(2026-11-06)の担当: Claude**。ユーザーの復帰指示を受け、Claude が本書・Git・成果物を照合して受領した。Codex は実装・相談担当へ戻る。
- 照合結果: HEAD fbe80dc(perf-followup)。Task216/217/218(a92a618/4802768/166c343)、beta3版 1edd47f、プローブ f729db1/0ed8310 はすべて HEAD に含まれる。versionName 2.3.2-beta3。候補 app.apk の SHA256 2db786ff… が記録と一致。codex-run/codex-verify/Gradle/adb の実行中処理なし(Codex 親セッションの常駐のみ)。worktree 一覧も下記の表どおり。
- 方針は前任から変更なし: 実機検証(beta3 の比較・場面確認→GPU画素比較→プロファイル収録)はユーザーの接続可能時まで延期。追加実装は開始しない。main 取り込み・正式化・push・Release は未実施。

## Claude への引き継ぎ待ち (2026-11-06)

- (受領済み・履歴)**当時の担当状態: Claude への引き継ぎ待ち**。ユーザーが「司令塔をClaude codeに戻します」と明示指示。Codex暫定司令塔は新規委譲・実装を停止し、この引き継ぎの保存後は司令塔作業を終了する。Claudeは `CLAUDE.md`・`AGENTS.md`・`tasks/RULES.md`・本書を読み、実際のGit/検証記録と照合してから担当を「Claude」に更新する。以後Codexは実装・相談担当へ戻る。以下の「Codex暫定司令塔」は交代前の履歴。
- **Git**: 作業場所 `/mnt/f/YLuncher`、ブランチ `perf-followup`、引き継ぎ編集直前HEAD **48ed6ef**。今回の引き継ぎはこの後続の文書コミットとして保存する。ローカルmain **5a18dbf**、ローカルのorigin/main参照 **2e92e63**、正式タグ `v2.3.1-release` **8ec1267**。この交代時にはfetch/pushしておらず、リモート最新状態は再照会していない。2.3.2のmain取り込み・正式化・push・Release公開は未実施。
- **未コミットの状態**: rootの追跡対象は編集前にclean。既存未追跡 `.mcp.json`、`tasks/170-apple-lyrics-web-probe.md`・`.allow` はそのまま保持。既存の実験worktreeにも下表の残存差分があるため、一括reset/clean/pruneはしない。この交代でアプリ/テスト/版を変更しない。
- **実行中の処理**: ホスト側の `ps -eo pid,ppid,etime,comm,args` でcodex-run/codex-verify/Gradle実行系/adb.exeを照合し、該当なし（絞り込みの終了1は一致なし）。停止が必要な既存処理なし。Windows側の常駐プロセス全体を列挙した確認ではない。新たな委譲・ビルド・テスト・ADB操作は実行していない。
- **完了済み**: 前段6改善の両2.3.2-beta2 / 53は実機適用・場面確認済みで、ユーザーの操作感確認も「問題なし」。後段Task216/217/218の3改善は取り込み済み、UI統合 **1,083件成功（failure/error/skip 0）**。Task222の候補両 **2.3.2-beta3 / 54** と同版比較対照をreleaseビルド済み。最新段階のアプリ全体/Release全テストは未実行。実行コマンド・個別結果・判断は[作業記録の第二段階](performance/2026-11-06-followup-implementation.md#第二段階-beta2後の6候補-2026-11-06)に保存済みで、根拠なく成功試験を繰り返さない。
- **成果物**: `build/perf-next/candidate/`（通常候補、ソース6535c74相当）、`control/`（beta2機能＋同版、5bb6874）、`probes/`（独立GPU比較）、`profile-capture/`（収録専用253682c）、`tests/`（ログ/XML）を実在確認。APKの各SHA256/ソース情報も同ディレクトリに保存。収録専用APKは非R8のため、通常候補とは区別する。収録用のminify/shrink falseを本体ブランチへ取り込まない。
- **未完了と延期**: beta3の実機適用/性能比較、Task219/220の実GPU画素比較・採否、Task221の実操作プロファイル収録。Task219/220は独立プローブだけで、本体には未採用。実機の最後の確認済み版は両beta2 / 53。ユーザーは外出中でワイヤレスデバッグを有効にできず、**実機検証は後回しでよいと明示済み**。接続先の即時回答や再接続を求めず、後日の再開を待つ。今回の追加CPU削減率と実車60Hz動作は未確認。
- **次の一手**: Claudeが引き継ぎ確認後に担当を更新。実機が後日接続可能になったら端末/表示条件を再確認し、同版対照と候補の比較・場面確認→GPU比較→プロファイル収録を再開する。収録後は最適化済み候補APKへ復元する。実機確認とユーザーの見た目/操作感確認を正式化前に行う。現時点では追加の実装を開始する必要はない。

引き継ぎ時のworktree差分（`git worktree list --porcelain` と各worktreeの `git status --short` で照合）:

| worktree | 保持する状態 |
|---|---|
| `/tmp/yluncher-gpu-proof` | `.codex.conf` 変更、Task212 md/allow未追跡 |
| `/tmp/yluncher-index-fixture` | Task215 md/allow未追跡 |
| `/tmp/yluncher-lyrics-shader` | 実験用LyricWordBrush.kt / LyricWordBrushTest.kt未追跡。旧失敗実験として保持 |
| `/tmp/yluncher-usage-filter` | Task211 md/allow未追跡 |
| `/tmp/yluncher-apple-token-web` | 登録は残存、ディレクトリは不存在（prunable）。この交代では整理しない |
| その他の登録済みworktree | 追跡差分/未追跡なし。後段216〜222の独立worktreeを含め保持 |

決めたこと: ユーザーの復帰指示に従い「Claude への引き継ぎ待ち」とし、受領後の担当更新はClaudeが行う。既存成果物と未コミット実験を保全し、実機検証の延期を引き継ぐ。交代時の確認は読み取りと文書差分確認だけとする。

## beta2後の6候補: 3件実装・PC検証完了、実機検証は後日 (2026-11-06)

- **担当はCodex暫定司令塔**。基点perf-followup / 510187e。ユーザーは6候補を進めること、beta2の操作感「問題なし」と実機比較、前奏の旧毎frame要求だけを新仕様へ更新することを明示承認。実機操作の許可はあるが、接続が失われたため今回の画面操作/インストールは0回。
- **実装済み**: Task216前奏/間奏の境界更新（85件成功/a92a618）、Task217時計の計測再利用と分イベント更新（45件成功/4802768）、Task218画面別の初回アイコン準備（59件成功/166c343）。差分/allow/実行コマンドをレビューし、既存画素・点灯・停止再開の基準を維持した。[第二段階記録](performance/2026-11-06-followup-implementation.md#第二段階-beta2後の6候補-2026-11-06)参照。
- **統合検証**: rootのui.* Debugを1回実行、6m53s/50クラス **1,083件成功、failure/error/skip0**。全XML/実行ログと個別試験はbuild/perf-next/tests。今回はRelease全テスト/アプリ全テストを実行していない。委譲・Gradleの実行中Taskなし。
- **候補APK準備済み・未導入**: Task222の両2.3.2-beta3 / 54、版6535c74→1edd47f。release各1回、同署名/非debuggable、候補APKとrootのapp/panel/gradle差分なしを照合。build/perf-next/candidate。本体SHA256 2db786ff7ee6fe445a9a6782deed95706e7ff6b1560da0757fe3f74b197e6ece。比較対照はbeta2機能＋同じ版の専用5bb6874、build/perf-next/control。
- **残る3候補の準備**: Task219 post_mask（f729db1）とTask220端フェード（0ed8310）はtools/renderprobeだけ。本体未配線、GPU実行0、画素基準1/255維持。統合プローブoffline build成功、build/perf-next/probes。Task221非R8収録専用253682cは58秒build成功、同署名/non-debuggable、build/perf-next/profile-capture。収録用のminify/shrink falseはrootへ取り込まず、本体appはtrueを維持。profileは未収録。
- **実機検証は後日**: 192.168.137.200:40275は開始時device→closed/offline→一覧から消失。再connectは10061拒否、mdns空、同じIPの標準5555も拒否。最後のdevices一覧も空。その後ユーザーから「外出中でワイヤレスデバッグをオンにできない、検証は後回しでよい」と回答。接続先の即時回答待ちは解除し、再接続試行と実機作業を延期する。最後に実機で確認済みなのは両2.3.2-beta2 / 53。新しい実機性能値、消費電力、実車60Hzは未測定。
- **次の一手**: 利用者が後日ワイヤレスデバッグを有効にし接続先を共有したら、端末/前面/表示モードを再確認→同版対照/候補を同条件で比較・場面確認→GPU画素比較と成立した方式の性能比較→非R8専用APKで実profile収録し最適化済み候補へ復元。描画候補の不成立を強制採用しない。正式化/main取り込み/push/Release公開はこの作業ではまだ行っていない。既存未追跡.mcp.json/Task170 md・allow、全実験worktreeを維持。延期の記録のみ更新し、追加ビルド/テスト/ADB操作は実施しない。

## beta2後の効率化候補の再調査 (2026-11-06)

- **当時の担当**: Codex暫定司令塔。ユーザーの「他の効率化の方法を探りましょう」に対応し、`perf-followup / 075f919` のコードと既存測定を再分析。[候補・根拠・検証案](performance/2026-11-06-runtime-cost.md#beta2後の効率化候補調査-2026-11-06)を追記した。
- 次の候補は、歌詞全体の上下端フェード合成の範囲限定、前奏/♪の点灯境界だけの更新、時計の計測再利用と分更新、初回の可視アイコン優先、通常Text描画後の単語マスク、実操作からのBaseline Profile収録。前奏→時計→アイコンを小変更の着手順とし、全面フェードは独立プローブで寄与/互換を調べる案。追加の効果量は未測定。
- 既存GPU結果を再集計し、非emojiの塗り切り72/72件、colorEmojiの未塗り12/12件も不一致と確認。境界だけの問題ではないが原因は未確定。旧方式と失敗テスト、許容差1/255を維持する。
- 今回は文書2件のみ。アプリ/テスト/依存/版の変更、ビルド・テスト・インストール・実機画面操作は0回。端末の最後の確認済み版は両2.3.2-beta2 / 53。利用者の見た目/操作感の回答待ちと画面操作停止を維持。正式化・push・Release更新はしていない。
- Gitはperf-followup、既存未追跡 `.mcp.json` / Task170 md・allowを維持。今回の文書はローカルコミット対象。次は今回の候補を実装する範囲を決め、対象ファイル・比較条件・コマンドを指示書/allowへ具体化する。以下は完了済み作業の経過。

## 追加7候補の実装・実機検証（6件採用／1件不採用、2026-11-06）

- **当時の状態**: Codex暫定司令塔。`perf-followup` で6件を実装し、両 **2.3.2-beta2 / 53** を実機へ適用済み。GPU Shader案は実機の画素互換不成立で不採用。非表示再生時CPU中央値4.213→0.198%を同曲20秒×3で確認（単一core換算、表示中や実車60Hzの改善率ではない）。
- **自動検証完了**: 初回Release54失敗は旧保存フィールドへのtest fixture依存。0bd8dcaでsetup/cleanupだけ修正し対象Debug60/Release60成功、未実行Debug全件の補完も10m19sで成功。app各variant2,105件＋panelhost各5件、計**4,220件の合格を確認**。初回Release変更外2,045件と修正後60件を名前集合まで照合、failure/error/skip未解決0。原本/根拠XML/集計は `build/perf-followup/tests/`。両Debugビルド成功。委譲/Gradle実行中なし。
- **次の一手**: 利用者へbeta2の見た目/操作感を確認依頼済み、**回答まで画面操作を停止**。回答後に必要な修正・正式化を進める。当時のmainは5a18dbf、作業はperf-followupに保持。新しいpush/Release公開は未実施。既存未追跡 `.mcp.json` / Task170 md・allowと過去の実験worktreeは維持。以下は作業経過。

- ユーザーが「おけ、全て進めて」と承認。Codex暫定司令塔がmain b76b707を基点に7候補の実装/比較へ着手。[作業記録](performance/2026-11-06-followup-implementation.md)を作成。Task202の表示中監視/UI更新とTask203のキャッシュ整理を別worktreeへ委譲し、その間にイベント絞込み/非同期poll/GPU検証を設計する。
- アプリ実装はcodex-run、Gradleは同時2本まで。実機は開始時2.3.1 / 51。既存未追跡3件と過去の実験は維持。候補の効果/互換は未確認であり、全件採用を事前に決めない。
- 作業ブランチperf-followup。Task202 UIは382件成功/c7dc8e9、Task203キャッシュは31件/e99a2c8、Task207セット番号IOは30件/d682919を取り込み。Task204の時計fixture失敗はTask211で期待値を維持して修正、29件成功/1224a4d。Task210の実機API比較6組も一致、7日7499→771件、query中央値約18→7ms。詳細は作業記録。
- Task205は `/tmp/yluncher-usage-filter` で非同期pollを委譲中（092459）、Task208は `/tmp/yluncher-gpu-proof` の独立GPUプローブを作成中（091122、ビルドは司令塔）。Task206のprofileinstaller1.4.1はrootに未コミット。Task209で先行分を2.3.2-beta1 / 52へ揃え比較ビルド予定。現時点の実機はまだ正式2.3.1 / 51。
- 続報: Task205は226件成功（初回6失敗を既存テスト無変更で修正）、51a39a4→23efeecへ取り込み。Task209は両52/beta1のrelease1回成功、実機同署名上書き/PID20177、HOME/通知/accessibility保持。beta1 APKは205取り込み前の7822858＋版/依存差分から作った先行比較物で、非同期pollは未含有。
- beta1の非表示中20秒×3はCPU中央値4.213→0.198%（単一core、同曲/同前景）、callback HOME2→1/非表示2→0。途中選曲・別曲の試行は同曲比較から除外して保持。ProfileInstallerは通常起動でprofile書込成功、直後ART verifyのため自動AOT完了とはしない。比較用にspeed-profileへcompile済み。詳細/原本は作業記録。
- GPU Task212はbuild成功だがwrapper生成物541件の除外指定漏れ。全件 .gradle13/build528 と照合し.codex.confを限定修正。実機run1はframe commit待ちが進まず司令塔がプローブだけ停止（画素結果なし）。AOSPのcallback採取がdraw前であることを確認、Task213で次frame要求を修正中（094142）。失敗/途中ログは保持。Task214で6項目統合の53/beta2を作り、全体検証へ進む。
- 最新: Task213の待機修正後、実GPU663件は303成功/360画素不一致、hardware1/未実行0/最大差154。互換不成立でShader案は不採用、本体描画は維持。プローブはbb935edとして独立toolsへ保存。残る6項目は両2.3.2-beta2 / 53に統合し実機へ同署名適用済み（Task214のrelease1回50秒）。
- 統合の初回codex-verifyはRelease2105件中54失敗（旧lastSetFile反射を使うUI4クラスのfixture）。Task215でsetup/cleanupだけを改修、全assert/期待値を維持してDebug60/Release60成功。e1c6114→0bd8dca。初回XML/修正後XMLはbuild/perf-followup/testsに保存。対象外Release2051件は成功、未実行Debug全件/panelhost/Debugビルドを別コマンドで補完中（session42358、remaining.txt）。
- beta2実機: 左/右パネルの初回と再表示、起動中キャンセル→HOME、起動中Next→セット2、Braveリンクを確認。PID15774→本体再起動後26830、番号4/設定JSON/HOME/通知/accessibility維持。最後は怪獣PAUSED209573ms・歌詞ON・HOME・callback1、取得画像3枚/検証APK/DEXは削除済み。実車60Hzは未確認。
- 利用者へbeta2の歌詞とセット切替の見た目/操作感を質問済み。**回答まで画面操作を停止**。非画面操作の自動テスト/記録は継続。正式化/main取り込み/push/Release公開は今回まだ行っていない。詳細と採否は作業記録の先頭表を参照。

## v2.3.1後の追加パフォーマンス候補調査 (2026-11-06)

- ユーザーの「他にパフォーマンス向上に寄与できそうな点を洗い出して」に対応。Codex暫定司令塔がmain **2e92e63** と実機2.3.1 / 51を確認し、[追加調査](performance/2026-11-06-runtime-cost.md#v231後の追加候補調査-2026-11-06)へ優先順位・根拠・リスク・検証案を追記した。今回は調査のみ、アプリ/テスト/依存の変更なし。
- 実機はPID19652 / speed-profileを維持。HOMEがRESUMED/visible、PanelActivityがSTOPPED/invisibleの状態でも同PIDのNetworkCallbackが2件残存（過去ログを除いたcallbackRequest 1125/1131）。電波状態と権限の一括再読取、UIの非表示中更新を次の小規模計測候補とする。CPU寄与や削減率は未測定。
- 最大の継続負荷候補は単語描画。既存比較の35.62→35.59%は今回の新規計測ではない。GPUでの画素互換検証を先に整え、以前の背景層分離や失敗Shader試験を無根拠に繰り返さない。履歴API35のイベント指定、SetRunnerのmain照会分離、ProfileInstaller 1.4.1候補も根拠を確認。
- キャッシュ整理の比較関数内JSON再解析を発見したが、現端末はAMLL1件/8,046 bytes、LRCLIB46件/46,404 bytes、AMLL検索表は存在しないため後順位。歌詞本文/認証値は取得・記録していない。
- 画面操作・端末設定変更・ビルド・テスト・インストールは0回。今回の文書2件をローカルコミットし、追加調査のpush/Release更新は行わない。既存未追跡3件/実験worktreeは維持。次は候補を選び、比較条件と実装指示書を具体化する。

## v2.3.1のリモート反映・Release公開完了 (2026-11-06 08:40 JST)

- ユーザーの追加指示「終わったらリモートpushとリリースもね」を受領。Codex暫定司令塔がmainと `v2.3.1-release` をatomic push。リモートmain **8ff09e6**、タグ **8ec12673023fe5dc50f634dbf50a01c75e7cac8f** をls-remoteで照合した。この公開完了記録は後続のmain文書コミットとしてpushし、正式版タグは動かさない。
- [GitHub Release v2.3.1-release](https://github.com/munder-sa/YLuncher/releases/tag/v2.3.1-release) を正式Releaseとして公開。ID435889090、published_at=2026-11-05T23:40:26Z（JST 11月6日08:40）。draft=false / prerelease=false、latestのIDも一致。既存リポジトリはprivateで、閲覧にはアクセス権が必要。認証なしの404はこの公開範囲によるもので、可視性は変更していない。
- 添付は **YLuncher-2.3.1.apk / YLuncher-panel-2.3.1.apk / SHA256SUMS.txt** の3件。下書きで添付後、ファイル名/サイズ/state=uploaded/GitHubのdigestを照合してから公開し、公開後も再照合した。本体・中継のSHA256は下記と同じ。チェックサムファイル自体は `bce62eefe33d8738d460becaf5d028d8ea536d029d8ced72a2a5322834f66afa`。
- GitHub連携ツールはRelease作成/添付非対応、ghバイナリも未導入だったため、既存Git SSHと既存認証を使うREST APIで実施。WSLのDNS解決が失敗したため、Windowsで解決したIPを当該接続だけに指定した。SSHホスト鍵/TLS証明書の検証は維持し、OSのDNS設定・リポジトリ設定は変更していない。今後同じ症状があればIPを再解決し、今回の値を恒久設定しない。
- APK/アプリ/テスト/実機は前の確認済み2.3.1 / 51を使用し、再ビルド・再試験・再インストールは0回。全4,098件成功と実機確認は下記記録。既存未追跡3件と実験worktreeは維持。次は利用者の通常利用での見た目/操作感確認、追加改善は別途設計する。以下の「公開未実施」は追加指示前の履歴。

## v2.3.1正式ビルド・適用完了 (2026-11-06 08時台)

- **Codex暫定司令塔**がユーザー依頼「リリースビルドを切って適用して」に対応。確認済みbeta3を両 **2.3.1 / 51** へ昇格し、GT8Dへ同署名上書き済み。機能追加なし。正式版の記録は[Task201](../tasks/201-v2.3.1-release.md)。以下のbeta3時点の「正式化しない」は当時の記録で、この依頼を受けて正式化した。
- Task201 `.codex-bak/20261106-080632/` は版2ファイルのみ、逸脱なし、releaseビルド1回48秒成功。司令塔の既存codex-verifyは1回18分18秒で成功。app Debug/Release各2,044件、panelhost各5件、**合計4,098件・failure/error/skip 0**。両Debugビルド成功。追加修正/再試験なし。XMLと終了ログは `build/releases/v2.3.1/tests/`。
- 配布物は `build/releases/v2.3.1/` の `YLuncher-2.3.1.apk`、`YLuncher-panel-2.3.1.apk`、`SHA256SUMS.txt`。本体SHA256 `c5712ded5e79ad785acd05f10b912fc17c01b6f6bd25a229ec4afa6f3e7f2da7`、中継 `58b61249e26af833d7e40c32b5d27b4e98f1f296690a131e489495931f4a2f0d`。署名は従来と一致、両非debuggable、実機base.apkのハッシュも一致。
- 実機 `192.168.137.200:40275`、PID19652。既定HOME/通知リスナー/既存ユーザー補助を導入前後で照合し維持。再入力なしCONNECT READY1,417ms、怪獣のApple歌詞accepted=true（46行318単語、348ms）。ホームの単語塗り/背景、再生、パネル＋Maps、パネルから停止→HOMEを確認。最終は歌詞ON・怪獣76.176秒PAUSED、YouTubeもPAUSED。PID不変、同PIDAndroidRuntimeエラーなし。
- 本体の実効ARTは **speed-profile / cmdline**。通常操作→SAVE_PROFILE result12→compileで確認。既知のINSTALL_PROFILE result3とは区別する。依存更新なし。SIM/ネットワーク/表示設定は変更なし。利用者の見た目/操作感確認、実車60Hz、長時間の熱/電力は未検証。前奏/通知/照会回数の改善を全体CPUや単語描画の改善へ拡大解釈しない。
- 正式版コミットは **8ec12673023fe5dc50f634dbf50a01c75e7cac8f**。ローカルmainをperf-runtime-costからfast-forwardし、新規ローカル **v2.3.1-release** タグを同コミットへ作成した。この確定記録は後続のmain文書コミットに含め、タグは動かさない。origin/mainはa7951e7、リモートpush/Release公開は今回未実施。
- 委譲/検証/インストールはすべて終了。今回の一時画面2枚は削除済み。最終状態 `/tmp/yluncher-231-final.json`、導入前後は同before/after.json。既存未追跡 `.mcp.json` とTask170 md/allowは維持し、背景/Shader等の実験worktreeも取り込まず維持した。次は利用者による普段の見た目/操作感確認。SetRunnerの追加改善は既存の次段階設計に沿って別途扱う。

### 正式化開始時の記録

- ユーザーの「リリースビルドを切って適用して」を受領。Codex暫定司令塔が確認済みbeta3/50を **2.3.1 / 51** へ昇格する。Task201は版2ファイルとreleaseビルド1回だけを委譲。終了後に既存codex-verifyを全範囲1回実行し、成功確認後に実機へ適用する。
- 基点perf-runtime-cost/f523852。実機192.168.137.200:40275は両2.3.1-beta3/50、PID32366、怪獣16.574秒PAUSED/通常HOME。導入前のHOME/通知リスナー/accessibilityを/tmp/yluncher-231-before.jsonへ記録。機能変更や依存更新は追加せず、公開先へのpush/アップロードは今回の指示に含めない。

## 中優先の負荷改善: 先行2件をbeta3へ適用 (2026-11-06 07時台)

- **Codex暫定司令塔**がユーザー依頼「中で効果がありそうなものから試して適用」に対応。MediaWatcherの通知単位更新と7日集計の再利用を実装・テスト・実機比較して適用済み。SetRunner/追加画像変換は下記理由で次段階へ分ける。見た目/操作感の利用者確認は待ち。正式化/main取り込み/push/公開はしない。
- ブランチ **perf-runtime-cost**。通知は **93ad4fd**、集計は **d72d414**、beta3/比較結果は **0090623**。直前の歌詞改善ブランチperf-lyrics-render/7c06c7bを基点とし、前奏改善も維持。mainは299aa5d、origin/mainはa7951e7のまま。今回の追跡対象変更はコミット済み、既存未追跡 `.mcp.json` とTask170 md/allowは維持する。
- Task197 `.codex-bak/20261106-072915/`（`/tmp/yluncher-media-cache`）は許可3ファイルのみ、27件成功（新規10＋既存17）。Task198 `.codex-bak/20261106-072917/`（`/tmp/yluncher-frequent-cache`）も3ファイルのみ、60件成功（新規18＋既存42）。各指定コマンド1回、計**87件成功、failure/error/skip 0**、既存テスト無変更。XML/実行イベント/差分を照合し再試験なし。allow警告は--tests引用符の正規化差のみ。実コマンドと決定事項は[作業記録](performance/2026-11-06-runtime-cost.md)。
- 通知の3セッション＋100件の位置callbackテストで初期化後のmetadata/state/label読取は各0回。callbackのnull、同一package複数、破棄、旧通知、transport送信先、receiver登録解除を確認。snapshot選択規則/位置補間/歌詞識別は維持。ラベルはlocale/configuration/package変更と集合変更で無効化する。
- 集計の実機比較は同じ10回のApple画面→HOMEで、**7日分照会10回→1回（回数90%減）**。候補は62秒待って期限切れから開始し、PID不変を確認。全体CPU90%減という意味ではない。成功完了から60秒を再利用、失敗後5秒で再試行、権限確認は毎要求IO、失効/再許可はTTLを解除。順位の鮮度は最大約60秒＋次の要求まで。
- Task200 `.codex-bak/20261106-073852/` は版2ファイルだけ **2.3.1-beta3 / 50** へ更新、release1回1分17秒成功。両APKを実機 **192.168.137.200:40275** へinstall -r済み。署名/実機base.apkハッシュ一致、HOME/通知リスナー/accessibilityを維持。本体SHA256 `faca03ff569bab3fa8e31287768d015d83a44bb204182efbcc51c7f283942405`、中継 `18e8b6c7be62721800a6063d31c32a96e5efea367b1cfdee94f45decbfc706e2`。APKは `build/runtime-cost/beta3/`、旧beta2はcontrol、対象XMLはtests。
- 最終ART **speed-profile / cmdline**。INSTALL_PROFILEのresult=3は既存ProfileInstaller 1.3.1の **UNSUPPORTED_ART_VERSION** とAARのjavapで判明。初回compileではverify、通常操作後の再compileでspeed-profileとなった。通知を同梱baseline適用成功とは扱わない。依存更新は今回しない。前の記録の「プロファイル適用」は実効フィルタの確認と区別して読む。
- 実機はYouTubeとAppleの選択切替、ホームの再生/停止が選択先だけへ届くこと、Appleへの戻りとシーク51.843→停止54.638秒、同セッションの次曲変更、別アルバム怪獣、セット4のパネル＋Maps→HOMEを確認。保存接続は再入力なしCONNECT/READY、Lemon/怪獣Apple歌詞受理。クランベリーはApple INVALID後にLRCLIB fallback表示（INVALID原因未調査、取得系無変更）。
- 最終PID32366、歌詞ON、**怪獣16.574秒で一時停止したHOME**。YouTubeも停止。確認中PID不変/同PIDAndroidRuntimeエラーなし。停止18.50秒でCPU0.22%/draw0。通常PCミラー1080p/238dpi/30Hz、実車60Hz未検証。SIM/ネットワーク/表示設定は変更なし。
- SetRunnerは読み取り相談 `.codex-bak/ask-20261106-073224-63136/answer.md` でも、共有skew/成功状態とretry/Safety/guardの順序管理が必要と確認。単純なIO移動はせず、照会とmainでの確定を分離する次段階案を作業記録に残した。画像は6a2c20cでARGB_8888の原寸copyを省略済み。今回実機のApple256×256/YouTube476×357も同形式で追加効果なし、非ARGB/HARDWAREは未検証。
- 委譲/ビルド/実機比較のプロセスはすべて終了。今回の一時画面PNG8件は削除済み。数値は `/tmp/yluncher-runtime-control.json` / `yluncher-runtime-candidate.json` と `/tmp/yluncher-perf-20261105/runtime-beta3-paused.json`。比較scriptは `/tmp/yluncher-runtime-baseline.py`。認証値/歌詞本文をGitへ保存しない。新worktreeは個別コミット済み、過去の背景/Shader実験はそのまま維持。
- 次: 利用者にbeta3の普段の操作感を確認してもらう。SetRunnerを進める場合は作業記録の世代・照会順序・共有状態分離の設計を具体化。正式化の依頼があれば全テストを1回まとめ、版と実機を確認して対象のpush/公開へ進む。以下は過去時点の履歴。

## 中優先の負荷改善に着手 (2026-11-06)

- ユーザーがMediaWatcher/SetRunner/AppGraph/ArtworkBackgroundの4候補から「効果がありそうなものから試して適用」を承認。担当はCodex暫定司令塔。基点7c06c7b、実機beta2/49、ADB192.168.137.200:40275。
- [作業記録](performance/2026-11-06-runtime-cost.md)とTask197/198 md/allowを作成。通知単位のsnapshotと7日集計60秒キャッシュから着手し、別worktreeで委譲する。SetRunnerは共有watcherとキャンセル/timeout経路を確認中。ARGB_8888の原寸copy省略は既に実装済み。
- 既存未追跡.mcp.json/Task170、過去の背景/Shader実験worktreeは維持。新たな正式化/pushはしない。
- Task197/198の委譲は完了。通知27件/集計60件が各1回で成功、計87件・failure/error/skip 0。許可3ファイルずつ、既存テスト無変更。元コミット0ce1edc/e70c494を `perf-runtime-cost` へcherry-pick。詳細と決定事項は作業記録。main側Task200で両50/2.3.1-beta3へ版変更とreleaseのみを委譲する。
- 実機beta2でホーム復帰10回→全期間集計10回を記録。Lemon256×256/ARGB_8888は既に原寸copy省略経路。SetRunnerは共有状態の書換とretry/Safety順序の分離が必要と読み取り相談でも確認したため、今回は先行2件を適用し、SetRunnerは次段階へ分ける。単なるIO移動は行わない。

## 描画軽量化: 5までの比較・ベータ導入完了 (2026-11-06 01時台)

- 担当は引き続き**Codex暫定司令塔**。ユーザーの「寝るので5まで」に従い、Task192〜196の比較・採否判断・ベータ作成・機械的な実機場面確認を完了。**見た目/操作感の利用者確認は起床後**。単語区間CPU20%削減は未達。正式化、main取り込み、push、公開は行っていない。
- 作業ブランチ `perf-lyrics-render`。採用コードは **e5f78cb** の前奏/間奏の点灯数依存だけ。最終版/比較記録は **d6ac0aa**。この引き継ぎ更新を別コミットする。mainは計画文書の299aa5d、origin/mainはa7951e7のまま（終了時に実refを照合）。既存未追跡 `.mcp.json` とTask170 md/allowは触らない。
- Aの交互3組で前奏CPU中央値31.23→7.90%（74.7%減）、draw81→5。単語CPU35.62→35.59%で削減なし。遅延フレーム差は追加1組で再現せず、原因未特定のため滑らかさ改善とは報告しない。前奏traceはdoFrame両63回、draw63→4。時計/単語塗り/色/タイミングは維持。詳細は[比較記録](performance/2026-11-06-lyrics-render-comparison.md)。
- B1は3組すべて測定完了。CPU中央値36.12→36.13%、RT25.24→25.35%で不採用。`/tmp/yluncher-lyrics-background` / `perf-lyrics-background` / **3df8267** を独立保持し、取り込まない。追加Offscreen背景は任意候補のため今回は未実施。
- Cは `/tmp/yluncher-lyrics-shader` / `perf-lyrics-shader` / **74e7001**（指示書のみ）で保留。LyricWordBrush.ktとLyricWordBrushTest.ktの新規2ファイルは同worktreeに**未追跡**で残る。12件すべてRobolectricのsoftware CanvasがRuntimeShaderを拒否し、画素比較前に失敗。失敗XML/ログを保持、Ignore/期待値緩和なし、本体未配線。GPUの画素/性能は未確認。次に追うならGPUで比較できる検証方法の設計が必要。
- 検証: Task193の指定LyricsPaneTestは最適化前57件/6失敗→実装後**57件成功**、error/skip 0、既存49件無変更。B1のHomeMiniPlayerTestは**40件成功**、Cは**12件/12失敗**で採用しない。成功済み試験の再実行と全試験は行わず、各実行コマンド/失敗経緯は比較記録へ記載。
- Task196 `.codex-bak/20261106-005509/` は版2ファイルだけ更新、`/home/munde/tools/gradle-run.sh :app:assembleRelease :panelhost:assembleRelease` 1回47秒成功。実機は本体 `com.gt8d.launcher` / 中継 `com.gt8d.launcher.panel` とも **2.3.1-beta2 / 49**、ADB **192.168.137.200:40275**。両install -r後の版/実機base.apkハッシュを照合。本体SHA256 `186dd05b0a10e8078537cd2876fbfb0dfc85de9617012e8b896aaf3a93772c1c`、中継 `b66a5defb99effa62e1c01b2017026812530c31a26762447b4b4096b0f72d249`。APKは `build/perf-lyrics/final-beta2/`。
- 既存署名SHA256 `44d8c612bd3948e265840f28adff0f820d5893d0ba24d888b041ca16544f7f6d`、HOME、通知リスナー5件、accessibility（carsysoのみ）は維持。初回compileのART verifyを確認して既存ProfileInstallReceiverのINSTALL_PROFILE→再compileを実施し、最終 **speed-profile / cmdline** を確認。比較窓のspeed条件とは区別する。
- 最終PID30219で保存接続を復元（CONNECT/READY 1,510ms）、LemonのApple歌詞cache=miss成功（40行/277語）、怪獣もcache=miss成功（46行/318語）。再入力なし。歌詞ON/OFF、37.876秒停止→144.857秒前方→54.458秒後方シーク→再開、連続行送り、異なるアルバムへの背景/歌詞更新、セット4のパネル＋Maps→HOMEを確認。Plain/Loading、幅/font/zero-size等の人工ケースはユニットで確認し、全ケースの実機再現とは扱わない。
- 最終は単一のHomeActivity、歌詞ON、**怪獣15.068秒で一時停止**。19.08秒の停止窓はCPU0.21%/draw0。確認中のPID変更なし、同PIDのAndroidRuntimeエラー出力なし、熱状態0（実温度未取得）。PCは通常ミラー、display0 1920×1080/238dpi/**30Hz**。RAV4の60Hzでの検証は未実施。SIM/ネットワーク/解像度/Hzの変更なし。
- 実装担当・Gradle・比較scriptはすべて終了。一時PNG12件を削除済み。数値/traceは `/tmp/yluncher-render-comparison/`、停止窓は `/tmp/yluncher-perf-20261105/beta2-final-paused.json`、APK/XMLはGit管理外 `build/perf-lyrics/`。認証値/歌詞本文をGitへ記録しない。
- 次の一手: 起床後にベータ2の見た目と操作感を利用者へ確認する。単語区間の削減目標未達を共有し、追加GPU検証に進むかを別途設計する。正式版を依頼された場合に全試験をまとめて1回、版更新/実機確認後に対象のpush・公開へ進む。以下は進行時点の履歴であり、「進行中」は当時の状態。

## 描画軽量化: 背景の比較開始、Shader保留 (2026-11-06 00:47)

- Task194の実装/検証が完了。worktree `/tmp/yluncher-lyrics-background` の3df8267に記録、40件成功/失敗・error・skip0。先行5回は新規の寸法fixture待機タイムアウト（旧実装でも再現）、手動clock/snapshot反映で全期待値を維持して解消。release1回成功。実装担当停止済み。候補B1本体SHA256 `68e1b27a829b159d1a298f3a829ab8a9350baccea9c36568c39a778208e78c8d`、同署名48/beta1。`build/perf-lyrics/background`に保存。
- 司令塔が `b-base-1/2/3`（interlude APK）と`b-layer-1/2/3`（background APK）の単語30秒交互比較を実行中。まだBの採用を決めていない。単語の追加診断1組はcontrol35.59%/interlude35.68%、遅延27/29で差は再現せず。前奏traceはdoFrame両63回、draw63→4、RT合計1,032→66ms。Aをベータ採用候補に進める。
- Task195 `.codex-bak/20261106-003005/` は実験環境非対応で停止/保留。新規2ファイルは `/tmp/yluncher-lyrics-shader` に未追跡のまま保持。12試験全部 `Software rendering doesn't support RuntimeShader`。画素差やGPU対応は未測定。既存コード無変更・本体へ未配線・APK未作成。失敗を消さず、mainへ取り込まない。実装担当は停止済み。今後のGPU専用検証は別設計とする。
- Task194/195の指示書/allowをmain作業場所にも複写し、比較記録へ経緯を追加した。両実装担当のallow警告は指定--tests引用符の正規化差のみ。全テストの再実行なし。次はBの採否→Task196で両beta2/49→実機の場面確認→最終記録。利用者の見た目確認は起床後。
- Aの停止中の点領域を実機で比較し、同じメディア位置の84×30px領域のRGB差は0（このケースは0点灯）。候補/対照PNGは/tmpのみ、終了時削除する。既存PythonにPillowはなく使わず、標準ライブラリのPNG読取で比較した。ツール/依存インストールなし。

## 描画軽量化: 交互3組と次の候補 (2026-11-06 00:29)

- main作業場所は `perf-lyrics-render` / e5f78cb、前奏改善のユニットとrelease完成。実機A/B 3組を完了し、[比較記録](performance/2026-11-06-lyrics-render-comparison.md)を作成中。前奏CPU中央値31.23→7.90%（74.7%減）、draw81→5。単語CPU35.62→35.59%、目標20%未達。単語の遅延フレーム数に差があるため、追加確認を実施中で正式採用は未確定。
- 別枠のLemon約40〜60秒atraceは、RenderThread DrawFrames p50が基準18.435ms/候補17.817ms、p90が24.729/25.731ms。main doFrame p50は4.305/4.416ms。両版の描画時間に大差はないが、3組の遅延率差を取り消す根拠にはしない。追加の対照/候補1組を `a-*-delaycheck` として実行中。元3組は除外しない。
- Task196候補build `.codex-bak/20261106-000443/` はファイル編集なし、release1回1m08s成功。候補本体SHA256 `dd0f88a9b516779e229119a04e4075d2818bdad00027579fbb71ef9d004ee75f`、panel `9a5ba9d4872e7d82923c392b91560597728e18edbb8e691b8a5cc89405f47143`。同署名、beta1/48。実機appは比較の都度control/interludeを上書き、panelは対照beta1/48を維持。
- Task194は `/tmp/yluncher-lyrics-background` / perf-lyrics-background（基点e5f78cb、指示書252f26f）で委譲中、ログ `.codex-bak/20261106-002845/`、timeout1800。通常graphicsLayerによる背景だけの分離を先に試す。HomeMiniPlayerと同Testの2ファイル限定、色抽出/版は変更なし。独立worktreeのため司令塔はmain側の記録と実機比較を継続する。
- Task195の準備worktreeは `/tmp/yluncher-lyrics-shader` / perf-lyrics-shader（基点e5f78cb、指示書74e7001）。新規helper/Testだけの画素成立確認に限定し、既存KaraokeLineへは未配線。背景の実機比較待ち時間にこの独立proofだけ先行可能とする。採用判断と本体への統合はA→B→C順、Gradle同時実行は最大2。失敗した実験を本体へ混ぜず、旧方式を維持する。
- 数値元データ/traceは `/tmp/yluncher-render-comparison/`、制御scriptは `/tmp/yluncher-compare-run.py`、`yluncher-perf-v2.py`、`yluncher-trace-run.py`。認証値/歌詞本文は保存しない。一時画面PNGは終了時削除する。最終beta/場面確認/利用者起床後の見た目確認は未完了。

## 描画軽量化: Task193の実装検証 (2026-11-06)

- Task193 `.codex-bak/20261105-235000/` 完了。許可2ファイルのみ、既存49件無変更＋追加8件。最適化前57件中6失敗（1m51s）、実装後57件全成功（1m39s）、error/skip 0。実Canvasの読取依存をSnapshotStateObserverで観測し、強制draw回数とは区別。点中央のNative Graphics画素も1/255で照合。通常/詳細経路の曲・行変更、停止/シーク/再開、前奏終了を確認。
- retainedの寿命は従来の行key単位を維持。新規fixtureにも行keyを追加し、「同じ行の区間変更では2を保持」「別行へ再利用時は0」を別々に検証する形に修正した。既存期待値の変更はない。allow警告1件は従来同様の引用符正規化差で、実イベントのコマンドは指定文字列。R8/実機の確認は次工程。
- 対照Aは4ea66f4相当、同版/同署名で実機上書き済み。ART speedを確認。通常display0へ戻し、Homeは1 Activity。scrcpyは既存5.0.1、通常画面mirror/max-fps60/16M/playback音声、main 1920x1080/238dpi/30Hz（転送用display7/60Hzはアプリ60fpsとは別）。HOME/通知リスナー/補助サービスの設定は保持。
- 測定pilot: Lemon約41〜71秒でCPU35.55/35.97%、RenderThread24.34/25.23%。Paper Flower前奏の6秒窓は歌詞開始が混ざるため不採用。点が出る約2〜5秒の3秒窓へ固定し、pilot CPU28.62%/77フレーム。各APKは同じ再上書き＋compile後、Lemon40秒暖機→0へシーク→40秒待ち→30秒測定、Paper Flower12秒暖機→0へシーク→約2〜5秒を測定する。採否用の交互3組は開始中。熱状態0、HAL温度数値は出ないため温度自体は未測定。

## 描画軽量化の実行開始 (2026-11-05)

- 利用者が就寝前に「5まで進めておいて」と指示。Task192〜196の比較/統合/確認用ベータまで自律継続し、主観的な見た目の最終確認は起床後とする。正式公開/pushは今回行わない。
- Task196先行分 `.codex-bak/20261105-233914/` は版2ファイルのみ変更、release build 1回52秒成功、単体テスト0回。対照Aを `build/perf-lyrics/control/` へ保存済み。本体SHA256 `6f4a6f53815b8b7a063f807f31230506469f74edad9b976a41811a50180eb08f`、panel `7d16342dadf29a932bbd8a6d9f96765947a4b0250ee45f574d86f4ede302c733`。両署名SHA256 `44d8c612bd3948e265840f28adff0f820d5893d0ba24d888b041ca16544f7f6d`。次はTask193の委譲と対照Aの実機計測。
- 比較用のART状態は各上書き後 `cmd package compile -m speed -f com.gt8d.launcher` に固定する。端末helpでspeed/forceの契約を確認済み。通常利用のspeed-profileとは別条件で、旧分析のCPUとは直接比べず今回のA/B間で評価する。
- 利用者の「OK進めましょう」を受領。`perf-lyrics-render` を299aa5dから作成。Task192の比較条件、Task193の2ファイル限定指示書/allow、Task196の版ビルド限定指示書/allowを用意した。次は機能変更前の対照A APKを作るため、Task196を先行委譲する。
- 交互比較時のrelease版ダウングレードを避けるため、対照A/候補Bとも実験用2.3.1-beta1 / 48を使い、候補名/ソース/SHAで識別する。最終採用版は次のbeta/codeへ進める。対照APKを保存してからTask193の実装へ進む。
- 実機接続192.168.137.200:40275はdevice、app2.3.0 / 47、PID9825。通常画面30Hz、仮想display6は1080p/60Hz。前面がApple Music（6）とMaps（0）へ変わっていたため、計測前に曲と単一Homeの条件を揃える。battery温度0は無効値、thermalservice get-thermal-statusは未対応だった。今回の正式版/pushは未着手。

## 歌詞描画の軽量化計画 (2026-11-05)

- 利用者の「歌詞ON時の描画負荷軽減の計画」を受け、[設計](superpowers/specs/2026-11-05-lyrics-render-cost-design.md)と[実施計画](superpowers/plans/2026-11-05-lyrics-render-cost.md)を作成。担当は引き続きCodex暫定司令塔。**今回は計画のみ、実装/委譲は未開始**。
- 初期目標は同条件の単語歌詞区間でCPU中央値20%以上削減（旧約35%なら約28%が目安）とRenderThread短縮。60fps達成とは別に評価する。見た目・単語同期・更新頻度・上下端マスクと既存テストは維持。
- 予定Task192〜196: 比較条件固定→前奏/間奏の点灯数不変時の描画抑制→背景だけの層分離/再利用比較→単語マスクのShader成立確認→有効な変更だけを統合。各候補でbeta実機比較を行い、最後まで先送りしない。背景とShaderの効果は未確認のため、採用は試験結果で判断する。
- 前奏/間奏の候補はCanvasがpositionを毎フレーム読む依存の分離で、時計の更新間隔や点灯時刻を変えない。単語区間の負荷改善と混同しない。背景の追加ラスタ領域は合計8MiB相当を設計上限とし、実メモリを別測定する。Shaderは既存Android API候補で、新規依存を追加しない。未成立なら旧方式を維持する。
- 比較は同一の曲/区間・解像度・display・scrcpy・release最適化/プロファイル状態を揃え、基準/候補30秒を3組。再生待ちや曲替え等を除外。試験の許容誤差を弱めない。見た目は利用者にも確認する。版は初回2.3.1-beta1 / 48を予定、実着手時に履歴照合。公開/pushはこの計画作成の範囲に含めない。
- Git再開時main=d268acb（負荷分析のローカルコミット、未push）。今回の変更は上記文書2件とこの引き継ぎだけ。アプリ/テスト/版の変更、実機操作、ビルド/テスト/インストールは0件。実装担当/Gradle実行なし。既存未追跡.mcp.json/Task170 md・allowを維持。次の一手はTask192の基準固定と、Task193の具体的な指示書/allow作成。

## 負荷分析とscrcpy試験環境 (2026-11-05)

- **担当はCodex暫定司令塔、分析完了・改善実装は未着手**。利用者が「全体を調べて優先順位を決める」を選択。結果と条件、コード参照、未確認事項は [負荷分析](performance/2026-11-05-bottlenecks.md)。通常画面でLemon歌詞ONのCPU34.35/35.90%、OFF3.99/4.01%（1コア100%）を確認。停止ホーム0.16%、非表示の再生中3.35%、セット4＋Maps4.90%。分割の単語塗り条件は未照合で、同一描画の比較にはしない。
- CPUサンプル1,091件/lost 0はRenderThread70.85%、main24.29%。atrace20秒のdoFrame p90 7.48ms、DrawFrames p90 25.83ms。最優先は歌詞の描画範囲/合成、次に非表示の更新/メディアsnapshot、切替時の同期UsageStats照会と復帰時の7日間集計は追加計測対象。背景色や歌詞の見た目を維持する方針。具体実装・改善率はまだ決めていない。
- **利用予定条件は1920×1080・60Hz**。利用者が途中の720p想定を訂正。当時はRAV4未接続、PCでの確認。通常display 0は1920×1080/density238/30Hzの1モードを報告。scrcpy転送画面の60Hzと区別した。車載接続時のAndroidの表示モード/フレーム周期は未確認。
- 利用者とscrcpyを新規仮想画面へ切替。標準サブ画面ランチャーと右端ナビバーが出たため、司令塔が既存scrcpyだけを正常終了/再起動し `--no-vd-system-decorations` を追加。**当時はdisplay 6: 1920×1080/238dpi/60Hz、YLuncherの試験用root task 3318**。右端の重なりが消えたことをウィンドウ画像で確認。通常display 0には設定アプリを開き、元のHomeActivity/task3305を隠して二重描画を避けた。通常画面のwm size/density/Hz設定は変更なし。
- 当時のWindows scrcpy 5.0.1引数: `-s 192.168.137.200:40275 --new-display=1920x1080/238 --max-fps=60 -b 16M --audio-source=playback --no-vd-destroy-content --no-vd-system-decorations --print-fps`。終了時に仮想画面のActivityは元画面へ戻る。再起動するとdisplay IDが変わるので固定しない。YLuncherはHOMEカテゴリのみで、`--start-app` 任せにせず、必要に応じ既存の試験用root taskを `am display move-stack` で移す。通常の分割/HOME操作が仮想画面と同一に動く保証はない。
- 仮想画面のLemon ONはCPU35.69%/558描画/28.89秒。ただしframestatsのIntendedVsync間隔は中央値53.11ms、deadline差分の最頻値33.33msのままで、60fps動作を再現できたとは報告しない。仮想画面OFFは再生状態が維持されずBUFFERINGとなり、比較から除外。終了時Lemon PAUSED/84,750ms、歌詞ON、仮想画面のホームを維持。
- 実機app/panelhostは2.3.0 / 47、YLuncher PID9825を維持。アプリ/テスト/版/通信設定の変更、ビルド、単体テスト、インストール、pushは0件。実装担当/Gradleなし。Git開始時main=a7951e7、origin/mainと同期。今回の文書だけをローカルコミット対象とし、既存未追跡 `.mcp.json` / Task170 md・allowは触れない。正式版tag=f0e5c9dは維持。
- 一時数値・トレースは `/tmp/yluncher-perf-20261105/`。認証値/歌詞本文を文書に含めない。端末上の今回のatrace/perfファイル2件は削除済み。次の一手はこの分析を基に、描画範囲/合成の比較設計を指示書へ落とすこと。車載での60Hz、切替の詳細時間、長時間熱/電力は別途未確認。

## ADB接続先 (2026-11-05 時点。2026-11-07 以後は USB の adb を優先)

- 利用者の接続先変更連絡を受け、Windows SDKの `adb.exe devices -l` を実行。新接続先は **192.168.137.200:40275**、状態device、product/device=lito、model=Lito_for_arm64、transport_id=3。続く `adb.exe -s 192.168.137.200:40275 get-state` はdevice、`shell getprop ro.product.model` はLito for arm64、いずれも終了0。ADB shellへの到達を確認した。以後の実機操作はこの接続先を使い、過去の192.168.137.248:5555を固定使用しない。端末設定/アプリの変更なし、テスト/ビルドの実行なし。

## IPv6調査報告のリモート反映 (2026-11-05)

- 利用者の「リモートgit にもコミット＆Push」を受領。IPv6ルール欠落の報告と自己ADBアプリの役割を記録したローカルコミットaa64c7eを、`git push origin main` でmunder-sa/YLuncherへ反映。終了0、リモートmainはcbe45e5→aa64c7e。この完了記録もmainへ含める。
- 差分は文書2ファイルのみ、`git diff --check origin/main..HEAD` は成功。アプリ/テスト/版/端末設定の変更なし、ビルド・テスト再実行0件。v2.3.0-releaseタグはf0e5c9dを維持。既存未追跡.mcp.json/Task170 md・allowは対象外。追加の実装判断なし。

## 追加共有: IPv6ルールと自己ADBアプリ (2026-11-04 22:32 JST)

- 利用者から、IPv6通信の問題は端末の `ip -6 rule add priority 32000 unreachable` に相当するルールが欠けていたことが原因、との報告を受領。続けて、このルールを自己ADBで追加する別アプリを作成中と共有された。端末側の対策はそのアプリの担当として記録する。YLuncher側の既存Fast Fallbackは接続待ちを減らす対策として維持し、今回アプリ/テスト/端末設定の変更は行わない。
- 技術上の区別: `unreachable` は、そこまで経路探索が進んだIPv6要求に到達不能を返すルール。AOSPにもカーネル既定のmainテーブルへの意図しない流入を止める終端ルールがある。この追加を「外部へのIPv6経路を新設する」とは扱わず、IPv4へ切り替える実装では失敗待ちを短縮できるという整理にする。根拠: [AOSP RouteController](https://android.googlesource.com/platform/system/netd/+/refs/heads/main/server/RouteController.cpp#824)、[ip-rule仕様](https://man7.org/linux/man-pages/man8/ip-rule.8.html)。
- 確認区分: 端末の原因は利用者の検証報告。司令塔のその時点の読取 `adb.exe -s 192.168.137.248:5555 shell ip -6 rule show` はdevice not found/終了1で、当時のルール一覧、追加前後の経路差、欠落する契機は未確認。過去のIPv4成功/IPv6接続TIMEOUTという実測はそのまま残す。自己ADBアプリのソース確認・動作確認は未実施。
- Git: 当時の再開時main=cbe45e5、origin/mainと同期済み。正式版タグはf0e5c9d。追記はaa64c7eとしてローカルへコミットし、当日はpush未実施(11月5日の反映結果は上記)。既存未追跡3ファイルは対象外。決めたこと: 利用者報告と司令塔の実測を分け、端末対策とアプリ側対策の役割を記録する。文書のみのためビルド/テストは再実行しない。

## 再開時の要点 (2026-11-04 21:01 JST)

- **正式版v2.3.0のpush完了**: この会話のCodex暫定司令塔が担当。ユーザーの正式版/push指示と実機の表示・同期「問題なさそう」を受領し、Task190/191を完了。正式版コミットはf0e5c9dedb76eccb01bd01f2e86f2caffd07fa33。mainへfast-forwardし、`git push --atomic origin main refs/tags/v2.3.0-release` が成功。直後の `git ls-remote` で両refがこのSHAと一致した。当時のブランチはmain、実装担当/Gradle実行中なし。この完了記録はmainの後続文書コミットへ含める。リリースタグはf0e5c9dのまま維持する。
- **最終検証**: 初回codex-verifyのDebug2,008件中、旧「再入力」文言を期待した1件のみ失敗。Task191で承認済み保持仕様に合わせ、保存/復元文言の可視性と旧文言の非存在を検証した。対象Debug7件が58秒で成功、初回の他2,001件と合わせ全Debug範囲を確認。残りのapp Release2,008件/panelhost Debug5件・Release5件/両Debugビルドは10分55秒で成功。修正後の各範囲はfailure/error/skip0、全Debugやrelease APKを再実行していない。合計4,026件はvariant別の件数であり、重複再実行分を加算していない。詳細コマンド/照合はTask190/191。
- **実機は本体/中継とも2.3.0 / 47**: 同署名のrelease APKをinstall -r済み。HOME/権限/通知listener/補助設定を維持。新PID5038で接続復元READY6,620ms、jp/SAVED・再入力なし。正式版のLemonはApple採用40行/277単語・297ms、ホーム表示を確認。最後はLemon PAUSED/74,307ms。bg-dexoptコマンドはSuccess(性能値の保証ではない)。確認用の一時画像は削除済み。
- **配布物**: Git管理外build/releases/v2.3.0にYLuncher-2.3.0.apk、YLuncher-panel-2.3.0.apk、SHA256SUMS.txt。両署名/47/2.3.0/非debuggableとチェックサムを確認済み。GitHub Release作成・APKアップロードは未実施。今回のpush対象はmainとv2.3.0-releaseタグ。
- **次の一手**: 今回依頼された正式版のmain/tag反映と実機更新は完了。下記の残課題は未完了事項として維持し、次に対応する対象を利用者と決める。Claudeへの復帰指示はまだないため、担当は暫定Codexのまま。
- **残る項目**: 起動直後の設定黒画面はbeta5/6で発生し、HOMEから設定一覧を開き直すと復帰。原因未特定、今回正式版の通常導線では再現なし。認証済みWebデータ削除ONの実機確認、通信断/他アプリ切替等の全場面は未実施。未追跡.mcp.json/Task170 md・allowは既存のまま対象外。以下は経過記録で、過去の「感想待ち/操作停止」は解除済み。

## 20時台の正式版準備の経過

- **正式版の進み具合(当時)**: Task190委譲は2版ファイルだけ更新、両2.3.0 / 47のrelease build成功(1分2秒)、旧同署名/非debuggable確認、両install -r成功。権限/HOME/通知listener5件/carsyso補助を維持、新PID5038。再入力なしの接続復元READY6,620msとjp/SAVEDを画面確認。初回codex-verifyは9分16秒/終了1、Debug2,008件中旧再入力文言の1件だけ失敗/error・skip0。XML130スイートを/tmp/yluncher-v2.3.0-initial-testsへ保存済み。Task191で承認済み新文言と旧文言非表示へ移行し、該当Debug7件と未実行のRelease/panelhost/debug buildを補完する。次は同Taskの委譲。pushは検証完了まで未実施。

- **正式版の作業を開始**: ユーザーが「オーケー、正式版としてpushまでお願い」と指示。感想回答待ち/実機操作停止は解除し、v2.3.0 / 47へ昇格する。Task 190は版2ファイルとrelease buildのみ委譲し、終了後に司令塔がcodex-verifyで全テスト/debug buildを1回。README/導入文書、署名/実機上書き、main fast-forwardとv2.3.0-release新規タグのpushを行う。GitHub ls-remoteではmain/旧tag=3a15ac0・新tagなし、ローカルmainは980964bで現HEADの祖先。GitHubコネクタは404、既存SSH Gitは利用可能。
- この時点のHEADはd151dd9、実機は両beta6 / 46。以下の「公開未実施」「感想待ち」は経過。認証済みWebデータ削除ONや設定黒画面等の未完了項目は、正式版の記録にも明示して残す。

- 担当はこの会話のCodex暫定司令塔。`feat-apple-lyrics`、実装`3e93af7`、再起動検証記録`52f7b19`。本体/中継は実機とも **2.3.0-beta6 / 46**。実行中の実装担当・Gradleなし。既存未追跡 `.mcp.json` / Task 170 md・allowは対象外。push/main取り込み/正式公開は未実施。
- **確認済み**: Task 189の旧6+新12=18テスト成功、Task 188の29テスト成功、両releaseビルド/同署名更新成功。beta6初回の保存値復元はREADY2,628ms・jp/SAVED、再入力不要。接続解除(Webログイン削除OFF)→新プロセスでも未接続を維持→既存Webログインから再取得はREADY1,941ms・jp/SAVED。実トークン/Cookie/認証画面は取得していない。
- **端末全体の再起動後も復元成功**: 利用者の「ok つないだよ」後、同じ192.168.137.248:5555へdevice接続、sys.boot_completed=1、uptime148.44秒、YLuncher新PID4412を確認。HOME→設定一覧→Apple歌詞の通常導線だけで、再入力/WebログインなしにREADY2,635ms、ネイティブ画面jp/SAVED・入力空を確認した。公開refresh2,139ms/account200まで2,633ms。WebViews0。設定黒画面はこの導線では再現なし。利用者へのADB再有効化依頼は解決済み。
- **Apple実歌詞2曲の採用成功**: 利用者の「通信可能だよ」を受け画面操作を再開。Lemon(1537460612)はApple採用40行/277単語・635ms、怪獣(1795905600)は46行/318単語・2,346ms。固定ログaccepted=true/reason=OK/source=APPLEとmedia_sessionの曲を照合。両方ともホームとセット1の分割パネルで表示を確認。SIM/回線設定は司令塔から変更しておらず、復旧方法や原因は断定しない。
- **操作確認**: Lemon一時停止75,070msで2回の目視間も歌詞表示を維持。シークはタップでは変わらず、既存仕様のドラッグで停止のまま140,174msへ移動し現在行が切替。停止/シークだけのApple再取得ログ増加なし。怪獣の歌詞OFFでジャケットへ戻り、ONでcache=hit/ms=0、分割表示でも現在行を確認。PID4412のAndroidRuntime:E出力なし。詳細はTask 179末尾。
- **当時の待ち/次の一手**: ホームへ戻し、利用者へ実機の歌詞タイミング/表示の感想を依頼済み。**回答まで画面操作は停止**。自動再生による次曲遷移はあり得るため、再開時は曲と再生状態を読み直す。利用者評価後、認証済みWebデータ削除ONと設定黒画面の残項目を整理する。
- **その他の未完了**: 新プロセス直後の設定黒画面(beta5/6で発生、HOMEから開き直すと復帰、今回の通常導線では再現なし/原因未特定)、認証済みWebデータ削除ON、利用者による音との同期評価、通信断/他アプリ切替等の全場面。2曲成功を全対応曲/全環境の保証にしない。以下は当時の状態を残す経過記録。

## 18時台の経過・通信改善と実機検証

- **再起動前の最新状態**: beta6で「Webログイン情報も削除」をOFFにして接続解除→未接続/保存表示なし→force-stop/HOMEの新PID16172でも同状態、接続診断なしを確認。既存Webログインを開き固定接続ボタンを押すと、再入力なしでREADY1,941ms・ネイティブ設定jp/SAVEDへ復帰。Web画面/秘密値は取得していない。次に合意済みのGT8D全体再起動を行う。直前ADB service.adb.tcp.port=5555/persist.adb.tcp.port空、sys.boot_completed1、uptime8,434秒(解除検証前)。再接続できなければ利用者の実機操作が必要になる可能性がある。
- 新プロセス直後の設定黒画面はbeta6でも再発。HOME→設定一覧を開き直すと復帰、AndroidRuntime:Eなし。原因未特定の別検証項目として残す。
- **最新: Task189=`3e93af7`、両beta6 / 46へ実機更新成功。初回復元READY 2,628ms、jp/SAVEDを画面確認**。新PID12215、再入力/Webログインなし。最初の301は1,075ms、公開refresh2,084ms、account200まで2,625ms。beta5の初回35,007ms TIMEOUTから改善。1回測定であり全条件の保証ではない。署名/HOME/通知/Bluetooth/5通知listener/carsyso補助設定を維持。Your LifeのApple取得は335ms/UNSUPPORTED→LRCLIBで、Apple単語歌詞成功とは扱わない。次にGT8D全体再起動後の保存復元を確認する。
- **最新18:43: Task189実装・レビュー・18テスト・beta6 APK準備完了、workerなし**。183316の再委譲はsealed interfaceのテストコンパイル失敗→fixtureをJVM proxyへ変更→18件中1件失敗→1hostの再利用検査を2host検査より前へ移し、全期待値/項目を維持して18件成功(26秒)。既存6件/.codex.conf/SDK/AGP/compiler無変更。release1回1分19秒成功。共通policy/取消/固定例外/TCP競争/HTTP再送防止の実装全文・テスト全文・XML・実コマンド照合済み。次は同署名の両beta6 / 46へ実機更新して初回復元を測る。
- beta6 app3,340,574bytes(前版から301,736bytes増)、panel2,021,093bytes。双方署名verify成功・従来証明書一致、HTTP notice内蔵。manifestのWebログインActivityとstartup providerは非exported、OkHttp PlatformInitializerが登録された。秘密や歌詞を保存する新機構は追加していない。
- その間の実機beta5: PSS82,056KiB/RSS220,704KiB/WebViews0の一点測定。厳密な性能基準ではない。Apple本体は再起動後もLemon songリンクで遷移せず、公式iTunes lookupのalbumリンクは「地域で使用できない」、アプリ内Apple/ライブラリ検索も結果が出なかった。Apple実TTML2曲検証は引き続き未完了。端末全体の再起動はまだ行っていない。
- **Task189の再開条件: OkHttp/テスト依存3本を5.3.2へ統一**。182029の委譲は8ファイル実装→checkDebugAarMetadataで失敗して終了0。5.5.1 Android AARはSDK37必須。テスト実行0件/release未実行。司令塔が公式metadata/AARを読み、5.3系最新5.3.2はSDK35を排除しないことを確認。Okio3.16.4/stdlib2.2.21、compiler2.1.0とのコンパイル互換は次に実検証。SDK/AGP/検査ルールは変更しない。5.3.2公式ソースは/tmp/yluncher-task189-reference-5.3.2、固定依存取得だけCODEX_NOTE例外を維持してCODEX_RESUME=1で再開する。
- Task189初回181602はwrapperの一般的な外部接続禁止との矛盾で無変更/テスト未実行のまま終了0。ユーザーが今回承認した固定依存のGradle解決だけをCODEX_NOTEで例外明記して再委譲する。wrapper/.codex.conf/forbidden変更なし。公式ソースの読み取り資料は/tmp/yluncher-task189-referenceへ司令塔が取得。
- **最新: Task 188=`c1e9b63`、両beta5 / 45実機更新成功。IPv6到達性の問題が有力。ユーザーは通信側の対策も今回含めることを承認済み**。Task 189でApple通信だけOkHttp5.5.1のFast Fallbackへ移行する。指示書/allowに範囲8ファイル、既存Transport6件と新テスト、beta6 / 46を具体化。署名/権限/HOME維持、PID31768。初回は公開最初の301まで20,225ms・refresh全体22,721ms、account中に35,007ms TIMEOUT。解析はページ20ms/asset54ms。端末curl IPv4は301/0.728秒とAPI404/0.240秒、IPv6はいずれも6秒のTCP接続TIMEOUT。proxy/private DNS globalはnull、設定は変更していない。
- beta5でも保存済みjp/SAVEDへ再確認成功(account10,266ms/全体10,269ms)、再入力/Webログインなし。設定が一時黒画面になったがHOME→設定の開き直しで通常表示、当該PIDのAndroidRuntime:Eなし。原因未特定、恒常的な描画不具合とは断定しない。
- 担当はこの会話のCodex暫定司令塔。feat-apple-lyrics、Task 188の実装/レビュー完了、workerなし。次は両beta5 / 45を実機へ上書きし、保存情報の初回復元を段階ログで診断する。正式公開/push/main取り込みは未実施。
- ユーザーが「いまOFFに戻しました」とSIM OFFを報告。司令塔は回線設定を変更していない。その後beta4のYLuncherをforce-stop→HOMEで再起動(PID24341)、SAVED/確認中→再びTIMEOUT。したがってSIMだけで初回失敗の説明はできない。保存情報は残っている。Webログインや再入力はしていない。
- Task 188 `.codex-bak/20261104-175111/`終了0。許可7ファイルだけ変更、既存Client/Provider17件と.codex.confは無変更。追加12件を含む29件成功(1回1分22秒)、release成功(1回49秒)。差分/全文/実コマンド/XMLを照合済み。allow警告は既知の引用符正規化差だけ。通信条件・期限・再試行・取消の契約は維持し、診断既定OFF/AppGraph2箇所だけON。秘密を受け取れない型/固定ログ文法を新テストで検証。
- 両beta5 / 45 APKは既存と同署名。ハッシュはTask 188末尾。この時点の実機はまだ両beta4 / 44。歌詞ON、Your Life / DYGLはUNSUPPORTED→LRCLIBを確認済みだがApple歌詞採用成功ではない。プロセス再作成/上書き後の復号と再試行接続は確認済み、初回成功・端末全体再起動・認証済みWebデータ削除・2曲/PanelのApple歌詞採用は未確認。
- 下記17時台は経過記録。「回答待ち」「操作停止」などは解除済み。当時の未追跡 .mcp.json / Task 170 md・allowは対象外。Task 184の独立worktreeは完了・清潔。

## 17時台の経過・トークン保持の実装

- **実機は本体/中継beta4 / 44、保存済み接続でjp復元成功**。Task 187は `597306b`。beta3の保存成功後、両install -r成功、PID15545→31716、既存権限を維持。設定でSAVED/再確認中→TIMEOUTとなったが、保存情報は消えず、60秒以上後に「保存済みの接続を確認」だけでCONNECTED jp/SAVEDへ戻った。再入力/Webログインなしで実機Keystore復号と上書き保持を確認。古い削除完了表示も消えた。
- **残る問題: 新しいプロセスの初回接続だけTIMEOUTが2回続いた**。公開curl到達性だけでは理由は特定できない。Task 188で秘密を含まない閉じた段階名/時間だけを追加し、beta5 / 45を準備する。Client/Providerの時間制限/要求/キャンセルは変更しない。対象の既存17テストと新診断だけを検証。実機更新後のcold復元で原因を調べる。
- 更新後のUIDはu0_a194、PID31716。再試行直後のtopではCPU0%/累計5.09秒だったが単一時点なので原因の断定には使わない。uiautomator dump /dev/ttyから既知ステータスだけ抽出する試みはXMLを得られず、画面確認へ戻した。秘密のUI全文を出力/保存していない。
- Task 188初回 `.codex-bak/20261104-174719/`は既存ClientTestの空ログassertとの矛盾で無変更/未実行のまま終了0。司令塔は既定OFFのdiagnosticsEnabledオプションとAppGraphだけの明示ONを具体化して再委譲する。既存assertは変更しない。有効時は新規helperテストで別途検証する。
- 診断準備中にbeta4の歌詞をONへ変更。Your Life / DYGLではAppleのHTTP/TTML経路からUNSUPPORTED(340ms)が返りLRCLIBへフォールバックした。Apple単語歌詞の表示成功ではない。Lemonの曲リンクはApple本体で読み込み中となり、metadataはYour Lifeのまま。SIM/回線は変更していない。
- **利用者回答後の再試行で、beta3の接続jpと端末保存に成功**。初回はWebログイン済みでもSession接続TIMEOUTで保存未完了。端末の既定Wi-Fi/公開接続先のcurl到達を確認し、回線設定を変えず既存Webログインで1回再試行して成功。原因は未特定。固定表示以外の認証情報/URL本文は取得していない。利用者回答を受けたので実機操作停止は解除済み。
- **Task 187実装/レビューとbeta4 APK準備完了**。`.codex-bak/20261104-172934/`終了0、許可4ファイル、9件テスト成功・失敗/エラー/スキップ0(1回53秒)、release1回39秒。旧版と同署名、44 / beta4。詳細/ハッシュはTask 187。次は保存済みbeta3へ上書きし、更新/プロセス再作成で復元できるかを確認する。実行中workerなし。下の「回答待ち」は直前の経過。
- **実機は本体/中継beta3 / 43へ更新済み、Appleログインの利用者回答待ち**。Task 186実装は `dd2ddaa`。両install -r成功、版/署名/HOME/権限は一致。Home→設定→Apple歌詞の通常導線を確認。空の接続状態で解除の初期ONとWebView削除完了callbackを実機確認。実アカウント入りの削除や保持は未確認。
- **当時は実機の画面操作/スクリーンショット/UIダンプを止めている**。AppleMusicWebLoginActivityの前面だけ確認し、利用者にAppleログイン→「このアカウントで接続」→結果表示を依頼。パスワード/トークンは共有不要。回答を受けてから実機操作を再開する。
- 待機中の追加修正は[Task 187](../tasks/187-apple-clear-receipt.md)。CLEAREDが新規register後も残り、再ログイン後に古い削除完了表示が出るため、受理時にCLEAREDだけIDLEへ戻す。FAILED/CLEARINGや処理本体は変えない。対象WebDataテスト1件追加・同クラスだけ確認し、両beta4 / 44を準備する。**beta4導入は利用者のログイン回答後**に行い、保存済みなら上書き復元の実機確認を兼ねる。
- **Task 186の追加検証とbeta3 APK準備まで完了**。Task 185の統合は `d52cd05`。`.codex-bak/20261104-171515/`終了0、許可3ファイルだけ変更。変更したUIクラス17件が1回成功・失敗/エラー/スキップ0、両release buildも1回成功/R8とlintVitalを含む。全差分/実コマンド/XMLを照合し再実行なし。次は署名照合済みのbeta3 / 43を実機へ導入する。テスト/版の変更と記録は直後のローカルコミットに含める。
- APKは本体3,022,454 bytes、中継2,021,093 bytes。旧版と同署名。SHA-256とrelease内backup XML/非exported Activity/assetsの確認はTask 186末尾。実機の最後の読み取りはbeta2 / 42、前面Brave、Apple MusicはYour Life / DYGL / Thirstを一時停止、YLuncher PID4467。認証画面・私有データは取得していない。
- 担当はこの会話のCodex暫定司令塔、ブランチfeat-apple-lyrics。ユーザーの設計了承「ok」を受け実装を進めている。Task 182=`d2473e5`、183=`3284de5`、184の取り込み=`c7f7be9`。Task 184の元worktreeは `/tmp/yluncher-apple-token-web` / feat-apple-token-web / `29836f4`、作業完了・清潔。
- **Task 185実装/レビュー完了**。`.codex-bak/20261104-164552/`終了0、許可17ファイルのみ。テストコンパイル失敗→55件中4失敗→55件成功(4/16/15/8/12)、失敗/エラー/スキップ0。初回ハンドラ生成、空popupの戻る、狭幅ラベル、RobolectricのMain looper待ちを修正。既存9件の検証条件を維持。変更/コマンド/結果XMLを司令塔が照合、成功後の再実行なし。
- 保存のAppGraph配線、利用時復元、非exported組み込み画面、前面だけのCookie確認、保存/解除表示、完了callback付きWebViewデータ削除、backup除外、WebKit1.13.0と由来文書を実装。通常ホームではWebViewを初期化しない。実機認証/Keystore/削除API対応/release-R8は未確認。
- 次は[Task 186](../tasks/186-apple-retention-beta.md)。解除キャンセル後に合成入力の実値が次の接続・保存へ渡る検証を1件追加する(マスク表示の前後一致だけでは同長の別値を検出できないため)。変更したUIクラスだけ検証し、本体/中継をbeta3 / 43へ更新してrelease build。既に通った基盤/他クラスは理由なく再実行しない。
- 実機の直前読み取り: 本体/中継beta2 / 42、署名表示2728742d、HOME=YLuncher、通知/Bluetooth許可、通知リスナー5件、ユーザー補助carsysoのみ。ADB接続192.168.137.248:5555は利用可能。SIM/ネットワーク設定は触っていない。まだAPK更新なし。
- 実機導入後はユーザーによるAppleログインが必要。入力中は画面取得/UIダンプを止める。保存表示→プロセス再作成/上書き/再起動等の保持検証と、Task 179のApple歌詞実採用(2曲/ホーム/パネル)を継続する。AMLL/LRCLIBをApple成功と混同しない。push/main取り込み/正式公開は未承認・未実施。
- 既存未追跡 `.mcp.json` とTask 170のmd/allowは除外。以下は設計開始からの履歴であり、「未実装」等の記載は当時の状態。

## トークン保持・設計から実装までの履歴

- **実装開始**: 設計コミットは `16740b7`。ユーザーの「ok」を受け、合意した保存→復元→取得画面→実機の工程へ進む。Task 182の指示書/allowで暗号化ストア4ファイルと対象2クラスのテストを具体化した。後続のSession/UI実装はTask 182のレビュー後に委譲する。下の「設計段階」はこの実装開始前の記録。
- **Task 182完了**: `.codex-bak/20261104-160719/`、終了0。指定4ファイルを実装し、対象テストは初回12件中1失敗→AES以外の鍵の明示拒否を実装して12件成功(9+3)、失敗/エラー/スキップ0。全文と実コマンド/XMLを司令塔が照合。引用符のallow警告は既知の正規化差だけ。Keystore/AES-GCM、bounded/atomic保存、破損拒否、削除と並行操作を合成値で検証済み。実機Keystoreは未確認。次はTask 183でSessionへ組み込む。
- **Task 183完了**: Task 182は `d2473e5`。`.codex-bak/20261104-162335/`の委譲でSession/retention/新規テストの許可3ファイルを実装。指定2クラスは1回で19件成功(既存9+新規10)、失敗/エラー/スキップ0。既存テストは無変更。司令塔が全差分とXML/実コマンドを照合し再実行なし。復元の1回読取/認証前未接続、通信失敗保持、世代競合、保存中と戻り境界のキャンセル回収、解除のアプリscopeでの完遂を確認。
- **Task 184も独立worktreeで完了**: `/tmp/yluncher-apple-token-web`、ブランチ `feat-apple-token-web`、コミット `29836f4`。同worktree `.codex-bak/20261104-162739/`でCookie/URL純計算2ファイルを実装、元21ケースを維持した5テスト1回成功・失敗/エラー/スキップ0。司令塔が元ZIP/全文/結果/実コマンドを照合。主作業場所への取り込み後に取得画面と設定導線を実装する。main側Task 183と同時Gradleは最大2本の範囲。
- 実装準備の読み取り: 実機 `dumpsys webviewupdate` はGoogle WebView **156.0.8078.47** がinstalled/enabled。公式配布のWebKit 1.13.0のPOM/AARをメモリ内で調べ、AAR212,088 bytes/minCompileSdk34を確認。これは依存導入ではない。1.13で追加された完了通知付きWebStorageCompat.deleteBrowsingDataを使うため候補を1.8から1.13へ更新する。実機の機能対応はWebViewFeatureで別途判定。通常ホームでWebViewを初期化しない方針は維持。
- 担当は引き続きこの会話のCodex暫定司令塔。ブランチは `feat-apple-lyrics`。今回の設計開始時のHEADは **`4e37f14`**、背景改善の実装は `39851bd`。今回の変更は設計・実装順序・この引き継ぎの3文書だけ。アプリ/テスト/版の変更、依存導入、ビルド、実機への更新は行っていない。
- ユーザーの次の依頼は「トークンの保持」と、提供したMusic Tokenアプリとの連携の設計。ユーザー回答は **GT8Dでトークン取得に成功済み / 元の署名鍵は手元にない / 取得画面をYLuncher内に組み込む**。既存Music Tokenは残し、組み込みWebViewでは初回のApple再ログインが必要になることを説明済み。既存アプリからのマスク付き手動入力も維持する。
- 資料は `/home/munde/.codex/attachments/7d3a9c1a-fe55-4572-ba63-4c88f6aa957f/MusicToken-source.zip`。SHA-256 `33f6bdcf43b5292ff52acd2789a11c7851db53a55068b212eb64d62a4bb7ce66`、13エントリ/59,745 bytes。ZIP内のソース等を読み取り、添付のビルド/取得スクリプトは実行していない。ADBの `pm list packages local.musictoken` と版を絞った `dumpsys package local.musictoken` で1.0 / 1を確認。実トークンやCookie領域は読んでいない。元アプリの純粋テスト21ケースは提供資料の報告で、今回の実行結果ではない。
- [設計](superpowers/specs/2026-11-04-apple-token-retention-design.md)と[実装順序](superpowers/plans/2026-11-04-apple-token-retention.md)を作成。認証成功済みトークンをKeystore/AES-GCMでnoBackupFilesDirへ保存し、再起動後は必要時に復元/再確認する。通常ホームでWebViewを初期化しない。WebViewのCookie保存は別管理で、バックアップ除外と解除時の削除対象を明示した。通信失敗では消さず、既存Clientの公開Bearer更新後も認証拒否が続く場合に保存値を無効化する。解除/差し替え/遅延復元の世代競合を検証対象とする。
- **設計段階であり、実装委譲はまだない**。次の順序は暗号化ストア → Sessionへの保存/復元統合 → 組み込み取得画面 → 次ベータで実機検証。実装に着手する際はファイル形式/鍵alias/上限、復元条件、WebView保存領域とバックアップ規則、旧「再入力」文言のテスト移行範囲を指示書・allowへ具体化する。GT8DのKeystore動作、組み込み画面での認証、復元の実動作は未確認。ソース記載のWebKit 1.8.0は候補で、依存導入済みとは扱わない。
- 実機は引き続き本体/中継とも **2.3.0-beta2 / 42**。背景改善はユーザー了承済み。Task 179のApple歌詞の実データ採用・操作場面は未完了で、次ベータの検証へ継続する。今回の設計で認証/歌詞取得が新たに成功したわけではない。
- 再開時に `git status --short --branch` / `git log -3 --format='%h %s'` と引き継ぎを照合し、`ps -eo pid,ppid,etime,args` の絞り込みでcodex-run/codex exec/GradleWrapperMain/GradleWorkerMainの実行中プロセスなしを確認。既存未追跡 `.mcp.json` とTask 170のmd/allowは対象外。文書のみのためアプリテストは実行0件、失敗件数は該当なし。
- 文書検証: `git diff --check` は終了0。読み取り専用の `python3 - <<'PY'` で3文書のローカル参照22件と行末空白を検査し、エラー0。設計/計画の全文と既存Session/Client/manifestを照合した。この文書変更のコミットは件名 `docs: Apple Music接続保持と組み込みログインを設計` で探す。push・公開は今回の範囲に含めない。

## 背景改善完了の記録 (2026-11-04)

- 担当はこの会話のCodex暫定司令塔。背景改善は **`39851bd` (feat: ジャケット背景の色差と複数色を改善)** にコミット済み。ブランチは `feat-apple-lyrics`、直前のApple実装は `6e26078`。push・main取り込み・タグ・正式公開は未実施。
- **Task 180/181完了、実機は本体/中継とも2.3.0-beta2 / 42**。最大3色と彩度を考慮した抽出、コントラストで暗さを調整する静止背景にした。ユーザーは旧テストの新仕様移行を明示承認し、実機を見て「かなりいいですね」と評価した。この見た目を採用する。
- Task 180の指定5クラスは1回で101件成功・失敗/エラー/スキップ0。司令塔が全差分、コマンド、XMLを照合。補間の最小比4.936374656958221、多色/フェード/白の重なり4.949967208384362。旧56上限以外の検証を維持し、新しい3色の実描画も確認。Task 181のreleaseビルドは1回成功/47秒。両委譲は終了済みで実行中の作業なし。
- APKの署名は旧版と同じSHA-256 `44d8c612bd3948e265840f28adff0f820d5893d0ba24d888b041ca16544f7f6d`。両方install -r成功、版/署名/権限を照合。本体APK SHA-256 `0bd47f1c01e670267257bf2dabad8f38433d88e751f6634b0be8fbd11c6d8492`、中継 `ebce9b2368f3bd601685ac07359d7beebe607331f98554a3f230fb137d38f593`。詳細は[Task 181](../tasks/181-artwork-palette-beta.md)。
- 実機では異なるアルバムWAVES/Lemon/怪獣で青、緑〜青〜紫、青〜茶への色差、歌詞切替時の維持、セット1の分割パネルへの同配色を確認した。ホーム2画像とパネルの空白背景を各6地点採取し、3停止点の計算値とRGB最大1階調差で一致。採取色の主要文字比は最小5.1411。全画素/全場面の文字を測定したという意味ではない。
- 抽出完了ログは初回173ms、Lemon10ms、怪獣3ms。分割で別アプリのメタデータが変わる場面は3〜64ms、怪獣への戻り28msも記録。厳密な性能前後比較はしていない。最小の3〜10msだけで性能合格とは報告しない。静止背景/再抽出抑止/共有/非破壊は対象テストで確認済み。
- HOME、通知/Bluetooth、通知リスナー5件は更新前後一致。**ユーザー補助は更新前からcarsysoのみで、今回もその状態を維持**。PiP用YLuncherサービスが外れた原因はこの背景作業では調べていない。導入文書にはforce-stop/install -rで外れる場合の注意あり。SIMはユーザーがOFFにして復旧した状態から変更していない。
- 確認後のHomeActivity起動は成功したが、後のスクリーンショットではApple Music本体が前面。最終media_sessionでは怪獣が一時停止、YouTubeはSTOPPED。歌詞表示は比較のためOFFへ切り替えた状態、パネルの表示設定は変更なし。実機の見た目はユーザー了承済みなので、これ以上の画面操作は行わず終了する。
- **未完了はApple歌詞の実機採用と操作場面の検証(Task 179)**。以前の認証jp成功は確認済みだが、その後のプロセス再作成とbeta2更新でメモリ上のトークンは失われる。次は実機の接続設定を開き、利用者によるマスク入力で再接続して、Apple採用ログと実TTML表示を確認する。今回の歌詞表示はAMLL/LRCLIBであり、Apple採用成功と取り違えない。
- 既存未追跡 `.mcp.json` とTask 170のmd/allowは引き続き対象外。背景設計/決定事項は[設計](superpowers/specs/2026-11-04-artwork-palette-design.md)と[Task 180](../tasks/180-artwork-vibrant-palette.md)に記録した。

## 背景改善着手時の記録 (2026-11-04 15時台)

- **Task 180実装・司令塔レビュー完了**。`.codex-bak/20261104-151806/`、終了0、許可7ファイルだけ変更。指定5クラスのテストは1回で101件成功(17/6/19/39/20)、失敗/エラー/スキップ0。最小コントラストは境界色/補間4.936374656958221、多色・フェード・白の重なり4.949967208384362。全差分とテストXML、実行コマンドを照合した。allow警告は引用符を正規化する既知の検査問題だけで、実コマンドの引用符は指定どおり。成功後の再実行なし。
- Task 180の決定: HSV/得点/倍率Double、候補1%はLong整数比較、無彩色の直接入力は明るくしない、二分探索では丸め後に合格した値を保持する。独立期待値は65,537倍率点の列挙、追加の色相許容差1度・描画1階調。旧成分56上限だけを承認済み新仕様へ移行し、既存描画/共有/キャンセル/非破壊/レイアウト/連続フレームなしの検証を維持した。
- 次はTask 181で本体/中継を2.3.0-beta2 / 42へ更新してreleaseビルドし、実機比較する。事前読み取り: 本体/中継とも41、署名表示2728742d、HOME=YLuncher、Apple MusicはWAVES/Ride on Waveを一時停止中。通知リスナー全5件は維持。**当時のenabled_accessibility_servicesはcarsysoだけ**で、以前存在したYLuncherは外れていた。今回の背景作業では変更していないため、更新後もこの直前状態と比較し、勝手に有効化しない。

- 追加依頼: ユーザーが背景コードの改善を了承。さらにRULESのテスト期待値禁止と旧RGB上限56の衝突を説明したところ「新仕様に沿ってテストを更新する」と明示承認した。[背景設計](superpowers/specs/2026-11-04-artwork-palette-design.md)・[Task 180](../tasks/180-artwork-vibrant-palette.md)/allowを作成。最大3色、彩度を考慮した選択、文字比4.5維持、静止グラデーションを実装担当へ委譲する。当時の実機beta1/41を基準に、レビュー後にbeta2/42で比較する。Apple歌詞の未確認項目は継続して残る。

- 担当はこの会話のCodex暫定司令塔。Gitは `feat-apple-lyrics` / `6e26078`。実機は本体・中継とも2.3.0-beta1 / 41のまま。アプリコード・版・APKは変更しておらず、ビルド/テストの再実行もなし。未コミットはHANDOFFとTask 179の検証記録、既存未追跡 `.mcp.json` とTask 170のmd/allowは対象外。
- **Apple Musicの読み込み停止は、ユーザーがSIMをOFFにして解消**。司令塔もアルバム表示・曲の再生・メタデータを確認した。GT8D本体の再起動はしていない。以前の再起動候補の質問はこの復旧で不要になった。SIMを再度有効にはしていない。Wi-Fi優先順位/アプリ固有経路のどこに原因があったかは未特定で、常にモバイル通信が優先されると断定しない。
- 接続成功時のYLuncher PID 7878から、後に19802への再作成を確認。トークンはメモリのみのため、以前の「接続済み jp」をその後も維持しているとは扱わない。当時の接続画面を再確認して必要なら利用者に実機で再入力してもらう。Apple歌詞の採用は未確認。今回のログではLemon=AMLL、怪獣/Ride on Wave=LRCLIB。歌詞本文・認証値は記録しない。
- ユーザーの背景色確認依頼により、**異なるアルバム**のLemon (Lemon - Single)、怪獣 (怪獣 - Single)、Ride on Wave (WAVES)で確認した。抽出後の明/暗は順に `#343838/#1A1C1C` (21ms)、`#2C3338/#161A1C` (5ms)、`#192D38/#0C161C` (6ms)。WAVESでは暗い青への変更を視認。Lemonのスクリーンショット内の文字等に重ならない6地点は、グラデーション計算値とRGB各成分0〜1差で一致した。更新/描画は通っているが、見た目の変化が乏しいというユーザー指摘は残る。
- 背景の比較調査: 現行 `ArtworkColors.kt` は最頻の色の箱1つのみを採用し、`24 + 32*c/max` / `12 + 16*c/max` へ変換する。元画像の明るさの差を失い、灰色の加算で彩度も圧縮される。既存v2.0設計§3は「色相の違いを弱く残しつつ暗く制限する」と明記し、第2主要色・多層描画・ぼかしを使わない。この弱さは今回のコピー削減で新しく導入されたものではない。
- 公開一次資料との比較: [AMLL Mesh実装](https://github.com/amll-dev/applemusic-like-lyrics/blob/main/packages/core/src/bg-render/mesh-renderer/index.ts)は縮小したジャケットの各画素に彩度/コントラスト/明るさ補正とぼかしを適用し、複数の色を持つテクスチャを使う。彩度処理はgrayからの差を3倍、明るさ補正は0.75で、現行YLuncherの固定暗色上限とは異なる。[Android Palette公式資料](https://developer.android.com/develop/ui/views/graphics/palette-colors)は彩度・明るさ・出現量を併用してVibrant等を選ぶと説明している。AMLLはApple本体の正確な内部実装を示す証拠にはしない。
- 改善案は、彩度を考慮した2〜3色の選択と、色味を保ちつつ文字コントラストを確保する暗さ調整。まず静止背景/画像変更時の計算で検討する。**まだ提案段階で、背景仕様・コード・テストは変更していない**。変更する場合は既存仕様の固定上限とテストの関係を明記して設計を更新し、指示書/allowから実装担当へ委譲する。4.5:1の主要文字コントラスト検証は維持する。
- 再開時の注意: 最後に確認した画面はホーム、Ride on Wave再生中。再生中のアプリ一覧長押しでは設定画面が開かなかった(原因未確認)。設定を開いたと決めつけず実画面で確認する。次はユーザーの背景比較への回答に沿って進めつつ、Apple歌詞の実機検証も未完了として継続する。

## 実機導入時の記録 (2026-11-04 14:35 JST以降)

- 担当は引き続きこの会話のCodex暫定司令塔。Task 175〜178はレビュー・対象検証完了、Task 179は**実機導入とApple認証接続まで完了**。実歌詞のKotlin解析/表示はこれから。
- Codex再起動後に旧PID 538894がなく、新しい実行元PID 562362を確認。daemon versionはrunning/appServerVersion 0.165.0を返した。旧forbidden判定は解消し、ADB・Gitブランチ作成に成功した。
- 再起動後はPATHにWindows ADBがなく、短縮コマンドはcommand not found。既存の `/mnt/c/Users/munde/AppData/Local/Android/Sdk/platform-tools/adb.exe` を所定の承認で使い、`-s 192.168.137.248:5555 get-state` がdeviceを返した。インストールや権限回避で別ADBを用意したわけではない。
- 実機は本体・中継とも **2.3.0-beta1 / 41**。準備済み2APKのSHA-256が下表と一致することを確認後、本体→中継の `install -r` がともにSuccess。更新時刻は本体14:34:08、中継14:34:18。導入前はともに2.2.1-beta1 / 40、署名表示は前後とも `[2728742d]`。
- 導入前後で既定HOME=com.gt8d.launcher、通知/Bluetooth権限granted=true、YLuncher通知リスナーを含む全リスナー、carsysoとYLuncherのユーザー補助サービスが一致。権限・端末データの変更なし。
- 実機UI: HomeActivity起動成功。アプリ一覧の長押しから設定→音楽→Apple Musicの歌詞へ移動し、説明文・未接続・空のマスク入力欄・無効な接続確認/解除ボタンを確認。その時点でこの画面を開いたまま。ユーザーへ実機へのWeb用トークン入力と接続結果だけの回答を依頼済み。秘密値をチャット/コマンド/ログへ送らない。
- その後ユーザーがトークンを入力し「接続済み（地域: jp）」と回答。司令塔も実機画面で同表示、入力欄が空、解除ボタン有効を確認した。認証付きstorefront取得の実機経路は通ったが、歌詞APIと実TTML採用はまだ未確認。Lemonの公開リンクをApple Musicへ渡すと読み込みが続いたため、Apple Musicだけをforce-stop→MainActivity起動し直して検証中。YLuncherのプロセスは維持し、トークンは再取得/保存していない。
- Gitは `feat-apple-lyrics` を `perf-artwork-copy` / `2b28074` から作成し、レビュー済みの実装・テスト・版・検証記録42ファイルを **`6e26078` (feat: Apple Music単語同期歌詞の試験導入)** にコミットした。ステージ後の `git diff --cached --check` は成功。既存未追跡 `.mcp.json` とTask 170のmd/allowは引き続き対象外。push・公開・main取り込みは行っていない。
- この再開ではビルド・単体テストを再実行していない。起動直後のGT8D取得は空だったが、後のPID 7878指定ログで `[Lyrics] metadata keys pkg=com.apple.android.music` を確認。Apple採用ログはまだなし。端末curlでhttps://music.apple.comへHTTP 301/約0.279秒を確認した。次はLemonと別曲→ホーム/パネルと操作場面の検証。
- 決めたこと: PATHやシステム設定は変えず既存ADBの絶対パスを使う。今回の未接続UIまでの確認を、認証・歌詞取得・表示の合格と分けて記録する。
- 実歌詞検証の阻害要因: Apple Music本体7.0.0 / 1614が読み込み中のままで再生セッションに曲情報が来ない。ユーザーも同じ画面を確認し、スマホ・PCでは再生できると回答。Apple Musicだけのforce-stop/通常起動では解消しなかった。端末のアプリデータ消去・再インストールはしていない。
- 読み取り診断: music.apple.comのHTTP 301/約0.279秒、amp-api.music.apple.comのルートHTTP 404/約0.426秒を確認(いずれも認証なしの到達性確認で、歌詞API成功ではない)。Wi-FiはVALIDATED/NOT_VPN、UID 10192のネットワーク制限はeffective=NONE、INTERNET/ACCESS_NETWORK_STATEはgranted=true。private_dns_mode/specifierはともにnull、設定は変更していない。直近exit-infoはforce-stop、今回のクラッシュ/ANRは確認されず。SVMediaServicesの2件はクラッシュレポーターの初期化エラーで、読み込み停止の原因を示したとは扱わない。ログは認証値/URL本文を出さず分類して確認した。
- ユーザーはその時は別回線を試せないと回答。[Apple公式案内](https://support.apple.com/ja-jp/108093)の別回線確認は保留。GT8D本体の再起動を次の候補として提示し、ADB再接続に実機操作が必要になる可能性・Web用トークンの再入力を説明して回答待ち。この記録時点で本体再起動は未実行。Codex再起動と混同しない。

## 再起動前の記録 (2026-11-04 14時台)

- 担当は引き続きこの会話の**Codex暫定司令塔**。ユーザーは「ADBコマンドは司令塔に許可します」と明示し、その後Codex側の再起動も依頼した。実装担当への権限継承はない。
- Apple Music歌詞のTask 175〜178は実装/レビュー/対象検証完了。Task 179は**2.3.0-beta1 / 41のAPK作成・静的検証まで完了**、実機導入/Android実通信/実データのKotlin解析と表示は未確認。現時点で最後に確認された実機は2.2.1-beta1 / 40。
- 最新Git確認は `perf-artwork-copy` / `2b28074`。Apple実装・文書・版の変更は未コミット。既存未追跡 `.mcp.json` とTask 170文書は対象外として残した。probeスクリプトはTask 175で意図的に変更済み。
- `codex-run` の全委譲は終了済み。最後は `.codex-bak/20261104-141900/` のTask 179、終了コード0。終了後のps検索ではcodex-run/codex exec/GradleWrapperMain/GradleWorkerMainの実行中プロセスなし。
- ユーザーのADB明示許可後も `adb.exe -s 192.168.137.248:5555 get-state` は自動承認審査に `codex-run で禁止 (司令塔が行う)` と拒否された。Gitブランチ作成とタグ一覧にも同じ拒否。迂回せず保留している。
- 制限の読み取り調査: `/home/munde/.local/bin/codex-run` は実装中だけプロジェクト `.codex/rules/codex-run.rules` にadb/adb.exe/git等のforbiddenを作り、EXIT trapで削除する。その時点でこの一時ルールファイルはなく、`/home/munde/.codex/rules/default.rules` にはget-stateのallowがある。`codex execpolicy check --pretty --rules /home/munde/.codex/rules/default.rules -- adb.exe -s 192.168.137.248:5555 get-state` はdecision=allow。起動中環境に旧ルールが保持されている可能性が高いが、内部の保持状態を直接確認したわけではない。
- [OpenAI公式資料](https://learn.chatgpt.com/docs/agent-configuration/rules)で、rulesは起動時に読み込み、forbiddenがallowより優先、変更反映には再起動する手順を確認。ユーザーが再起動を依頼した。自分を単に終了して復帰不能にせず、利用可能な再起動機構を確認してから行う。
- 再起動方法の追加確認: `codex app-server --help` → `codex app-server daemon --help` → `codex app-server daemon restart --help` で管理用のrestartコマンドが存在することを確認。`codex app-server daemon version` はstatus=running/backend=pid、管理対象0.166.0・CLI 0.165.0。この会話の実行元PID 538894も管理対象のapp-server --managed-daemonだった。決めたこと: 手動killではなく、ユーザー依頼済みの `codex app-server daemon restart` を所定の権限で実行する。この記録時点では再起動未実行。接続が切れた場合、復帰後にPID/daemon versionとADB get-stateで結果を確認してから成功と報告する。
- 上記に続けて再起動を実行済み: `codex app-server daemon restart` は承認を得て起動し、対象PID 538894への `shutdown_requested` を出力した。処理session_id=73960、実行プロセスPID 561763。2回の出力取得では追加出力なし・実行中。その後のdaemon versionもrunningのため、**再起動完了と権限反映はまだ未確認**。その時の応答を終えて再接続を待ち、復帰時に確認する。実機への新しい操作は行っていない。
- 再起動後の次の一手: HANDOFFと実Git状態を照合→**司令塔として**ADB get-state→現行版/権限を読む→用意済みAPKを本体/中継の順にinstall -r→版/権限照合→利用者のマスク入力でApple接続→Lemonと別曲のホーム/パネル表示を確認。再委譲中に司令塔を再起動すると一時ルールを取り込む可能性があるため、まず実機検証を進める。

### 準備済みAPK

| 対象 | パス | bytes | SHA-256 |
|---|---|---:|---|
| 本体 | `app/build/outputs/apk/release/app-release.apk` | 2922039 | `c34beae93aff84419360d969bbb5a497b5196e1903bc83f9b6ffa5b2c27d5024` |
| 中継 | `panelhost/build/outputs/apk/release/panelhost-release.apk` | 2021093 | `568e46b03bbf60b75709542643d041ae3e9d4d83bd2c4a43229c1f7bc6034571` |

- Task 179: `/home/munde/tools/gradle-run.sh :app:assembleRelease :panelhost:assembleRelease` は1回でBUILD SUCCESSFUL、55秒/94タスク。版2ファイルだけ変更、追加テストなし。
- 司令塔が両output-metadata.jsonとSDK35 aapt2 dump badgingで**両方41 / 2.3.0-beta1、packageはcom.gt8d.launcher / com.gt8d.launcher.panel**を確認。両APKのapksigner verify --print-certsは終了0、以前の版40と同じ証明書SHA-256 `44d8c612bd3948e265840f28adff0f820d5893d0ba24d888b041ca16544f7f6d`。sha256sum/statは上表のとおり。Javaのnative-access/perfdata警告はあったが検証は成功。
- 関連Androidテストは工程別に計148件成功(6+8+32+9+31+62)、Python構造診断の追加20ケース成功。全テストを実行したわけではない。正式公開・push・タグ作成・main取り込みは未実施。
- 実機での性能・ヒープ量、取得/解析時間の個別計測、Kotlinパーサーによる実データ採用は未確認。PCプローブの認証値と歌詞本文は記録/保存していない。
