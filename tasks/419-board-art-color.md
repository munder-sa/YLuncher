最初に `tasks/RULES.md` を読み、従う。

# Task 419　β3　曲の色の計算と画像の世代照合を先に検証

β3-2の部品のみ。まず検証を追加し、次に ui/panel の BoardArtworkColor.kt に明るい操作色を求める内部ヘルパーと、表示中だけ保持するCompose関数を実装。現段階では本体の呼出し側は変更しない。
- /mnt/f/yluncher/docs/design/board-motion/src/Player.jsx の sampleTone と同じく、既存の手元のBitmapを最大16×16に小さくし12色相区分、彩度差30未満や最大成分55未満・透明画素（alpha128未満）を除外、差で重み付けし最大グループを白74%と合わせる。色が得られなければ白。フルサイズ配列や巨大なコピー禁止。既存の ui/home/ArtworkBackground.kt は暗い背景用のため変更・購読しない。読取不能や再利用済み、処理失敗で落とさず白。ハードウェアBitmapのために原寸複製を増やさず処理できない場合も白。自前の一時画像だけを解放。キャンセル・破棄に強くする。
- 呼出しAPIは @Composable internal fun rememberBoardArtworkColor(enabled: Boolean, itemKey: Any?, artwork: Bitmap?, …): Color（追加引数は省略可能）。enabledは呼出し側が設定オンかつ表示中の確定した音楽のみtrueを渡す。itemKeyはdisplayItemKey。無効・キーなし・画像なし・壊れた画像・未取得では即白、抽出なし。位置更新ごとに再抽出しない。キー・Bitmap実体・generationIdの変化に追従、切替時に即白、旧色を一瞬も残さず遅れて完了した古い解析も不採用。バックグラウンドで計算、キャンセルを握りつぶさない。ホームと分割の色を混ぜない。ユーザーの画像やタイトルをログに書かない。新規通信なし。
- テストは有彩・暗色・無彩・透過、縦長/小画像と元画像の所有、リサイクル、タイミング（同曲同絵の再構成・別曲・同一インスタンスの更新・オフ・画面離脱・遅い旧結果）、白へ戻ることを含める。非同期テストは実時間sleepに依存させない。コマンドで確認して範囲内で必要を修正。

## Global Constraints

v4.1.0開発中（版124）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.home.ArtworkBackgroundTest' --tests 'com.gt8d.launcher.ui.theme.ArtworkColorsTest'`

## 変更できるファイル
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardArtworkColor.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardArtworkColorTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests com.gt8d.launcher.ui.panel.BoardArtworkColorTest
