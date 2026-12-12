最初に `tasks/RULES.md` を読み、従う。

# Task 340 分割パネルのアプリタブに起動可能な全件を幅に応じて並べる

ユーザー指示。新しい分割パネルのアプリタブで、従来の登録したpanelAppsのみ・MAX_PANEL_APPS上限・2段横送り・ページドット・追加セルをやめ、初回から既存の全アプリ一覧の全件（environment.appListEntriesの起動可能で除外対象でないすべて。appListPkgsの絞り込みなし）を縦スクロールの1つのグリッドに表示する。既存の非表示対象・自アプリなどの除外と起動経路を守る。登録済みpanelAppsの順序を先頭に残し、それ以外を既存一覧の順に。重複は除外し複数の異なる起動先は区別、タップは既存のlaunchEntryを通して正しいcomponentを起動する。設定保存内容と旧パネル、ホームのアプリ列、ドックとアプリ一覧は維持。

実際の利用可能横幅（ドック・余白を引いた後）から既存のPanelLayoutやGridCells.Adaptiveを活かして列数を決める。72dp以上の操作面、アイコンは従来並み、幅を均等に配りアプリ名は1行で読めるように。GT8D 6対4の右側で幅約390dpでは4〜5列程度。左配置でも左から右。LazyVerticalGrid等で先頭から詰めて遅延描画、全行に到達でき、幅変更・アプリ増減・タブ再訪に対応。縦方向の利用可能高は固定のタブとドックを維持し全て使う。旧IconGridはホームや旧パネルにそのまま。別の一覧へ誘導したり全件のアイコン取得で初期描画を塞がない。既存のアプリ情報の仕組みを利用し、一覧の全アイコンの取得要求はタブ表示時に限る。他タブで新たな全件取得を増やさない。空時は案内を表示。PanelScreen内のホーム関連は別担当なので変更しない。編集の共通部分も触れない。分割・隣接起動ロジック自体の変更不可。

ユーザー承認で旧2段の横送り・ページ・追加セルや旧登録枠制限のテストだけを新しい全件・可変列・縦スクロール・タブ復帰・起動の検証に置換。BoardPanelContentTest、BoardPanelBindingTest、BoardIconPlanTest等の既存の保存復元・空状態・起動・権限・ドック・タブ確認を維持。新規テストで幅の境界、2段を超える表示、MAX超、アイコン更新、登録外の起動、一覧とタブ復帰を確認。必要なファイルのみ変更。

## Global Constraints / Review Focus

2026-12-13 β5で天気予報と降雨予報を統合する。Kotlin / Jetpack Compose、UIはProduct Designプラグインの案内に従い仕様どおり実装。2026-12-13ユーザーがtasks/RULES.md第4項の例外を明示承認。「ホームにウィジェットを表示」「アプリは2段で横送り」という旧仕様の検証に限り新仕様の検証へ置き換える。指示書内の該当するテストは新仕様を先にテストにしてから実装する。個数・検証強度を減らさない。保存・起動・復帰などの検証は維持。その他の既存テストの変更と検査を緩めることは禁止。設定形式3、既存配置、旧表示、分割・再生・編集・時計、安全復旧を維持。権限・位置精度・通信先・リクエスト数・更新頻度・依存は増やさない。位置や秘密情報を出力しない。実機操作・Git更新・公開・範囲外の変更は禁止。新規操作は72dp以上。左右ドック、幅320〜600dp・高さ116dp以上・文字倍率1.3、欠損と不明を考慮。司令塔が統合、テストとビルドを実施。決めたことと未検証を日本語で報告する。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/InitialIconPlan.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardAppsGrid.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelContentTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardIconPlanTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardAppsGridTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
