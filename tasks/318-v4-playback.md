最初に `tasks/RULES.md` を読み、従う。

# Task 318 分割ボード専用の再生判定と誤操作防止

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

計画3節に沿ってメディア部分のみ。既存の MediaWatcher.nowPlaying, pickSession とその消費者の選定・挙動は維持。MediaSessionCache の既存監視イベントだけからパネル専用の軽量な候補を取得し、別の純粋な判定ロジックとボード用 API を追加。相手pkgは後続の統合側が渡す。UIやSetRunnerは変えない。別途セッションを登録・再読込せず、追加の監視やタイマーはボードの購読中だけ。全体問い合わせ・ネットワーク・曲情報のログ追加なし。
- 出力は music/video/操作先なしの判別、既存の NowPlaying、対応操作（前後/再生/停止一時停止/兼用/シーク/お気に入り）、セッションと項目を区別できる一時キーを含める。外部から partnerPkg: String? と購読スコープを渡せる形とし、後続 UI で呼ぶ正確な署名と使い方を報告。実装は既存を活かし小さく。メタデータの独自 Long 読取りはApple限定、未知値は音楽、既存の歌詞IDを保つ。YouTube/Morphe・Netflix・U-NEXT・Apple PV・TVer・Spotify・未知の分類は計画通り。
- 表示対象選定・送信は同一対象に限定し、表示後の別曲や別セッションへの差替え、消失、非対応、古いシークの操作は送信しない。選択コントローラがホーム用と異なっても正しく処理。広告/バッファ同一対象なら操作を止め配置を保ち、欠落は最大500msの取消可能な猶予。別候補の再生、停止、権限喪失には即時追従。相手変更と一時停止が絡む場合・TVerから裏の停止済みへ戻るケースを重視。
- 純粋な判定テストとキャッシュ/操作テストを加える。対象5場面、Morphe、YouTube Music誤分類回避、同一pkgの別session、複数候補、遅着/失効、曲替わり、前後ビット、シーク中変化、非対応、破棄/再生成、既存の選択と歌詞への影響を検証。新たなファイル名は下記。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/media/MediaWatcher.kt
write app/src/main/java/com/gt8d/launcher/media/MediaSessionCache.kt
write app/src/main/java/com/gt8d/launcher/media/NowPlaying.kt
write app/src/main/java/com/gt8d/launcher/media/LyricsMetadataProbe.kt
create app/src/main/java/com/gt8d/launcher/media/BoardPlayback.kt
create app/src/main/java/com/gt8d/launcher/media/BoardPlaybackPolicy.kt
create app/src/test/java/com/gt8d/launcher/media/BoardPlaybackTest.kt
create app/src/test/java/com/gt8d/launcher/media/BoardPlaybackPolicyTest.kt
write app/src/test/java/com/gt8d/launcher/media/MediaWatcherTest.kt
write app/src/test/java/com/gt8d/launcher/media/NowPlayingTest.kt
write app/src/test/java/com/gt8d/launcher/media/LyricsMetadataProbeTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.media.*'
