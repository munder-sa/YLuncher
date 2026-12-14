最初に `tasks/RULES.md` を読み、従う。

# Task 425　β3　クイック設定の文字切れと退場時間を実測して検証

Task422の未コミットの変更は直前に追加したもの。指示書 tasks/422-quick-setting-surface.md も読むこと。司令塔が指定のテストを実行し26件中2件失敗。最新のXMLでBoardQuickSettingsTestの失敗2件を調査し残りも守りつつ解消。テスト条件・期待の緩和は禁止（時間・幅・高さ・文字の検証を削らない）。追加したテストで時間計測方法に問題があれば、同じ基準・期待を満たす計測に直し理由を残す。今回の許可は新規作成したこの2ファイルだけ。
- fullWidthEqualTargetsAndUncutTextKeepTheirOrderWithEitherDock の「歌詞」で hasVisualOverflow がtrue。幅289〜600dp、文字倍率1.3を含む全条件で実寸確認。IntrinsicSizeや改行、テキストの配置とタッチ領域を点検。本体の配置に問題があれば直す。短い歌詞や設定は1行で読めるようにし、「動きを減らす」だけなら適切に折返してよい。標準時の高さ、72dpやアイコンの見やすさと並び順を守る。
- slidesAndFadesFromDockWithinFixedSlotAndBlocksTapsUntilGone の退場中 quick_slot の確認。performTouchInput 等でmainClockが進んでいないか実測。開160ms/閉120msを変えず、入力により時間が進む場合は、時間検証とタッチ検証を独立した開閉で行うなどして全ケースを保証。退場中に背面の操作や二重操作が起きないことと早く閉じすぎないことの両方を厳密に守る。
- 末尾指定の限定テストを実行する。不明点があれば報告。既存DockTestや他ファイル、ビルド定義は変更しない。

## Global Constraints

v4.1.0開発中（版124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickSettings.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickSettingsTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.ui.panel.DockTest --tests com.gt8d.launcher.ui.panel.BoardQuickSettingsTest
