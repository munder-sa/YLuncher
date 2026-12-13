最初に `tasks/RULES.md` を読み、従う。

# Task 394　設定復帰の変更から不要な画面の二重定義を除く

Task 391 の変更に対するレビュー。PanelScreen と PanelScreenContent に引数十数個が重複したので、アプリモジュール内の呼び出しに限定されていることを確認後、単一の internal な PanelScreen で表現する。元からある引数の名前・既定値・位置引数と最後の onLaunchApp の trailing lambda での呼び出し方を維持し、直前などに省略可能な splitPlaybackMemory を追加する。実装コードを重複させず、PanelActivity はこの関数に直接渡す。PanelActivity の SplitPanelState が復元記憶しか持たないため、特段の理由がなければ nullable な BoardPlaybackMemory 自体を保有し、nullかどうかで従来と同じ分割状態と判断する。必要な根拠があれば残す。画面外の購読なし、設定内でも分割を終了した瞬間には記憶を捨て、再分割で作り直し、設定を往復しても同一分割内は維持する。通常の画面とタブ選択、ホーム、ボード以外の動作は維持。Task 391 のテスト等はすべてそのままで、テスト名・内容・入力を変えない。司令塔が修正前後を検証する。

## Global Constraints / Review Focus

2026-12-13、ユーザー承認の v4.0.1-beta2 用。作業元は β1 (ab81dfa)。許可範囲の変更だけ。設定形式3、分割やタスクの実行、従来のプレイヤー選択、UIと72dpの操作域、復旧機能、版、権限、依存、通信・ログの範囲を維持。広告・動画およびホームと分割で歌詞の取得先が食い違う既存仕様は今回扱わない。常駐、監視、タイマー、不要なIPCやディスク書込みを増やさない。セッション・所有権・キャンセル・古い入力やコールバックを検証。アプリへのテスト専用コード不可。既存テスト削除・無効化・改名・期待の緩和は禁止。回帰テストは既存テストを変えず追加し、できる限りβ1にも適用可能にする。設計変更でなく既存動作の修正。ビルド・テストは司令塔が新旧で実行。実装担当はGit更新、端末操作、送信や公開を行わない。決めたこと・不確実性・未検証を含め日本語で報告。

司令塔が検証に用いるコマンド（実装担当は実行しない）
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.gesture.BoardSwipeGuardTest' --tests 'com.gt8d.launcher.ui.panel.PanelActivityTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest' --tests 'com.gt8d.launcher.ui.panel.PanelScreenTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelActivity.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
