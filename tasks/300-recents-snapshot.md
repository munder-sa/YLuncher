最初に `tasks/RULES.md` を読み、従う。

# Task 300 純正履歴を使う分割 R のタスク一覧取得の重複削減と最終確認

docs/superpowers/plans/2026-12-12-speed-stability.md の 3 C。実機 3.1.1 で一覧10回 520ms。セット2と3は正常時、各側に1行。例は左 taskId=5165: com.google.android.apps.maps/com.google.android.maps.MapsActivity bounds=[0,0][1152,954] userId=0 visible=true と右 taskId=5161: com.gt8d.launcher.panel/com.gt8d.launcher.panelhost.PanelHostActivity bounds=[1167,0][1920,954] userId=0 visible=true。設定を重ねた時は左に異なるアプリが3行とも visible=true、topActivity は左右とも同じ値。先頭行に決め打ちしない。

- DirectSplitScript の R で、左右表示を待つループの各周で am stack list を1回だけ取得。左は要求パッケージと左幅、右は要求パッケージの表示を同じ一覧から判定。待機間隔・期限は厳守。
- waitidle 後に改めて1回取得。左の幅と要求パッケージ、右側の要求パッケージの可視性をこの同じ結果で確認。パッケージはドットも含め完全一致、非表示や全画面や空行は成功させない。取得失敗時は古い結果に頼らない。同じ側に複数の別パッケージが同じ枠で visible=true なら確実に判別できないため成功させない。既存の左幅・仕切り・PID の検証を残す。左のアプリ不一致は left_package_mismatch、右は right_package_mismatch。GT8D の mksh/toybox の範囲。処理は小さく。
- S の挙動は維持。テストは既存期待値を弱めない。bothMethods_requireVisibleRightPackageOnRightBeforeSuccess の旧 R 固有の複数回取得を固定する文字列だけ、今回の仕様として同一一覧による同等以上の左右確認と判定順・取得回数の検証に置き換えることを承認。S の検証は残す。その他の既存検証は維持。実機の取得結果を模した正常/同幅別アプリ/片側なし/複数行/非表示/似た名前の例で判定を検証可能にする。テストで外部プロセスは起動しない（司令塔が実機で判定部分を確認）。

## Global Constraints / Review Focus
対象は R の判定処理だけ。入力検証、ロック、復元、取消、失敗時の次方式移行条件、起動や削除操作は変更禁止。常駐・依存追加なし。実機・Git は触らない。

## 変更できるファイル
- app/src/main/java/com/gt8d/launcher/split/DirectSplitScript.kt
- app/src/test/java/com/gt8d/launcher/split/DirectSplitScriptTest.kt

## 使ってよいコマンド

/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.split.*'

変更後に上記を1回実行。失敗修正後のみ再実行可。実行結果と決めたことを報告。
