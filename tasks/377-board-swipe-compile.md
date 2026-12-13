最初に `tasks/RULES.md` を読み、従う。

# Task 377　二本指抑止のCompose API呼び出しをビルド可能にする

Task 374 の差分とテスト6件がある。司令塔が修正前にシークと保存中にセット変更が動く5パターンを再現済み。修正後のコンパイルで TwoFingerSwipe.kt:50:29 および 74:14 の modifierLocalConsumer と modifierLocalProvider に「This API is experimental and is likely to change in the future.」。プロジェクト内の用例・API利用箇所を読み、必要なAPIだけに限定した正しい OptIn を追加しビルド可能にする。プロジェクト全体で警告を消さない。現在の差分の動作と6件の新規テスト・全既存テストは維持。ファイルの他の変更はしない。ビルドは司令塔が行う。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/gesture/TwoFingerSwipe.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
