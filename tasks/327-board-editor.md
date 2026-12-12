最初に `tasks/RULES.md` を読み、従う。

# Task 327 編集・配置保存とボード接続

別worktreeのTask325が config に enum class BoardWidget { Weather, Calendar, Rain, Empty }、data class BoardLayout(val wide: Boolean = false, val left: BoardWidget = BoardWidget.Weather, val right: BoardWidget = BoardWidget.Calendar, val single: BoardWidget = BoardWidget.Weather)、そのメンバー fun swapped(): BoardLayout と fun place(rightSlot: Boolean, widget: BoardWidget): BoardLayout（wide時はsingleのみ。通常は対向と同じ非Emptyを選ぶと左右交換）、val needsWeather: Boolean、LauncherConfig.boardLayout: BoardLayout を追加する。Task326 が BoardWidgets(date, weather, idle, height, layout: BoardLayout = BoardLayout(), onAdd: (rightSlot: Boolean) -> Unit = {}, time: java.time.LocalDateTime = date.atStartOfDay()) に拡張する。他担当が用意する型・関数をこちらで定義しない。統合前はビルド不要。

PanelScreen の分割専用新ボードに config.boardLayout と AppGraph.config.update { it.copy(boardLayout = value) } の保存を接続。BoundMusicBoard は needsWeather の時だけ既存 weather を購読し二重取得なし。MusicBoard の2箇所のBoardWidgetsに保存済みlayoutとtimeと空きのonAddを渡す。音楽通常時の時計と拡大の間、動画と待機で大時計の右に「ウィジェットを編集」鉛筆。拡大時は隠す。既存コンストラクタ・テストに互換なデフォルト引数を使う。既存の表示タグや操作・レイアウト・再生保留やシーク判定を維持。

編集画面はパネル領域内の専用画面で一時的に背面タブ・ドック・ボードを覆い誤タッチを防ぐ。再生内容が変わっても編集を維持。黒背景、角丸16、間隔8、選択枠と完了は #FF846B、選択を文字でも示す。タイトル「ウィジェット編集」、2枠／横長の切替、2枠は左・⇄・右の選択、横長は1枠。候補を2列で天気／カレンダー／降雨予報／外す。下部に取消・完了。空きの＋追加は該当枠を選択して開く。通常は左から。ドラッグなし。2枠と横長は各配置を独立に記憶し切替で消さない。反対側にあるものを選ぶと交換。未保存の下書きと選択を画面再生成でも復元するが別セットに持ち越さない。戻る・取消は破棄。完了時のみ、同値0回・変更1回、連打と保存中キャンセル防止。例外時は下書きを保ちメッセージと再試行・取消、キャンセル例外は伝播。初期値を自動で保存しない。既存 BoardPanelContent のAPIを壊さない。Composeテストで入口、2枠と横長の編集・切替、空き、交換、戻る・取消、変更と同値、保存エラーと再試行、連打、編集中の再生変化を検証する。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、旧タイマー案を撤回し3種類＋2枠／横長を採用。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D 約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
