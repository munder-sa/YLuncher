WS="dumpsys activity service com.android.systemui/.SystemUIService WMShell"
dv(){ dumpsys input | grep -E "StageCoordinatorSplitDivider\}, id=[0-9]+, displayId=0" | grep -v NOT_VISIBLE | head -1 | sed -E 's/.*frame=\[(-?[0-9]+),.*/\1/'; }
vis(){ am stack list | grep -E "taskId=.*visible=true" | sed -E 's/.*taskId=([0-9]+): ([^/]+).* bounds=\[([0-9]+),0\]\[([0-9]+),.*/\2:\3-\4/' | tr '\n' ' '; }
now(){ date +%s%3N; }
rec(){ am start -f 0x10008000 -n com.android.launcher3/com.android.quickstep.RecentsActivity --es setting_key_split_screen_l $1 --es setting_key_split_screen_r $2 >/dev/null 2>&1; }
exs(){ for tk in $(am stack list | grep -E "taskId=.*visible=true" | grep -v "\[0,0\]\[1920,954\]" | sed -E "s/.*taskId=([0-9]+).*/\1/" | head -1); do $WS splitscreen exitSplitScreen $tk >/dev/null; sleep 1; done; }
waitL(){ for i in $(seq 60); do am stack list | grep -E "taskId=.*visible=true" | grep -E "$1/" | grep -qE "bounds=\[0,0\]\[$2," && return 0; sleep 0.1; done; return 1; }
go(){ # label ratio W left right
  setprop persist.splitscreen.percent $2; t=$(now); exs; t1=$(now); rec $4 $5; waitL $4 $3 && r=ok || r=NG; t2=$(now); sleep 1
  echo "$1 $r exit=$((t1-t))ms split=$((t2-t1))ms | $(vis) dv=$(dv)"; }
P0=$(pidof com.android.systemui)
go "1 Settings|Maps 2:3(Settings冷)" 2:3 768 com.android.chrome com.google.android.apps.maps
go "2 Maps|Music 3:2" 3:2 1152 com.google.android.apps.maps com.apple.android.music
go "3 Music|Settings 1:1" 1:1 960 com.apple.android.music com.android.chrome
go "4 Music|Maps 3:7" 3:7 576 com.apple.android.music com.google.android.apps.maps
go "5 Maps|Settings 7:3" 7:3 1344 com.google.android.apps.maps com.android.chrome
echo "-- 分割中に閉じずに別の組(Settings|Music 2:3)"; setprop persist.splitscreen.percent 2:3; rec com.android.chrome com.apple.android.music; sleep 3; echo "  $(vis) dv=$(dv)"
D=$(dv); [ -n "$D" ] && { x=$((D+35)); input swipe $x 477 $((x+75)) 477 2000; sleep 1.2; echo "  drag+75: $(vis)"; }
echo "sysui $P0 -> $(pidof com.android.systemui) launcher=$(pidof com.android.launcher3)"
