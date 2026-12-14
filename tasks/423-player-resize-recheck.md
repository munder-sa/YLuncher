最初に `tasks/RULES.md` を読み、従う。

# Task 423　β2　Task 418 中断後の追加テスト再開と最終照合

Task 418 の実装・テスト追加後、検証中に呼出元の出力が途切れた（broken pipe）。既存の作業を引き継ぐ。差分は全てTask 418作成の未コミット変更。既存コードを捨てない。まず git diff と新規 BoardMotionTest.kt を含めた Task418 の未コミット内容をレビューし、直前に途中終了した末尾のテストを実行してすべての検証結果と決めたことを報告。問題がなければ編集不要。失敗の場合、テストや仕様を弱めず範囲内で修正して再実行する。見落としがあればこの範囲に限り直す。新しいタスクの追加・仕様の追加は不要。以下は418の原要件。

Task 415〜417の後、計画β2-2。まず新しい検証を追加し、次に本体を変更する。両画面で config.boardReduceMotion を PanelState.boardReduceMotion に接続。タブで使う共通の低減判定を必要なら利用。端末のアニメーション無効または低減ONでは今回の動きと既存の下段退場が即時。プレイヤー以外の既存の歌詞同期やシーク、表示・操作照合に関する時間は変えない。
- 分割の音楽カードの上辺と時計を固定して、下辺を通常位置から180msで拡大、140msで縮小。同じプレイヤーの見える範囲と配置のみ動かす。余分な画面全体の再構成を避けて、アニメーション値は可能な限り局所の配置・描画段階で読む。アート・歌詞・再生・天気の二重購読・二重プレイヤー禁止。再生/シークを不自然に切り取ったり、押せる透明な領域を残さない。拡大したら見えなくなるウィジェットを操作可能なままにしない。アニメーション中に拡大を再タップ・戻る・縮小した場合は現状態から最新の選択へ。拡大選択は即時反映し、同アプリの曲変更・歌詞オンオフで高さアニメーションを再起動しない。復帰、初回、ホーム、動画、待機、サイズや文字倍率変更では不要な伸縮なし。小高さ・文字拡大では内容が必要な高さを優先し、既存の縦スクロール・到達性と時計の不変を守る。表示高さが足りない場合など伸縮の余地がない時は即時切替も可。アニメーション切断後に半端な状態を残さない。
- 同じアプリで曲が変わったときに確定した「新しい画像だけ」が最大140msで見える。前の曲を残すクロスフェードなし。表示キー、アートの遅着、連続変更、同じ曲の位置更新や画像再通知、広告や一時保留を区別。ホームも対象。最初の表示、タブや設定からの復帰、曲が同じまま拡大した時に余計な点滅を入れない。実装は画像の透明度や描画で行う。既存の画像の取り直し、音楽以外の画像の追加なし。
- 文字色やボタン形状・ウィジェット・タブの配置はβ1のまま。既存の下段退場140msは通常時に維持し、低減・端末無効時は退場中の入力不可の待ちを残さない。低減を途中でオンにしたら最終状態へ即時移行。テストはCompose時刻停止で拡大の中間・終了、戻る/連打、低減の有無と下段、曲切替時の絵と位置、ホーム非伸縮を確認。既存テストと期待は変更せず、末尾の限定テストで確認、問題があれば範囲内で修正し再検証。 なお、Task417で BoardPlaybackState の表示中の音楽のメタデータが確定済みかどうかを読めるようにした。BoundMusicBoardからMusicBoardへ確定情報を渡してアート表示に利用。ホームと分割のどちらでも、キュー先行で未照合や保留なら新しい画像の切替を開始しない。従来の表示・操作・歌詞の扱いは壊さない。動画や待機も余分な処理なし。

## Global Constraints

4.1.0-beta1（124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest' --tests 'com.gt8d.launcher.ui.panel.BoardLyricsTest' --tests 'com.gt8d.launcher.ui.panel.PanelActivityTest' --tests 'com.gt8d.launcher.ui.panel.SeekBarTest' --tests 'com.gt8d.launcher.ui.gesture.BoardSwipeGuardTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardLayoutTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardMotionTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.ui.panel.MusicBoardTest --tests com.gt8d.launcher.ui.panel.HomeBoardLayoutTest --tests com.gt8d.launcher.ui.panel.BoardMotionTest --tests com.gt8d.launcher.ui.panel.BoardPanelContentTest
