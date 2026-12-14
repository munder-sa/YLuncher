最初に `tasks/RULES.md` を読み、従う。

# Task 421　β3　曲の色の設定とv4の設定・保存内容の引き継ぎ

計画 β3-2の設定部分。先に以下の新規検証を追加し、設定ファイルの表現と「パネルとホーム」の操作だけ実装する。設定の既定値と破損時の動作は Global Constraints のとおり。
- LauncherConfig の boardReduceMotion に続けて boardArtworkColor: Boolean = false を追加。設定版は3のまま。@EncodeDefault(EncodeDefault.Mode.NEVER)、ConfigCodecで追加項目だけを個別に検証し不正な場合はfalse。v4.0.2やβ2の有効な他の設定を必ず残す。旧版の復元・バージョン判定は維持、追加の書込み不要。
- 「設定 → パネルとホーム」で新しいパネルがオンの時だけ、動きを減らすの下に、同じ操作領域を持つ「曲の色」スイッチを追加。オンでも変わるのは音楽の再生ボタンとシークの経過部分だけ。例えば「ジャケットの色を再生ボタンとシークバーに使います」の短い補足は可。幅や文字拡大でもラベルを省略せず、Role.Switch、日本語、十分な高さ、保存成功前の見せかけの切替なし。共通化する場合は同じ見た目・スイッチのタグ・最新の設定で対象の値だけ差分を反映する処理を維持する。無効化・同値で不要な書込みをしない。旧画面の操作や設定に変更なし。PanelState、再生画面とクイック設定は別作業で扱うため今回は変更しない。
- 既存テストを変更せずに追加。省略・有効・不正フィールド、旧版引き継ぎ・他の項目と同時編集、保存失敗表示、オフで行が消え再度オンで選択維持、1世代バックアップと復元、無変更時の不要書込を検証する。Gradleの並行制限のためテストは司令塔が実行する。

## Global Constraints

v4.1.0開発中（版124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.config.BoardConfigTest' --tests 'com.gt8d.launcher.config.ConfigRepositoryTest' --tests 'com.gt8d.launcher.settings.DailyScreensTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/test/java/com/gt8d/launcher/config/BoardConfigTest.kt
write app/src/test/java/com/gt8d/launcher/config/ConfigRepositoryTest.kt
write app/src/test/java/com/gt8d/launcher/settings/DailyScreensTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
