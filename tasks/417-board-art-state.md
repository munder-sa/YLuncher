最初に `tasks/RULES.md` を読み、従う。

# Task 417　β2とβ3の画像表示用にメタデータ照合中を正しく識別

計画の「確定した新しいジャケットだけを表示」「操作先の照合中は曲の色を白に戻す」の準備。現在のBoardPlaybackState.keyは保留中にはnullだが、キュー番号先行でtarget.awaitingMetadataのときも再生や次へは可能で非null。そのためUIが確定した画像を見分けられない。今回ここだけ補う。
- BoardPlaybackStateの末尾に既定値falseの読み取り専用awaitingMetadataを追加し、通常の出力に既存のtarget.awaitingMetadataを渡す。UIが再生中も一時停止中も信頼できる音楽項目と判断するための派生プロパティ confirmedMusic を設ける（音楽、nowPlayingあり、keyあり、照合待ちでない時だけtrue）。空や動画、保留（key null）、広告・バッファ、途中の曲情報でtrueにしない。キーの作成・世代や表示選択、セッション管理、復元・通知の受け方や購読、対応操作、歌詞の状態、表示中アイテムの同一性は変更不可。対応操作が少ないアプリにも対応するためseekやfavoriteの有無では判定しない。
- 実テストを先に追加し、ホーム・分割の両方で、正常な音楽、キュー先行、A→B→C連続、確定、保留、停止、動画、元からシーク・お気に入りが使えない音楽を検証。既存のテスト、特にbefore.copy(key = null, actions = emptySet())と等しいという期待や以前の照合テストは変えない。既存の検証を消さずに追加のassert可。今回はこの2ファイルだけ。操作やUIを実装しない。Gradleは司令塔が行う。

## Global Constraints

4.1.0-beta1（124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.BoardPlaybackTest' --tests 'com.gt8d.launcher.media.BoardPlaybackPolicyTest' --tests 'com.gt8d.launcher.media.lyrics.LyricsSourceTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
