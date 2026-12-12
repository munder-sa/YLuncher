最初に `tasks/RULES.md` を読み、従う。

# Task 311 表示用の分割比と歌詞の時刻、計算テストを整理

計画 docs/superpowers/plans/2026-12-12-refactoring-candidates.md を参照。

## Global Constraints / Review Focus

A2・A3・A4 のみ。BootScreen/CurtainContent に同じ parseRatioWeights があるため、SplitRatio に共通の表示用計算を設け全5種を表で検証。vendorValue は維持。LrcParser はタイムスタンプの変換だけ共通化し、行と単語の不正時処理の違い、桁あふれ、順序と位置を保ち、足りない境界テストを追加。LyricWindowTest の計算14件は通常の JUnit、実描画の1件だけ Robolectric と Compose ルールを使う別クラスにする。既存のテスト関数名、アサーションを一切失わず、計15件を照合。通常 JUnit で動かないものがあれば元の環境に残し理由を報告。

指示した範囲で既存の見た目・操作、分割・リンク・保存の仕様を維持する。テスト名・期待値・検証強度を維持する。依存追加、Git 更新、実機操作、外部送信はしない。対象テストの実行結果と決めたことを日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/ui/home/BootScreen.kt
write app/src/main/java/com/gt8d/launcher/curtain/CurtainContent.kt
write app/src/main/java/com/gt8d/launcher/media/lyrics/LrcParser.kt
write app/src/test/java/com/gt8d/launcher/media/lyrics/LrcParserTest.kt
create app/src/test/java/com/gt8d/launcher/config/SplitRatioWeightsTest.kt
write app/src/test/java/com/gt8d/launcher/ui/home/LyricWindowTest.kt
create app/src/test/java/com/gt8d/launcher/ui/home/LyricWindowComposeTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.config.SplitRatioWeightsTest' --tests 'com.gt8d.launcher.ui.home.BootScreenTest' --tests 'com.gt8d.launcher.curtain.CurtainContentTest' --tests 'com.gt8d.launcher.media.lyrics.LrcParserTest' --tests 'com.gt8d.launcher.ui.home.LyricWindow*'
