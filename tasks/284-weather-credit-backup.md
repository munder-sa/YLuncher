最初に tasks/RULES.md を読み、従う。

# Task 284: 天気の下にクレジット(5sp)、Client ID をバックアップから外す

## 背景(ユーザーの決定 2026-11-29)
1. Yahoo! のクレジット「Web Services by Yahoo! JAPAN」を、**ホームと分割のパネルの天気(`WeatherBadge`)の下**にも出す。文字の大きさは **5sp**(ユーザーが提供元に確認済み。変えない)。色は補助文字の色(`Palette.Muted`)。文言は変えない。リンクは付けなくてよい(設定の天気の画面の最下部にあるリンク付きのクレジットは今のまま残す)。
   - 雨予報が「-」のとき(Yahoo! のデータを使っていないとき)も、出したままでよい(出し入れで高さが揺れないように)。
   - 天気枠の高さ(64dp)に収め、時計・日付・ドックがはみ出さないこと。収まらなければ推測で直さず RULES の3点セットで報告して止まる。
2. Task 283 で作った `weather_secrets`(SharedPreferences、Client ID)を、Android のバックアップと端末の移行から外す。既存の規則ファイル2つに、同じ書き方で `<exclude domain="sharedpref" path="weather_secrets.xml" />` を足す(`full-backup-content`、`data-extraction-rules` の `cloud-backup` と `device-transfer` の両方)。

## 変えるファイル(これ以外は触らない)
- write: `app/src/main/java/com/gt8d/launcher/ui/home/WeatherBadge.kt`
- write: `app/src/main/res/xml/apple_music_backup_rules.xml`
- write: `app/src/main/res/xml/apple_music_data_extraction_rules.xml`
- write: `app/src/test/java/com/gt8d/launcher/ui/home/WeatherBadgeTest.kt`(クレジットの文言と 5sp、5場面すべてで出ること)
- write: `app/src/test/java/com/gt8d/launcher/ui/layout/LayoutMatrixTest.kt`(必要なら)
- write: `app/src/test/java/com/gt8d/launcher/settings/AppleMusicWebDataTest.kt`(バックアップ除外の期待値に `weather_secrets.xml` を足し、各6件の完全一致にする。司令塔決定 2026-11-29。他は変えない)

## 確認コマンド
`/home/munde/tools/gradle-run.sh :app:compileDebugKotlin :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.*' --tests 'com.gt8d.launcher.settings.AppleMusicWebDataTest'`

## 報告
変えたこと、テスト結果(件数・失敗数)、決めたこと。

## 追記(司令塔決定 2026-11-29、高さ 1px 不足への対処)
- クレジットは既存の天気本文と同じ方法(文字列の実幅)で測る。それでも 64dp に収まらなければ、予報とクレジットの間の 2dp を必要な分だけ詰めてよい(0 まで)。天気枠 64dp・文字の大きさ・他の余白は変えない。
- 作業場所には前回の途中の変更(バックアップ規則・テスト・WeatherBadge)が入っている。それを引き継いで仕上げる。
