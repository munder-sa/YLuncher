最初に `tasks/RULES.md` を読み、従う。

# Task 412　β1 採用したアイコン③と新ボードの選択表示

計画β1-2に限定。まずテストを書き次に実装。採用済みの参照先は /mnt/f/yluncher/docs/design/board-motion/src/Navigation.jsx、navigation.css、icons.jsx と同フォルダの ionicons/。白と灰色。ボード（左1枚右2枚、Icons.Rounded.SpaceDashboard を既存のmaterial-icons-extendedから）、アプリ（丸い9点）、セット（3層）。後者2つは採用済み ionicons/apps.svg と layers.svg のパスをそのまま Android vector drawable XML に移し、同フォルダのLICENSEを原文どおり app/src/main/assets/third_party/ionicons-LICENSE.txt に同梱。追加依存・ダウンロード・近似図形なし。設定ガイドとタブで共通のアイコンを使う。
- ボード下部の3タブだけを常時文字なしに。下線なし、高さ72dp、全幅を等分し全域を押せる。選択中だけ灰色 #353535 の丸い背景、選択中のアイコン白、未選択#D6D5DD。本文405dp時は選択背景の見た目114×56dp前後、図柄40〜48dp前後を目安に採用モックの比率に近づける。289dpまで狭くなっても隣とはみ出しなし。左ドックでも順番同じ。Role.Tab・selected・単一の日本語contentDescription・フォーカス・既存タグと動作を維持。動く処理は後続Task。ListsScreen の「新しいパネル」オン時に3図柄と名前の小さな非操作の凡例を表示し、幅と文字倍率に応じて切れないようにする。アプリ一覧の名前やドックを変えない。
- PanelSetCards は新ボードから呼ばれた時だけ選択背景#353535、白3dp枠は維持。従来表示やホームに影響させない。BoardCalendar は曜日を白、週と月は今日を白地＋濃い文字、日曜太字。BoardEditor の茶色・サーモンの選択表示は灰背景＋白い枠等へ。エラー色・天気色は維持。
- 今回のユーザー合意済み新仕様に伴い下記2点に限って旧期待を新しい厳密な検証に置換する。① BoardPanelContentTest.equalTabsKeepPermissionsAndDockFixedWhileSwitchingAndScrolling 内 assertTextEquals(label) のみ、非選択含めタブに表示テキストが無い（子も含める）、日本語の読み上げ名が正しく一度だけ、Role.Tab の検証へ。既存の全挙動・3等分・幅高さ72dp以上の検証は残す。② BoardWidgetsTest.clockAndCalendarChangeTogetherAtMidnight の曜日色0xFFFF846Bだけを白の厳密一致にする。日付・時刻の検証、横長の週月、他の既存テストの全期待を守る。今日と日曜の区別、凡例と表示条件の追加検証。2点以外は既存の検証変更禁止。

## Global Constraints

v4.0.2（版123）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。ユーザーが計画に対して承認した2か所の新仕様以外は期待値の変更も禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準で許可されたファイル読み取りと編集だけで進め、シェルで書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardPanelContentTest' --tests 'com.gt8d.launcher.ui.panel.BoardWidgetsTest' --tests 'com.gt8d.launcher.ui.panel.BoardEditorTest' --tests 'com.gt8d.launcher.ui.panel.PanelSetCardsTest' --tests 'com.gt8d.launcher.ui.panel.BoardAppsGridTest' --tests 'com.gt8d.launcher.settings.DailyScreensTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelSetCards.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardCalendar.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardEditor.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelContentTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardWidgetsTest.kt
write app/src/test/java/com/gt8d/launcher/settings/DailyScreensTest.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardTabIcon.kt
create app/src/main/res/drawable/ic_board_apps.xml
create app/src/main/res/drawable/ic_board_layers.xml
create app/src/main/assets/third_party/ionicons-LICENSE.txt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
