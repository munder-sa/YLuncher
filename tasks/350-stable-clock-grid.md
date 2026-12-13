最初に `tasks/RULES.md` を読み、従う。

# Task 350 時計を音楽の位置に固定、待機中の下段と再生切替
別worktreeを統合するため以下で統一。config.BoardLayoutの末尾に val lowerLeft: BoardWidget = BoardWidget.Empty, val lowerRight: BoardWidget = BoardWidget.Empty、クラス内に val lowerRow: BoardLayout（下段だけをleft/rightとした新しい通常2枠）、val hasLowerRow: Boolean（!wide かつ下段に1つ以上設定済み）、fun withLowerRow(row: BoardLayout): BoardLayout（rowのleft/rightのみ下段に反映）、fun needsWeatherFor(idle: Boolean): Boolean（表示される上段または表示される下段が必要なとき）。既存のneedsWeatherは上段のみで従来通り。横長と2枠を切り替えても記憶。左右の入替は同一段内のみ、上下で同じ種類も許容。別担当の変更は単独で未反映でよい。

分割の通常音楽時の実際の時計文字の位置を基準とする。待機・動画でも左16dp、上8dpの内側、同じ高さ72dp、compact=true、同じ利用幅にしてフォント・座標が狭幅でも動かないこと。音楽の編集と拡大ボタン計144dpの領域を考慮。時計と鉛筆の位置を揃え、空いた部分には操作を追加しない。音楽拡大・歌詞やホームは従来どおり。時計行の余白を高さ計算に反映。MusicBoardTestの旧位置と余白だけユーザー承認により新仕様の検証に更新。実際のclock文字の座標、幅が320dpや405dp、動画/待機/通常音楽での一致を検証。ほかの既存検証は保持。

MusicBoardでは分割のstate.now == nullかつlayout.hasLowerRowの時に上段と下段(layout.lowerRow)をBoardGapで縦に並べる。下段は上段と同じ2枠、同じサイズ。通常各段176dp以下（最低116dp）、GT8Dボード幅390dp×高さ約550dpで時計、2段と開くボタンをスクロールなしで表示。上下の余白を均等に。天気単体の湿度・出典等で高さ超過しないよう2段では必要に応じcompactな表示、文字拡大時は従来の縦スクロール可。1段のサイズと横長は維持。下段空欄は既存＋追加、別担当349が定義する LocalEditLowerSlot.current（型 (Boolean) -> Unit）を下段のonAddへ。2段時の下段にはboard_lower_rowのtestTag。再生情報が来ると通常音楽・動画は上段だけを従来通り残し、下段が下に押し出されて消え、情報が無くなれば自動復帰。一時停止でもnowがあれば再生情報あり。保存設定は書き換えない。可能なら下段が下に退く短いスライド遷移を付ける（時計と再生操作を重複・遮蔽せず、残像や誤タップが出る場合は配置切替優先）。上段だけ、横長、ホームでは不要な下段表示なし。BoardPanelBindingの天気購読はlayout.needsWeatherFor(now == null)で判定。テストは上記と下段のみ天気、切替復元・空欄タップ・動画と一時停止・行高/余白を追加。LocalEditLowerSlotをテスト時に提供してよい。

## Global Constraints / Review Focus

2026-12-13 β7で分割ボードの時計を音楽と同位置に揃え、再生情報なしのとき2枠×2段を可能にする。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「待機・動画の時計行が上端に一致する位置・それに伴う余白」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
