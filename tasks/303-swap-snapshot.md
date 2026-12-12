最初に `tasks/RULES.md` を読み、従う。

# Task 303 入れ替え方式 S のタスク一覧取得を削減

DirectSplitScript.build の S で、全画面待ち各周（右 taskId、右 full、左 full）を同一の am stack list 1回から判定。最後の切替完了と waitidle 後、元の比率を戻してからも一覧を1回だけ新しく取得して左幅・左アプリ・右アプリを照合。毎回初期化、取得失敗や曖昧な結果は成功にせず、似たパッケージの誤一致も避ける。R の rc_snapshot 再利用可（R の生成結果は維持）。ロック・復元・待機・順序・失敗理由・移行条件・SystemUI・仕切り確認を維持。GT8D mksh / toybox で動く範囲。
テストは既存の同じ目的を保つ。Task 300 同様、旧ヘルパーの文字列を固定する部分（tid, vrow, rightok 等）のみ変更承認。新しいコードで左右と幅、位置・可視性・右のtaskId・一覧取得回数と鮮度を同等以上に検証。未使用の旧処理をテスト用に残さない。外部プロセスをテストから呼ばない。実機は司令塔。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/split/DirectSplitScript.kt
app/src/test/java/com/gt8d/launcher/split/DirectSplitScriptTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*'

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
