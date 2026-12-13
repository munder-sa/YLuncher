最初に `tasks/RULES.md` を読み、従う。

# Task 379　分割のタブ復帰で失効済みの一時停止を復活させない

指摘6。Task 375 で修正前の実画面に「相手アプリが替わり、再生が止まった時点で消えた別セッションの操作がアプリ／セットタブから戻ると復活する」現象を再現した。正しい同じ曲の一時停止復帰も維持する。先行の Task の成果をステージしてある。git diff で未ステージの自分の変更だけを確認する。

- Board タブを隠しても初回復元の権利を何度も与えない。分割パネルごとに記憶を持ち、ボードの再生監視は従来どおり表示中だけ。最初にボードへ入った際の相手の一時停止復元と遅着、同じ一時停止、同じ相手で表示中の再生が他タブ中に一時停止して戻る場合を保つ。失効済み・keepPaused=false・別セッションや別曲・別の相手に勝手に乗り換えない。戻ったときに再生中のものがあれば従来どおり表示。アプリタブが最初のタブなら、初めてボードに移ったときが初回。ホームと旧パネルの対象選択、停止中の誤操作防止、スキップの期限・操作キーを変えない。
- BoardTabSelection またはタブより外側の remember 等で、単一の分割画面内に限り初回状態と必要最小限の識別情報を持たせる。キャッシュにある登録の識別子、パッケージ、項目、キュー、相手などを厳格に照合する。非表示中に Controller、SessionToken、アート、再生スナップショット、旧操作のキー、購読、Jobを保持しない。状態が未確定の場合に別の一時停止を復元しない。外から別パネルの遅い破棄に影響されない。タブ変更以外にも非表示・一時停止からの復帰、古い購読の遅いキャンセル、パートナー確定前の初回を考慮。初めからこのパネルで一度も再生を選べていなければ初回復元を残す。
- 既存の Task 375 の2件のテストを変えずに通す。既存のテストを一切変更せず、同じパッケージ・同じ表示内容で別登録になった場合、同じ曲の正当な一時停止と別曲・相手変更、初回の相手情報遅着を含めた境界を追加テスト。再作成で古いキーが失効したこと、ボードを隠すと監視が0になることも保つ。テストを必要なものに絞り、実行は司令塔側で行う。天気・歌詞・他の不具合には手を入れない。
- 画面テストは別担当のため、追加テストは media/BoardPlaybackTest.kt または media/BoardPlaybackPolicyTest.kt に限定する。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/main/java/com/gt8d/launcher/media/MediaWatcher.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackPolicyTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
