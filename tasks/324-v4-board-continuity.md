最初に `tasks/RULES.md` を読み、従う。

# Task 324 バッファ中も音楽の拡大を維持しシーク操作を失効

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

①③の結合レビューで、BoardPlayback がバッファ/一時的な欠落/広告の保留中に送信用keyをnullにすると、BoundMusicBoardのitemKeyもnullになりMusicBoardのremember(itemKey, music)が拡大解除される経路を確認。保留の前後で同一セッションかつ同一項目なら拡大維持。別曲・別セッション・動画・失効・終了なら解除。表示用の不透明な項目識別子を操作の権限から分け、BoardPlaybackStateに保持し、BoundMusicBoardで使用する。同一項目かはBoardCandidate.sameItemを使い、位置・アート・一時停止の変化は維持。保留中のkey=nullとactions空、送信拒否および復帰後の古いキー拒否を厳守。保留の前後で同じ送信用キーを再利用しない。UIのシークとタップの送信先は常に最新の有効な対象だけに限定。再生の監視を追加しない。既存の保留テストに表示識別子の維持・失効・再開の検証を追加。テスト実行は司令塔が統合時に行う。既存のテストを緩めない。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

追加の結合確認。Task 323 が BoardPlayer の key に actions.onSeek を使う場合、Bindingの位置更新やアートの遅着で同じ key に新しいコールバックが作られるとドラッグが途中で破棄されてしまう。実際のコードを確認し、BoundMusicBoard 側で同じ有効な送信用キーには同じシーク用コールバックを渡す。送信キー変更時の破棄と押下時のキー照合の両方を保ち、位置やアートだけの更新では送信できるテストを BoardPanelBindingTest に加える。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。ビルドとテスト実行は統合時に司令塔が担当。
