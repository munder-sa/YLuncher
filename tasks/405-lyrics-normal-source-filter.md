最初に `tasks/RULES.md` を読み、従う。

# Task 405　通常の歌詞取得経路を広告と既知の動画から保護する

Task 403で確認した旧テストのPVの曲IDの読み出しはそのまま維持し、すべての既存検証を保って解決する。システム全体の歌詞取得に使われる入力は2経路。通常側はMediaWatcher.nowPlaying、分割側は有効な操作キーを持つBoardKind.Musicだけ（LyricsSource.whileVisible が既に保証）。今回の検索漏れは通常側が原因なので、通常側の取得可否を正しく判定する。Task 401のテストのアサーションを必ず維持。

- 分割については、BoardPlaybackの表示用データと現在の契約を維持する。表示用には動画でもタイトル・歌手・生のIDおよび既存のリクエスト構築能力がある。分割の取得可否は従来どおりBoardKindと操作キーで判断し、動画・広告の表示用データを歌詞の取得に利用しない。動画と確認できないアプリも分割の既存の小型表示は変えない。旧テストの期待値の変更は禁止。BoardPlaybackTest の sameTitleIdsQueueChangesAndRoundTripsInvalidateGesturesButNotArtOrPosition や NowPlayingTest の変更も不要。
- 通常側で採用したセッションを MediaSessionCache.publish で MediaWatcher.nowPlaying に変換する際に、同じエントリですでに保持している広告フラグと項目の動画判定を用い、歌詞を検索できるかを反映させる。通常側に渡すNowPlayingのデータに可否を保持してコピー/StateFlowで同じ曲の広告・PVや復帰も識別できるようにし、ここで対象外のものはlyricsQuery、lyricsRequest、lyricsKeyすべてnullにする。例として、SessionSnapshot.toNowPlaying に既定値付きの引数を渡し、通常側のpublish時にだけ歌詞選択可否を付加する。必要なら純粋な変換関数は維持し通常側の発行で専用の変換を使ってもよい。操作・メタデータ・曲IDの抽出と表示データは維持。メタデータやParcelを追加で読まない。分割・通常の歌詞取得、結果照合と自動接続復元は既存のLyricsSourceとキーを使い、通信先ごとの別々の判定禁止。検索可否にアプリ名や曲名の例外、テスト向けの条件は置かない。
- 判定を重複させず共有。広告フラグ=1 はアプリを問わず除外。Apple Musicは既存通り MEDIA_ITEM_TYPE のLong=2だけ除外、1、欠落、未知値は従来の音楽扱い。Spotify・YouTube Music・Morphe YouTube Musicを誤って除外しない。既知動画はYouTube・Morphe YouTube・Netflix・U-NEXT・TVer・Prime Video・ABEMA・車載動画プレイヤー（Defaults.PKG_VIDEO）・GT8DのApple TV（com.apple.atve.androidtv.appletv）とNewPipe。可能な部分はDefaults定数を使う。VLCなどの未判定のアプリは従来の通常側の歌詞取得を保つ。BoardItem.kindのレイアウト上の既定値Videoと、実際に動画と判別したものを区別する。広告や種別がないときのタイトルや長さによる推測禁止。UI、LyricsSourceやリポジトリは既存の経路を利用し追加変更なし。
- 追加テストだけ許可。BoardPlaybackTest の既存のcheckAppLyricsを用いた追加の独立テストで、上記の追加動画アプリ、未判定プレイヤーやVLCでの維持、必要ならAppleの未知値・広告の解除とメタデータ再読み込みなしを検証。既存アサーションもTask 401のテストも変更しない。テスト専用の本体分岐や未使用のAPI、取得元ごとの別々の判定は不可。
- 通常側と分割の両方の実経路の保証を追加する。1アプリで分割も通常も同じApple Musicを再生する状況の実際の LyricsSource.whileVisible 購読で、曲→同じIDのPV→同じ曲の切り替え時に分割表示用IDを保持し、選ばれるキーが 曲→null→曲 であることを確認する（既存の同等テストがあれば追加不要）。状態通知でメタデータ再読しない。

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
