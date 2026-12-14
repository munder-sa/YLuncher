最初に `tasks/RULES.md` を読み、従う。

# Task 415　β2　分割の同じ音楽アプリで歌詞・拡大をタブと設定の往復後に復元

β2-1。既存の動作を壊さず分割の表示選択だけを保持する。まず追加の実画面テストで操作を再現し失敗を確認、次に実装し同じ検証を行う。
- MusicBoard の remember(musicPackage) にある拡大選択を分割中に限って、タブ・設定の切替で破棄されない所有元に移す。PanelActivity が同じ分割を扱う間または対応する親でのみ有効とし、同一Activity内で分割終了直後に再び入るケースでも前回の選択を持ち越さない。BoardPlaybackMemory（別セッション復元禁止用）は変更せず、所有期間だけを参考にする。直接呼び出し・プレビュー相当では安全なローカル既定を維持。ホームの音楽は常に拡大のまま、分割に影響しない。
- 保持内容は同じ再生パッケージ名と拡大選択だけでよい。同じ音楽アプリの曲送り、同じ曲の有効な一時停止、ボード→アプリ／セット→ボード、分割中の設定からの復帰で元の通常・拡大・歌詞を選べる。歌詞オンは最新の既存共有設定をそのまま参照。古い歌詞、位置、画像、操作キーやMediaControllerは保持・復元せず。戻る・手動縮小、別の音楽アプリ、動画、確定した待機、分割終了で解除。バインディング自体がまだnullの初回待ちや表示の破棄で解除しない。分割中で非表示になった間は再生の履歴を追わず、戻った時点の有効な表示対象で判定。旧版の一時停止復元禁止やシークのキー照合・天気購読は維持し、本来は非表示の画面で購読や確定処理を増やさない。
- 設定の中で「新しいパネル」をオフにして戻る場合も旧選択が次に戻らないように。設定ファイル更新なし。構成時の状態書き換え、隠れたプレイヤー、静的な共有状態の追加不可。β3のクイック設定からも拡大選択を同じ経路で指定できるように。今回の範囲ではアニメーション・設定項目・クイック設定は追加しない。
- 既存のPanelActivityTest.withSplitSongs等に合わせ、実際の画面とタブ・設定を経る往復を検証。隠れている時の購読0、別アプリ・停止・動画時の解除、戻る・手動縮小、歌詞モードを含む復帰、分割終了後の再入場を確かめ、失敗時にも環境を復元。既存の検証変更は禁止。許可済の限定コマンドを新規テスト追加時（RED）、実装後（GREEN）に実行し、問題があれば範囲内で直して再検証。

## Global Constraints

4.1.0-beta1（124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest' --tests 'com.gt8d.launcher.ui.panel.BoardLyricsTest' --tests 'com.gt8d.launcher.media.BoardPlaybackTest' --tests 'com.gt8d.launcher.media.BoardPlaybackPolicyTest' --tests 'com.gt8d.launcher.media.lyrics.LyricsSourceTest' --tests 'com.gt8d.launcher.ui.gesture.BoardSwipeGuardTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelActivity.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/PanelActivityTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardDisplayMode.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.ui.panel.PanelActivityTest --tests com.gt8d.launcher.ui.panel.BoardPanelBindingTest --tests com.gt8d.launcher.ui.panel.MusicBoardTest
