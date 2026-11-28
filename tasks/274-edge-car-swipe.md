最初に tasks/RULES.md を読み、従う。

# Task 274: 端の帯を縦になぞると車側(純正画面)へ切り替える

## 背景(実車、2026-11-28)
- 車側と GT8D を頻繁に行き来する。車側→GT8D は AA アイコン1タップだが、GT8D→車側は純正の白丸(`com.sd.ball`)→車ボタンの2タップ。
- 車側へ切り替える処理は既にある: `VendorBridge.switchToCarScreen()`(`AppGraph.bridge`、ドックの車ボタンが使用)。可否は `carHomeAvailable`。
- 端の帯(`EdgeStripService`、左右)の今の操作: 内側へなぞる=Next/Prev、長押し=Home。縦方向は未使用。
- ユーザーの決定: 端の帯を**縦(上でも下でも)になぞる**と車側へ切り替える。左右どちらの帯でもよい。

## 作る/変えるファイル(これ以外は触らない)
- write: `app/src/main/java/com/gt8d/launcher/edge/EdgeGesture.kt`
- write: `app/src/main/java/com/gt8d/launcher/AppGraph.kt`(`EdgeStripService.listener` の when だけ)
- write: `app/src/test/java/com/gt8d/launcher/edge/EdgeGestureTest.kt`

## 仕様
1. `EdgeAction` に `Car` を追加する。
2. `EdgeGesture.classify`: 今の「内側へのスワイプ」判定と長押し判定は変えない(判定の順番も、内側スワイプを先に見る)。それに加えて、内側スワイプに当たらなかったとき、`abs(dy)/density >= 64dp` かつ `abs(dx) < abs(dy) * 0.5` なら `EdgeAction.Car`。上下どちらでも、左右どちらの帯でも同じ。定数は `VERTICAL_SWIPE_MIN_DP = 64f` として置く(誤操作を避けるため内側スワイプの 48dp より長くする)。
3. `AppGraph` の listener: `EdgeAction.Car -> if (bridge.carHomeAvailable) bridge.switchToCarScreen()`。
4. `EdgeStripService` は変えない(ACTION_MOVE で 16dp 動けば長押しは取り消され、ACTION_UP で classify が呼ばれる。これで足りることをコードで確かめ、足りなければ推測で直さず報告)。`TwoFingerSwipe` と Home/PanelActivity の `when` は `else` があるので変えない(コンパイルが通ることで確認)。

## テスト(EdgeGestureTest に追加)
- 左・右の帯それぞれで、下へ 64dp 以上 → Car、上へ 64dp 以上 → Car。
- 縦 63dp → None。
- 斜め(dx が dy の半分以上、内側スワイプにも当たらない)→ None。
- 内側スワイプ(既存)が Car にならないこと(既存テストが通ればよい)。
- density 2.0 のケースを1つ。

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.edge.*'` と `:app:compileDebugKotlin`(上記コマンドの中で両方を指定してよい)。

## 報告
変更点、決めたこと、テスト結果。
