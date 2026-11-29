最初に tasks/RULES.md を読み、従う。

# Task 279: UI 全体の縮小(A 案)を実装する — 天気は含めない

## 背景
- 実車(RAV4)の主画面は 1920x954 px、GT8D は density 238 で描く。右のドックが収まらず「アプリ一覧」が画面外に出た。
- ユーザーが **A 案(全体を約 0.9 倍)** を選んだ(2026-11-29)。寸法の正は `docs/design/ui-compact/proposal.md` の表の **A 列**(「3案で変える寸法」「時計の右に置く現在地の天気」の時計の行)と `docs/design/ui-compact/mock.html#a`。今の値と出典(ファイル:行)は同じ文書の「現状の寸法と出典」。
- 天気の表示はこの Task では作らない(後の Task)。時計を小さくして空く場所は、空けたままでよい。

## 仕様(A 列の値に合わせる)
1. 右のドック(ホーム・分割共通、`panel/Dock.kt`): 幅 80、アプリ絵柄 58、操作記号 28、押下 64、項目間 2、群間 7、状態2段 32+8+32、状態記号 26、上下余白 ホーム 14 / 分割 7。**1920x954・238dpi で、ホーム・分割とも「アプリ一覧」までスクロールなしで全体が見える**こと。
2. ホームの下のアプリ列(`home/HomeAppRow.kt`): 絵柄 52、押下 64、間隔 8。
3. ホーム(`home/HomeContent.kt`、`panel/PanelScreen.kt`、`home/HomeSetCards.kt`、`home/HomeClockHeader.kt`、`home/HomeMiniPlayer.kt` の必要な所): 外周・領域間 14、セット高 94・ペア絵柄 44・カード間 22、プレーヤー待機時の上・左右余白 36、待機中のアプリアイコンと「〜を開く」ボタンの高さ 64(モック A のとおり。2026-11-29 司令塔決定)、時計は 64sp(上限も 64sp)、日付 28sp で時刻の右。
4. 分割のパネル(`panel/PanelContent.kt`、`layout/FitClock.kt`、`layout/PanelLayout.kt`、`panel/IconGrid.kt`、`panel/PanelSetCards.kt`、`panel/MediaCard.kt`、`panel/SeekBar.kt`): 外周・領域間 7、時計 44sp(上限 44sp)、「アプリ / セット」の切り替えは全高・押下 48(アイコン 20dp と 20sp の文字)、格子は絵柄 58・セル 80・間隔 7、セット高 64〜94・追加行 64、再生カードのアート 64・再生操作 64・シークの押下 88。
5. 本文の文字 20sp は変えない。`Dims.MinTouch`(72)は共通の値なので**変えない**。64 や 48 にするのは上に書いた所(ホームの待機プレーヤーを含む)だけ、各ファイルの中の定数で行う。
6. 文書の値どうしが食い違う、または値どおりにすると何かが収まらない(はみ出す・重なる)ときは、推測で直さず RULES の3点セットで報告して止まる。

## 作る/変えるファイル(これ以外は触らない)
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/Dock.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeAppRow.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeContent.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeSetCards.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeClockHeader.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeMiniPlayer.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelContent.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/layout/FitClock.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/layout/PanelLayout.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/IconGrid.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelSetCards.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/MediaCard.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt`
- テスト(寸法を確かめている所だけ、新しい値に合わせて直す。弱めない): `app/src/test/java/com/gt8d/launcher/ui/panel/{DockTest,PanelContentTest,PanelScreenTest,PanelSetCardsTest,IconGridTest,MediaCardTest,SeekBarTest}.kt`、`app/src/test/java/com/gt8d/launcher/ui/home/{HomeAppRowTest,HomeSetCardsTest,HomeClockHeaderTest,HomeMiniPlayerTest}.kt`、`app/src/test/java/com/gt8d/launcher/ui/layout/{PanelLayoutTest,FitClockTest}.kt`
- 上に加えて、`app/src/test/java/com/gt8d/launcher/ui/` 配下の既存テスト(`layout/LayoutMatrixTest.kt` を含む。一覧は allow のとおり)も、**A 案で変えた部位の寸法の期待値だけ**新しい値に直してよい(2026-11-29 司令塔決定)。対象外の操作の 72dp 基準・はみ出し・重なり・スクロールの検証は残す。
- 必要なら新しいテストを1つ: `app/src/test/java/com/gt8d/launcher/ui/panel/DockFitTest.kt`(1920x954・238dpi でドックの末尾ボタンの下端が画面内に入ることを、ホームと分割で確かめる。既存テストで同じことを確かめられるなら作らない)。

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.*'`

## 報告
変えた値(前→後、ファイル:行)、テスト結果(件数・失敗数)、決めたこと。
