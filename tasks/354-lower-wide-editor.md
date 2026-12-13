最初に `tasks/RULES.md` を読み、従う。

# Task 354 分割ボードの下段を横長にする編集
β8の共有仕様。従来の2枠（下段も左右）と横長（上段単独）は維持。再生情報なしで上段2枠＋下段横長1つの選択肢を追加。別worktreeの353がconfig.BoardLayout末尾に val lowerWide: Boolean = false, val lowerSingle: BoardWidget = BoardWidget.Empty を追加。wideは従来の上段単独横長。!wideのときのみ、lowerWideなら下段はlowerSingle、そうでなければ従来のlowerLeft/Rightを使用。表示対象が空なら下段非表示。lowerRowはlowerWide時に BoardLayout(wide = true, single = lowerSingle) を返し、それ以外は従来通り。withLowerRowは既存契約（下段左右だけを更新）を維持する。各モードの配置を独立に保持する。354が編集、355が表示を担当。別担当箇所は未反映でよく統合は司令塔。

編集画面と下書きのみ担当。再生情報がない状態で編集を開いたとき(draft.canEditLower)に限り、既存の「2枠」「横長」の間に「下段横長」を追加。GT8Dの506dp幅で1行に収め、選択中は既存の配色で明示。2枠はwide=false,lowerWide=false、下段横長はwide=false,lowerWide=true、横長はwide=true。上段左/右はそのまま、下段横長を選択したら下段を自動選択し、下段左右・入替の代わりに全幅ボタン（board_slot_lower_single）で選択・内容を表示。下段を選択中はlowerSingleだけを変更し、外すでEmpty。クリック時は現在の対象を正しく判定。下段を外しても裏側の左右は残す。上段を編集する際に下段を壊さない。再生情報あり開始時は今までの2択を維持し、2枠に戻す時もlowerWideとlowerSingleを含む下段設定を保持。既存のlayout.withLowerRow(saved.lowerRow)では保存済みの下段が横長のときに左右が消えるので、保存時はsavedの下段4項目を保持すること。旧7・11項目の下書きを読めるようにし、新たな選択・配置を再生成しても保持。下段横長時は説明文も適切に。BoardEditorTestで3種の切替、保存と再読込・再生成、取消、外す、再生ありでの保護を検証。既存テストはいじらない。

## Global Constraints / Review Focus

2026-12-13 β8で再生情報がないときの分割ボードに、上段2枠＋下段横長を追加する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストの内容は変更せず、新しいテストを追加する。検証を緩めない。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
