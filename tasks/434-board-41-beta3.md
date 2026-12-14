最初に `tasks/RULES.md` を読み、従う。

# Task 434　ホームと左右ボードの確認版を4.1.0-beta3にそろえる

既定の本体とパネル中継の共通版番号のみを変更する。gradle.properties の ylVersionName=4.1.0-beta2 を 4.1.0-beta3、ylVersionCode=125 を 126 にする。改行、コメントや他の行、ビルド・署名設定、APK、テストや文書は変更禁止。UIの作成・レビューなし。テストとビルドは司令塔が行う。

## Global Constraints

4.1.0-beta2（125）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。 この指示の版番号2行のみ変更可。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `env GRADLE_OPTS=-Dorg.gradle.project.kotlin.compiler.execution.strategy=in-process codex-verify tasks/434-board-41-beta3.md`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
