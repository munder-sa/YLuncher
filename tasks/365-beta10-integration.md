最初に `tasks/RULES.md` を読み、従う。

# Task 365 β10 統合検証

同じ音楽アプリで通常曲→別の通常曲（同名別ID、曲戻し、自動送りを含む）のとき、ユーザーの選択した通常（ウィジェットあり）、拡大ジャケット、拡大歌詞のいずれも維持。拡大は分割側のMusicBoard内だけで現在の音楽アプリ単位にremember。動画・待機・別アプリでは解除し、再タップや戻るも有効。ホームは従来通り音楽を常時拡大。曲ごとのBoardPlayerのkey(itemKey)、シークやタップの失効、歌詞の取得元照合は維持し旧曲を引き継がない。拡大＋歌詞オンで歌詞対象曲の場合、照合待ちで一時的にLyricsState.Offが届いてもジャケットモードに一瞬戻さず、歌詞欄で既存Loading表示を使う（表示側のみ。boardLyricsの照合・戻り値を変えず、Offの間は前曲の文言を出さない）。本物のMissing/Offline/Failedや対象外では既存の案内・代替表示と歌詞オンの設定を保ち、次の対象曲で自動表示。

Task 362〜364を統合する司令塔の照合専用。追加編集なし。各指示書とallow、操作拒否・曲変更・モード維持・500ms保留のテストとビルドを確認する。

`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' --tests 'com.gt8d.launcher.media.BoardPlayback*' --tests 'com.gt8d.launcher.media.MediaWatcherTest' :app:assembleRelease :panelhost:assembleRelease`

## Global Constraints / Review Focus

2026-12-13 β10。曲送り・戻し・自動送り中に同一音楽アプリのボードの通常・拡大ジャケット・歌詞モードを保つ。新旧曲の操作・描画・歌詞を混同しない。戻る・手動解除・待機・動画やアプリ変更時の既存挙動を維持。Kotlin / Jetpack Compose。既存UIの動作変更のみで再デザインなし。UIはProduct Designの案内に従う。設定形式3・ホーム・旧パネル・中継・分割・安全復旧・72dp操作・左右ドック・権限を維持。新しい永続化・依存・外部送信・メディア監視・同期照会・ログ出力を追加しない。位置や操作先の照合、更新周期、表示中だけの購読を守る。テストの削除・緩和は禁止。Git更新・実機操作・公開・範囲外の変更は不可。司令塔が統合とテスト・ビルドを行う。決めたこと・未検証を含め日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write gradle.properties
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
