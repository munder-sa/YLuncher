最初に `tasks/RULES.md` を読み、従う。

# Task 329 月と曜日の段落幅を確保

Task326を統合して実行した :app:testDebugUnitTest の BoardWidgetsTest.longConditionAndLargeFontFitNarrowTilesWithoutOverlap が142行「2月」の hasVisualOverflow で失敗した。β1のBoardWidgets.ktは月と曜日のTextに Modifier.fillMaxWidth() があり、今回 BoardCalendar.kt に分離時その指定がなくなった。既存のテストと実装を読み、月と曜日ラベルの両方へ Modifier.fillMaxWidth() を戻して段落に十分な幅を与える最小限の修正を行う。他の仕様を変えない。テストは司令塔が行うので、差分の確認のみ。

## Global Constraints / Review Focus

2026-12-13 ユーザー承認で、旧タイマー案を撤回し3種類＋2枠／横長を採用。以下の範囲のみ実装する。設定形式3と旧設定往復、ホーム・旧表示・中継・分割・再生操作とシークの照合・歌詞・安全復旧を維持。常時監視、権限、別送信先、依存、毎秒保存を増やさない。秘密情報・位置を出力しない。既存テストや検証を緩めない。UI は Kotlin / Jetpack Compose で選定済み仕様に沿い Product Design の案内に従う。新規操作は72dp以上、左右ドックでも文字の向きと配置を維持。GT8D 約405dp幅、最小116dp高の枠、大きな文字と欠損を考慮。実機・Git更新・公開・他の担当箇所の変更は禁止。司令塔が統合とテスト実行を行う。報告は決めたことと未検証を含め日本語で。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCalendar.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
