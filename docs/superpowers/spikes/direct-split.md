# 直接分割(WMShell splitscreen)の実機実験 (2026-12-06、GT8D・Android 15)

純正ランチャー(SdLauncher3)の合図を通さず、SystemUI の WMShell に直接分割を作らせる方式の実験記録。ブランチ `feat/direct-split`。実験に使ったシェルは `tools/direct-split/probe.sh`(adb root シェルで `. probe.sh` して `split <左> <右>`)。

## 入口
- `dumpsys activity service com.android.systemui/.SystemUIService WMShell splitscreen <命令>`。命令: `moveToSideStage <taskId> <0=左|1=右>`、`removeFromSideStage <taskId>`、`setSideStagePosition <0|1>`、`switchSplitPosition`、`exitSplitScreen <taskId>`。
- adb の root シェルでも、メーカーの `am broadcast -a com.suding.main.ACTION_EXECUTE_SH -p com.carsyso.main --es cmd '<シェル>'`(uid=1000 system、`u:r:system_app:s0`)でも動く。後者なら adbd 不要。結果は返らない。`setprop persist.splitscreen.percent` も system で書ける。

## 確認できたこと
| 項目 | 結果 |
|---|---|
| 基本 | 全画面で前面のタスク(右に残す側)に対し、もう一方を `moveToSideStage` すると純正と同じ分割(ShellSplitScreen)になる。命令 0.16 秒 |
| 比率 | `persist.splitscreen.percent`(`左:右`、例 `2:3`)を分割の直前に書くと、その比率になる(1:1・2:3・1:2・3:2 で確認。2:3 → 左 [0,768] 右 [783,1920])。純正 SplitActivity も同じプロパティに書く |
| セット切替 | 分割中に `exitSplitScreen` → 左右を `am start` → 待つ → `moveToSideStage`。0.6〜1.0 秒(冷えた2アプリでも 0.83 秒で bounds 成立、Apple Music は読み込み表示) |
| **SystemUI が落ちる** | すでに分割に入っているタスク(`taskId is in split`)や存在しないタスク(`Unknown taskId`)に `moveToSideStage` すると、`wmshell.main` で `IllegalArgumentException` → **SystemUI が再起動**し分割も消える。4回再現。**送る前に、対象が存在して全画面(分割外)であることを必ず確かめる** |
| **仕切りのつまみがずれる** | 直接分割では、比率が 2:3 でも仕切りのつまみ(白い縦線)が中央 x≈960 に残り、マップ側に 13px の帯が重なる。純正(SplitActivity)の 2:3 では x≈775 で正しい。`setSideStagePosition` では直らない。`switchSplitPosition` を2回で直る(2回反転して見える)。**左右を逆に作って(比率も逆にして)`switchSplitPosition` を1回**でも直る(1回反転。左 753px と、純正より 15px 狭い) |
| パネル | `PanelHostActivity` をシェルから単独で開くと、YLuncher のホームへ転送される(セットを開いている最中でないため)。パネルを片側に置く確認は、実装後に YLuncher から行う |
| Apple Music | `am start -p com.apple.android.music -c LAUNCHER` は解決しない。`-n com.apple.android.music/.common.MainActivity` なら開く |

## 未確認
- 起動直後に carsyso(ACTION_EXECUTE_SH)がすぐ応答するか。
- 結果の受け取り(案: スクリプトの最後に `am broadcast -n com.gt8d.launcher/<受信側>` で YLuncher に返す)。
- パネルを片側に置く場合、分割中のパネルからの `LAUNCH_ADJACENT` による片側差し替え、PiP・リンク・フリードライブとの関係。
- AA(Android Auto)への影響。

## 仕切りのつまみを反転なしで直す(2026-12-07 実機、再起動直後のきれいな状態)

原因(SystemUI の dexdump と Codex の解析): `moveToSideStage` の経路は `resetDividerPosition` で中央(953)を `mDividerPosition` と `mLastEndPosition` の両方に書き、その位置で仕切りの窓を作る。あとからメーカーの `setDividerPosition` が比率(768)を当てるが、変わるのはアプリの範囲と `mDividerPosition` だけ。仕切りの窓の位置(leash)と、ドラッグの起点(`mLastEndPosition`)は 953 のまま残る。純正の `startTasks` は enter の前に `setDivideRatio` を呼ぶので、ずれない。

