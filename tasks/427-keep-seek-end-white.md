最初に `tasks/RULES.md` を読み、従う。

# Task 427　β3　シークの未再生部分と右端の点を白に保つ

Task 424が出力接続切れで終了したため引き継ぐ。tasks/424-wire-board-artwork-color.md も読み、未コミットの変更はすべて424の成果として維持。実装済みコードの判断と既存の追加テストの内容も報告する。司令塔が確認したところ、直近の結果XMLで BoardPlaybackColorTest.kt:115 と SeekBarTest.kt:72 が失敗（計16件中2件）。つまみ中央から右側の合成結果が変化してしまう。これを実装で直す。テストの変更は一切しない。
- この環境で使っているMaterial3 1.3.1の実体で末尾の点（stop indicator）の既定描画が経過部分の色を使い、指定位置に TrackStopIndicatorSize.toPx() / 2 の半径の丸を描くことを司令塔が javap 確認済み。SliderDefaults.Track の drawStopIndicator を使い中心位置・サイズは元と同じで白（Palette.PanelAccent）に固定する。SliderDefaults.colors は値を共有して重複を避ける。残りの部分・間隔・サイズ・つまみ、色切替中のドラッグやクリック動作、古い画面の見た目は現状維持。操作色は音楽の再生ボタンと有効な経過部分だけ。毎フレームの再生成など増やさない。他の問題があれば報告。テストとビルドは司令塔が実行する。

## Global Constraints

v4.1.0-beta2相当からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.ui.panel.BoardPlaybackColorTest --tests com.gt8d.launcher.ui.panel.SeekBarTest --tests com.gt8d.launcher.ui.panel.BoardArtworkColorTest`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardMotionTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardLayoutTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
