最初に `tasks/RULES.md` を読み、従う。

# Task 335 時間別の天気アイコン

OpenMeteoClientのコンストラクタに includeHourlyIcons: Boolean = false を追加し、AppGraphの既存インスタンスでtrueにする。温度のみの既存クライアント契約も維持。trueなら1回の現在天気取得でhourly=temperature_2m,weather_code,is_dayを要求（14時間、timezone=auto等は維持）。[公式](https://open-meteo.com/en/docs)でこれらの時間別項目は確認済み。HourlyTemperatureの末尾に val icon: WeatherIcon? = null を追加。各時間で既存weatherIconForを再利用し、0〜2はis_dayが0/1の時のみ判定。欠損、不正型、短い配列、時刻ずれで後続の値を詰めたり誤表示したりしない。時刻が有効なら気温と天気の欠損は相互に独立させ、既存の気温のみの不正配列・既存再試行契約も保つ。現在値のエラーと予報を分離し、欠損を晴れにしない。リポジトリとUIは変更しない。新規テストで要求項目と回数、昼夜・日跨ぎ・不正値・欠測と独立性を検証。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。既存テストと期待値の変更や検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt
write app/src/main/java/com/gt8d/launcher/weather/WeatherModels.kt
write app/src/main/java/com/gt8d/launcher/AppGraph.kt
create app/src/test/java/com/gt8d/launcher/weather/HourlyIconsTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
