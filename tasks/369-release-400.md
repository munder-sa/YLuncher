最初に `tasks/RULES.md` を読み、従う。

# Task 369　4.0.0 正式版

ユーザーが4.0.0-beta11を確認し、v4のPushとリリースを依頼。計画は `docs/superpowers/plans/2026-12-12-v4-panel-redesign.md` の第5段階。検証済みのβ11（実装 `ffd5d01`、記録 `5214029`）を正式版にする。

## Global Constraints / Review Focus

実装担当は共通の `gradle.properties` で `ylVersionCode=117` を `ylVersionCode=118`、`ylVersionName=4.0.0-beta11` を `ylVersionName=4.0.0` に変更する。変更はこの2行のみ。両モジュールがこの版を使うことを読み取りで確認。β11の機能・初期値・設定形式3・既存表示の選択・操作・画面分割・安全復旧・購読・権限・署名設定を維持する。本体ソース・テスト・依存・文書には触れない。ビルド・テスト・Git更新・実機操作・公開・外部送信は実装担当に許可しない。実行結果と決めたことを日本語で報告する。

司令塔が別途 `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/369-release-400.md` で許可範囲・全テスト・Debugビルドを検証し、`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` で配布用APKを作る。版・署名・SHA-256・更新手順・変更履歴を照合する。

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
