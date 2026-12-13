最初に `tasks/RULES.md` を読み、従う。

# Task 353 下段横長の設定と復旧
β8の共有仕様。従来の2枠（下段も左右）と横長（上段単独）は維持。再生情報なしで上段2枠＋下段横長1つの選択肢を追加。別worktreeの353がconfig.BoardLayout末尾に val lowerWide: Boolean = false, val lowerSingle: BoardWidget = BoardWidget.Empty を追加。wideは従来の上段単独横長。!wideのときのみ、lowerWideなら下段はlowerSingle、そうでなければ従来のlowerLeft/Rightを使用。表示対象が空なら下段非表示。lowerRowはlowerWide時に BoardLayout(wide = true, single = lowerSingle) を返し、それ以外は従来通り。withLowerRowは既存契約（下段左右だけを更新）を維持する。各モードの配置を独立に保持する。354が編集、355が表示を担当。別担当箇所は未反映でよく統合は司令塔。

モデルと設定コーデックのみ担当。設定形式3、既存のJSONを維持し、両追加項目は既定ならEncodeDefault.NEVERで出力しない。破損・欠損・誤った型はそのフィールドだけ既定へ、安全に復旧。hasLowerRowとneedsWeatherForは実際に表示する下段だけを評価。upperのみ横長、再生時、下段空、不使用の裏側の設定で余計な購読を増やさない。既存のLowerBoardLayoutTest.ktに、保存再読込・非表示の配置記憶・破損・交換独立・表示に応じた天気取得をテスト追加。共通版は114 / 4.0.0-beta8。

## Global Constraints / Review Focus

2026-12-13 β8で再生情報がないときの分割ボードに、上段2枠＋下段横長を追加する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストの内容は変更せず、新しいテストを追加する。検証を緩めない。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
write app/src/test/java/com/gt8d/launcher/config/LowerBoardLayoutTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
