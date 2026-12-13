最初に `tasks/RULES.md` を読み、従う。

# Task 407　広告中に歌詞の取得先がなくなる場合と同じ曲への復帰を検証

Task 402に追加するテストだけを作る。Task 402では分割曲の広告中も通常側の別曲の歌詞キーがあった。今回はアプリ1個だけで、広告中に取得先キーが完全になくなる状況の回帰を確かめる。既存のwithCachedSongsなどを使ってテストの肥大を避けること。既存のテスト、ヘルパーの検証は変えない。テスト名は expandedSongResumesLyricsAfterAdWithNoOtherSource。

- Apple Music の単独セッション、歌詞ありの曲A。分割ボードの拡大後に通常どおり曲Aの歌詞を確認。元の曲情報を保持し広告フラグ android.media.metadata.ADVERTISEMENT を1にした通知だけを送る。通常のMediaWatcherのアプリ・曲情報を保持しながら AppGraph.lyrics の結果のキーがnullかつOffになり、保留中は同じタイトル・拡大・歌詞ONを維持し再生ボタンなし、歌詞本文・探しています・歌詞なし・取得失敗等の誤表示なしを確認。広告中の表示保留は「歌詞表示を保留中。押すと歌詞表示をオフ」の読み上げをタップ対象のトグルに持つこと。同じメタデータで広告だけ解除するとボタンと歌詞が復帰することを検証する。
- 通信は行わず既存の架空データとテスト専用キャッシュを利用。アプリ1個のみで別の取得先が存在しないことが重要。時間決め打ちのsleepや新たな依存禁止。非同期更新の完了を待つときは既存テスト同様に正の条件を待ってから検証。既存のv4.0.1では失敗してよい。実装と統合後の検証は司令塔が行う。

## Global Constraints / Review Focus

起点は v4.0.1 と同じ本体（f3550f1）。ユーザー依頼は広告・動画・ホームの歌詞に限定。実装担当は指示書とallowの範囲で、標準の読み取りと編集だけを行う。実行テスト/ビルドは司令塔が担当。実機・Git更新・公開・外部通信・署名・権限・依存・永続設定・診断ログ・分割や起動の動作に手を入れない。UIの作成・デザイン変更なし。既存の音楽アプリ選択、操作先、シーク・お気に入りの照合、キャッシュと再試行、元のメタデータ・表示、同じ歌詞の連続、表示中だけの購読、歌詞OFF、キャンセルと古い通知の拒否を守る。IPC・監視・メタデータ再読・歌詞の取得先や取得処理・タイマーを増やさない。アプリにテスト専用コード不可。既存テストの削除・弱体化・改名・スキップ・期待変更は禁止。実行したこと、未検証と決めたことを日本語で報告。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest.expandedSongResumesLyricsAfterAdWithNoOtherSource'`

## 変更できるファイル
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
