最初に `tasks/RULES.md` を読み、従う。

# Task 317 3.1.3 正式版

計画 docs/superpowers/plans/2026-12-12-refactoring-candidates.md を参照。

## Global Constraints / Review Focus

ユーザーが3.1.3-beta1の使用感を確認し正式版を承認。両モジュール共通の gradle.properties の ylVersionCode を105から106、ylVersionName を3.1.3-beta1から3.1.3に変更する。変更は版の2行のみ。指定の release ビルドを1回実施し、両方の output-metadata.json で版を照合。署名設定やコードには触れない。検証済みの統合コミット 0023bea と同じ実装で全テスト5,028件成功済みにつき再実行不要。文書は司令塔が担当。

指示した範囲で既存の見た目・操作、分割・リンク・保存の仕様を維持する。テスト名・期待値・検証強度を維持する。依存追加、Git 更新、実機操作、外部送信はしない。対象テストの実行結果と決めたことを日本語で報告。

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease
