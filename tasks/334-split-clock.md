最初に `tasks/RULES.md` を読み、従う。

# Task 334 分割パネルの大きな時刻を以前のサイズに戻す

2026-12-13。ユーザーが分割中の時刻を旧表示と同じサイズに戻すよう指示。GT8Dの6対4右の待機で再現。5対5を含む分割ボードの待機・動画が対象。

BoardClock の非compactだけを旧PanelContentと同じFitClockの既定上限（44sp）で開始させ、広くてもそれ以上に拡大しない。狭い領域・大文字でも枠に収まるよう従来の下限16spの縮小は残す。音楽のcompactの40sp上限と位置、ホーム、旧表示は変更しない。MusicBoardの待機・動画は時計の行に可用高4割を確保するのをやめ、編集ボタンと同じDims.MinTouch（72dp）を基本にして残りをウィジェットに回す。ホームの見出しはそのまま。左右配置、時計の中央揃え、分送り、操作と設定は維持。gradle.properties の共通版を4.0.0-beta4（110）に変更。

BoardWidgetsTestで実測テキストのサイズ・1行・はみ出し無しを確認（通常44sp、compact40sp、狭い幅や文字倍率大でも収まる）。MusicBoardTestで待機と動画の時計と編集領域の高さ、ウィジェットとの位置関係を確認。既存のテスト・期待値は変更せず追加のみ。変更は最小限に。

## Global Constraints / Review Focus

Kotlin / Jetpack Compose。UIはProduct Designプラグインの案内に従い、指定済みの寸法を実装する。新しい依存、設定・権限、監視、毎秒更新、機能追加なし。分割の起動制御・ホーム・歌詞・再生操作・編集動作は維持する。既存の検査は緩めない。秘密情報、位置、実機操作、Git更新、公開は禁止。司令塔が統合、ビルド、テスト、実機確認を担当する。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardWidgetsTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
