最初に `tasks/RULES.md` を読み、従う。

# Task 432　ホーム・左右ボードのメニュー位置と閉じ操作を安定させる

Task 428の委譲は作業後半で標準出力が切れたため、その変更はこの作業場所で未コミットのまま。まず tasks/428-home-split-quick-settings.md を参照。司令塔が範囲を照合・ビルド・テスト実行済み。現在の実装はコンパイル成功。テストは app/build/test-results/testDebugUnitTest/TEST-com.gt8d.launcher.ui.panel.BoardQuickIntegrationTest.xml を参照（初回は /mnt/f/yluncher/build/verification/v4.1-ui/428-red/ にも保存）。41件中の4件の失敗を解消し、既存の未コミットの変更を保持して完成させる。時間は指示から480秒以内を目標、調査を絞る。
- 実機相当の通常分割でメニューと操作が干渉しないようにする。leftSplitLyricsExpandsWithoutWritingThenBackClosesBeforeCollapse 146行、展開ボタン下端〜シーク上端の間にメニューが収まらない。座標を失敗メッセージに追加し値を確認。レイアウト測定・AlignmentLine・paddingやLayout、スクロールの影響、許可バナーがある場合も調べる。スペースが足りるのに余分な余白で全面にならないようにし、通常のGT8D寸法で音楽時は時計行の下からシークの上の範囲に入れること。重なり時の小さい画面での全面表示も維持。図柄・操作サイズは維持。
- wideHome...115行、rightSplit...173行、外側をタップすると idle にならない。状態とコルーチン、ポインター検知、入力遮蔽、フェードのレイアウトが無限に走っていないかを確認して実装で解決。表示・閉じた後の入力・読み上げ・タップ透過防止・戻る処理を守る。固定した可視領域と測定が循環する場合は単純化、必要に応じて分割の構成と共通化を見直してよい。タイムアウトを延ばす、アニメーション自体をやめる、テストの自動待機を握りつぶす等は禁止。
- shortScrolled...246行はperformSemanticsAction後の最初の1フレームでもメニューが残る。凍結クロックでの状態反映のみが原因なら、他のテスト同様に rule.runOnIdle { Snapshot.sendApplyNotifications() } をフレーム送りの直前に入れてよい。1フレームという条件を維持。実装で即時に閉じない場合は実装も直す。
- 既存テスト期待値は全維持、削除や表示サイズ・文字倍率・動きの有無・入力の変更等は禁止。Task 428新規テストは失敗原因の診断追加、状態の正しい通知のためのみ変更可。必要に応じて文字切れや装飾の干渉の新規検証追加可。行き詰まったらどこまで直したかと根拠を報告。
- 手元での許可テストは BoardQuickIntegrationTest の6件のみ。変更後に実行して結果を確認。失敗後、コード修正後に限り再実行できる。事前失敗は確認済みのため最初に再実行する必要なし。その他の関連検証は司令塔。

## Global Constraints

4.1.0-beta2（125）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardQuickActionsTest' --tests 'com.gt8d.launcher.ui.panel.BoardQuickSettingsTest' --tests 'com.gt8d.launcher.ui.panel.DockTest'`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.HomeBoardLayoutTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelContentTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.ui.panel.PanelActivityTest' --tests 'com.gt8d.launcher.ui.panel.BoardEditorTest' --tests 'com.gt8d.launcher.ui.gesture.BoardSwipeGuardTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.BoardMotionTest' --tests 'com.gt8d.launcher.ui.panel.BoardPlaybackColorTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickHost.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickSettings.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/Dock.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickIntegrationTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardQuickIntegrationTest'
