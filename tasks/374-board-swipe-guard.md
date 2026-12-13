最初に `tasks/RULES.md` を読み、従う。

# Task 374　シークとウィジェット保存を二本指セット切替から守る

指摘7と8。既存のui/gesture/TwoFingerSwipe.ktとPanelActivity / HomeActivityの祖先で、子のシーク中やBoardEditorの保存中にも二本指横移動でセット切替が起き得る。変更範囲は狭く、二本指切替だけを適切に止める。

- 実際の SeekBar のドラッグ中に2本目の指が載っても前/次セットを発火させない。指を離す順で破れないようにし、通常の一本指シークは従来どおり。親の判定だけでなく子の操作もテストする。分割とホームの共通操作を考慮。画面内の通常二本指は左右とも従来どおり（80dp・両指が離れて1回、縦スクロールなど子の入力を奪わない、3本は拒否）。単に閾値の変更やタイマー、set全体の操作停止で代用しない。
- 保存中（完了からonSaveの成功・失敗・キャンセルまで）の BoardEditor を含む二本指操作でセットを切り替えない。解除直後にその途中の指を離しても発火させない。onSave実行中は連打や戻るを止め、失敗時は再試行、取消可。編集中の通常時にセットを変更すれば既存通り下書き破棄。外部のセット起動経路や保存形式は変えない。プロセス共有フラグは禁止。画面ごと、またはジェスチャーごとの抑止で十分。可能なら Activity への変更不要な方法を優先。変更する場合は配線だけに絞ること。
- 旧版の再現のため、実際の Modifier.twoFingerSwipe と SeekBar、別途実際の BoardEditor の保留させた保存を同じ親の中で操作する Compose テストを追加。修正前にもコンパイルできるよう既存の関数呼び出しを可能な限り使う。テストの関数名は指摘の状況を明確にし、旧版での再現方法を報告。既存テストは編集せず追記のみ、必要に応じ新クラス1つ。実装後も親からの通常の二本指、保存再試行、抑止解除を確認。指示書のうち実際に必要なファイルだけ変更する。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/gesture/TwoFingerSwipe.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelActivity.kt
write app/src/main/java/com/gt8d/launcher/ui/home/HomeActivity.kt
write app/src/test/java/com/gt8d/launcher/ui/gesture/TwoFingerSwipeInputTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/SeekBarTest.kt
create app/src/test/java/com/gt8d/launcher/ui/gesture/BoardSwipeGuardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
