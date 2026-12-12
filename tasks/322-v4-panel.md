最初に `tasks/RULES.md` を読み、従う。

# Task 322 分割専用の3タブ・固定ドックと再生の接続

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

②③の統合。先行実装を確認した上で以下を実装。再生判定/設定形式/分割方式/ボード本体の再実装や別デザイン作成は不要。確認済みの横長モックの数値は下記を優先。
- PanelActivityから明示的な新しい引数（PanelScreenのonLaunchAppの前、既定false）を渡し、同ActivityかつinSplitかつconfig.boardEnabledのときだけ新しい表示。ホームは広狭共そのまま。旧PanelView、旧PanelContentと既存テスト・呼出は互換。新UIでもアプリ一覧表示/閉じる/長押し設定、権限不足の案内（全タブ）、歌詞の切替、追加、セット起動中ガードを維持。PanelScreenを肥大化させず新しいファイルに切り出す。
- 新BoardPanelContentは既存PanelContentに倣い外側7dp余白と間隔、背景BoardBackground、登録済のDockは外端に固定、左設置でDockのみ左へ（中身はLTR）、残りに上部コンテンツと下部横3等分のタブ「ボード／アプリ／セット」。高さ72dp以上のタブ、アイコン＋文字と丸みのある選択表示、白とコーラル#FF846B、選択状態とテストタグ。アプリとセットは残りを広くIconGridとPanelSetCardsに使用、前後ページ、編集、空状態、起動を維持。最小506×641dp、広い比率対応。初回アイコンはinitialIconPlanを拡張し新UIの選択タブの必要分＋Dock/設定を優先し他は既存の遅延要求。ボードの待機時はidleApp、従来とHomeは不変。
- BoardTabはconfig.boardTab。明示切替のみconfig.updateで変更分だけ保存、同値は0回、連続選択が逆転しないよう直列化、保存失敗時に選択と実設定を合わせ再試行可とする。キャンセルは再送出。旧PanelViewを更新しない。再生変化では切替・保存しない。
- 新ボードが実際に見える間だけVisibleUiEffectでMediaWatcher.boardPlayback(this, AppGraph.runner.panelPartner.value)を1つ作り同じスコープでpanelPartnerをcollectしてupdatePartner。stateをUIに反映。非表示で解除、旧画面/ホーム経路のnowPlaying等は変更しない。非表示タブの位置/天気の周期更新なし。500msの位置はrememberPanelPlaybackPosition、再描画は位置に関係する箇所だけ。歌詞は同じ曲が従来の取得元と一致時のみ、他曲の歌詞を出さない。
- MusicBoard(state,actions,video,capabilities,itemKey) に BoardPlaybackState.nowPlaying, BoardKind.Video、対応操作をBoardControlsに変換、Favorite未対応/hold中はhasFavorite=false。タップ/シークは表示時のBoardPlaybackKeyとBoardActionで同じ購読のsendへ限定し、キーなし・非対応時は一切送らない。旧MediaWatcherの汎用送信へフォールバック禁止。拡大状態が一時停止やアート変化で消えず、シーク中の曲変更/再登録等で別対象に送信しないこと。音量・動画画像・仮データなし。
- 新規テストで分岐（ホーム/従来/新/分割外）、3タブ・同値・保存復元・再生で奪わない・左右Dockの操作・権限案内・アイコン優先・対応操作・非表示時を確認。既存のテストは変更しない。先行タスク320,321はビルド前なので先行ファイルにコンパイルエラーやテスト失敗が出たら、この範囲なら修正、範囲外は原因を特定し報告。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelActivity.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/PanelScreen.kt
write app/src/main/java/com/gt8d/launcher/ui/panel/InitialIconPlan.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelContent.kt
create app/src/main/java/com/gt8d/launcher/ui/panel/BoardPanelBinding.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelContentTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt
create app/src/test/java/com/gt8d/launcher/ui/panel/BoardIconPlanTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.ui.panel.*' --tests 'com.gt8d.launcher.sets.*'
