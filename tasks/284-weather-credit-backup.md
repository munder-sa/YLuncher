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

## 追記2(司令塔決定 2026-11-29、フォント倍率 1.3 の分割で 1px 不足)
- 次の順で収める。先の手で収まれば後の手は使わない。報告にどれを使ったか書く。
  1. クレジットの行の高さを文字の大きさと同じにし、フォントの上下の余白(`includeFontPadding` 相当・`LineHeightStyle` の Trim)を詰める。文字の大きさ 5sp は変えない。
  2. それでも足りなければ、天気の枠の高さを 64dp から最大 68dp まで上げてよい(ホーム・分割とも同じ値)。時計・日付・ドックがはみ出さないことは引き続きテストで確かめる。
- 作業場所の途中の変更を引き継ぐ。

## 追記3(司令塔決定 2026-11-29、倍率 1.3 で 3px 不足)
- 天気の枠の高さの上限をやめる。**最低 64dp、中身(現在値・予報・クレジット)に合わせて伸びる**(ホーム・分割とも)。追記2の行の高さの詰めはそのまま使ってよい。予報とクレジットの間隔は 2dp に戻す。
- 時計・日付・ドック・その下の内容(セットのカード、再生カード、格子)がはみ出さない・重ならないことを、既存のレイアウトテスト(倍率 1.3 を含む)で確かめる。天気が伸びたぶん下の内容が下がるのはよい。
- 作業場所の途中の変更を引き継ぐ。
