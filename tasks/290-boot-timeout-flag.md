最初に tasks/RULES.md を読み、従う。

# Task 290: 起動のタイムアウトをログの文字列で判定しない

## 問題
`AppGraph.kt`(380〜392行付近)は、`record` に `"boot_timeout"` が来たかを見て `deadlineReached` を立て、`goHome` で `runner.abortBootToHome(timedOut = deadlineReached)` に渡している。ログの文言を変えると、次回の純正ランチャーの暖機判定まで変わってしまう。`BootRunnerIntegrationTest.kt`(212〜220行付近)にも同じ判定が写してある。

## やること(挙動は変えない)
1. `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`: `goHome` の型を `(timedOut: Boolean) -> Unit` にする。`callGoHomeOnce(timedOut: Boolean)` で渡す。
   - `onTimeout()`: `timedOut = !cancelledDuringOpening`(今 `record("boot_timeout")` を呼ぶ条件と同じ)。`record("boot_timeout")` はログとして残す。
   - `onSplitAppeared()` の取消後の経路: `timedOut = false`。
   - 他に `callGoHomeOnce` を呼ぶ所があれば、今 `deadlineReached` になる値と同じ値を渡す。判断がつかなければ止めて報告する。
2. `app/src/main/java/com/gt8d/launcher/AppGraph.kt`: `deadlineReached` を消し、`goHome = { timedOut -> runner.abortBootToHome(timedOut = timedOut) }`、`record` は `DiagLog.d("Boot", msg)` だけにする。
3. テストは**型の変更に合わせる書き換えだけ**:
   - `app/src/test/java/com/gt8d/launcher/boot/BootSequenceTest.kt`: `goHome = { homed++ }` → `goHome = { homed++ }` が引数付きラムダとしてそのまま通るなら変えない。通らなければ `{ _ -> homed++ }`。
   - `app/src/test/java/com/gt8d/launcher/boot/BootRunnerIntegrationTest.kt`: 本体と同じく `deadlineReached` を消し、`{ timedOut -> runner.abortBootToHome(timedOut = timedOut) }` にする。`records` への追加は残す。期待値は変えない。
   - 新しいテストを1件だけ足してよい(`BootSequenceTest`): 「通常のタイムアウトでは `timedOut=true`、開く途中で取り消した後のタイムアウトでは `timedOut=false` が `goHome` に渡る」。

## 変えてよいファイル
- write: `app/src/main/java/com/gt8d/launcher/boot/BootSequence.kt`
- write: `app/src/main/java/com/gt8d/launcher/AppGraph.kt`
- write: `app/src/test/java/com/gt8d/launcher/boot/BootSequenceTest.kt`
- write: `app/src/test/java/com/gt8d/launcher/boot/BootRunnerIntegrationTest.kt`

## 検証(書かれたとおり実行)
`/home/munde/tools/gradle-run.sh :app:testDebugUnitTest --tests 'com.gt8d.launcher.boot.*'`

報告には、コマンドの成功/失敗とテスト件数・失敗件数を書く。
