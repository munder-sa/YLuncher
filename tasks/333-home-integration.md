最初に `tasks/RULES.md` を読み、従う。

# Task 333 ホーム右の新ボードの統合検証

Task330〜332の統合範囲を照合するための検証用指示書。司令塔がこのallowを用いて codex-verify tasks/333-home-integration.md と本体・中継のリリースビルド、導入、ホームと分割の実機確認を担当。追加の実装は別指示書で委譲する。

横広ホームと分割側で配置を共有し、オン・オフ、編集と復帰、音楽・動画・待機、ホームでの一時停止復元、拡大と歌詞、再生アプリ起動、押下時の操作先検証、タブやドックの重複なし、天気と位置購読を二重にしないことを確認。既存テストは全て維持。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、新しいパネルが有効なときホーム右側にもボードを採用。旧計画の分割限定をこの範囲で更新。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム左側・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D ホーム360〜600dp幅、分割約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/MediaWatcher.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
write app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
write app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardLayoutTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write gradle.properties
create app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
