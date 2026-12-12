最初に `tasks/RULES.md` を読み、従う。

# Task 306 起動時の safety.json 読み取りを削減

SafetyGuard.isFallbackActive 連続呼出し時の AtomicFile 読込・JSON 復号を減らす。起動記録・クラッシュ記録・markStable・clear は従来どおり同期し、永続化順と安全起動の判定を維持。書いたと仮定してキャッシュせず、正常に読めた結果のみを再利用し、更新時（保存失敗含む）に必ず失効。パス・ファイルの更新/削除/AtomicFile の復旧・読取失敗を考慮。Contextを保持しない。キャッシュは判定にだけ使用し、記録用の読み込みを省かない。テストは反復時の読込削減を検証し、3連続クラッシュ、clear、markStable、削除/破損/復旧、別ファイルの混同を防ぐ。必要なら内部の小さい純粋な処理を切り出す。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/safety/SafetyGuard.kt
app/src/test/java/com/gt8d/launcher/safety/SafetyGuardTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.safety.*'

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
