# GT8D の動画・音楽判定調査（2026-12-12 JST）

Android 15、YLuncher 3.1.3（版106）。ユーザーが選んだ通常曲、PV、Netflix 本編、TVer 本編、U-NEXT 本編を各1件、再生中と一時停止中に測定した。現在の Android アプリの動作は変更していない。以下は新しいパネルの設計材料で、分割表示での自動切替は未実装。

## 実測

| 対象 | 再生時の画面 | MediaSession の状態 | Media3 の種別 | Apple の種別 | 音声出力側の種別 |
|---|---|---|---|---|---|
| Apple Music 7.0.3 通常曲 | MainActivity | PLAYING → PAUSED | 1 | 1 | UNKNOWN |
| Apple Music 7.0.3 PV | FullScreenVideoActivity | PLAYING → PAUSED | 1 | 2 | UNKNOWN |
| Netflix 9.72.0 build 3 64377 | PlayerActivity | PLAYING → PAUSED | キーなし | 対象外 | MOVIE |
| TVer 7.4.1 | MainActivity | 両方で対象セッションなし | 取得不可 | 対象外 | MOVIE |
| U-NEXT 26.8.0 | MainActivity | PAUSED → PLAYING → PAUSED、再生画面を閉じると消失 | キーなし | 対象外 | UNKNOWN |

- Apple Music（23:02〜23:06）。`com.apple.android.music.playback.metadata.MEDIA_ITEM_TYPE` は Long 型で通常曲が 1、PV が 2。一時停止時も維持。両方とも `androidx.media3.session.EXTRAS_KEY_MEDIA_TYPE_COMPAT` は Long の 1、`METADATA_KEY_STREAM_TYPE` は Long の 4。共通の音声種別と Media3 の値だけでは区別できなかった。PV 停止後も映像デコーダが残った。
- Netflix（23:06〜23:08）。起動・ホーム画面で Netflix のアクティブセッションなし。本編で `com.netflix.mediaclient` の再生状態とタイトル、長さあり。セッション側の音声種別は UNKNOWN、音声出力側は MOVIE。ホームでも MOVIE の出力が idle の例があり、種別だけで再生中と決めない。
- TVer（23:09〜23:10）。`jp.hamitv.hamiand1` の映像デコーダと SurfaceView があり、本編の音声出力は started → paused。同時に `getActiveSessions` が返した調査対象は停止中の Netflix と Apple Music だけ。TVer の再生操作を他アプリに送る危険がある。広告中と本編の境界は未確認。
- 再生中の対応操作フラグは通常曲 7340027、PV 7339995、Netflix 875。今回の PV は「次へ」、Netflix は「前へ」が含まれない。作品ごとの [PlaybackState.getActions](https://developer.android.com/reference/android/media/session/PlaybackState#getActions()) を参照する。各ボタンの実行結果は未検証。

### U-NEXT 追加調査（23:12〜23:15）

- `jp.unext.mediaplayer` は本編再生中も一時停止中も `MainActivity`。タイトル、総時間、再生位置を取得でき、位置の進行も確認。MediaSession と音声出力はともに UNKNOWN。音声種別に依存せずパッケージと再生状態で判定する。
- 再生中は 7339995、一時停止中は 7339997。今回の作品は「次へ」が含まれず、シークは対応フラグあり。メディアボタンの操作先と現在の状態を毎回照合し、`cmd media_session dispatch` で pause → play → pause の3回とも期待どおりに状態遷移。シークと前後の作品への移動は試していない。
- 一時停止後に「戻る」を1回実行。約2秒後には同じ MainActivity のまま U-NEXT のセッションと映像の SurfaceView が消え、約20秒後もセッションなし。停止中の Netflix と Apple Music は残った。戻り先が一覧か作品詳細かは判別できていない。再生を閉じた後は他アプリの停止中の操作を表示しない。

## 推奨する判定順

1. 直近の実際の画面配置と再生中のセッションを照合する。複数の候補からは再生中を優先。別アプリの停止中セッションを現在の操作先とみなさない。
2. Apple Music のみ上記の独自キーをメタデータ更新時に読む。1 は音楽、2 は動画の候補。未知値や欠落時は音楽を既定にして手動切替を許す。Netflix または U-NEXT が動画を再生中なら小型プレーヤー。同じ再生対象の一時停止中は配置を維持する。
3. TVer が表示中で対応セッションがなく、他の再生中セッションもなければウィジェットを優先する。停止中の別アプリのボタンは表示しない。TVer の一覧を見ながら別の音楽が再生中なら音楽を優先する。操作ボタンなしの表示は、TVer の再生を断定しなくても実現できる。
4. 通常アプリからの音声再生情報は補助候補。[Android 15 の公開用コピー](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/media/java/android/media/AudioPlaybackConfiguration.java#L363-L399)はコンテンツの種類を残し、アプリを識別する UID を消す。[公開用の対象はアクティブな出力のみ](https://github.com/aosp-mirror/platform_frameworks_base/blob/android-15.0.0_r1/services/core/java/com/android/server/audio/PlaybackActivityMonitor.java#L736-L748)。ADB と同じ粒度でアプリを特定できるとは限らない。常時の dumpsys や画面監視は採用しない。

## 計測方法と限界

ADB の `dumpsys media_session`、`dumpsys audio`、`dumpsys window`、`dumpsys SurfaceFlinger --list`、`dumpsys media.resource_manager`、`ps`、GT8D タグのキー名を照合。既存ログはキー名のみのため、端末のシェルで一時的に独立した Java ツールを起動し、初回は対象3アプリ、追加調査は U-NEXT のみに限定して種別、型、状態、操作フラグ、タイトルと長さの有無を確認。作品名や個別 ID、認証情報は記録しない。端末上のツールは各回とも削除・不在確認済み。

自動判定の精度やアプリ更新後の互換性は未評価。次の確認候補は複数の曲・PV、音楽から PV への連続再生、分割状態での一覧・広告・本編、YLuncher 自身の権限での取得。Apple の独自値は今回の観測に限り、公開仕様として扱わない。
