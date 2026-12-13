最初に `tasks/RULES.md` を読み、従う。

# Task 346 分割ボードの待機・動画のカードを小型化

ユーザー画像では右パネルの待機時カードが横長でも2枠でも高さ389dpで縦長、日付数字も大きすぎる。音楽とホームは変更しない。分割待機と動画は時計・編集行を先頭72dp、下端に従来のアプリを開く行または動画操作、その間にカードを上下中央寄せで配置。残りの高さに追従してカードが伸びないように。下端行なし時も時計の下の残り空間に中央配置。縦スクロールと文字拡大時の必要高は維持。通常はカード高さ176dp上限、狭い高さは116dp下限、単独Weatherを含む待機は湿度等のため216dpまで許容、横長Calendarのみは月表示を失わないよう文字倍率を考慮して高さ216dp程度確保。2枠Calendarの月・曜日は20sp、日付は52sp程度までに抑える。カード帯上下は従来どおり最小8dp。既存テスト idleAndVideoKeepOneTouchRowAboveWidgets で旧仕様の下まで伸ばす検証だけ、新しい正確な高さ・中央位置・余白・配置の検証に更新。加えてユーザー画像の2枠CalendarとForecast、横長Forecast、下端行ありを検証。必要なら狭い高さも検証。gradle.propertiesの共通版を112 / 4.0.0-beta6へ。別担当がForecast内の変更を行う。

## Global Constraints / Review Focus

2026-12-13 β6で今日の天気1個と時間別降雨だけの小型ウィジェットに変更する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「5つの天気アイコンと時間別の気温・天気取得」「カードを下端まで伸ばす」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCalendar.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
