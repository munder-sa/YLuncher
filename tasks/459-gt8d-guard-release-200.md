最初に `tasks/RULES.md` を読み、従う。

# Task 459　GT8Dシステム補助 2.0.0 正式版

実機確認済みの2.0.0-beta2（版6）から、正式版2.0.0（版7）を作る。確認済みの挙動と署名の互換性を維持する。対象は独立した補助アプリだけ。

## Global Constraints

- `GT8D-IPv6-Guard/AndroidManifest.xml` の同じ行の `android:versionCode="6"` を `android:versionCode="7"`、`android:versionName="2.0.0-beta2"` を `android:versionName="2.0.0"` に変更する。他の文字、改行、属性は一切変更しない。
- アプリラベル、パッケージ、権限、サービス、起動処理、画面、通信、署名設定、ビルド定義、テスト、YLuncher本体と中継、文書、検証設定は変更しない。UIの作成・レビューなし。
- 実装担当は対象1行の編集と標準の読み取りだけ。端末、鍵、資格情報、外部通信、Git更新、公開、ビルド、テスト実行は禁止。司令塔が検証と公開を行う。

## Review Focus

この1行だけの差分で、パッケージが `local.gt8d.ipv6guard` のまま、版番号だけが正式版になっていることを確認。実行内容、未確認事項と決めたことを日本語で報告する。

## 変更できるファイル

- 変更 `GT8D-IPv6-Guard/AndroidManifest.xml`

## 使ってよいコマンド

追加なし。標準の読み取りのみ。

## 司令塔の検証（実装担当は実行しない）

- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/459-gt8d-guard-release-200.md`
- `python3 -I -B GT8D-IPv6-Guard/build.py`
- 補助アプリと復旧ツールのテスト、署名・設定・APK・配布ファイルの照合は司令塔が担当する。
