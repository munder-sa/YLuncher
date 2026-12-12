最初に `tasks/RULES.md` を読み、従う。

# Task 332 ホーム大パネルへの接続と配置共有

ホーム右のHomeMiniPlayer領域に新ボードと編集を接続する。別worktreeでTask330が MediaWatcher.homeBoardPlayback(scope: CoroutineScope): BoardPlayback を追加（splitのpartner不要）、331が MusicBoard の末尾に homeAppInfo: ((String) -> AppInfo)? = null を追加する。非nullがホームモード。こちらではそれらを使い、定義しない。統合前のビルドは不要。
既存の「新しいパネル」(boardEnabled) がオンで横広ホームなら新表示、オフならHomeMiniPlayer。分割用新パネルの判定と狭いホームは維持。既存 BoardPanelBindingTest.onlySplitPanelWithSwitchEnabledUsesBoard の期待するホームの home_player タグ（右側プレーヤー領域）を維持してタブなし、画面を離れたら購読解除。HomeWideContentの左側ヘッダー、セット、アプリ列、右端ドックの位置や数・機能、権限案内・設定などを変えない。幅は既存のhomePlayerWidthDpを維持。ドック・タブの二重表示なし。オン時の右は既存のBoundMusicBoardとBoardEditorを活用し、鉛筆と空き追加で右領域だけ編集へ。下書きはセットごと再生成復元し、完了時だけAppGraph.config.updateで最新のboardLayoutのみを更新し分割と共有、取消と戻るは破棄、boardTab や panelView を変えない。右の再生切替で編集を閉じない。オフ時に配置は残す。

ホーム用の再生監視はVisibleUiEffect中だけ。分割相手の情報はホームには持ち込まない。既存のシーク・操作先キー・歌詞の紐付け・曲変化時の保留の処理を再利用。ホーム新ボード時は位置・メディア・歌詞の二重収集を避け、天気は左の既存値を共有し右側でwhileVisibleを増やさない。通常再生時の再生位置更新で左全体を再描画しない。アプリ一覧や非表示時の購読を片付ける。ListsScreen の「新しいパネル」補足文にホーム右側も含むことを明記。gradle.properties は 4.0.0-beta3（版109）。新規テストで実PanelScreenでオン/オフ・分割とホーム・狭幅、右のみ編集、共有保存（ほかの項目やタブ保持）、復帰/取消、監視数・解除を検証。既存テストはそのまま。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、新しいパネルが有効なときホーム右側にもボードを採用。旧計画の分割限定をこの範囲で更新。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム左側・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D ホーム360〜600dp幅、分割約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write gradle.properties
create app/src/test/java/com/gt8d/launcher/ui/panel/HomeBoardBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
