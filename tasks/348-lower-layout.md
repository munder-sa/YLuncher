最初に `tasks/RULES.md` を読み、従う。

# Task 348 下段の設定と復旧
別worktreeを統合するため以下で統一。config.BoardLayoutの末尾に val lowerLeft: BoardWidget = BoardWidget.Empty, val lowerRight: BoardWidget = BoardWidget.Empty、クラス内に val lowerRow: BoardLayout（下段だけをleft/rightとした新しい通常2枠）、val hasLowerRow: Boolean（!wide かつ下段に1つ以上設定済み）、fun withLowerRow(row: BoardLayout): BoardLayout（rowのleft/rightのみ下段に反映）、fun needsWeatherFor(idle: Boolean): Boolean（表示される上段または表示される下段が必要なとき）。既存のneedsWeatherは上段のみで従来通り。横長と2枠を切り替えても記憶。左右の入替は同一段内のみ、上下で同じ種類も許容。別担当の変更は単独で未反映でよい。

担当はモデル、Codec、設定テストと共通版。設定形式3を維持、下段各項目は既定値ならEncodeDefault.NEVERで出力しない。既存JSONは無変更で読め、異常値・欠損は枠ごとにEmptyへ、同じ段内で有効な重複は左優先。保存形式・再読込・上段/下段/横長の独立・破損時の復元・選択と交換・非表示の下段で天気取得を増やさないことを新規テスト。共通版は113 / 4.0.0-beta7。

## Global Constraints / Review Focus

2026-12-13 β7で分割ボードの時計を音楽と同位置に揃え、再生情報なしのとき2枠×2段を可能にする。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「待機・動画の時計行が上端に一致する位置・それに伴う余白」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
create app/src/test/java/com/gt8d/launcher/config/LowerBoardLayoutTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
