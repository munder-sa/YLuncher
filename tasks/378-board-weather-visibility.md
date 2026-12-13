最初に `tasks/RULES.md` を読み、従う。

# Task 378　拡大時には隠れたウィジェットのための天気取得を止める

指摘9。Task 375 の splitMusicSubscribesToUpperWeatherOnlyWhileVisibleAndCollapsed で、音楽拡大でウィジェットが消えても weather.latest の購読数が1のまま残ることを修正前に再現済み。372〜377のうち表示関連の一部を比較元としてステージしてある。git diff で自身の未ステージ差分を確認すること。

- 分割ボードで音楽拡大中は weather.state の購読と weather.whileVisible() の両方を必ず止める。閉じる・戻る・縮小で必要な場合のみ復元。ホームは左側表示用を共有して従来通り。ウィジェットなし・下段のみに天気・動画・停止中・待機中の判定、下段退場アニメの直前情報、アプリ切替での拡大解除や同一アプリの曲送りでの拡大と歌詞維持を壊さない。
- 単一の拡大状態で判定。同じ曲・位置更新や拡大を維持する曲送りで再購読や一瞬だけの取得を起こさない。たとえば MusicBoard から拡大状態が確定した所で composable の供給元を呼ぶ、あるいは同じ状態を上に移す。既存の直接呼び出しのテストを変更させない。ホーム、天気取得本体、レイアウト、歌詞の仕様変更なし。
- 既存テストを一切変更せず、必要なら HomeBoardBindingTest か MusicBoardTest に追加のみ。特に拡大中の同一アプリの曲送りと戻る、待機や別のアプリで通常サイズに戻れば必要な購読が復活することを確認。テストは架空のデータで、歌詞の実取得等は不要。ビルド・検証は司令塔が実施。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
