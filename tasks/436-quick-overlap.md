最初に `tasks/RULES.md` を読み、従う。

# Task 436　クイック設定の端からアーティスト名や歌詞の一部が見えないようにする

Task428/432を組み込んだ実際の画面の撮影（/mnt/f/yluncher/build/verification/v4.1-ui/beta3/screens/dusk-quick.png）で、通常分割のメニュー下端から歌手名Haruの下半分だけが見える。1920×954px 238dpi・分割752pxで時計下のメニューはy=148〜285px、アーティスト名は下端y=296px。ホーム音楽ではメニューが上、曲名と歌手は下に完全に表示されるため現状を維持。今回の対象はクイック設定の表示がプレイヤーの文字の一部にかぶるときの見た目のみ。まず追加テストで再現条件を作り、次に最小限の本体変更。
- 分割の通常音楽と分割動画は、メニューを開くと曲名・タイトル、アーティストとお気に入りなど、重なってしまうメタデータ行をまとめて一時的に隠す。メニューの下から文字の断片を出さない。閉じれば同じ曲と時点の表示で復帰。時計・編集・拡大・再生とシーク・時刻・ドック・ウィジェットを動かさない。ジャケットとグラデーションは維持。ホームと拡大の大きな音楽プレイヤーでは通常の下部にあるタイトル行を維持。メニューと重なる歌詞だけを同じように一時的に隠し、閉じれば経過した時点の同期歌詞。再生・歌詞の取得や選択に影響を与えず、通常時には処理や描画負荷を増やさない。
- 本体は既存の LocalBoardQuick と進捗を利用して描画段階で処理する。表示中は文字を描かず、必要ならメニューに合わせて自然にフェード。動きを減らす時は即時。モードや購読、計測、レイアウトを作り直さず、余白を変えず、クイック設定がない場面や閉じたときは余分なレイヤー・描画・再構成・監視を追加しない。従来の読み上げ・背面誤タップ防止、満たされている配置条件を維持。メニューの外側を押した時の待機が再発しないように注意。アプリタブやセット、待機のレイアウト変更は対象外。
- 既存の6件を一切弱めず BoardQuickIntegrationTest に追加で実際の描画ピクセル（drawPanelPixels 等既存を参考に）を確かめる回帰テストを設ける。明るい歌手名の文字がメニューとシーク上端の間からはみ出さず、閉じると元の場所に描画されること。通常分割幅506dp、権限バナー無し・高さ641dp（本文幅405dp程度）など実例に合う新規テストにし、既存の期待値と入力条件を変えない。ホームの普通の曲名は残す。必要に応じてテスト専用のfixtureにフラグを追加可。既存テスト結果を悪化させないこと。動作テストは司令塔が実行する。過剰な変更はしない。

## Global Constraints

4.1.0-beta2（125）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardQuickIntegrationTest' --tests 'com.gt8d.launcher.ui.panel.BoardQuickSettingsTest' --tests 'com.gt8d.launcher.ui.panel.BoardMotionTest' --tests 'com.gt8d.launcher.ui.panel.BoardPlaybackColorTest' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickHost.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickSettings.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickIntegrationTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
