最初に `tasks/RULES.md` を読み、従う。

# Task 376　曲送りの通知順と保留の再検証

この作業場所は Task 372 の委譲で出力パイプ切断となった。許可5ファイルの差分を引き継ぎ、tasks/372-playback-transition.md と同条件で仕上げて報告すること。修正前に3〜5は司令塔の6テストで再現済み。既存差分を消さず、必要箇所だけ修正。既存と372で追加された全テストの検証は保つ。主に次の2点を補強する。

- BUFFERING / CONNECTING / 広告保留中の補間は speed だけでなく playing も false にし、LyricsPane の再生中のフレーム更新とシーク位置の定期更新を止める。再開時に正しい再生位置に復帰すること。372のテストに停止と再開のアサーションを追加。欠落やスキップ時の従来の500ms保留の挙動は変えない。
- MusicTransition の MetadataFirst が次の曲送りに持ち越されると、Bの曲情報 → 同じ既知キューの通常再生状態(位置更新で確定) → 後のキュー変更 の順で、B表示中にCへのシークやお気に入りが通る。逆順の正当な Bの曲情報 → 直後に新しいキュー、skip → 曲情報 → 新しいキュー は維持し、同じキューで確定した古い通知を次の操作解禁には使わない。実際のコールバックで再現テストを追加。広告や未設定値、同じ情報の再通知、連続スキップなどで不必要に操作を解禁しないこと。既知のIDやタイトルが不変のままアルバムや長さが補正されただけの通知で切替を先に確定しない。アプリが何も判別材料を出さない場合の限界は明記し、時間や距離のしきい値で推測しない。分割とホームのタブ復元は別担当。
- 既存差分と修正の合計に対して git diff --check、変更箇所を確認して報告。実行は司令塔が行う。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackPolicyTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
