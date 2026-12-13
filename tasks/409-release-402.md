最初に `tasks/RULES.md` を読み、従う。

# Task 409　v4.0.2 正式版

2026-12-14、ユーザーがv4.0.2-beta1の正式版化、main取り込み、Push・GitHub Release公開を承認。Task 401〜408で確認した「広告・判別できた動画の歌詞検索を止め、分割優先中のホームはジャケットに戻す」修正をそのまま配布する。起点は `39169bb`。実装担当は共通のバージョン更新だけを担う。

## Global Constraints / Review Focus

- `gradle.properties` の `ylVersionCode=122` を `ylVersionCode=123`、`ylVersionName=4.0.2-beta1` を `ylVersionName=4.0.2` とする。この2行だけを変更し、本体・パネル中継とも同じ値を参照することを読み取りで確認する。
- β1のアプリとテストのコード、歌詞の取得条件・表示・再生操作・分割・復旧・設定形式3・権限・署名・依存・検証設定・文書を変更しない。実装担当は指示書とallowの範囲で標準の読み取りと編集だけを行う。ビルド、Git更新、端末操作、外部送信・公開はしない。実行内容・未確認・決めたことを日本語で報告する。
- 司令塔はβ1からの差分と全テストの名簿、署名・権限・版・SHA-256、GT8Dへの上書きと設定・再生状態を照合する。案内や履歴を更新し、公開物と手元の3点を照合する。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/409-release-402.md`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
