最初に `tasks/RULES.md` を読み、従う。

# Task 391　分割ボードで設定復帰時の一時停止と縦操作を直す

1. PanelActivityで設定を開くとPanelScreenおよびタブ選択が廃棄され、戻るとBoardPlaybackMemoryがまっさらになり、すでに消した別の一時停止中セッションのボタンが復活する。設定をまたぐ同じ分割パネルの間だけ、必要な再生復元記憶を設定を出す分岐より上に持たせ、PanelScreen の分割ボードへ渡す。アクティビティを跨ぐグローバル保持、設定中の再生購読やボードの裏での描画は不可。分割外や別のパネルで共有しない。初回の一時停止復元、同じ一時停止・操作キー作り直し、タブ、保存、復帰の仕様とホームの挙動を維持。PanelScreen を他から直接呼ぶ場合の互換性を保ち、必要なら internal なラッパー等でvisibilityに対処。BoardPanelBinding は別の作業担当のため触れない。
2. シークバーのスワイプ抑止と dragged の判定を、縦成分を含む距離から Slider の横方向のドラッグと整合する判定に変える。縦だけの移動やタップで2本指セット切替を止めない、誤シークもしない。横ドラッグ中は指を追加しても抑止する。縦成分の大きい移動後の横ドラッグ、既存のシーク端点とクリック領域にも注意。共通 TwoFingerSwipe や設定値の変更禁止。
3. 既存テストを改変せず、実挙動で独立した再現テストを追加する。設定→復帰は既存の実Activityテストを活かし、分割・相手・再生を与えて「操作が消えた」前提も確認し、設定から戻っても別の一時停止が復活しないこと。同一セッションなら再表示できることも狙う。実Activity経路が難しい場合は根拠を報告。専用クラスを作る場合は PanelSettingsPlaybackTest。シークの縦移動は片方の指をシークバーに置き縦方向にだけスロップを超えて動かし、もう一本を十分に横移動させて平均移動量が条件を満たす操作で、セット切替だけが起きること。β1のソースにテストだけ載せて失敗が再現するように。UIデザインは変えない。

## Global Constraints / Review Focus

2026-12-13、ユーザー承認の v4.0.1-beta2 用。作業元は β1 (ab81dfa)。許可範囲の変更だけ。設定形式3、分割やタスクの実行、従来のプレイヤー選択、UIと72dpの操作域、復旧機能、版、権限、依存、通信・ログの範囲を維持。広告・動画およびホームと分割で歌詞の取得先が食い違う既存仕様は今回扱わない。常駐、監視、タイマー、不要なIPCやディスク書込みを増やさない。セッション・所有権・キャンセル・古い入力やコールバックを検証。アプリへのテスト専用コード不可。既存テスト削除・無効化・改名・期待の緩和は禁止。回帰テストは既存テストを変えず追加し、できる限りβ1にも適用可能にする。設計変更でなく既存動作の修正。ビルド・テストは司令塔が新旧で実行。実装担当はGit更新、端末操作、送信や公開を行わない。決めたこと・不確実性・未検証を含め日本語で報告。

司令塔が検証に用いるコマンド（実装担当は実行しない）
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.gesture.BoardSwipeGuardTest' --tests 'com.gt8d.launcher.ui.panel.PanelActivityTest'`
- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.PanelSettingsPlaybackTest'`

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelActivity.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/SeekBar.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/PanelActivityTest.kt
write app/src/test/java/com/gt8d/launcher/ui/gesture/BoardSwipeGuardTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/PanelSettingsPlaybackTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
