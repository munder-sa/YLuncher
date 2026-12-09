# Task 298: 歌詞(LRCLIB)と天気の通信を、取消で実際に止める(3.1.1-beta2)

最初に `tasks/RULES.md` を読み、従う。次に `AGENTS.md`。
git のコミット・リセット・ブランチ操作はしない。adb は使わない。worktree のブランチ `codex/298-network-cancel` の中で作業する(司令塔が作成)。

## 背景(2026-12-09、ユーザー合意。Codex 相談 `.codex-bak/ask-20261209-110526-63007/` の H)
**挙げたこと以外は変えない**。

### 天気
- `weather/OpenMeteoClient.kt` の `fetchWeatherJson(url)` は `withContext(Dispatchers.IO)` の中で OkHttp の同期 `execute()` を使い、コルーチンの取消が通信に届かない(接続・読み取り各10秒)。旧画面が `WeatherRepository` の取得用 `Mutex` を持っている間、次の画面の取得が待つ。
- 直す: `fetchWeatherJson` だけを直し、本文を読み終えるまでの間にコルーチンが取り消されたら、その `Call.cancel()` を呼ぶ(例: `suspendCancellableCoroutine` + `enqueue`、または `invokeOnCancellation` で `cancel()`。OkHttp の既存の使い方に合わせ、新しい依存を足さない)。取消は `CancellationException` のまま投げ(`fetchOr` の既存の扱いで失敗として数えない)、通常の失敗は今までどおり `null`。Open-Meteo と Yahoo! の両方に効く。

### 歌詞(LRCLIB)
- `media/lyrics/LrclibClient.kt`: `fetch`・`request`・`search` と `HttpTransport.get` が同期で、5xx の再試行待ちと検索前の待ちが `Thread.sleep`(`sleep` 引数)。曲送りで `collectLatest` が旧取得を取り消しても、通信と待ちが終わるまで止まらず、次の曲を遅らせる。
- 直す: `fetch` から `HttpTransport.get` までを `suspend` にし、待ちは `kotlinx.coroutines.delay` にする(テスト用の差し替え口は今の `sleep` 引数と同じ役割で残す。型は suspend にしてよい)。`UrlConnectionTransport` は、取消のときに接続を切る(既存の `AmllTransport.kt` の取消時の閉じ方に合わせる)。512 KiB の上限、`Retry-After`、通常の失敗の再試行の条件は変えない。取消を通常の失敗として数えたり、キャッシュに書いたりしない。
- 呼び出し元(`LyricsRepository.kt` の `withContext(io) { checkCurrent(); fetch(q) }`、`AppGraph.kt` の生成)は、suspend になったことに合わせるだけ。

## テスト
- 天気(`OpenMeteoClientTest` か `WeatherRepositoryTest`。`MockWebServer` などが既にあればそれを使う。無ければ既存のテストのやり方で、本文を保留する偽の通信を使う): 本文を保留したまま取り消すと、タイムアウトより前に通信が取り消され、例外は `CancellationException`。
- 歌詞(`LrclibClientTest`・`LyricsRepositoryTest`): ① 通信を保留したまま曲を替えると旧通信が閉じ、旧曲のキャッシュ書き込み 0 回、次の曲の取得が始まる ② 503 の再試行待ちの間に取り消すと、再要求と検索が 0 回。
- 既存のテストは、`suspend` になったことに合わせた呼び出し方(`runTest` など)の変更だけしてよい。期待値は変えない。

## 作る・変えるファイル(これ以外は変えない)
- `app/src/main/java/com/gt8d/launcher/weather/OpenMeteoClient.kt`
- `app/src/main/java/com/gt8d/launcher/media/lyrics/LrclibClient.kt`
- `app/src/main/java/com/gt8d/launcher/media/lyrics/LyricsRepository.kt`
- `app/src/main/java/com/gt8d/launcher/AppGraph.kt`(必要なときだけ)
- テスト: `app/src/test/java/com/gt8d/launcher/weather/OpenMeteoClientTest.kt`、`.../weather/WeatherRepositoryTest.kt`、`.../weather/YahooRainClientTest.kt`、`.../media/lyrics/LrclibClientTest.kt`、`.../media/lyrics/LyricsRepositoryTest.kt`

## 使ってよいコマンド(書かれたとおりに)
- `/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.weather.*' --tests 'com.gt8d.launcher.media.lyrics.*'`

## Review Focus
- 取消が CancellationException のまま伝わり、失敗の数え・キャッシュ・再試行に入らない。接続を必ず閉じる。

## 報告
変えたこと、実行したコマンドと件数・失敗数、**決めたこと**。
