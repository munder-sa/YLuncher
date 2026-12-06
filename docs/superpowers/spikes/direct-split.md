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
