最初に `tasks/RULES.md` を読み、従う。

# Task 416　β2　設定「動きを減らす」と分割タブ背景の移動

β2-2のうち低減設定とタブに限定。設定の保存/復帰とタブの動きの追加テストを先に書いてから実装。別の担当がPanelScreen、MusicBoardと表示復元を扱う。今回の設定値はLauncherConfigからPanelScreenがPanelStateへ渡す契約とし、PanelState末尾に boardReduceMotion: Boolean = false だけを追加。PanelScreenの接続とプレイヤー側の動きは次のTaskなので触らない。
- LauncherConfigの末尾にboardReduceMotion=false。既存と同じ @EncodeDefault(EncodeDefault.Mode.NEVER) で省略。CONFIG_VERSION 3。ConfigCodecの不正値はこの項目だけをfalseにする。文字列"true"、数値、null、配列やオブジェクトを許可しない。他の設定を保つ。既存のboardEnabledと同様の型確認は共通化可。ListsScreenの新しいパネルONのときだけ凡例の下に「動きを減らす」のスイッチを置く。見切れず役割・タップ領域を確保。最新のonUpdateで当該項目だけ更新。永続化失敗時にローカル表示だけが切り替わらないこと。無意味な保存、非表示での変更なし。
- BoardPanelContent→BoardTabsの選択背景だけ、横方向に140ms移動。採用済みの位置（左右を6.5dp中央へ寄せる・左右の余白を含めて中央タブと異なる位置）とタッチ範囲はβ1と同じ。即時の選択、アイコン色、本文と操作先、Role.Tabと名前は維持。背景は1つ、描画や配置だけで座標を更新し、毎フレームの画面・本文再構成なし。連打は中間地点から最終選択へ移動。初回復元、幅または密度の変更、動き低減オン、端末アニメーション無効では即時。左ドックでも順番そのまま。選択保存失敗による戻りにも追従。既存の本文・ドックの位置とタップ領域・UI選択の挙動を維持。別担当で使えるように動き低減の共通判定は必要ならBoardPanelContent.kt内の小さな関数に切り出す。OS設定はCompose既存の仕組み（MotionDurationScale等）を使い、追加監視や外部参照は増やさない。
- 設定のデフォルト省略/不正値/往復・既存フィールド保持と、実画面の動作をテスト。タブを連打し動きの途中でも本文は即時、表示領域は固定、途中の灰背景が正しく移動、低減オン・初期復元・幅変更は即時をCompose時計や実描画等で検証する。テスト専用の本体の分岐・常駐情報の追加や既存テストの変更禁止。実行可能なテストを実装後に末尾コマンドで実行、失敗は許可範囲で検証を弱めず直して再検証する。

## Global Constraints

4.1.0-beta1（124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。追加の新規ファイルは不要。共通判定用にファイル追加が必要な場合は既存のBoardPanelContent.kt内に配置。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/test/java/com/gt8d/launcher/config/BoardConfigTest.kt
write app/src/test/java/com/gt8d/launcher/settings/DailyScreensTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelContentTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.config.BoardConfigTest --tests com.gt8d.launcher.config.ConfigRepositoryTest --tests com.gt8d.launcher.settings.DailyScreensTest --tests com.gt8d.launcher.ui.panel.BoardPanelContentTest
