最初に `tasks/RULES.md` を読み、従う。

# Task 424　β3　本体と分割で表示中の曲の操作色を再生とシークのみに反映

Task 418・419・421の上に計画β3-2の「曲の色」を接続する。クイック設定は別Task。まず追加テスト、次に本体。既存の見た目を初期値に保ち、音楽の再生・一時停止ボタンの白い背景とシークの経過部分だけを有効時に色づける。前後・お気に入り・タブ・時計・ドック・曲名・歌詞・背景・動画・操作記号・進捗つまみや未再生部分の色や透明度・シーク中の操作判定は変えない。
- PanelState に boardArtworkColor=false を末尾に追加し PanelScreen にて config.boardArtworkColor を反映。新パネルの表示中で、音楽・表示キー確定・有効なジャケットがあり、設定がオンなら、既存の rememberBoardArtworkColor を上位の画面の再構成が増えない場所で1度だけ利用（MusicBoardの中など、ホームは右のプレイヤー、分割は通常・拡大と歌詞で同じ結果を共有）。既存のアート背景には触れない。オフ・非表示・退場中・編集中・動画・保留中・広告・照合待ち・無効な画像等は即白、追加の抽出なし。音楽を聴いていても画面にいない場合は抽出しない。色を適用する操作が全くない時も不要な抽出は避ける。旧曲に遅着した結果を新しい絵へ適用しない。タブごとに二重購読しない。曲・アプリ・画像と表示の世代だけを基準にする。通常↔拡大の往復やシーク・一時停止で再解析しない。同期歌詞の表示や既存画面・二本指判定を壊さない。
- SeekBar には従来通り白（既存のPalette.PanelAccent）を既定引数とする経過色のみを追加。スライダはactiveTrackColorだけに使用。既存の呼出し元の挙動を保つ。音楽の中央操作の色も同一ソース。ボタン配置やタップ面積は一切変更しない。
- テストはComposeの実描画も使い、初期白・色オン・音楽の再生/一時停止と経過部だけ・ホームと分割、拡大と歌詞・オンからオフと音楽から動画・トラック不確定/遅着時に即白・無彩色・ホームと分割で別の曲、シーク時の色と操作を検証。既存の Task419 で単体計算、世代やリサイクル・再実行回数を検証済みなので、接続部分を中心に。新たな本体テスト用フックは禁止。

## Global Constraints

v4.1.0-beta2（125）相当からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardMotionTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardLayoutTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/SeekBarTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardPlaybackColorTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.ui.panel.BoardPlaybackColorTest --tests com.gt8d.launcher.ui.panel.SeekBarTest --tests com.gt8d.launcher.ui.panel.BoardArtworkColorTest
