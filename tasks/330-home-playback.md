最初に `tasks/RULES.md` を読み、従う。

# Task 330 ホームの選択済みセッションを新ボードから安全に操作

MediaWatcher に internal fun homeBoardPlayback(scope: CoroutineScope): BoardPlayback を追加。Task332から利用する。BoardPlayback の既存の分割経路は変えず、ホーム専用モードを追加する。キャッシュが既存 pickSession により選択しているセッションの候補だけを正確な登録・snapshot 同一性で取り出す。パッケージだけで照合しない。分割の panelPartner には依存しない。ホームに戻ったとき、既に一時停止中でも有効ならその選択済み候補を復元。音楽/動画（Apple Music PV含む）は既存のkindを使い、既存サポート操作と送信先・キーの検証を維持。別セッションに変わった場合は過去の操作を新しい対象に送らない。停止、エラー、権限喪失や対象消失は安全に待機へ。既存の広告・欠落・バッファ時の保留/失効規則と500ms上限を共用、保留中は操作不可。古い別項目を復活させない。新しいシステム監視やIPCは増やさず既存キャッシュ経由。コルーチン終了で解除。旧来の選択自体、既存パネル、PiP、歌詞は維持。BoardPlaybackTestにホーム復元、一時停止、複数・同一pkg競合、音楽→動画、コマンド無効化・購読終了を検証するケースを追加。必要最小限の変更で実装。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、新しいパネルが有効なときホーム右側にもボードを採用。旧計画の分割限定をこの範囲で更新。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム左側・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D ホーム360〜600dp幅、分割約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/MediaWatcher.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
