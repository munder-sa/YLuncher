最初に tasks/RULES.md を読み、従う。

# Task 286: 使われなくなった SetAddIcon.kt を消す

- Task 282 でドックの「セットを追加」ボタンを外し、`app/src/main/java/com/gt8d/launcher/ui/panel/SetAddIcon.kt` はどこからも使われていない(`rg SetAddIcon app/src` で本体以外に参照なし)。
- このファイルを削除する。ほかは変えない。参照が残っていたら削除せず報告して止まる。
- ビルド・テストは司令塔が全テストでまとめて行うので、実行しない。

## 変えるファイル
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/SetAddIcon.kt`(削除)

## 報告
削除したか、参照の確認結果、決めたこと。
