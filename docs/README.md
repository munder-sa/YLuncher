# YLuncher 資料一覧

[プロジェクトの概要](../README.md)　·　[正式版 v4.0.0（版118）](https://github.com/munder-sa/YLuncher/releases/tag/v4.0.0-release)　·　[更新履歴](CHANGELOG.md)

## GT8Dで使う

| 目的 | 開く資料 |
| --- | --- |
| 初めて入れる、以前の版から更新する | [導入手順](install.md) と [更新後の確認](install.md#更新した後に確かめること) |
| 新しいパネルを有効にする | [ボードの使い方](board.md#初めて使うとき) |
| 天気やカレンダーを並べる | [下段を横長にする手順](board.md#日付と天気の下に雨量グラフを置く) と [天気の設定](install.md#天気任意) |
| 再生中の表示とボタンを確認する | [音楽・動画の画面例](board.md#音楽と動画を操作する) と [歌詞の設定](install.md#歌詞表示) |
| アプリを選ぶ、左右の組み合わせを変える | [アプリとセットのタブ](board.md#アプリとセットを切り替える) |
| セットを素早く切り替える | [画面端とドックの操作](board.md#画面端とドックの操作) |
| 分割や表示で困ったとき | [症状別の対処](install.md#7-よくあること) と [従来のパネル・純正のホームに戻す手順](install.md#9-元に戻す削除する) |

## ブラウザで試す

- **[ウィジェット編集デモ](design/yluncher-widget-editor.html)** はHTMLファイル単体で動きます。GitHubではファイル画面の「Download raw file」で保存してからブラウザで開きます。待機・音楽・動画の切り替えや、2枠と横長の組み合わせを試せます。実機の設定には影響しません。
- **[紹介ページ](site/index.html)** は[リポジトリ](https://github.com/munder-sa/YLuncher)の「Code → Download ZIP」でmainブランチを取得して展開し、フォルダ構成を保ったまま `docs/site/index.html` をブラウザで開きます。[v4の画面画像](site/img/v4/)や操作デモを相対パスで参照します。GitHub上で画面を見るには[ボードの使い方](board.md)が便利です。

画面例はv4.0.0のAndroid画面に架空のアプリ名、曲名、天気などを渡して描画したものです。分割パネルと編集・設定画面は752×954、ホームは1920×954です。[デザイン素材](../design/assets/README.md)の代替ジャケットを使用しています。

## 開発と検証

- [ビルドとテスト](../README.md#開発者向け) ／ [実機の場面テスト](install.md#8-場面テスト開発用) ／ [テストスクリプト](../scripts/device-scenarios.sh)
- [分割の速度と安定性](performance/2026-12-12-speed-stability.md) ／ [新パネルの実機比較](performance/2026-12-12-v4-panel.md) ／ [動画・音楽判定の調査](reviews/2026-12-12-panel-playback.md)
- [v4の実装計画と正式版の範囲](superpowers/plans/2026-12-12-v4-panel-redesign.md) ／ [ウィジェットの設計経緯](superpowers/plans/2026-12-13-v4-board-widgets.md) ／ [横広ホームの設計経緯](superpowers/plans/2026-12-13-v4-home-board.md)
- [旧パネルの寸法比較案](design/ui-compact/proposal.md) ／ [比較用のHTML](design/ui-compact/mock.html)
- [作業の引き継ぎ](HANDOFF.md) ／ [共通ルール](../AGENTS.md) ／ [タスク別の指示書](../tasks/)

## 過去の資料

[旧版の導入手順](archive/)や[設計メモ](superpowers/)、[性能計測](performance/)、[調査記録](reviews/)は各日付・対象版の記録です。採用を見送った案やβ版の表示を含みます。正式版の動作と操作は[ボードの使い方](board.md)と[導入手順](install.md)を参照してください。
