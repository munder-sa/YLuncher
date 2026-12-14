最初に `tasks/RULES.md` を読み、従う。

# Task 411　β1 ホームのセット強調と共通プレイヤーの白い横長ボタン

まず本物の画面を使う検証を追加してから実装。計画β1-1に限定。既存ソースを確認し、分割の通常・動画・拡大と横広ホームの音楽・動画で共通の BoardPlayer の再生・一時停止を白い横長の丸ボタンにする。再生/一時停止の黒い記号は高さに基づく現行サイズを保つ。狭いときは円のまま。アイコンの下に仮の飾りを置かず全域を含む実ボタンとし、タップ・TalkBack・リップル領域を合わせる。支援操作の名前、役割、testTagは維持。
- 左右16dpを除いた列幅W、H=72dp（通常・動画）か92dp（ホーム音楽・分割拡大）。両端は72dp、現行の3つの中心を維持。中央幅は min(通常132dp/拡大148dp, H+2×max(0,(W-144dp-H)/4-8dp))。中央の幅だけ広げ、横長化後にSpaceEvenlyで再分配しない。左右の機能がない時も同じ中心と余白、提供しない機能にクリック・読み上げは付けない。計測は実幅、px丸めを考慮。前後は高さも位置も変えない。無理な幅なら最初から横に広げない。シークやお気に入りの操作先・曲送り・時刻・詳細・歌詞・ウィジェットの整列に触れない。
- HomeWideContentの新ボード有効時に限り左の選択中セットの背景を#353535にし、既存の白枠3dp・番号・アプリ名・他のセット・選択やクリック・追加の挙動を残す。従来の呼び出し元とboardEnabled=falseで変わらないように。右にウィジェット等不要。分割側のセットは別担当。
- 追加テストでは実画面の再生可能時と一時停止、非対称の前後、中央ボタンの端のタップ、中心位置と寸法、右枠430/360、本文405/289、拡大/動画、ラベル・未提供操作を分担して検証。例として幅430dpのホーム音楽は148×92、360は122×92、405の分割通常は132×72、289の分割拡大は92の円。密度で決まる丸め1px以内。既存テストとその期待は変えない。ホームのセットの新旧・クリック・選択は動作テスト、色は比較画像でも確認する。不要な変更は避ける。実行は司令塔が担当。

## Global Constraints

v4.0.2（版123）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準で許可されたファイル読み取りと編集だけで進め、シェルで書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.home.HomeSetCardsTest' --tests 'com.gt8d.launcher.ui.home.HomeClockHeaderTest' --tests 'com.gt8d.launcher.ui.home.HomeAppRowTest' --tests 'com.gt8d.launcher.ui.layout.PanelLayoutTest' --tests 'com.gt8d.launcher.ui.layout.LayoutMatrixTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/home/HomeSetCards.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardLayoutTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/home/HomeSetCardsTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
