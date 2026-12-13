最初に `tasks/RULES.md` を読み、従う。

# Task 392　歌詞の受け渡しを取得先のキーだけにする

LyricsSource の preferred と selected を LyricsKey? の流れにし、優先対象のNowPlaying全体の保持やコピーと、受け取り側でキーに戻す重複を省く。選択の優先順位、通常の再生操作先、歌詞の取得条件や形式、通信抑制、設定オフ時、購読数・解放・所有者判定・古い結果を表示しない動作は維持。位置やアートだけの更新が再取得を引き起こさないこと。キーは取得先アプリと曲IDや検索条件を含む既存の LyricsKey を用い、別のデータ・キー・購読を増やさない。AppGraph、LyricsRepository、AppleMusicRestoreTrigger、分割とホームのキー照合まで Flow<LyricsKey?> を自然に渡す。AppGraph の利用面を維持し、可視性の変更は最小限。不要なNowPlaying変換の互換ラッパーやテストにだけ残すAPIは避ける。広告等の通常再生の参照・ホームと分割の優先順位は別件、変更禁止。BoardPanelBindingの再生メモリ、タブ、他の動作は触らない。

ユーザーは tasks/RULES.md 第4項に関し、既存テストで曲情報全体と比較する部分だけキーの一致に改めることを明示承認済み。該当箇所は従来の完全な曲情報から得た期待キー（パッケージ・曲ID・検索条件を全て含む）と比較し、既存テスト引数は型変更への追従でキーに写像してよい。曲を手で伏せる、寿命・購読数・切替・取得回数等の検証を省く、型以外の期待を変更することは禁止。キーがタイトル以外の変化にも正しく追従することを必要なら追加テスト。テストは実通信なし。

## Global Constraints / Review Focus

2026-12-13、ユーザー承認の v4.0.1-beta2 用。作業元は β1 (ab81dfa)。許可範囲の変更だけ。設定形式3、分割やタスクの実行、従来のプレイヤー選択、UIと72dpの操作域、復旧機能、版、権限、依存、通信・ログの範囲を維持。広告・動画およびホームと分割で歌詞の取得先が食い違う既存仕様は今回扱わない。常駐、監視、タイマー、不要なIPCやディスク書込みを増やさない。セッション・所有権・キャンセル・古い入力やコールバックを検証。アプリへのテスト専用コード不可。既存テスト削除・無効化・改名・期待の緩和は禁止。回帰テストは既存テストを変えず追加し、できる限りβ1にも適用可能にする。設計変更でなく既存動作の修正。ビルド・テストは司令塔が新旧で実行。実装担当はGit更新、端末操作、送信や公開を行わない。決めたこと・不確実性・未検証を含め日本語で報告。

司令塔が検証に用いるコマンド（実装担当は実行しない）
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.lyrics.LyricsSourceTest' --tests 'com.gt8d.launcher.media.lyrics.AppleMusicRestoreTriggerTest' --tests 'com.gt8d.launcher.media.lyrics.LyricsRepositoryTest' --tests 'com.gt8d.launcher.media.lyrics.AppleLyricsRepositoryTest' --tests 'com.gt8d.launcher.ui.panel.BoardLyricsTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsSource.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsRepository.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/AppleMusicRestoreTrigger.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsSourceTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LyricsRepositoryTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/AppleMusicRestoreTriggerTest.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/AppleLyricsRepositoryTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardLyricsTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
