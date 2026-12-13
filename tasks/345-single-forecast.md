最初に `tasks/RULES.md` を読み、従う。

# Task 345 天気＋降雨の上段を今日の天気1個にする

添付で指摘された幅390dp×高さ389dpの待機ボードは別担当が高さ176dpに抑える。横長と2枠とも、統合Forecast上段は今日の天気アイコン1個を中央に。現在・時別のアイコン列と時刻ラベル、気温表示は不要。区切り線の下は従来通り1時間先まで10分刻み6本の降雨情報だけ、雨なし・不明は別表示。文字と数値は入るときだけ。出典、読み上げと異常値検査を維持。上段アイコンは通常48〜56dp程度、コンパクト時は収まるように調整。別担当344が weather パッケージで HourlyTemperature を data class DailyWeather(val date: LocalDate, val icon: WeatherIcon?) に、CurrentWeather の hourly を val daily: List<DailyWeather> = emptyList() に置換する。単独コンパイルは不要。今日の日付に一致する日別のみ採用し、欠損なら現在の天気にフォールバック（読み上げで今日と現在を区別、両方なければ不明）。公開状態は増やさない。単独Weatherは現在の気温・湿度・天気等そのまま、横長の時別気温だけ撤去し中央揃え。不要な BoardHourly 等も除去。

BoardCombinedForecastTest と BoardTilesTest は承認範囲のみ新仕様に移行。年越し、日付の完全一致、不明・現在値代替、アイコン数がちょうど1個、時刻列がないこと、広狭・低い枠・拡大文字での位置やはみ出し、雨・乾燥・出典の既存検証を保持強化。テスト個数を減らさない。

## Global Constraints / Review Focus

2026-12-13 β6で今日の天気1個と時間別降雨だけの小型ウィジェットに変更する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「5つの天気アイコンと時間別の気温・天気取得」「カードを下端まで伸ばす」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardForecast.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCombinedForecast.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardCombinedForecastTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardTilesTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