| 方法 | つまみの見た目 | ドラッグの起点 | 結果 |
|---|---|---|---|
| つまみを1回タップ(`input tap 960 477`) | 直る(775) | 953 のまま(最初のドラッグで跳ぶ) | 3/3 |
| タップ + 目標までのゆっくりしたスワイプ(`input swipe 775 477 572 477 2000`) | 直る | 直る(続けて -75px 動かすと 705〜706 = 起点 765 前後) | 3/3、範囲 763〜765(目標 768) |
| 密度を 1 変えて戻す | 直る | 中途半端(713) | 1/1、画面全体が描き直される |

- スワイプは指の遊び(約14px)だけ短く効く。終点 = 始点 + (目標 − 953) ∓ 14。2000ms の遅いスワイプでばらつき ±1px(800ms では 770〜775 と ±3px)。終点を 575 にすれば 768 付近になる見込み(未確認)。
- 個別の `input motionevent` はドラッグにならなかった。
- 試験スクリプト: `tools/direct-split/divider-fix-test.sh`(端末では `/data/local/tmp/split.sh` を読む)。6回の試験で SystemUI の再起動 0。
- 純正ランチャーを再起動したあとや SystemUI が何度も落ちたあとは、直接分割が 768 に当たった直後に中央へ戻ることがあった(2026-12-07 0:01)。再起動後は起きていない。

### スワイプなしの直し方(2026-12-07、3/3 成功)
`input motionevent DOWN 960 477; MOVE 940 477; MOVE 755 477; UP 755 477`(4命令で約0.3秒)。
- 押すのは、見えているつまみの場所(960)。タッチの受け口も、まだ中央に残っている(775 を押しても反応しない)。
- 1つめの MOVE(20px)でドラッグが始まり、その点が起点になる(これが前に「遊び 14px」に見えたもの)。2つめの MOVE で、`mLastEndPosition(953) + (755 − 940) = 768`。
- 結果: 範囲は 768/783 ちょうど、つまみは 775、続けて -75px 動かすと 707(起点も正しい)。SystemUI の再起動 0。
- 一般式: 終点 = 940 + (目標 − 953)。3:2 では目標 1152 なので、MOVE は 980 → 1179(向きを逆にする。未確認)。
- 見た目: 途中で一瞬 953 に戻る可能性がある(未確認。目視で確かめる)。
- スクリプト: `tools/direct-split/divider-fix-instant.sh`

### 直すまでの時間を縮める試み(2026-12-07)
- 今の方法(`input motionevent` ×4): 分割の命令が返ってから直り終わるまで約 0.45〜0.5 秒(内訳は、768 になるのを待つ約 0.09 秒 + `input` ×4 で約 0.37 秒。`input` は `cmd input` を起動するので1回 約 0.09 秒)。ユーザーの目視では「少し気になる。純正はもっと早い」。
- `sendevent` で `/dev/input/event4`(タッチパネル "gaei"、1920×954 で画面と同じ座標)に直接書く: 3/3 成功するが 18 回の起動で約 0.5 秒。速くならない。
- まとめたバイナリを `cat` で書く: 移動の間隔が1コマより短いと、2つの移動がまとめられてドラッグにならない。間隔 40ms で 2/3、25ms で 1/3。不安定。
- 短い `input swipe 960→760`(60ms・120ms): ドラッグにならない(0/4)。
- 残る案: 幕(YLuncher の覆い)の裏で直す、または常駐の補助プロセス(app_process)でイベントを正確な間隔で送る。

