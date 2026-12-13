最初に `tasks/RULES.md` を読み、従う。

# Task 384　画面テスト間に残る歌詞通知を終了時に処理する

Task 380 の診断で HomeBoardBindingTest の歌詞5件を実行すると、最初に既存の splitDraftKeepsPlaybackButStopsPositionLyricsAndWidgetsUntilCancel が実行され、その後の新規3件はすべて1曲目から失敗。expected=曲A normal=A playing=true enabled=true currentDir=false lyrics=Off matches=false subscribers=1 dispatcher=HandlerContext sameMain=true activeJobs=2 toggle=1 on=1 missing=0 pane=1 current=0 loading=1。単独なら同じテストが通る。AppGraphの共有スコープは生きていても、直前のテストの終了時に積んだ継続が処理されずに次のRobolectricのテストに切り替わると更新が止まる可能性を切り分けたい。

- HomeBoardBindingTest の共通の register.after() 内、MediaWatcher.stop() や session?.release() 等が終わった直後に、shadowOf(Looper.getMainLooper()).idle() で終了時の通知を処理する一手だけを追加する。なぜここで処理するか簡潔にコメントする。時刻を進めず、入力や歌詞出力を捏造せず、登録・解除、全テストと診断をそのまま保つ。待機延長、再試行や例外捕捉、テストの他の変更は不要。司令塔が再度同条件で効果を検証する。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
