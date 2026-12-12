最初に `tasks/RULES.md` を読み、従う。

# Task 309 3.1.2 正式版

ユーザーが beta3 の再起動と普段使いを確認し、正式版を承認。本体・中継共通の ylVersionCode を103から104、ylVersionName を 3.1.2-beta3 から 3.1.2 に変える。指定の release ビルドを1回行い、両モジュールの output-metadata.json で版を照合して日本語で報告。

## Global Constraints / Review Focus

計画 docs/superpowers/plans/2026-12-12-speed-stability.md の実装は beta3 で検証済み。版の2行だけを変更。起動・履歴・分割・リンク・PiP・復旧処理、依存、テスト、署名設定はすべて維持。全テストは同じソースで実行済み。追加テスト、実機操作、配布、Git 更新は司令塔が担当。

## 変更できるファイル
gradle.properties

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease
