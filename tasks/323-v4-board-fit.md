最初に `tasks/RULES.md` を読み、従う。

# Task 323 ボードの大きな文字・再描画・先行テストの不具合修正

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

③ Task320 の先行統合で BoardWidgetsTest.longConditionAndLargeFontFitNarrowTilesWithoutOverlap:131 がはみ出し、MusicBoardTest の複数で AppNotIdleException (150,205,229,250行など)。実際の全失敗を下記コマンドと、読めれば /mnt/f/YLuncher/app/build/test-results/testDebugUnitTest の対象XMLで調査し、根本原因を修正。他タスクの変更範囲を触らない。先に指定テストを開始してよい。特にMarqueeTextやFitClock、ループ再描画、Composeのscroll/heightInの制約、時計/時刻、Robolectricの実フォントとの違いを調べ、実表示のはみ出し・サイズ・レイアウト安定も守る。ボードの表示仕様はtasks/320-v4-board.mdを継承。テストの期待値・検証の削除や緩和、タイムアウト延長、失敗テストの除外は不可。テスト起因なら適切な既存ハーネス/実フォント等で正当な修正のみ、実装起因なら実装を直す。itemKeyは同じ曲の拡大維持用。古いキーでシークを送信しないようにする。MusicBoardとBoardControlsの呼び出し契約、タグは維持。他の既存画面の表示/挙動に影響する共通部品は変更しない。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardWidgetsTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.BoardWidgetsTest'
