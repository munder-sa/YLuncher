最初に `tasks/RULES.md` を読み、従う。

# Task 386　v4ボードの9件を統合検証

Task 372〜385 の実体に合わせた統合検証用。司令塔が別ブランチ fix/v4-board-playback の変更だけを対象に codex-verify で許可範囲、全テスト（本体・中継のDebugとRelease）、assembleDebugを検証する。この指示書で新たな実装を委譲しない。公開・導入・版変更なし。

- 歌詞なし・同一内容が続いても取得キーを含めて通知。歌詞オン時は表示中の分割ボードの音楽を優先し、通常の再生・操作先は変えない。古い結果や別アプリの歌詞を誤表示しない。
- 一時停止中の不明な曲情報の補完で表示を消さない。バッファ中は補間と同期を停止。曲送りの順序にかかわらず未確定の曲にシーク・お気に入りを送信せず、確定後は復帰する。
- タブ切替で別の一時停止を復元しない。同じ曲の一時停止は維持し、非表示中の操作・購読を残さない。
- シーク中・保存中の二本指でセットを切り替えない。同じ操作が終わったら通常のスワイプを維持する。
- 拡大した分割ボードで隠れた天気の購読と取得ループを止める。曲送りや戻る、ホームの左側も確認。

## 司令塔の検証コマンド

`env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/386-board-fixes-integration.md`

`.codex.conf` の `$HOME/tools/gradle-run.sh test assembleDebug` を使う。結果は各モジュールの `build/test-results/` のXMLでテスト名・件数・失敗・スキップを照合する。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/main/java/com/gt8d/launcher/media/MediaWatcher.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/AppleMusicRestoreTrigger.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsRepository.kt
create app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsSource.kt
write app/src/main/java/com/gt8d/launcher/ui/gesture/TwoFingerSwipe.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackPolicyTest.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/test/java/com/gt8d/launcher/media/MediaWatcherTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsRepositoryTest.kt
create app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsSourceTest.kt
create app/src/test/java/com/gt8d/launcher/ui/gesture/BoardSwipeGuardTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardLyricsTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
