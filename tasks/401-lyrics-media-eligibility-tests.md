最初に `tasks/RULES.md` を読み、従う。

# Task 401　広告・動画が歌詞取得とAppleの復元に混じる現象を再現する

この作業は既存テストファイル内へのテストと必要なヘルパーの追加だけ。v4.0.1の既存APIでコンパイル可能、修正前に失敗して誤取得を示すRobolectricテストを書く。既存メソッドの書換えは禁止。実通信やキャッシュへの実データ混入は禁止。既存のControllerShadow、通常の MediaWatcher.nowPlaying と LyricsSource.selected、必要に応じて実際のボードを使う。曲名と歌手、Appleの有効な数字ID、対象以外同じメタデータを使い、次の内容を少数の独立した検証でカバーする。

- Apple Music 通常曲→標準広告フラグ android.media.metadata.ADVERTISEMENT=1 →同じ曲へ復帰、同じID/同名のままApple種別が1→2(PV)→1。初回から広告・PVの場合も。通常の再生表示にタイトル・歌手・再生情報が残ることと、広告・動画の間だけ通常再生の lyricsQuery / lyricsRequest がnullで selected にキーが流れないこと、復帰のキーを検証。音楽のままなら取得を維持する。キュー・再生操作は触らないこと。
- Netflix、U-NEXT、TVer、YouTubeとMorphe YouTubeは音楽らしいタイトル・歌手付きでも歌詞を取得しない。SpotifyとYouTube Music（通常とMorphe）、Appleの種別未設定は今までの歌詞を維持する。Spotifyの広告も除外する。再登録、再生中・一時停止の状態通知や分割の優先が外れた場合も広告/動画に戻らない。必要ならコントローラを入れ替える。古いセッションを混在させず、fixtureの後始末を守る。
- 実際の LyricsRepository（テストの一時ディレクトリのみ、AMLL・LRCLIB・Appleを全て偽物にする）、observeAppleMusicRestore、仮想時間・明示的な履歴で、初回の広告・PVからは歌詞取得とApple復元の呼出し0、その後の通常曲で本当に処理が動くことも示す。できれば取得中に曲→広告になった時に古い結果が出ないことを加える。設定・進捗通知による余分な取得は禁止。テストごとにコンパクトな責務。端末と実通信なし。未判定のアプリの扱いとホームの競合はこの作業外。

## Global Constraints / Review Focus

起点は v4.0.1 と同じ本体（f3550f1）。ユーザー依頼は広告・動画・ホームの歌詞に限定。実装担当は指示書とallowの範囲で、標準の読み取りと編集だけを行う。実行テスト/ビルドは司令塔が担当。実機・Git更新・公開・外部通信・署名・権限・依存・永続設定・診断ログ・分割や起動の動作に手を入れない。UIの作成・デザイン変更なし。既存の音楽アプリ選択、操作先、シーク・お気に入りの照合、キャッシュと再試行、元のメタデータ・表示、同じ歌詞の連続、表示中だけの購読、歌詞OFF、キャンセルと古い通知の拒否を守る。IPC・監視・メタデータ再読・歌詞の取得先や取得処理・タイマーを増やさない。アプリにテスト専用コード不可。既存テストの削除・弱体化・改名・スキップ・期待変更は禁止。実行したこと、未検証と決めたことを日本語で報告。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.BoardPlaybackTest'`

## 変更できるファイル
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
