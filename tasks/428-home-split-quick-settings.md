最初に `tasks/RULES.md` を読み、従う。

# Task 428　β3　ホーム右枠・分割本文へのクイック設定の接続

Task 422・425の表示部品と426の操作の判定を使い、計画β3-1を完成させる。まず Compose の新規検証を追加し、次に本体。アプリと設定画面・Androidの起動方法は変更しない。既存タブやプレイヤーを作り直さず最小限の共通部分で組み込む。範囲を絞るためテストは司令塔が実行。
- 新パネル有効の横広ホーム（homeWide && boardEnabled）のみ右側の再生枠内、分割（fromPanelActivity && inSplit && boardEnabled）のみ BoardPanelContent の本文枠内（権限バナー・タブ・左右のドックに重ねない）。いずれも通信表示全体を既存の Dock の入口 onQuickSettings/quickOpen に接続する。旧パネルと狭いホームでは入口も追加レイアウトもなし。ボードの音楽・待機・動画、アプリ、セットをカバー。左右にかかわらず項目は左から同じ順。AppGraphやActivityへ必要以上に依存させず、実際の HomeWideContent と BoardPanelContent を従来のテストの呼出し方でも使用可能にする。入口を加えることで既存の位置や余白を動かさない。
- 必ず各画面の既存の rememberBoardBinding の返すStateを共有。ホームではボードの表示に使うものを親に上げてよい。再生・MediaWatcher・歌詞・天気・アートの購読や保存を増やさず、メニューを開閉してもプレイヤー・タブ本文・時計を作り直さない。再生位置の流れを親の再構成に流さない。AppGraph.boot.phase のCountdown / Opening、runner.opening中、編集時・旧パネルでは開けない（canOpenBoardQuickActions）。途中で状態が変わったら閉じる。メニューが無効なときに追加の常時監視をしない。ホームと分割で個別に保持し、回転・タブ・設定画面・アプリ一覧・バックグラウンド離脱に表示状態や操作を残さない。
- BoardQuickActions で作る項目を BoardQuickSettings に渡す。通常分割の「歌詞」で同じアプリの音楽を即拡大、既に歌詞オンなら反転や書込みなし。拡大中・ホームは歌詞オンオフ。曲の色・動きを減らすは各選択を保存。保存は最新の AppGraph.config.update とこの既存の変換だけ、失敗時に成功した表示を残さない。タップ直前も現在の状態を照合。表示キーが取れない場合も操作できない項目は出さない。歌詞や曲の色を押し始めてから曲・セッションが変わった場合に、別の曲に操作を渡さない（必要ならdisplayItemKey単位で押下をキャンセル）。クイック設定の「設定」は既存のonOpenSettings（actions.onAppListLongPressと同じ）へ一度だけ。歯車は端末設定、9点はタップで通常の一覧、長押しでYLuncher設定のまま。
- 再タップ・項目選択・外側タップ・戻る操作で閉じる。通常画面が戻るを受ける前に閉じ、拡大中は2回目で縮小。閉じ始めから操作や読み上げをオフ、旧画面のボタンにタップを通さない。メニュー表示中は外側を触っても意図しないアプリ起動、設定の二重起動、シークや編集、タブ選択や二本指のセット変更が起きない。既存のBoardSwipeGuardを利用可。背後の操作対象の読み上げ・フォーカスを適切に除外。退場時は既存の120msを活かし、低減オン/端末無効は即時。開閉の連打で透明なタップ妨害を残さない。通常画面の操作は変えない。
- 高さ・幅不足でも項目が触れること。通常は実際に選んだモックのように時計・アプリ行の下でシーク・再生操作に被らない位置（アプリ/セット・待機は本文上部）。重なる恐れがある小高さ・スクロール時・文字拡大では同じ本文の範囲内の不透明な一時画面として手前に表示し、背面の入力・読み上げを無効化。アプリ全体を覆うダイアログは不可。ホーム左側の表示は保つ。共通の表示方法を優先。幾何条件に必要であればプレイヤーのシークや操作位置を実測するが、毎フレームの座標コールバックや親の再構成は不要。モックは設計書と /mnt/f/yluncher/docs/design/board-motion/src/navigation.css の .quick を参照。
- 新規テストで実際の横広ホームと左右の分割を操作。音楽・歌詞・設定の入口と戻る順、別曲、無音や他タブ・4Gなし・旧画面、上記のレイアウトと外側・背面、失敗・連打・低減・高さ不足を検証。既存のTask 422/425の表示単体と426の判断の単体テストの重複は避ける。必要な範囲で統合テスト。追加ファイルはコンパクトにし、未検証を明記。テストの時刻を止めた状態でperformScrollTo等を呼んで待ち続けない。

## Global Constraints

4.1.0-beta2（125）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardQuickIntegrationTest' --tests 'com.gt8d.launcher.ui.panel.BoardQuickActionsTest' --tests 'com.gt8d.launcher.ui.panel.BoardQuickSettingsTest' --tests 'com.gt8d.launcher.ui.panel.DockTest'`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.HomeBoardLayoutTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoardBindingTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelContentTest' --tests 'com.gt8d.launcher.ui.panel.BoardPanelBindingTest' --tests 'com.gt8d.launcher.ui.panel.PanelActivityTest' --tests 'com.gt8d.launcher.ui.panel.BoardEditorTest' --tests 'com.gt8d.launcher.ui.gesture.BoardSwipeGuardTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.BoardMotionTest' --tests 'com.gt8d.launcher.ui.panel.BoardPlaybackColorTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickSettings.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickActions.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/Dock.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickHost.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickIntegrationTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
