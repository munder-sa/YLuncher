最初に `tasks/RULES.md` を読み、従う。

# Task 387　ボード9件の実機確認用 v4.0.1-beta1

2026-12-13、ユーザーが v4.0.1-beta1 の作成とGT8Dでの検証を承認。Task 372〜386（実装 `19d0a86`、記録 `487a31c`）の検証済みの修正ブランチで、実機確認用の共通の版だけを更新する。

## Global Constraints / Review Focus

`gradle.properties` の `ylVersionCode=118` を `ylVersionCode=119`、`ylVersionName=4.0.0` を `ylVersionName=4.0.1-beta1` に変更する。読み取りで app と panelhost がこの共通の2項目を使っていることを確認し、git diff と git diff --check で2行だけの変更であることを照合。本体と中継のソース、テスト、署名、設定形式3、権限、依存、復旧、表示や動作、ほかの文書に一切変更を加えない。ビルド・テスト・Git更新・端末操作・公開・外部送信は実装担当には許可しない。結果と決めたことを日本語で報告する。

本体・中継の全テストはTask 386で成功済み。司令塔が `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease` で実機確認用の両APKを作成し、公開版との署名・版・権限、上書き導入、設定保持、再生操作と二本指の操作を検証する。正式化、main取り込み、Push、リリースはこの作業に含めない。

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
