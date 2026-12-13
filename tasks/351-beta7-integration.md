最初に `tasks/RULES.md` を読み、従う。

# Task 351 β7 統合検証専用

Task 348〜350の保存と復旧、編集、再生状態による下段表示切替、時計位置の実装と検証を照合。司令塔が設定・パネル関連テストと両APK、検証用の実機で確認する。旧版の設定・非表示の天気購読・下書き・左右ドック・余白・再生操作・ホームと旧パネルの独立に注意。

## Global Constraints / Review Focus

2026-12-13 β7で分割ボードの時計を音楽と同位置に揃え、再生情報なしのとき2枠×2段を可能にする。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「待機・動画の時計行が上端に一致する位置・それに伴う余白」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・ホーム、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
create app/src/test/java/com/gt8d/launcher/config/LowerBoardLayoutTest.kt
write gradle.properties
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
