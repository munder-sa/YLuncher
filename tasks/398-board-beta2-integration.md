最初に `tasks/RULES.md` を読み、従う。

# Task 398　v4.0.1-beta2 統合検証

2026-12-13、司令塔が Task 390〜397・399 の変更をまとめるための検証専用指示書。追加実装はしない。作業元は v4.0.1-beta1 の `ab81dfa`。ユーザーの追加指摘のうち連続曲送り、操作復帰、設定往復、シークバーの縦移動、歌詞キーを対象とする。広告・動画やホームの歌詞の取得先仕様は別作業。Push・公開・正式化は行わない。

## Global Constraints / Review Focus

- 実際に識別できるキューと曲情報の前後関係で処理。中間曲へのシーク・お気に入り、前の曲のキーや登録に基づく操作を拒否する。再登録による読み直しと本当の進捗を区別。頭出し、IDなしの同名曲と識別情報の欠落を扱う。区別できない曲の操作を時間だけで解禁しない。設定中の不要な監視や、別の一時停止の復元を防ぎ、分割を抜けたら保持情報を破棄。縦のみの移動でシークやセット切替の抑止を行わない。
- 歌詞の取得先はアプリとリクエストを含むキーに一本化する。ユーザーの承認は既存の曲情報全体を比較していた部分だけキーに差し替えること。テストの名前、取得回数、キャンセル・優先順位・古い結果の拒否を維持し、全テストの名簿をTask 386の保存済み結果と照合する。
- 本体とパネル中継は共通の版120。設定形式3、権限、依存、復旧、分割比やアプリ起動の仕様は変えない。`.codex.conf` の内容と変更ファイルの範囲も照合する。実機では一時停止を継続し、同じ許可で2度目の曲送りをしない。

## 司令塔の検証コマンド

- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/398-board-beta2-integration.md`（`.codex.conf` の `$HOME/tools/gradle-run.sh test assembleDebug`、本体・中継のDebugとRelease）
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`（両APKの実機確認用。署名、パッケージ、版、権限、SHA-256を照合して確認する）

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/AppleMusicRestoreTrigger.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsRepository.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsSource.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelActivity.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/test/java/com/gt8d/launcher/media/MediaWatcherTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/AppleLyricsRepositoryTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/AppleMusicRestoreTriggerTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsRepositoryTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsSourceTest.kt
write app/src/test/java/com/gt8d/launcher/ui/gesture/BoardSwipeGuardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardLyricsTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/PanelActivityTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
