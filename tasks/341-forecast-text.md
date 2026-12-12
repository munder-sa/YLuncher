最初に `tasks/RULES.md` を読み、従う。

# Task 341 統合予報ラベルの段落幅を修正

Task336のテスト6件すべてで BoardCombinedForecastTest.kt:100 の hasVisualOverflow が true になる。5件は「今」、狭い幅1件は「1時間以上雨」。XMLは app/build/test-results/testDebugUnitTest/TEST-com.gt8d.launcher.ui.panel.BoardCombinedForecastTest.xml。過去のTask329と同様に、文字どおりの自然幅やsoftWrap=falseのTextは段落の端が不足しうる。時刻、要約、単位、目盛、出典を含めForecastTextで描く1行に十分な幅の段落を確保し、事前計測と表示が一致するよう最小限の修正を行う。必要に応じてsoftWrapの既定とmaxLines=1、fillMaxWidth・中央寄せ、重み、単位や出典2つの共存を考慮する。上下段と文字省略条件を維持。テストの条件や許容値の変更不可。テストは司令塔が実行する。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストと期待値の変更や検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCombinedForecast.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
