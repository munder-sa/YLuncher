最初に `tasks/RULES.md` を読み、従う。

# Task 307 正常な設定の1世代退避・復旧

config.json の正常な旧版1世代を同じ内部ディレクトリの config.last-good.json に維持。初回正常読込で有効な退避がなければ作成し、以降はDataStoreの実際の変更時のみ更新前の正常な設定を退避。resolve 前の生データを使い未インストールの設定も残す。明示 reset 後に古い設定を復活させない。既存 config.bak.json（破損退避）、config-v2-backup.json（移行用）、last_set_index.txt と混同しない。
- DataStore の直列化・IO 内で実施、メインの追加I/Oを避ける。正当性を ConfigCodec で確認し、同ディレクトリに一時書き込み、同期と検証後に原子的置換。退避失敗時も正常な本体・既存退避と通常の設定変更を守る。コルーチンの取消を握り潰さない。新しい常駐・外部保存・内容ログなし。
- 破損時は既存の壊れたファイル退避を可能な限り維持、正常な退避を優先して復旧。退避も壊れている/なければ従来の既定値。初回インストール・移行・未対応バージョンの既存仕様を維持。設定本体がない場合の新規初期化は既存通り。実機データに触れず一時ディレクトリのテストで正常→更新→破損と再生成、重複保存回避、退避書込失敗、退避破損、reset、旧版移行を検証。

## Global Constraints / Review Focus
docs/superpowers/plans/2026-12-12-speed-stability.md の制約を守る。新規依存・常駐・UI変更・期限短縮なし。Direct 13秒超の待機、取消・遅着・リンク・PiP・左右と比率・復元を維持。既存テストを弱めない。Git更新・実機操作なし。

## 変更できるファイル
app/src/main/java/com/gt8d/launcher/config/ConfigRepository.kt
app/src/test/java/com/gt8d/launcher/config/ConfigRepositoryTest.kt

## 使ってよいコマンド
/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest --tests 'com.gt8d.launcher.config.*'

変更後1回、失敗修正時のみ再実行。結果件数・決めたことを日本語で報告。
