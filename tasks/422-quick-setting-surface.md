最初に `tasks/RULES.md` を読み、従う。

# Task 422　β3　左右から開くクイック設定と通信表示のタップ範囲

β3-1の表示部品を実装。先に検証を追加し、本体は Dock.kt と新規 BoardQuickSettings.kt だけ。呼出しと遷移・保存の判断は統合Taskで行う。既存 UI を変えず下記APIを用意、使い方を最後に報告。
- Dockに省略可能な入口を追加（未指定では従来通り。既存の末尾ラムダ等を壊さない）。例 onQuickSettings: (() -> Unit)? = null, quickOpen: Boolean = false。指定時だけ dock_status 全域（80×72dp、4Gなしや通信表示なしでも）に単一のクリック、Role.Button、日本語「クイック設定」と開閉状態を付ける。元の通信情報、Wi-FiやBluetoothのアイコン・説明、ドックサイズ、歯車、下の9点（一覧と長押し）の見た目と操作を維持する。新しい目立つ記号や常設ラベルを足さない。
- 画面共通の内部Composableを用意。例 BoardQuickSettings(visible: Boolean, leftDock: Boolean, reduceMotion: Boolean, lyrics: Boolean?, artworkColor: Boolean?, onLyrics: () -> Unit, onArtworkColor: () -> Unit, onReduceMotion: () -> Unit, onSettings: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)。lyricsは表示上の選択状態、nullは項目を出さない。artworkColor!=nullなら音楽（歌詞・曲の色・設定、歌詞を使えない場合は曲の色・設定）、nullなら動画等（動きを減らす・設定）。reduceMotionは実際のユーザー設定、描画はboardMotionReduced()でシステムも考慮。呼出側が表示位置・後ろの入力や読み上げの制御・外側・戻る・画面遷移・保存を担当する。部品は指定の範囲のみに表示、各ボタンのコールバック以外の遷移や保存は行わない。onDismissが部品内で不要なら省略。アニメーション中も背面に通さないための表示継続の扱いは、例えば親側で制御できるようにするか、この部品で閉じている間の領域のポインタを吸収する。
- 数値・形状・ボタンは /mnt/f/yluncher/docs/design/board-motion/src/navigation.css の .quick、Navigation.jsx の Quick を参考に。黒に近い面、丸角、白いアイコンと短い日本語、選択したボタンは白地と濃色。3または2項目を均等な横並びに。幅289〜600dp、標準・文字1.3倍なら1列に収め、1項目の当たり判定は縦横72dp以上。動きを減らすなどは収まるよう改行可。極端に狭い・低い場合は縦配置やスクロール対応で切れない。表示時の外寸目安は左右の枠全幅・高さ88〜96dp。タップと読み上げ（選択の有無や役割）、外側余白と項目間へのタッチが背面を押さないことも検証。ドック側の12dpから入る160ms、閉じる120ms、透明度を連動。左右で順序反転なし、低減時は即時。退場中は二重タップや見えないボタンの再実行・読み上げなし。連打で残像や押せない領域を残さない。既存のアイコンと Compose Material のみ。新しい依存なし。
- 機能・セマンティクス・領域・連打・開閉時の位置・方向・低減と上述の条件を検証する。従来のDockテストは一切変更せず追記のみ。実行は並列数上限を守るため司令塔が行う。

## Global Constraints

v4.1.0開発中（版124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.DockTest' --tests 'com.gt8d.launcher.ui.panel.BoardQuickSettingsTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/Dock.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/DockTest.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickSettings.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickSettingsTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
