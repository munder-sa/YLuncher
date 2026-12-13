最初に `tasks/RULES.md` を読み、従う。

# Task 368 β11 統合検証

分割時の動画・PV（一時停止を含む）だけ、ボード上端から通常音楽と同じ幅・高さの再生カード（board_video）、8dp（BoardGap）、設定中の1段のウィジェットをボード下端まで表示。プレイヤー内に時計と鉛筆を通常音楽と同じ座標（左16dp上8dp、右の拡大ボタン幅72dpを空ける）で置く。動画のカードは単色のまま、ジャケット・歌詞・拡大・時刻カウンタなし。タイトル・配信元・お気に入り・シーク・操作は有効なものだけ。操作行は音楽と同じく下端から8dp、左右16dp内側、再生は左右ボタン有無によらず中央。時計・タイトル・シークと操作の並びは維持。シークがなくてもプレイヤーの外寸は変えない。通常は音楽と同一の上段高 max(336dp,ボード高の68%)、下段高 max(116dp,残り-8dp) を共有し、左右の枠間隔と縦間隔を揃える。動画の横長カレンダーだけは月表示を保つため従来の高さ216dp×文字倍率（最低1倍）を確保し、上段高は残り（最低304dp）に調整。短い画面や文字拡大で足りない場合はタッチ領域を潰さず既存の縦スクロールを維持。日付サイズはLocalVideoBoard等の従来仕様を保持。待機だけの2段とボード内の編集、ホームの動画や再生カードは今までどおり。

Task 366と367を統合する司令塔の照合専用。追加編集なし。司令塔の検証コマンドは次のとおり。

`/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.Board*' --tests 'com.gt8d.launcher.ui.panel.MusicBoardTest' --tests 'com.gt8d.launcher.ui.panel.HomeBoard*' :app:assembleRelease :panelhost:assembleRelease`

## Global Constraints / Review Focus

2026-12-13 β11。分割ボードの動画は通常音楽と同じ上段プレイヤー＋下段ウィジェットの配置・余白に統一。Kotlin / Jetpack Compose、既存デザインの再利用。β10の曲替わり・歌詞維持、ウィジェットの下段退場、拡大・戻る、時計位置、ホームや待機表示を維持。UIはProduct Designの案内に従う。設定形式3・ホーム・旧パネル・中継・分割・安全復旧・72dp操作・左右ドック・権限を維持。新しい永続化・依存・外部送信・メディア監視・同期照会・ログ出力を追加しない。位置や操作先の照合、更新周期、表示中だけの購読を守る。テストの削除・緩和は禁止。Git更新・実機操作・公開・範囲外の変更は不可。司令塔が統合とテスト・ビルドを行う。決めたこと・未検証を含め日本語で報告。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
write gradle.properties
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
