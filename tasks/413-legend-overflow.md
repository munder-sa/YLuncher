最初に `tasks/RULES.md` を読み、従う。

# Task 413　β1の設定凡例で「ボード」の文字がはみ出す原因を修正

Task 412の未コミット差分に重ねる。司令塔がテストした75件中、新規 DailyScreensTest.lists_boardLegendOnlyWhenEnabledFitsNarrowWidthAndLargeText だけが273行 hasVisualOverflow の「ボード」で失敗。app/build/test-results/testDebugUnitTest/ に初回XML。テストを緩めず、凡例のラベルが幅516dp/倍率1、幅289dp/倍率1.3の双方で切れず、各図柄と名前が常にまとまるようレイアウトを修正する。狭いときに項目単位で改行し文字自体は一行が望ましい。ラベルとアイコンを小さくして解消しない。変更はListsScreenの凡例に限定。必要なら追加したテストの失敗メッセージへの寸法・行数等の情報追加のみ可。期待値や条件変更不可。既存の設定画面の他要素とテストを維持。
診断を追加した場合と実装変更後に許可したDailyScreensTestだけを実行して検証する。同じ内容での再実行は不可。失敗時は検証を弱めずこの範囲で原因を直して再確認。成功XMLは司令塔が照合する。

## Global Constraints

v4.0.2（版123）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.settings.DailyScreensTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/test/java/com/gt8d/launcher/settings/DailyScreensTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.settings.DailyScreensTest'
