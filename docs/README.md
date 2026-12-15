# YLuncher 資料一覧

[プロジェクトの概要](../README.md)　·　[正式版 v4.1.0（版127）](https://github.com/munder-sa/YLuncher/releases/tag/v4.1.0-release)　·　[更新履歴](CHANGELOG.md)

## ブラウザで試す

**帰り道、何を聴こう。**　[音の出ないモックを開く](https://munder-sa.github.io/YLuncher/)と、分割ボードで「夕凪」が流れています。右上の **4G → 歌詞** を押し、次の曲に送ってみてください。スマホなら[ボードだけの表示](https://munder-sa.github.io/YLuncher/?view=panel)も選べます。GT8Dも音楽のアカウントもいりません。実際のアプリで同じ操作をするには、[ボードの5つの場面](board.md#帰り道に一曲)と[通信表示から選べる操作](board.md#通信表示から選ぶ)をご覧ください。

### オフラインで「夕凪」をかけて、次の曲へ

1. [資料を含むリポジトリのZIPをダウンロード](https://github.com/munder-sa/YLuncher/archive/refs/heads/main.zip)し、展開します。フォルダ構成はそのままにして、[docs/site/index.html](site/index.html) をブラウザで開きます。
2. **「夕凪」をかける** を押してみましょう。ジャケットを広げ、歌詞を開いたまま **次の曲へ**。「雨あがり」に替わっても、新しい曲の歌詞が同じ場所に現れます。
3. ボードの上でも、拡大・歌詞・一時停止・前後の曲を押せます。選曲前や通常再生中に鉛筆を押すと、その場面の配置を編集デモで試せます。

### 曲を聴く間も、雨を見たい

[ウィジェット編集デモ](design/yluncher-widget-editor.html)はHTMLファイル1つで動きます。GitHubのファイル画面で「Download raw file」を選び、保存したファイルを開きます。

**再生中も雨を見る** を押して、「待機」と「音楽」を切り替えてみてください。置き方を変えるときは、時計の横の鉛筆を押します。変更はそのページだけに反映され、再読み込みで元の例に戻ります。[GT8Dで同じ配置をつくる手順](board.md#曲を聴く間も雨を見る)

<details>
<summary>画面例とデモの素材について</summary>

[新しいパネルの画面例](site/img/v41/)はv4.1.0-beta3のAndroid画面にサンプルデータを渡して描いたものです。正式版ではアプリの版番号だけを更新しました。分割パネルと編集・設定画面は752×954、ホームは1920×954です。[風景とジャケット](site/img/journey/)は紹介用で、曲・歌詞・天気は架空のものです。オンラインのモックは操作を試すための試作です。オフラインのデモは用意した場面だけを切り替えます。編集デモは配置を試せるように簡略化しています。[素材の説明](../design/assets/README.md)

</details>

## GT8Dで使う

| 目的 | 開く資料 |
| --- | --- |
| 初めて入れる、以前の版から更新する | [導入手順](install.md) と [更新後の確認](install.md#更新した後に確かめること) |
| 新しいパネルを有効にする | [ボードの使い方](board.md#初めて使うとき) |
| ジャケットに色を合わせる、動きを抑える | [通信表示から選ぶ](board.md#通信表示から選ぶ) |
| 天気やカレンダーを並べる | [下段を横長にする手順](board.md#日付と天気の下に雨量グラフを置く) と [天気の設定](install.md#天気任意) |
| 再生中の表示とボタンを確認する | [音楽・動画の画面例](board.md#音楽と動画を操作する) と [歌詞の設定](install.md#歌詞表示) |
| アプリを選ぶ、左右の組み合わせを変える | [アプリとセットのタブ](board.md#アプリとセットを切り替える) |
| セットを素早く切り替える | [画面端とドックの操作](board.md#画面端とドックの操作) |
| 分割画面の上端36pxを使う、IPv6補助を設定する | [GT8Dシステム補助](../GT8D-IPv6-Guard/README.md) と [実機での確認結果](../GT8D-IPv6-Guard/docs/verification.md) |
| 分割や表示で困ったとき | [症状別の対処](install.md#7-よくあること) と [従来のパネル・純正のホームに戻す手順](install.md#9-元に戻す削除する) |

## 開発と検証

- v4.1.0のホームと分割 ／ [仮想端末と表示の検証](performance/2026-12-14-v4-1-home-board.md) ／ [GT8Dでの曲送りと描画の計測](performance/2026-12-14-v4-1-gt8d.md)

- [ビルドとテスト](../README.md#開発者向け) ／ [実機の場面テスト](install.md#8-場面テスト開発用) ／ [テストスクリプト](../scripts/device-scenarios.sh)
- [分割の速度と安定性](performance/2026-12-12-speed-stability.md) ／ [新パネルの実機比較](performance/2026-12-12-v4-panel.md) ／ [動画・音楽判定の調査](reviews/2026-12-12-panel-playback.md)
- [v4の実装計画と正式版の範囲](superpowers/plans/2026-12-12-v4-panel-redesign.md) ／ [ウィジェットの設計経緯](superpowers/plans/2026-12-13-v4-board-widgets.md) ／ [横広ホームの設計経緯](superpowers/plans/2026-12-13-v4-home-board.md)
- [旧パネルの寸法比較案](design/ui-compact/proposal.md) ／ [比較用のHTML](design/ui-compact/mock.html)
- [作業の引き継ぎ](HANDOFF.md) ／ [共通ルール](../AGENTS.md) ／ [タスク別の指示書](../tasks/)

## 過去の資料

[旧版の導入手順](archive/)や[設計メモ](superpowers/)、[性能計測](performance/)、[調査記録](reviews/)は各日付・対象版の記録です。採用を見送った案やβ版の表示を含みます。正式版の動作と操作は[ボードの使い方](board.md)と[導入手順](install.md)を参照してください。
