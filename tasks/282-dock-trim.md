最初に tasks/RULES.md を読み、従う。

# Task 282: 右のドックから要らないボタンを外す

## 背景(ユーザーの決定 2026-11-29)
- 実機(2.3.11-beta2)で、右のドックに「車」ボタンが出ると操作が9個になり、「アプリ一覧」が画面外に出た。
- ユーザーの決定:
  - **ホーム(全画面、`PanelScreen.kt` のホームの配置)**: 「ホーム」ボタン(`dock_home`)は使い道がないので**出さない**。「セットを追加」ボタン(`dock_split`)も**出さない**(ホームには「+ セットを追加」のカードがある)。
  - **分割のパネル(`PanelContent.kt`)**: 「ホーム」ボタンは**残す**。「セットを追加」ボタンは**出さない**。
  - 「車」(`dock_car`、`showCar` のとき)と「アプリ一覧」(`dock_applist`)、アプリ・設定・状態表示は今のまま。並び順も変えない。
- 寸法(Task 279 の A 案)は変えない。

## 仕様
1. `Dock` から「セットを追加」ボタンと `onSplit` 引数を外す。
2. `Dock` に `showHome: Boolean` を足す。ホームの配置では false、分割のパネルでは true を渡す。
3. `PanelActions.onSplit` など、ドックのボタンのためだけにあった配線が使われなくなったら外す(他で使っていれば残し、報告に書く)。
4. 1920x954・238dpi・`showCar = true` で、ホーム(操作: アプリ4+設定+車+アプリ一覧)と分割(アプリ4+設定+ホーム+車+アプリ一覧)の両方で、**「アプリ一覧」までスクロールなしで見える**ことをテストで確かめる(既存の `LayoutMatrixTest` のドックの検証を `showCar = true` の場合にも広げる形でよい)。
5. 既存テストの `dock_split` を押す・探す部分は、この決定に合わせて「出ないこと」の確認に直す。`dock_home` はホームでは出ない・分割では出ることを確かめる。

## 変えるファイル(これ以外は触らない)
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/Dock.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelContent.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/panel/DockTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/panel/PanelContentTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/panel/PanelScreenTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/panel/PanelActivityTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/home/HomeActivityUiTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/ui/layout/LayoutMatrixTest.kt`

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.*'`

## 報告
変えたこと、テスト結果(件数・失敗数)、決めたこと。
