最初に `tasks/RULES.md` を読み、従う。

# Task 389　GT8Dの独立した二本指試験を標準のUIテストとして実行できるようにする

Task 388 の試験を実機確認したところ、Android 15 の Instrumentation.sendPointerSync は自分のウィンドウ宛てのみで、狙った通りにパネルに入力できない（Targeted input event injection ... was not directed at a window owned by uid 0）。この試験だけを Android SDK の通常の自己対象の Instrumentation テストにする。ユーザーが許可したGT8Dでのシーク・ウィジェット保存中の二本指検証のためだけの一時ファイル。アプリへの組込み、Git登録はしない。

## Global Constraints / Review Focus

- 作業場所直下の Task388 の BoardGestureProbe.java と専用の AndroidManifest.xml のみ。Android 35 の公開 API のみ使用する。package は test.yluncher.boardprobe401 とし、同じアプリだけを targetPackage にする testOnly=true、allowBackup=false、minSdkVersion 34、targetSdkVersion 35、権限0、Activity・サービス・レシーバー・プロバイダや起動アイコン一切なし。署名・依存・システム設定は不要。SDKのjavac / d8 / aapt でビルドし、司令塔が一時的なテストとして am instrument -w -e gesture "save 1290 819 1650 1690 885" test.yluncher.boardprobe401/.BoardGestureProbe 等で実行する。テスト専用パッケージ以外は一切対象にしない。
- BoardGestureProbe を公開 Instrumentation クラスとし、onCreate と start, onStart, finish に限定。引数 gesture はTask 388と同じ書式を空白で分割。Task 388の全ての検証範囲と送信順序・速度・座標・失敗時のCANCEL・recycleを維持。onStartは既にテストスレッド、System.exitも独自のLooperや別スレッドも不要。余計な入力を行わない。
- SDKの getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES) と公開の UiAutomation.injectInputEvent(event,true) を使用し、false なら失敗。最初の入力より前に rootInActiveWindow の packageName == com.gt8d.launcher、ルートの画面範囲が右パネルに合っていること（左端1100〜1180で、指定全座標が範囲内）をチェック。確認できない場合は無入力で失敗。成功・エラーは Bundle の stream と結果コード (Activity.RESULT_OK または Activity.RESULT_CANCELED) で返し、ユーザー情報や画面の内容は出力しない。認可操作・設定変更・外部通信・ファイル操作・シェル起動・リフレクション・非公開API・長期常駐は不可。
- 司令塔がコンパイル・確認し、実機では確認後にテストパッケージを削除。実装担当のビルド、実行、Git更新、ADB、公開は不可。アプリとテスト一式に一切触れない。決めたことと検証範囲を日本語で報告。

## 変更できるファイル
write BoardGestureProbe.java
create AndroidManifest.xml

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
