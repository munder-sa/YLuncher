最初に `tasks/RULES.md` を読み、従う。

# Task 399　同名曲の歌手欠落と同じセッション再登録が重なるケース

Task 397 のレビューで、実通知だけで比較元の歌手を保つ条件に !fromSnapshot が付き、歌手が空欄のまま同じ登録元を読み直すと判別できなくなる。指摘2(b)(c)の組合せ。以下の小さな仕上げに限定する。

1. MediaWatcherTest の Harness / Controller / cache.replaceControllers / boardCandidates と supported() 等を使って、同じトークンの比較情報を読み直す場合のテストを1件追加。IDなし同名で既知の歌手A → キュー2 → 歌手が空欄 → 同じセッションをキュー2、同タイトルで歌手空欄のまま再登録 → 既知の歌手B（Aと異なる）。キュー変更後からB到着までシーク・お気に入り拒否。再登録の空欄は画面の曲に補完しない。B到着で双方が復帰すること。既存テストとヘルパーは変更しない。Task 397 の状態にテストだけ載せて司令塔が確認する。定型的な長い準備コードを重ねない。
2. MusicTransition 内で同一セッションとして引き継いだ比較用歌手を同名IDなしでの歌手欠落時に読み直しでも維持する。IDありや別セッション・広告・新しいタイトル・タイトル欠落時の扱いを保ち、実通知のみでの PREVIOUS 頭出しの判定は変えない。最小限の差分。

## Global Constraints / Review Focus

2026-12-13、ユーザー承認の v4.0.1-beta2 用。作業元は β1 (ab81dfa)。許可範囲の変更だけ。設定形式3、分割やタスクの実行、従来のプレイヤー選択、UIと72dpの操作域、復旧機能、版、権限、依存、通信・ログの範囲を維持。広告・動画およびホームと分割で歌詞の取得先が食い違う既存仕様は今回扱わない。常駐、監視、タイマー、不要なIPCやディスク書込みを増やさない。セッション・所有権・キャンセル・古い入力やコールバックを検証。アプリへのテスト専用コード不可。既存テスト削除・無効化・改名・期待の緩和は禁止。回帰テストは既存テストを変えず追加し、できる限りβ1にも適用可能にする。設計変更でなく既存動作の修正。ビルド・テストは司令塔が新旧で実行。実装担当はGit更新、端末操作、送信や公開を行わない。決めたこと・不確実性・未検証を含め日本語で報告。

司令塔が検証に用いるコマンド（実装担当は実行しない）
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.BoardPlaybackTest' --tests 'com.gt8d.launcher.media.MediaWatcherTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/test/java/com/gt8d/launcher/media/MediaWatcherTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
