最初に `tasks/RULES.md` を読み、従う。

# Task 404　歌詞検索の対象外になるホームと保留中の分割はジャケットを表示

Task 402のテストを通す最小の本体修正のみ。既存画面・レイアウトと操作を変えず表示状態を適切に選ぶ。UIを新しく作る作業ではない。曲ID・アプリ・歌手・アルバム・長さなどの照合は既存のLyricsKeyの等価判定を使う。別の作業場所では広告/動画時にNowPlaying.lyricsQuery自体をnullにするが、この作業場所だけでも分割優先の解除とホーム競合のテストが通るようにする。

- 現在は、取得先キーが別曲のときも結果待ちのときもboardLyricsはOff、BoardPlayerはOffをLoadingと解釈し、実際には取得されないホームが待ち続ける。分割が別曲を優先しているときのホームと、保留で操作キーを失った分割が自分の曲を取得していないときには、ジャケット・タイトル・歌詞オンを保ち、他曲・前曲の歌詞や「歌詞を探しています…」を出さない。ホームと分割が同じキーなら通常の歌詞表示。復帰すれば自動表示し、再生先・歌詞取得先・操作キー・トグルの設定自体は維持する。既存の検索中・歌詞なし・失敗と区別し、検索をしていないのに「取得できません」「歌詞なし」等の誤った読み上げを避ける（例「歌詞表示を保留中。押すと歌詞表示をオフ」）。
- 有効な分割の曲送り等、本当に結果を待っている間は従来の歌詞面のLoadingを維持。バッファ中に同じ取得先の歌詞があるときは既存の停止した同期歌詞を維持。照合関数boardLyricsの旧曲拒否を変えない。保留表示にオフ・失敗・空文字・オフラインや歌詞なしを流用しない。既存のBoundMusicBoardが集める取得先と画面のキーを用い、必要なら小さな表示用の引数を既定値付きで渡す。進捗やアートだけの更新で歌詞の購読数や再取得が増えず、不要な重複変換も避ける。ストリームやタイマーは追加しない。
- 既存のホーム・分割の切替、曲送りでの拡大・歌詞選択・シーク取消し・タップ先・表示中だけの購読を維持する。テストは一切変更しない。デザインの作成やレビューは対象外。

## Global Constraints / Review Focus

起点は v4.0.1 と同じ本体（f3550f1）。ユーザー依頼は広告・動画・ホームの歌詞に限定。実装担当は指示書とallowの範囲で、標準の読み取りと編集だけを行う。実行テスト/ビルドは司令塔が担当。実機・Git更新・公開・外部通信・署名・権限・依存・永続設定・診断ログ・分割や起動の動作に手を入れない。UIの作成・デザイン変更なし。既存の音楽アプリ選択、操作先、シーク・お気に入りの照合、キャッシュと再試行、元のメタデータ・表示、同じ歌詞の連続、表示中だけの購読、歌詞OFF、キャンセルと古い通知の拒否を守る。IPC・監視・メタデータ再読・歌詞の取得先や取得処理・タイマーを増やさない。アプリにテスト専用コード不可。既存テストの削除・弱体化・改名・スキップ・期待変更は禁止。実行したこと、未検証と決めたことを日本語で報告。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest' --tests 'com.gt8d.launcher.ui.panel.BoardLyricsTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.home.HomeMiniPlayerTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
