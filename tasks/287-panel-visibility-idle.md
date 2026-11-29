最初に tasks/RULES.md を読み、従う。

# Task 287: PanelVisibilityTest の1件が AppNotIdleException で失敗する原因を直す

## 事実(2026-11-29、司令塔が確認)
- 全テスト(`gradle-run.sh test assembleDebug`)で `app` の `testDebugUnitTest` 2,331 件中1件だけ失敗。`testReleaseUnitTest` は同じ 2,331 件すべて成功。
- 失敗: `com.gt8d.launcher.ui.panel.PanelVisibilityTest.panelPositionAndMediaCollection_stopThenSyncLatestWhileOnlyStarted`(275 行目の `rule.setContent` の中の待ち)。`Compose did not get idle after 1 attempts in 10 SECONDS`。このクラスだけを `--rerun` で2回流しても毎回失敗(約 20 秒)。
- Task 284 の時点(`ui.*` を流した)では成功していた。その後の変更は Task 285(`weather/WeatherRepository.kt` の取り直し、`settings/WeatherScreen.kt` の文字色)と Task 286(未使用の `SetAddIcon.kt` の削除)。Task 285 では `ui.*` を流していない。

## やること
1. 原因を突き止める(どの変更で、何が Compose を idle にさせないのか)。推測で直さない。確かめられないときは RULES の3点セットで止まる。
2. アプリのコードを直して、このテストを含む `ui.*` と `weather.*` を通す。**テストを弱めない**(待ち時間を延ばす、idle の方針を変える、テストを外す・変える、は禁止)。テストの側に本当の誤りがあると判断したときは、直さずに報告して止まる。
3. 天気の仕様(Task 283/285: 見えている間だけ、失敗は1分後に取り直し、成功は 30 分/10 分)は変えない。

## 変えてよいファイル
- write: `app/src/main/java/com/gt8d/launcher/weather/WeatherRepository.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/WeatherBadge.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/home/HomeClockHeader.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelContent.kt`
- write: `app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt`
- write: `app/src/main/java/com/gt8d/launcher/AppGraph.kt`
- write: `app/src/test/java/com/gt8d/launcher/weather/WeatherRepositoryTest.kt`(原因を再現するテストを足す場合だけ)

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.*' --tests 'com.gt8d.launcher.weather.*'`

## 報告
原因(根拠つき)、直したこと、テスト結果(件数・失敗数)、決めたこと。
