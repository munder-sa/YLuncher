最初に `tasks/RULES.md` を読み、従う。

# Task 364 曲送りの中間状態に対応

AndroidがSTATE_SKIPPING_TO_NEXT、STATE_SKIPPING_TO_PREVIOUS、STATE_SKIPPING_TO_QUEUE_ITEMを通知すると、現在はresolveBoardPlaybackがnullになり一瞬待機へ戻る。同一セッションの音楽でこの3つの状態の間だけ、既存のBoardHold.Missing（上限500ms、同じ欠落の連続通知で延長しない）を使って表示を保ち操作は即時無効化。元の動画・別セッション・相手交代や明示停止、エラー、セッション消失、初回の取り込み、通常一時停止、広告・バッファ、ホームの対象選択など既存仕様を変えない。新しいタイマーや識別子は不要。BoardPlaybackPolicy.ktのみ製品変更。BoardPlaybackTest.ktに実際のMediaSession通知でこの3状態＋別IDの曲で復帰・表示維持中は操作不能・旧操作キー拒否・新曲は新キー・復帰時のタイマー取消・500ms失効を確認するテストを追加。必要なら同ファイルで初期状態や停止のテストも。既存テストは変えない。別担当がUIの拡大を同じアプリで保持する。

## Global Constraints / Review Focus

2026-12-13 β10。曲送り・戻し・自動送り中に同一音楽アプリのボードの通常・拡大ジャケット・歌詞モードを保つ。新旧曲の操作・描画・歌詞を混同しない。戻る・手動解除・待機・動画やアプリ変更時の既存挙動を維持。Kotlin / Jetpack Compose。既存UIの動作変更のみで再デザインなし。UIはProduct Designの案内に従う。設定形式3・ホーム・旧パネル・中継・分割・安全復旧・72dp操作・左右ドック・権限を維持。新しい永続化・依存・外部送信・メディア監視・同期照会・ログ出力を追加しない。位置や操作先の照合、更新周期、表示中だけの購読を守る。テストの削除・緩和は禁止。Git更新・実機操作・公開・範囲外の変更は不可。司令塔が統合とテスト・ビルドを行う。決めたこと・未検証を含め日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
