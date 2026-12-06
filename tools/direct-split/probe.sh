W="dumpsys activity service com.android.systemui/.SystemUIService WMShell splitscreen"
row(){ am stack list | grep -E "taskId=[0-9]+: $1/" | head -1; }
tid(){ row "$1" | sed -E "s/.*taskId=([0-9]+).*/\1/"; }
full(){ row "$1" | grep -q "bounds=\[0,0\]\[1920,954\]"; }
b(){ am stack list | grep -E "taskId=.*visible=true" | sed -E "s/.*taskId=([0-9]+): ([^/]+).* bounds=([^ ]+).*/  \1 \2 \3/"; }
split(){ # $1=left comp, $2=right comp
  t0=$(date +%s%N)
  for p in $(am stack list | grep -E "taskId=.*visible=true" | grep -v "\[0,0\]\[1920,954\]" | sed -E "s/.*taskId=([0-9]+).*/\1/" | head -1); do $W exitSplitScreen $p >/dev/null; done
  am start -n "$1" >/dev/null 2>&1; am start -n "$2" >/dev/null 2>&1
  lp=${1%%/*}; i=0; while [ $i -lt 40 ]; do L=$(tid $lp); [ -n "$L" ] && full $lp && full ${2%%/*} && break; sleep 0.1; i=$((i+1)); done
  if [ -n "$L" ] && full $lp; then $W moveToSideStage $L 0 >/dev/null; else echo "not ready"; fi
  t1=$(date +%s%N); echo "took $(( (t1-t0)/1000000 ))ms"; sleep 1; b; }
MU=com.apple.android.music/.common.MainActivity; MA=com.google.android.apps.maps/com.google.android.maps.MapsActivity
YT=$(cmd package resolve-activity --brief app.morphe.android.youtube | tail -1)
echo "[music|maps]"; split $MU $MA
echo "[youtube|maps]"; split $YT $MA
echo "[maps|music]"; split $MA $MU
