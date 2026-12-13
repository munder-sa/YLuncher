最初に `tasks/RULES.md` を読み、従う。

# Task 403　歌詞の入口で広告と判別できた動画を除外する

Task 401 のテストを変えずに広告や動画を歌詞検索に渡さない。今回の方針は「明示された広告と判別できる動画を除外し、音楽の可能性がある未判定のプレイヤーは通常の歌詞取得を維持」。分割ボードの既存の小型表示は未知アプリでも変更しない。既存の分割優先、通常再生・ホーム・旧表示のすべてで、歌詞の取得と自動接続復元が同じ条件を通ること。

- MediaSessionCacheのメタデータ更新で既に一度読んでいる広告フラグとAppleの種別を利用し、SessionSnapshot → NowPlaying に判定に必要な最小限の状態を渡す。通常の曲が同一のID・タイトル・歌手・画像のまま広告やPVに変わっても結果が変化し、逆も復元する。再生状態・アート・ラベルのコピーや再登録も考慮。広告キーの追加読取りやParcelの追加禁止。通常のtitle/artist/album/metaTitle/lyricsIdentity、楽曲IDの抽出・プレイヤー表示・操作先は壊さず、NowPlaying.lyricsQuery 側で対象外なら null、lyricsRequest と lyricsKey と結果照合も null/不採用へ。通常曲のIDを取得する純粋関数の役割は変えない。
- 判定を重複させず共有。広告フラグ=1 はアプリを問わず除外。Apple Musicは既存通り MEDIA_ITEM_TYPE のLong=2だけ除外、1、欠落、未知値は従来の音楽扱い。Spotify・YouTube Music・Morphe YouTube Musicを誤って除外しない。既知動画はYouTube・Morphe YouTube・Netflix・U-NEXT・TVer・Prime Video・ABEMA・車載動画プレイヤー（Defaults.PKG_VIDEO）・GT8DのApple TV（com.apple.atve.androidtv.appletv）とNewPipe。可能な部分はDefaults定数を使う。VLCなどの未判定のアプリは従来の通常側の歌詞取得を保つ。BoardItem.kindのレイアウト上の既定値Videoと、実際に動画と判別したものを区別する。広告や種別がないときのタイトルや長さによる推測禁止。UI、LyricsSourceやリポジトリは既存の経路を利用し追加変更なし。
- 追加テストだけ許可。BoardPlaybackTest の既存のcheckAppLyricsを用いた追加の独立テストで、上記の追加動画アプリ、未判定プレイヤーやVLCでの維持、必要ならAppleの未知値・広告の解除とメタデータ再読み込みなしを検証。既存アサーションもTask 401のテストも変更しない。テスト専用の本体分岐や未使用のAPI、取得元ごとの別々の判定は不可。

## Global Constraints / Review Focus

起点は v4.0.1 と同じ本体（f3550f1）。ユーザー依頼は広告・動画・ホームの歌詞に限定。実装担当は指示書とallowの範囲で、標準の読み取りと編集だけを行う。実行テスト/ビルドは司令塔が担当。実機・Git更新・公開・外部通信・署名・権限・依存・永続設定・診断ログ・分割や起動の動作に手を入れない。UIの作成・デザイン変更なし。既存の音楽アプリ選択、操作先、シーク・お気に入りの照合、キャッシュと再試行、元のメタデータ・表示、同じ歌詞の連続、表示中だけの購読、歌詞OFF、キャンセルと古い通知の拒否を守る。IPC・監視・メタデータ再読・歌詞の取得先や取得処理・タイマーを増やさない。アプリにテスト専用コード不可。既存テストの削除・弱体化・改名・スキップ・期待変更は禁止。実行したこと、未検証と決めたことを日本語で報告。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.BoardPlaybackTest' --tests 'com.gt8d.launcher.media.BoardPlaybackPolicyTest' --tests 'com.gt8d.launcher.media.NowPlayingTest' --tests 'com.gt8d.launcher.media.LyricsIdentityTest' --tests 'com.gt8d.launcher.media.LyricsMetadataProbeTest' --tests 'com.gt8d.launcher.media.MediaWatcherTest' --tests 'com.gt8d.launcher.media.lyrics.LyricsSourceTest' --tests 'com.gt8d.launcher.media.lyrics.AppleMusicRestoreTriggerTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/NowPlaying.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
