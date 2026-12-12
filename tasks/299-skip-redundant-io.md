最初に `tasks/RULES.md` を読み、従う。

# Task 299 分割状態の同値保存とリンクの不要な履歴照会を省く

docs/superpowers/plans/2026-12-12-speed-stability.md の 2 A・B を実装する。

- FileSplitModeStore は正常読取・保存済みの値だけ同値で保存を省く。未作成・読取異常・書込失敗は記憶を無効化。既存の例外時の動作・永続形式を維持。テストで同値保存の抑止、失敗数のリセット永続化、破損復帰、書込失敗後の再試行を検証。実時間待ちに頼らない。
- LinkRouter の判定条件を共有し、ホーム、パネル、ペアなし、自アプリ含む、送信元なし/不一致、開始時刻なしで履歴照会を省く。必要な照会はこれまでどおり受信時に1回。非同期化は別件。実際の照会回数とルートをテストする。既存テストを弱めない。

## Global Constraints / Review Focus
新規依存・常駐追加・期限や取消・最終セット番号の保存・分割方式・UIに変更なし。設定待ち前の前面情報、別アプリ介入、パネル左右、破棄・再生成、失敗時を含めたVIEW送信回数を保つ。実機操作・Git変更はしない。

## 変更できるファイル
- app/src/main/java/com/gt8d/launcher/split/SplitModeSelector.kt
- app/src/main/java/com/gt8d/launcher/link/LinkEntryActivity.kt
- app/src/main/java/com/gt8d/launcher/link/LinkRouter.kt
- app/src/test/java/com/gt8d/launcher/split/SplitModeSelectorTest.kt
- app/src/test/java/com/gt8d/launcher/link/LinkRouterTest.kt
- app/src/test/java/com/gt8d/launcher/link/LinkEntryActivityTest.kt

## 使ってよいコマンド

/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*' --tests 'com.gt8d.launcher.link.*'

変更後に上記を1回実行。失敗修正後のみ再実行可。実行結果と決めたことを報告。
