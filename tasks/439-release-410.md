最初に `tasks/RULES.md` を読み、従う。

# Task 439　v4.1.0 正式版

2026-12-14、利用者が実機の確認結果を受けてv4.1.0のリリースを依頼した。起点は `feat/v4-1-home-board` の `a90c8ea`。確認済みの4.1.0-beta3（126）を正式版にする。実装担当は共通の版番号だけを担当する。

## Global Constraints

- `gradle.properties` の `ylVersionCode=126` を `ylVersionCode=127`、`ylVersionName=4.1.0-beta3` を `ylVersionName=4.1.0` に変更する。改行を含め他の行を変えない。
- ホームと分割の表示、白い操作ボタンとグレーの選択、タブ③、歌詞の復元、クイック設定、動き、ジャケットからの任意の色、旧画面、分割、操作先照合、設定形式3、権限、依存、署名設定、テスト、検証設定、文書を変更しない。UI作成・レビューなし。テストの削除・緩和も禁止。
- 標準の読み取りと対象2行の編集だけを行う。ビルド、Git更新、端末操作、外部送信、公開はしない。

## Review Focus

- 本体と中継の `build.gradle.kts` が同じ共通版を参照することを読み取りで確認する。版の2行だけの差分であることを確かめ、実行内容、未確認事項と決めたことを日本語で報告する。
- 司令塔は差分とallow、全テストの名簿、署名・権限・版・SHA-256、実機への上書きと設定・再生状態を確認する。使用案内と画像を更新し、main・タグ、公開した3点と手元の配布物を照合する。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/439-release-410.md`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
