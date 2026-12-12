最初に `tasks/RULES.md` を読み、従う。

# Task 319 新パネル設定と従来表示への復帰

計画 docs/superpowers/plans/2026-12-12-v4-panel-redesign.md の①〜③承認済み。実測 docs/reviews/2026-12-12-panel-playback.md。担当は以下の範囲のみ。

## Global Constraints / Review Focus

担当は②のうち設定モデル、保存復旧、設定画面の切替スイッチだけ。新パネル自体とタブの消費側は別の担当。config/Model.kt に @Serializable enum class BoardTab { Board, Apps, Sets } を新設、LauncherConfig の最後に val boardEnabled: Boolean = false と val boardTab: BoardTab = Board を追加（既定値は BoardTab.Board と修飾）。CONFIG_VERSION=3、既存 PanelView.Apps/Sets と panelView の挙動は不変。ConfigCodecで追加項目だけ不正（未知値、型違い、null）の場合に当該項目のみ既定へ。未知項目、未来版、旧版移行、セットとアプリ、歌詞、バックアップの既存処理を保持。再生変化で設定を書かない。④の配置編集機能などはまだ不要。
- 設定 > パネルとホーム (ListsScreen) で「新しいパネル」のオン/オフを変更できるよう既存デザイン・Settings系UIを再利用。βでは既定オフ。オンで分割時にボードを使うことが分かる短い文言、オフで従来表示。リスト保存・ドック・ピッカー等に影響させず既存のonUpdateで他項目を保持。UIは既存の設定部品のみ、画像等は不要。
- 旧設定読込/往復/追加項目破損/従来タブ保持/バックアップ/スイッチの実操作をテスト。既存テストの強度を変えず追加。

Kotlin / Jetpack Compose の既存構成を尊重。機能・テストの削除や検証の緩和、無関係な整理、依存追加、Git更新、実機操作、公開、外部送信、他タスクの実装は禁止。分割/リンク/ホーム/歌詞/中継/安全復旧、設定互換性、最小タッチ72dp、表示中だけの購読、既存の高速化を維持する。UIは既に選択済みのデザインと指示を使い、案出しや再設計は不要。指示範囲を実際に実装し、最終報告に検証実数・決めたこと・未確認を日本語で残す。

## 変更できるファイル
write app/src/main/java/com/gt8d/launcher/config/Model.kt
write app/src/main/java/com/gt8d/launcher/config/ConfigCodec.kt
write app/src/main/java/com/gt8d/launcher/settings/ListsScreen.kt
write app/src/test/java/com/gt8d/launcher/config/ConfigCodecTest.kt
write app/src/test/java/com/gt8d/launcher/config/ConfigRepositoryTest.kt
write app/src/test/java/com/gt8d/launcher/settings/DailyScreensTest.kt
create app/src/test/java/com/gt8d/launcher/settings/BoardSettingsTest.kt
create app/src/test/java/com/gt8d/launcher/config/BoardConfigTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.config.*' --tests 'com.gt8d.launcher.settings.*'
