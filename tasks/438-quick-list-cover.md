最初に `tasks/RULES.md` を読み、従う。

# Task 438　アプリ・セットでクイック設定の上からアイコンや枠が見える問題を修正

撮影結果 /mnt/f/yluncher/build/verification/v4.1-ui/beta3/screens/apps-quick.png を確認した。アプリ／セットタブでメニューを開くと、上10dpの余白から背面のアイコンと白い枠の先だけが並んで見える。Task436に続き、このはみ出しを解消する。修正は分割のアプリ・セットでメニューを開いている間の描画のみに限定。既存テストは全維持。Task436追加分も含めて期待値を変更しない。テストは司令塔が行う。
- 新規の回帰テストを先に追加。例として、右パネルのセット1白枠または明るい先頭アイコンを含むアプリ一覧と通信表示を出し、ドックからメニューを開いたとき本文上端からメニュー上端まで背面の明るいアイコンや白枠が一切残らないことを実際の描画で確認。メニューより下の行はそのまま見え、メニューを閉じたら元通りの座標・色で戻ることを確認。既存fixtureの初期入力や期待値の変更は禁止。drawPanelPixels等、直近のテストを参照。
- BoardQuickHost.kt の BoardQuickBody でアプリ・セット（!layer.boardVisible）のみ本文上端から、測ったメニューの下端まで背景色BoardBackgroundで隙間とメニュー角の裏を覆う。既存のSpacerを活用する等、可能な限り少ない変更に。通常時の本文位置、スクロール位置、画面の高さ、メニュー位置と高さ、後続の行、状態選択、外側タップ・判定、退場・低減を維持。フルページのときは全高の不透明な背景のまま。通常のメニューで本文の下側を塗りつぶさず、先頭行をずらすアニメも追加しない。フルページ判定のタグ board_quick_page はフルページの場合だけを表す既存検証を保つ。閉じている時の追加描画・常時のコストを増やさない。ホーム、ボード（音楽・動画・待機）と端のドックにはこの修正を適用しない。
- 目的に直接必要なコードと小さなテストだけ。配置上やむをえない点は報告。ビルド実行なし。

## Global Constraints

4.1.0-beta3（126）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardQuickIntegrationTest' --tests 'com.gt8d.launcher.ui.panel.BoardQuickSettingsTest' --tests 'com.gt8d.launcher.ui.panel.BoardAppsGridTest' --tests 'com.gt8d.launcher.ui.panel.PanelSetCardsTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelContentTest'`
- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/438-quick-list-cover.md`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickHost.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickIntegrationTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
