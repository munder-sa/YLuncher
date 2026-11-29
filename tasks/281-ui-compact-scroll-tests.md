最初に tasks/RULES.md を読み、従う。

# Task 281: A 案で内容が縮み、スクロールを確かめる2つのテストが前提を失った件

## 背景
- Task 279(A 案の縮小、作業場所に未コミットで入っている)の後、`app/src/test/java/com/gt8d/launcher/ui/panel/PanelContentTest.kt` の2件が失敗する。
  - `panel_pageSurvivesViewSwitchAndVerticalSwipe`(59 行目の枠 `516.dp x 400.dp`)
  - 位置を保つテスト(143 行目の枠 `516.dp x 400.dp`、`assertTrue(before.any { it > 0f })` を含むもの)
- 原因: 部品が小さくなり、高さ 400dp の枠に内容が収まってスクロールが起きない。テストの目的は「スクロールが起きる状態で位置が保たれる・戻る」ことの確認。

## 仕様(司令塔の決定 2026-11-29)
- この2件の**枠の高さだけ**を、A 案の寸法でも縦スクロールが起きる値に下げる(例 320dp。実際に起きる値を選び、報告に書く)。幅・内容・操作・アサーションは**変えない**。
- 他のテスト・アプリのコードは変えない。

## 変えるファイル
- write: `app/src/test/java/com/gt8d/launcher/ui/panel/PanelContentTest.kt`

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.*'`

## 報告
変えた行と値、テスト結果(件数・失敗数)、決めたこと。
