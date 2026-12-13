最初に `tasks/RULES.md` を読み、従う。

# Task 408　v4.0.2-beta1 歌詞の取得対象と表示を統合検証

2026-12-13、Task 401・402・404〜407 の差分の統合確認専用。追加の実装は行わない。Task 403は既存テストとの衝突を確認して変更前に停止。Task 405で旧テストをすべて維持し、通常側で歌詞検索に使える情報を制御することで解消した。

- アプリから広告と通知された場合と既知の動画で、歌詞の検索とApple Musicの接続復元が始まらない。通常経路の検索キーは対象外でnullにする。分割の表示用の曲IDを保ち、動画・広告は分割の選択対象からも外れること。未判定の音楽アプリや、アプリ1つの広告前後、同じID・同じ曲への復帰、広告をまたいで届く古い応答を検証する。
- ホームの再生先を保ち、分割が優先している別曲の歌詞・実際に検索していない待ち表示を出さない。歌詞オンでジャケットを表示し、同じ曲の取得に戻れば自動で歌詞を表示。分割の曲送りやバッファリング中の元の動作を確認する。
- 本体と中継のDebug・Releaseで .codex.conf の `$HOME/tools/gradle-run.sh test assembleDebug` を実行。直前の正式版v4.0.1とのテスト名簿、失敗・スキップ、署名、パッケージ、マニフェスト、権限およびAPKのSHA-256を照合。両方とも版122の確認用β版とする。GT8Dの検証は司令塔が条件を確認してから行う。端末の再起動、新規の選曲・再生、正式化、外部公開なし。

## Global Constraints / Review Focus

起点は v4.0.1 と同じ本体（f3550f1）。ユーザー依頼は広告・動画・ホームの歌詞に限定。実装担当は指示書とallowの範囲で、標準の読み取りと編集だけを行う。実行テスト/ビルドは司令塔が担当。実機・Git更新・公開・外部通信・署名・権限・依存・永続設定・診断ログ・分割や起動の動作に手を入れない。UIの作成・デザイン変更なし。既存の音楽アプリ選択、操作先、シーク・お気に入りの照合、キャッシュと再試行、元のメタデータ・表示、同じ歌詞の連続、表示中だけの購読、歌詞OFF、キャンセルと古い通知の拒否を守る。IPC・監視・メタデータ再読・歌詞の取得先や取得処理・タイマーを増やさない。アプリにテスト専用コード不可。既存テストの削除・弱体化・改名・スキップ・期待変更は禁止。実行したこと、未検証と決めたことを日本語で報告。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/408-lyrics-beta1-integration.md`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`

### 初回の通信キャンセル試験のタイムアウトを切り分ける（司令塔のみ）

初回のReleaseで既存の `AppleLyricsOkHttpTransportTest.cancellationOnReturnDispatchWinsOverCompletedResponse` が復帰キューを5秒待って失敗。初回のXMLとログを保存し、ほかのビルドを止めた状態で、変更のない通信クラスと今回の歌詞・選択の関係するテストだけを先に検証する。コード、期待値、制限時間は変更しない。成功後、同じ統合対象で中断した全体検証を再開する。

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testReleaseUnitTest --tests 'com.gt8d.launcher.media.lyrics.AppleLyricsOkHttpTransportTest' --tests 'com.gt8d.launcher.media.lyrics.AppleMusicRestoreTriggerTest' --tests 'com.gt8d.launcher.media.lyrics.LyricsSourceTest' --tests 'com.gt8d.launcher.media.BoardPlaybackTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/main/java/com/gt8d/launcher/media/NowPlaying.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
