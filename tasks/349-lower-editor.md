最初に `tasks/RULES.md` を読み、従う。

# Task 349 待機時に上下左右を選べる編集画面
別worktreeを統合するため以下で統一。config.BoardLayoutの末尾に val lowerLeft: BoardWidget = BoardWidget.Empty, val lowerRight: BoardWidget = BoardWidget.Empty、クラス内に val lowerRow: BoardLayout（下段だけをleft/rightとした新しい通常2枠）、val hasLowerRow: Boolean（!wide かつ下段に1つ以上設定済み）、fun withLowerRow(row: BoardLayout): BoardLayout（rowのleft/rightのみ下段に反映）、fun needsWeatherFor(idle: Boolean): Boolean（表示される上段または表示される下段が必要なとき）。既存のneedsWeatherは上段のみで従来通り。横長と2枠を切り替えても記憶。左右の入替は同一段内のみ、上下で同じ種類も許容。別担当の変更は単独で未反映でよい。

担当は編集UIと下書き・分割の接続。下段の描画は350。編集開始時に再生情報なしなら「2枠」選択時に既存の左右選択行の直下にもう1行（下段左、下段右＋下段の入替）を表示し、上段と区別し四隅を直接選択できるようにする。下段は空2個でも編集可。選択中を明示、下段は待機時のみと短く案内。上段も従来のタグで維持。「2枠」「横長」の文言・従来操作は維持。横長では下段の選択行なし。GT8D 506×641dpで選択肢と完了を押しやすく。必要ならスロット説明を短くする。狭いときスクロール・完了取消は常時表示。下段左右はboard_slot_lower_left / board_slot_lower_rightでタグ付け。横長へ移動後の誤編集防止、同一段内の入替、外す、1回保存、保存失敗、再生成、下書き破棄時、セット切り替えを考慮。再生情報ありで開始した編集では従来どおり上段のみ編集でき、下段は消去しない。編集中の再生変化で下書きや選択は失わず、完了後の表示で反映する。

接続仕様：EditableBoardPanel に既存呼び出しを壊さないよう末尾boardラムダの前に省略可能な canEditLower: () -> Boolean = { state.now == null } を追加。PanelScreenの本番呼出側はstate.nowに再生情報が来ないので、canEditLower = { playback?.value?.let { it.now == null } == true } を渡し、クリックの瞬間だけ評価して下書きに記憶。既存上段onEditは変えない。下段空欄の直行用にBoardPanelContent.ktで internal val LocalEditLowerSlot = staticCompositionLocalOf<(Boolean) -> Unit> { {} } を定義し、EditableBoardの表示中に提供。350がMusicBoardからLocalEditLowerSlot.currentを取得し、下段の＋で右ならtrue、左ならfalseを渡す。下段直行も待機かつ2枠のときのみ。旧7項目の下書き復元に配慮。BoardEditorTest に待機時の4枠、再生成、選択・交換・横長・復帰・取消・保存、再生あり開始時の下段保護、保存結果を検証するテストを追加。既存テストは変更不可。

## Global Constraints / Review Focus

2026-12-13 β7で分割ボードの時計を音楽と同位置に揃え、再生情報なしのとき2枠×2段を可能にする。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「待機・動画の時計行が上端に一致する位置・それに伴う余白」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
