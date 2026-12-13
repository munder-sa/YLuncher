最初に `tasks/RULES.md` を読み、従う。

# Task 406　広告・動画・ホームの歌詞修正を確認するv4.0.2-beta1の版設定

GT8Dで確認するため、app と panelhost が共有する gradle.properties の ylVersionCode=121 を 122、ylVersionName=4.0.1 を 4.0.2-beta1 にする。変更はこの2行に限定し、行順や他の行・改行・ビルド設定・依存関係・署名・権限は変えない。ビルドと署名照合は司令塔が統合後に別途行う。正式化・公開はしない。

## Global Constraints / Review Focus

起点は v4.0.1 と同じ本体（f3550f1）。ユーザー依頼は広告・動画・ホームの歌詞に限定。実装担当は指示書とallowの範囲で、標準の読み取りと編集だけを行う。実行テスト/ビルドは司令塔が担当。実機・Git更新・公開・外部通信・署名・権限・依存・永続設定・診断ログ・分割や起動の動作に手を入れない。UIの作成・デザイン変更なし。既存の音楽アプリ選択、操作先、シーク・お気に入りの照合、キャッシュと再試行、元のメタデータ・表示、同じ歌詞の連続、表示中だけの購読、歌詞OFF、キャンセルと古い通知の拒否を守る。IPC・監視・メタデータ再読・歌詞の取得先や取得処理・タイマーを増やさない。アプリにテスト専用コード不可。既存テストの削除・弱体化・改名・スキップ・期待変更は禁止。実行したこと、未検証と決めたことを日本語で報告。

## 司令塔が別途実行する検証（実装担当は実行しない）

- `/home/munde/tools/gradle-run.sh -Pkotlin.compiler.execution.strategy=in-process :app:assembleRelease :panelhost:assembleRelease`

## 変更できるファイル
write gradle.properties

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
