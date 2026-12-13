最初に `tasks/RULES.md` を読み、従う。

# Task 356 β8 統合検証専用

Task 353〜355の下段横長の保存・編集・表示を照合。司令塔が設定と分割パネルのテスト・両APK・実機で確認する。旧版の保存内容、待機・再生切替、時計、上段2枠と単独横長の独立、表示されていない下段の購読、スライドを検証する。

## Global Constraints / Review Focus

2026-12-13 β8で再生情報がないときの分割ボードに、上段2枠＋下段横長を追加する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストの内容は変更せず、新しいテストを追加する。検証を緩めない。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
write app/src/test/java/com/gt8d/launcher/config/LowerBoardLayoutTest.kt
write gradle.properties
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
