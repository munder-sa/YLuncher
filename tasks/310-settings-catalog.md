最初に `tasks/RULES.md` を読み、従う。

# Task 310 設定画面から不要な監視・アプリ再検索を外す

計画 docs/superpowers/plans/2026-12-12-refactoring-candidates.md を参照。

## Global Constraints / Review Focus

A1とB1を実装。ListsScreen の固定設定枠で rememberPanelEnvironment、アイコン取得を使わず、共有 AppGraph.appCatalogState の設定先を参照。設定の候補と自動ドック、セット編集では既存の一覧と必要なラベル・アイコンを共有スナップショットから取得し、再コンポーズで PackageManager を呼び直さない。初回や復帰の resume、パッケージ更新、情報の request と未読込・失敗時を考慮。メーカー設定優先と標準への代替、固定行・除外、選択・重複・上限、アプリ名と起動先名の区別、ソート、未導入を保つ。読込中に設定アプリを手動追加できたり設定を書き換えたりしない。既存テストの入力差し替えを保ち、本番と同じ共有経路のテストも追加。AppCatalog の同じ起動先列挙は失敗時の違いを保って共有可能な範囲で整理。パネルの監視や他画面の仕様は維持。設定画面単独での無線監視なしと、再描画で一覧再取得なし、読込中・更新時を確認。

指示した範囲で既存の見た目・操作、分割・リンク・保存の仕様を維持する。テスト名・期待値・検証強度を維持する。依存追加、Git 更新、実機操作、外部送信はしない。対象テストの実行結果と決めたことを日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/main/java/com/gt8d/launcher/settings/SettingsScreen.kt
write app/src/main/java/com/gt8d/launcher/settings/SetsScreen.kt
write app/src/main/java/com/gt8d/launcher/apps/AppCatalog.kt
write app/src/main/java/com/gt8d/launcher/apps/AppCatalogState.kt
create app/src/main/java/com/gt8d/launcher/settings/SettingsCatalog.kt
write app/src/test/java/com/gt8d/launcher/settings/DailyScreensTest.kt
write app/src/test/java/com/gt8d/launcher/settings/SetsScreenTest.kt
write app/src/test/java/com/gt8d/launcher/settings/SettingsScreenTest.kt
write app/src/test/java/com/gt8d/launcher/apps/AppCatalogStateTest.kt
create app/src/test/java/com/gt8d/launcher/settings/SettingsCatalogTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.settings.*' --tests 'com.gt8d.launcher.apps.*'
