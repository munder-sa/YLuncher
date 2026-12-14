最初に `tasks/RULES.md` を読み、従う。

# Task 426　β3　開ける場面と歌詞の選択、設定を書き込む条件を確認

計画β3-1でホームと分割が共有するクイック設定の判断と、保存する変更の内容を実装する。この作業では画面への組込み、レイアウト、アニメーションやナビゲーション、ジェスチャーは不要。Task 422で別の作業場所に用意中の表示部品は visible: Boolean, leftDock: Boolean, reduceMotion: Boolean, lyrics: Boolean?, artworkColor: Boolean?, onLyrics/onArtworkColor/onReduceMotion/onSettings: () -> Unit を受ける。lyrics と artworkColor は null なら項目が無い。Task 427以降の親画面から使うための共通の小さな判断ロジックに絞る。まずテストを追加する。抽象化や状態を余分に増やさない。
- 入力は既存の LauncherConfig・表示中の BoardPlaybackState?・分割の BoardDisplayMode?（ホームはnull）と、ボード表示中か他タブか、新パネルが使える状態か。起動の Countdown / Opening またはセットの opening 中・編集中・新パネル無効は入口を開けない。呼出し直前にも判断できる形。旧表示や狭いホームには親が渡さない。表示対象を判定するだけのためにFlow購読、通信、ストレージやAppGraphへの参照を追加しない。
- 表示中のボードでconfirmedMusicのとき「曲の色」「設定」、現在曲で歌詞取得が可能なら「歌詞」を先頭にする。新たな歌詞検索ロジックや曲名での推測を入れず既存のlyricsQuery等に合わせる。歌詞の選択は設定がオンでホームまたは分割拡大している時だけオン。歌詞を押すと、通常の分割は同じアプリを拡大してオンへ（既にオンなら反転させず追加の保存不要）。拡大中の分割またはホームは既存設定をオン・オフ。ホームで分割モードを変更しない。動画・広告・キュー先行の照合中・待機・他タブ・非表示では歌詞や曲の色の操作を出さず、開ける場面なら「動きを減らす」「設定」。確定結果がない状態に古い曲の操作が届かないように。現在曲のキーには表示キー、再生操作のキーは扱わない。
- 変更値は画面上の選択から決め、対象だけ最新のLauncherConfigに適用する変換。保存済みと同じ・最新のboardEnabledがfalseなら更新しない。他のタブ・歌詞・レイアウト・アプリの同時変更を失わない。親が AppGraph.config.update に渡せる形。「設定」押下は呼出し側で扱うので保存不要。保存が失敗しても成功したように選択を変えない。「歌詞」の明示拡大は分割の現在の表示モードを使う。
- テストは利用可否と状態ごとの組み合わせ、歌詞の反転防止、他タブと広告・動画や保留、同時編集と同一値を確認。親でタップ直前に照合する方法を報告。文字列やComposeを伴わない最小限のKotlinで、親に使い方が分かるようにする。司令塔がテストを実行する。

## Global Constraints

v4.1.0-beta2（125）からのv4.1.0計画に基づく。要件はこの指示書の範囲。計画は design/board-motion の /mnt/f/yluncher/docs/superpowers/plans/2026-12-14-v4-1-home-board.md を読み取り参照。Kotlin・Jetpack Compose。白基調、灰色の選択、昼夜切替・固定の茶色なし。新パネルを有効にした横広ホームと分割に限定。旧画面・狭いホーム、分割・起動・保存の既存経路、設定版3、ドック、時計、既存の操作領域、再生先の照合と歌詞の選択を守る。新しい権限・依存・外部通信・常時監視を追加しない。外部への送信、実機、Git更新、署名、プロジェクトの設定変更は行わない。既存テストの削除・無効化・改名・緩和や本体へのテスト用挙動の追加を禁止。

## Review Focus

表示内容と操作先、連打・キャンセル・小さい画面・文字拡大、非表示での二重購読や毎フレームの余計な再描画を考慮する。コード変更は許可箇所だけ。UIの作成・レビューではAGENTS.mdに従いProduct Designの既存画面と採用済みデザインを前提とする。新しい案出しや外部公開、モックの作り直しは不要。質問不要。指示外の変更はせず報告。標準の読み取り、編集の機能、末尾に明記された実行許可コマンドのみ使う。シェルでコードを書き込まない。司令塔が差分レビュー・検証する。実行したこと、未検証、決めたことを日本語で報告。

## 司令塔のみが実行する検証

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.BoardQuickActionsTest'`

## 変更できるファイル
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardQuickActions.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardQuickActionsTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
