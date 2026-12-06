. /data/local/tmp/split.sh
ws(){ dumpsys activity service com.android.systemui/.SystemUIService WMShell "$@"; }
dv(){ dumpsys input | grep -E "StageCoordinatorSplitDivider\}, id=[0-9]+, displayId=0" | head -1 | sed -E 's/.*frame=\[([0-9]+),.*/\1/'; }
lw(){ am stack list | grep -E "taskId=.*visible=true" | grep -E "bounds=\[0,0\]" | grep -vE "1920,954\]" | head -1 | sed -E 's/.*bounds=\[0,0\]\[([0-9]+),.*/\1/'; }
lpk(){ am stack list | grep -E "taskId=.*visible=true" | grep -E "bounds=\[0,0\]" | grep -vE "1920,954\]" | head -1 | sed -E 's/.*: ([^/]+)\/.*/\1/'; }
idle(){ dd_=$(ws | grep -A1 -E "Pending Transitions:|Ready-during-sync Transitions:|Track #"); [ "$(echo "$dd_" | grep -c ' none$')" -ge 2 ] || return 1; echo "$dd_" | grep "active=" | grep -vq "active=null" && return 1; [ "$(dumpsys SurfaceFlinger --list | grep -c ScreenshotUtils)" = "0" ]; }
waitidle(){ nn=0; ok=0; while [ $nn -lt 60 ]; do if idle; then ok=$((ok+1)); [ $ok -ge 2 ] && return 0; else ok=0; fi; sleep 0.1; nn=$((nn+1)); done; return 1; }
waitlog(){ nn=0; while [ $nn -lt 30 ]; do logcat -d | grep -q "splitSwitching onAnimationEnd mDividePosition=$1" && return 0; sleep 0.1; nn=$((nn+1)); done; return 1; }
exs(){ for tk in $(am stack list | grep -E "taskId=.*visible=true" | grep -v "\[0,0\]\[1920,954\]" | sed -E "s/.*taskId=([0-9]+).*/\1/" | head -1); do ws splitscreen exitSplitScreen $tk >/dev/null; done; waitidle; sleep 0.5; }
PID0=$(pidof com.android.systemui)
for rep_ in 1 2; do for rr in 2:3 3:2 1:1 3:7 7:3; do
  a_=${rr%:*}; b_=${rr#*:}; tt=$((1920*a_/(a_+b_))); rv=$((1905-tt))
  exs; s0=$(date +%s%N); setprop persist.splitscreen.percent "$rv:$((1920-rv))"; split $MA $MU >/dev/null
  nn=0; while [ "$(lw)" != "$rv" ] && [ $nn -lt 40 ]; do sleep 0.1; nn=$((nn+1)); done
  waitidle || { echo "$rr enter-not-idle"; continue; }; s1=$(date +%s%N)
  logcat -c; ws splitscreen switchSplitPosition >/dev/null; waitlog $tt || { echo "$rr sw-nolog L=$(lw)"; continue; }; waitidle || { echo "$rr sw-not-idle"; continue; }; s2=$(date +%s%N)
  setprop persist.splitscreen.percent $rr
  L=$(lw); D=$(dv); K=$(lpk)
  hx=$((D+35)); if [ $tt -lt 960 ]; then to=$((hx+75)); ex_=$((tt+61)); else to=$((hx-75)); ex_=$((tt-61)); fi
  input swipe $hx 477 $to 477 2000; sleep 1.2; waitidle; L2=$(lw)
  st=OK; [ "$L" = "$tt" ] && [ "$D" = "$((tt-28))" ] && [ "$K" = "com.apple.android.music" ] || st=NG; [ "${L2:-0}" -ge $((ex_-3)) ] && [ "${L2:-0}" -le $((ex_+3)) ] || st="$st/originNG"
  echo "#$rep_ $rr $st L=$L dv=$D left=$K splitToIdle=$(( (s1-s0)/1000000 ))ms switch=$(( (s2-s1)/1000000 ))ms drag->$L2(exp $ex_)"
  [ "$(pidof com.android.systemui)" = "$PID0" ] || { echo "SYSUI RESTARTED"; exit 1; }
done; done
echo "sysui same: $PID0"
