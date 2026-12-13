最初に `tasks/RULES.md` を読み、従う。

# Task 400　v4.0.1 正式版

ユーザーからβ2の検証完了後にPush・リリースの依頼。Task 372〜399 で検証したボードの修正を v4.0.1 として配布する。β2 は `6a90263`。実装担当は共通バージョンの更新だけを担当する。

## Global Constraints / Review Focus

- `gradle.properties` の `ylVersionCode=120` を `ylVersionCode=121`、`ylVersionName=4.0.1-beta2` を `ylVersionName=4.0.1` に変更する。この2行だけを変更し、本体とパネル中継が両方ともこれを使用することを読み取りで確認する。
- β2の操作先・表示・歌詞・分割・復旧・設定形式3・初期値・権限・署名設定を維持する。アプリのソース、テスト、依存、文書、検証設定に触れない。時間だけで曲の特定を緩めない。広告・動画およびホームの従来の歌詞の問題は別件。
- 実装担当によるビルド・テスト・Git更新・端末操作・公開・外部送信は行わない。実際の確認内容と未検証、決めたことを日本語で報告する。

司令塔が別途 `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/400-release-401.md` でallow、両構成の全テストとDebugビルドを確認し、`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` で配布APKを作る。差分とテスト名簿、署名・権限・版・SHA-256、GT8Dへの上書き・設定・一時停止の保持を確認。導入手順と変更履歴を更新し、mainとタグ、GitHub Releaseの配布3点と再取得結果を照合する。

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
