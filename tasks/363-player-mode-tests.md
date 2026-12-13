最初に `tasks/RULES.md` を読み、従う。

# Task 363 通常・拡大・歌詞の曲送り検証

同じ音楽アプリで通常曲→別の通常曲（同名別ID、曲戻し、自動送りを含む）のとき、ユーザーの選択した通常（ウィジェットあり）、拡大ジャケット、拡大歌詞のいずれも維持。拡大は分割側のMusicBoard内だけで現在の音楽アプリ単位にremember。動画・待機・別アプリでは解除し、再タップや戻るも有効。ホームは従来通り音楽を常時拡大。曲ごとのBoardPlayerのkey(itemKey)、シークやタップの失効、歌詞の取得元照合は維持し旧曲を引き継がない。拡大＋歌詞オンで歌詞対象曲の場合、照合待ちで一時的にLyricsState.Offが届いてもジャケットモードに一瞬戻さず、歌詞欄で既存Loading表示を使う（表示側のみ。boardLyricsの照合・戻り値を変えず、Offの間は前曲の文言を出さない）。本物のMissing/Offline/Failedや対象外では既存の案内・代替表示と歌詞オンの設定を保ち、次の対象曲で自動表示。

テスト担当。2026-12-13にユーザーがtasks/RULES.md第4項の例外を明示承認。以下3テストで曲が変わったとき拡大が解除される期待だけを新仕様に合わせて維持の検証に置き換える。MusicBoardTest.expansionEndsOnRetapBackItemChangeAndVideo、BoardPanelBindingTest.bufferingCancelsDragButOnlyAnotherSongResetsExpansionOnRecovery、expansionUsesItemButDragRequiresOriginalSendKey。3件とも既存の他の検証は維持、テスト名は誤解を避ける名称へ更新可。末尾の動画移行は拡大中から検証を維持。同名で異なる曲ID時、ドラッグ中の曲変更でも指を離して送信せず、新曲の新しいドラッグは送信。新規テストで曲送り・戻し・自動送り相当を想定し、通常のまま、拡大ジャケットのまま、歌詞ONで前曲→Off→Loading→次曲同期または平文、歌詞欠損→次曲復帰、ジャケットに戻した後、異なるアプリ・待機時の解除を検証。歌詞の照合は変更しないこと。UIの現行コードは変更前。362が別作業場所で実装、タスク内での実行なし。

## Global Constraints / Review Focus

2026-12-13 β10。曲送り・戻し・自動送り中に同一音楽アプリのボードの通常・拡大ジャケット・歌詞モードを保つ。新旧曲の操作・描画・歌詞を混同しない。戻る・手動解除・待機・動画やアプリ変更時の既存挙動を維持。Kotlin / Jetpack Compose。既存UIの動作変更のみで再デザインなし。UIはProduct Designの案内に従う。設定形式3・ホーム・旧パネル・中継・分割・安全復旧・72dp操作・左右ドック・権限を維持。新しい永続化・依存・外部送信・メディア監視・同期照会・ログ出力を追加しない。位置や操作先の照合、更新周期、表示中だけの購読を守る。テストの削除・緩和は禁止。Git更新・実機操作・公開・範囲外の変更は不可。司令塔が統合とテスト・ビルドを行う。決めたこと・未検証を含め日本語で報告。

## 変更できるファイル
write app/src/test/java/com/gt8d/launcher/ui/panel/MusicBoardTest.kt
write app/src/test/java/com/gt8d/launcher/ui/panel/BoardPanelBindingTest.kt

## 使ってよいコマンド
追加なし。標準の読み取りのみ。
