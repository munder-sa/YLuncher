最初に `tasks/RULES.md` を読み、従う。

# Task 313 帯・よく使うアプリ・前面履歴の責務整理

計画 docs/superpowers/plans/2026-12-12-refactoring-candidates.md を参照。

## Global Constraints / Review Focus

次の独立した3項目をすべて実施。各項目のファイルを混ぜないこと。並列数の管理のためビルドとテストは司令塔が実施する。

B3 のみ。左右別のView・取付・幅を片側ごとの状態にまとめ、着脱の重複を除く。左右独立の失敗再試行、成功した場合のみ状態更新、片側の撤去失敗時に重複追加しない、幅・境界、権限なし、安全モード、サービス終了と幕の挙動を維持する。片側の撤去失敗と再試行の回帰テストを追加。

B4 のみ。AppGraph のランキング情報と利用可否の公開、更新担当の生成・破棄、テスト差替えの管理を専用クラスに分離。AppGraph の既存利用側は維持し、同一 Application で再利用、別 Application で古い担当を閉じる。close と結果の公開でロック順や遅延結果に注意。既存 FrequentAppsRefresher の期限や計算には変更を入れない。関連する既存テストを維持、足りないケースのみ追加。

B5 のみ。ForegroundWatcher の foregroundPkgsSince、bothResumed、lastForegroundSince と readResumed を本体から除き、テスト側に internal 拡張として必要なものを移す。prepareRead・read・commitRead の既存経路と成功・失敗・古い結果の扱いを保つ。available とイベント供給や非同期の実装は変更しない。既存テストは必要な import のみ。

指示した範囲で既存の見た目・操作、分割・リンク・保存の仕様を維持する。テスト名・期待値・検証強度を維持する。依存追加、Git 更新、実機操作、外部送信はしない。対象テストは司令塔が実行する。作業結果と決めたことを日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/edge/EdgeStripService.kt
write app/src/test/java/com/gt8d/launcher/edge/EdgeStripServiceTest.kt
write app/src/test/java/com/gt8d/launcher/edge/EdgeStripWidthTest.kt
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
create app/src/main/java/com/gt8d/launcher/apps/FrequentAppsOwner.kt
write app/src/test/java/com/gt8d/launcher/apps/FrequentAppsRefresherTest.kt
write app/src/main/java/com/gt8d/launcher/foreground/ForegroundWatcher.kt
create app/src/test/java/com/gt8d/launcher/foreground/ForegroundTestReads.kt
write app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt
write app/src/test/java/com/gt8d/launcher/sets/SetRunnerAsyncPollTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