### 生成シェル(Task 292)の実機試験と、SystemUI が落ちた件(2026-12-07 0:25〜0:33)
- 幅が目標になった直後のタッチは効かない。0.3 秒待つと直る(2:3、3:2)。つまみの位置は `dumpsys input` の `Embedded{StageCoordinatorSplitDivider}`(displayId=0)の `frame` 左端で読める(= 位置 − 28)。1:1 の実際の幅は 960。
- 位置を指定するシェル命令はない(`WMShell help`: splitscreen は5命令だけ)。
- **3:7(576)へタッチで動かして離すと、分割が閉じた**(`flingDividePosition from=576 to=-15` → `onSnappedToDismiss`)。端の比率は、動かせる範囲の境目にあるらしい。
- **SystemUI が落ちた(3回)**:
  - `DividerView.onTouch` の NullPointerException(`VelocityTracker.addMovement` が null)。分割が閉じた後の後始末の途中で、タッチを送ったとき。
  - `StageCoordinator.startPendingAnimation` → `SplitScreenTransitions.onFinish` の中。分割を作った 0.3 秒後に `switchSplitPosition` を送ったとき(enter の途中)。
- 端の比率で内側に動かすと、幅もつまみも正しい位置に出ることがあった。ただし、タップとして扱われてドラッグの起点が直っていない可能性がある(未確認)。
- 結論: タッチでも入れ替えでも、**SystemUI の遷移やドラッグが終わっていないときに次の操作を送ると落ちる**。安全な条件(遷移が終わったことの判定、動かせる範囲)を調べてから、方式を決める。

### 採用: 逆向きに作って入れ替え1回(2026-12-07 0:40〜1:00)
- 比率の設定値を合計 1920 の形(2:3 なら `1137:783`)にすると、メーカーの式で仕切りがちょうど 1137 に置かれる。右のアプリを左に置いて分割し、`switchSplitPosition` を1回 → 左の幅 = 1905 − 1137 = 768。入れ替えの終了時に SystemUI が、つまみ・位置・ドラッグの起点をすべて書き直す。
- 各段階で「遷移が落ち着いた」(WMShell の dump で Pending/Ready-during-sync が none・全 Track が active=null、SurfaceFlinger に ScreenshotUtils の層が無い、2回連続)を確かめてから次へ進む。
- 入れ替え2回(15/15)、逆向き+1回(10/10)、Task 292 の生成シェル(root で 10/10、メーカーの system シェル uid 1000 で 1/1)。SystemUI の再起動 0。1回あたり約 6 秒(前の分割の解除・アプリ起動を含む)、入れ替えそのものは約 1.5 秒。
- 試験スクリプト: `tools/direct-split/`(sw1・sw2 は端末側の作業ファイルとして使ったもの)。

## 純正の RecentsActivity 経路(2026-12-07 1:00〜1:13、Codex の裏口調査から)
`am start -f 0x10008000 -n com.android.launcher3/com.android.quickstep.RecentsActivity --es setting_key_split_screen_l <左のパッケージ> --es setting_key_split_screen_r <右のパッケージ>`(比率は先に `setprop persist.splitscreen.percent`)。
- RecentsActivity の onCreate/onNewIntent が左右のパッケージを受け、200ms 後に `SplitScreenManager.toggleSplit2Screen` → 既存タスクなら `launchExistingSplitPair` → SystemUI の `startTasks`(純正と同じ。enter の前に比率が入る)。ブロードキャストの受信登録を待たない。非 exported だが、純正ランチャーは uid 1000 なので、メーカーの system シェル(uid 1000)から起動できた。
- 結果: 5比率とも幅・つまみが正しい。両アプリ起動済みで 0.5〜0.65 秒、冷えた Chrome で 4.2 秒。分割中に別の組を頼んでも成功(1回)。SystemUI の再起動 0。
- ドラッグの起点は、純正の SplitActivity と同じく中央(953)のまま(+75px で 1014〜1015)。**純正そのものの癖**で、この経路特有ではない。
- **注意1**: LAUNCHER の入口が無いパッケージ(GT8D の YouTube `com.google.android.youtube`、設定 `com.android.settings`)で、タスクが無いと、純正ランチャーが `SplitScreenManager.startPackageOne` の NullPointerException で落ちる。送る前に、両方の LAUNCHER を確かめる。
- **注意2**: `-f 0x10008000`(NEW_TASK|CLEAR_TASK)なしだと、既存の RecentsActivity が前に出るだけになり、ランチャーのプロセスが作り直されたときは前回の依頼が読み直されて実行された。分割が隠れ、履歴画面が出たまま止まる状態にもなった。
- 試験スクリプト: `tools/direct-split/recents-test.sh`。
