. /data/local/tmp/split.sh
hx(){ screencap /data/local/tmp/r.raw; dd if=/data/local/tmp/r.raw of=/data/local/tmp/row.bin bs=16 skip=230401 count=480 2>/dev/null; od -An -tu1 -v -w4 -j2800 -N1280 /data/local/tmp/row.bin | awk '{x=700+NR-1; if($1>220&&$2>220&&$3>220) printf "%d ",x} END{print ""}'; }
bb(){ am stack list | grep -E "taskId=.*visible=true" | grep -vE "1920,954\]" | sed -E "s/.*bounds=\[0,0\]\[([0-9]+),.*/L=\1/" | grep L= | head -1; }
ex(){ for p in $(am stack list | grep -E "taskId=.*visible=true" | grep -v "\[0,0\]\[1920,954\]" | sed -E "s/.*taskId=([0-9]+).*/\1/" | head -1); do $W exitSplitScreen $p >/dev/null; done; sleep 1.5; }
SW=${SW:-576}
for k in 1 2 3; do
  ex; split $MU $MA >/dev/null; sleep 2
  echo "#$k split: $(bb) handle=$(hx)"
  input tap 960 477; sleep 1; echo "#$k tap: handle=$(hx)"
  input swipe 775 477 $SW 477 ${DUR:-800}; sleep 1.5; echo "#$k fix-swipe->$SW: $(bb) handle=$(hx)"
  input swipe 775 477 700 477 800; sleep 1.5; echo "#$k check-75: $(bb) (origin768なら約707)"
done
echo "sysui pid $(pidof com.android.systemui)"
