最初に `tasks/RULES.md` を読み、従う。

# Task 320 ボードの固定2枠と大小プレーヤーの Compose 表示

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

③の表示部品とテストのみ新規作成。別の担当がタブ/ドック/権限画面と状態接続を実装する。API契約は ui.panel 内の internal @Composable fun MusicBoard(state: PanelState, actions: PanelActions, video: Boolean, capabilities: BoardControls, itemKey: Any?, modifier: Modifier = Modifier) 。state.now が null なら待機。internal data class BoardControls(val play: Boolean, val pause: Boolean, val previous: Boolean, val next: Boolean, val seek: Boolean) を新設。お気に入りは now.hasFavorite。state.now, state.position, state.weather, lyrics と actions のみ利用し AppGraph やメディア監視へ直接接続しない。itemKey はセッションと曲を区別する不透明な一時キー、変化した時の古いシーク確定防止と拡大解除。位置更新ごとに時計やタイル・背景が再構成されないようにする。MediaAction を使用。
- デザインは選択済み。/mnt/f/YLuncher/docs/design/yluncher-split-board.html の右パネル（巨大な1行なので全文cat厳禁、参照できなければ下記で十分）。実機1920×954、238dpi、最小パネル幅753px=506dp。ドックとタブ控除後のボード表示領域 幅約405dp×高さ約545dp。広めの5:5/4:6や高さの変化・左右に対応。背景#09090E、丸みのある#20202Bの暗いタイル、白い大きな数字、コーラル#FF846Bの日付の曜日、7〜10dp間隔。過度なカード分割不要。安全余白と全操作72dp、動的な文字量で重ならず欠けない。既存の天気/時計/シーク/歌詞/アート処理を確認して再利用。Materialアイコンと既存の実素材、実際のアートを使用。新規画像生成不要。
- 音楽は上約68%に実ジャケットを全面クロップして暗い下部グラデーション、左上時刻、右上拡大アイコン、曲名/アーティスト、対応時のお気に入り、時間付きシーク、前・丸白の再生/一時停止・次を大きく。下約30%は天気と日付を並べる。拡大で下段を畳みボード内全面表示、戻る操作や再タップで復帰。同期歌詞と既存の切替を維持（少なくとも拡大中に使えること）。画像欠落時は暗色背景。アプリ起動は必要時のみ明確なタップ箇所に限定。動画と混同しない。
- 動画は上に大きな時計、中段に天気とカレンダー2枠、下約35%に動画タイトルとアプリ名等＋シーク＋操作、動画の画像は重ねない。タイトル未提供、非対応操作、長さ不明時を考慮。前後が無くても再生中央固定。待機時は同じ時計と2枠をゆったり表示し、既存の湿度・雨の見通し等を活用。天気未取得時は欠損表示。待機時の既存のidleApp起動導線を小さく残せる。音量、ナビ、外部ウィジェット、タイマー、編集と詳細(④)、固定サンプル数値は禁止。
- 各状態・画像無し・長文・操作制限・拡大と戻り・再生位置/シーク・日付天気・歌詞等の Compose テストを作成。tagと使い方を報告。並列Gradle上限のため今回は実行は統合時に行う。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

## 変更できるファイル
create app/src/main/java/com/gt8d/launcher/ui/panel/MusicBoard.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardPlayer.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardWidgets.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardWidgetsTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。ビルドとテスト実行は統合時に司令塔が担当。
