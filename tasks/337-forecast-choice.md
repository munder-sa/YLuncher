最初に `tasks/RULES.md` を読み、従う。

# Task 337 統合予報を1枠に置ける編集設定と版

天気と降雨予報をまとめて1枠で表示する「天気＋降雨」を既存の単体と共存させる。BoardWidget.Forecast を追加。既存の並びを活かし「外す」を最後の行にして、既存の天気・カレンダー・降雨予報のボタン位置に配慮。BoardEditor内で選択可能にし、保存と下書き・入れ替え・左右や横長で既存と同じように機能させる。時系列の描画は並行のTask336がBoardWidgets分岐とboard_forecastタグを実装するため触れない。needsWeatherは表示中の配置に限り真。設定形式3、既存の既定値・保管中の配置・デコードは維持。編集の取消・完了は常に押せるままに。共通のgradle.propertiesで4.0.0-beta5（111）に変更。
新規テストのみで配置保存と再読込、横長と左右、非表示時の購読要否、編集の選択・取消・完了や入替を確認。既存のBoardEditorTestには追加のみ可。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストと期待値の変更や検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write gradle.properties
create app/src/test/java/com/gt8d/launcher/config/ForecastLayoutTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardEditorTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
