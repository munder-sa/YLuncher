最初に `tasks/RULES.md` を読み、従う。

# Task 321 確定した分割相手の通知とβ1共通版

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

①の分割相手通知のみに限定。sets/SetRunner に val panelPartner: StateFlow<String?> を公開（外部書き込み不可）。初期値null。分割成功したパネルのonSetReadyで有効な相手アプリのみ通知し、既存のpanelLaunchedが受理する相手交換で更新。既存のone-shot除外/左右入替を尊重。新セット開始から確定まで・失敗・終了・ホーム・中止等onSetEndedで無効化。lastOpenedPairに要求を書いた時点で確定させない。既存通信/照会/タイミング・ログや保存を変更しない。SetRunnerTestの既存テストを弱めず実イベントで遷移・未確定・相手変更・ホーム/失敗等を検証追加。統合時に利用する。
③の版は共通gradle.propertiesのみylVersionCode=107、ylVersionName=4.0.0-beta1へ。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/sets/SetRunner.kt
write app/src/test/java/com/gt8d/launcher/sets/SetRunnerTest.kt
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。ビルドとテスト実行は統合時に司令塔が担当。
