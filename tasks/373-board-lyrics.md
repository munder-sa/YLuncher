最初に `tasks/RULES.md` を読み、従う。

# Task 373　同じ歌詞結果の連続と複数再生時の歌詞取得先を修正

指摘1と2を担当する。分割ボードが表示され、歌詞ONかつ有効な音楽のときはその曲を歌詞の取得対象として優先する（ユーザー指定）。アプリの選択、PiP、ホームの再生・操作先を一切変更しない。分割ボードから離れる・非表示・STOP・編集・音楽終了・無効なキー等で優先を解除し、通常の再生対象へ戻す。歌詞OFFでは従来どおり一切取得しない。複数画面の破棄順で新しい所有者の指定を消さない。広告や動画から音楽として新規リクエストしない。通常の MediaWatcher.nowPlaying の優先順位自体を変えない。新しい歌詞取得プロセスやネットワーククライアントを並行に追加せず、既存の歌詞リポジトリと Apple 復元トリガーの両方が同じ選択を使う。位置・アート・再生状態だけで再取得しない。アプリIDやトラック情報を他所に送らない。追加権限なし。

#1 LyricsRepositoryから曲のキー（パッケージと全LyricsRequest）と結果を不可分に通知し、Missingや同一歌詞を連続で返すキャッシュにも対応する。Composeのremember(lyrics)だけで出所を推測しない。旧曲の結果が残っている間、古い曲への遅着、A→B→A、再入場やホームとの同時表示でも新曲に他曲の歌詞を付けない。歌詞を見つけられない場合は既存のジャケット／歌詞なしへ進み、設定を維持。照合中は従来どおり歌詞欄を維持。従来表示のPanelScreenで他の曲の歌詞を流用しない。歌詞の優先順・キャッシュ・再試行・各取得元の中止・Apple世代チェック・ライフサイクルを保つ。可能なら変更を絞る。値の一致で通知を落とすStateFlowを前提にキーを含める。

HomeBoardBindingTest の表示中だけの購読数、BoardPanelBindingTest の既存の「取得側と表示中の双方が新曲になっても古い歌詞は禁止」の全検証とその順序を維持すること。内部の入力がキーと結果のペアに変わる場合だけ旧テストの呼び出し・データ準備を相当する明示的な元曲キー付きに適合してよい。既存のアサーションは一切変更禁止、テストしか使わない旧製品経路や不自然な購読を残さない。可能な限り既存テストを編集しない。新規テストで歌詞なしの連続、等価な歌詞の連続、キー未一致時の旧歌詞非表示、複数再生・優先の解除（手前の画面の遅い破棄、歌詞OFFを含む）、位置やアートだけの変更で取得が増えないことを検証。実通信不可。修正前の再現は別の一時テストでも行うためこちらの新規テストは新APIを使用してよい。

他担当と統合するので範囲外のUIや天気・タブの仕様には触れない。必要な少数のファイルだけを変更する。

## Global Constraints / Review Focus

2026-12-13、v4.0.0後のボード再生の不具合を修正する。依頼済みのこの範囲に限定する。KotlinとJetpack Compose、既存の分割比・ドック・ホームと旧パネルの選択規則・72dp操作域・設定形式3・安全復旧を保つ。新しい権限、依存、外部送信先、個人データの記録、常時監視や周期的な照会を増やさない。UIの場合は既存の挙動のみで再デザインなし。アプリ終了、画面非表示、コルーチンのキャンセル、古い通知、別セッションを考慮する。既存テストの削除・改名・期待値変更・緩和・テスト専用の挙動分岐は禁止。可能なら修正前にもそのまま適用できる独立した回帰テストを追加する。司令塔が差分照合・修正前後のテスト・統合を行う。Git更新・実機・公開は行わない。決めたことと未検証を含め日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsRepository.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/AppleMusicRestoreTrigger.kt
create app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsSource.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsRepositoryTest.kt
create app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsSourceTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardLyricsTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
