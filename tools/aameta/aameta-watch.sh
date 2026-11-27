#!/system/bin/sh
# aameta-watch — MainAiBox の MediaInfo ログを読み、CQ5 の時点(sendCQCmd=true)で 1 組そろえて aameta send で車へ送る (Task 273)。
# MainAiBox は変わった項目だけ AT#CQ を送るが、ログの "reportMediaInfo duration=…" 行は毎回 4 項目そろっているので、それを保持する。
# 使い方(root): sh aameta-watch.sh   (止めるときは kill。何も書き換えない)
AAMETA=${AAMETA:-/data/local/tmp/aameta}
have=0 sent_conn= src_key= last_st= last_pos=0
POS_SEC=${POS_SEC:-1} # 再生中に再生位置を送り直す間隔(秒)。MainAiBox の isPlay 行が毎秒なので 1 で毎秒

send_now() {
    out=$("$AAMETA" send "$title" "$artist" "$album" "$duration" 2>&1)
    rc=$?
    log -t AAMeta "send rc=$rc why=$1 $out"
    [ $rc -eq 0 ] && sent_conn=$("$AAMETA" conn)
    send_source
}

# 純正は Source に固定の "YouTube Music" を送るので、再生中のアプリ名に差し替える(同じ名前・同じ接続なら何もしない)
send_source() {
    # 再生中のアプリ。無ければ一時停止中のアプリ(名前だけ書き換えておけば、再生開始時に純正が正しい名前で送る)
    st=$(dumpsys media_session | awk '/package=/{p=$1; sub("package=","",p)} /state=PlaybackState \{state=PLAYING/{print "play " p; exit} /state=PlaybackState \{state=PAUSED/{if(!q)q=p} END{if(q)print "pause " q}' | head -1)
    pkg=${st#* }
    [ -n "$st" ] || return
    case "$pkg" in
    com.apple.android.music) name="Apple Music" ;;
    com.google.android.apps.youtube.music) name="YouTube Music" ;;
    com.google.android.youtube|app.morphe.android.youtube) name="YouTube" ;;
    com.spotify.music) name="Spotify" ;;
    com.amazon.mp3) name="Amazon Music" ;;
    *) name=${pkg##*.} ;; # shortcut: 表にないアプリはパッケージ名の末尾。増えたら表に足す
    esac
    key="$name@$sent_conn"
    [ "$key" = "$src_key" ] && return
    out=$("$AAMETA" source "$name" 2>&1)
    rc=$?
    log -t AAMeta "source rc=$rc pkg=$pkg $out"
    [ $rc -eq 0 ] && src_key=$key && last_st= # 名前が変わったら次の isPlay の行で状態も送り直す
}

# 純正は再生の開始で STOPPED、停止で PAUSED を送るので止めてあり(aameta source)、状態と位置はここから送る
send_state() {
    out=$("$AAMETA" state "$1" "$2" 2>&1)
    rc=$?
    [ "$1" != "$last_st" ] && log -t AAMeta "state rc=$rc $out" # 位置だけの送り直しは記録しない
    [ $rc -eq 0 ] && last_st=$1 && last_pos=$2
}

# -T 1: 起動前の古いログは使わない(前の曲が混ざらない)
logcat -v raw -s MediaInfo:D -T 1 | while IFS= read -r line; do
    case "$line" in
    "reportMediaInfo duration="*)
        # shortcut: 曲名などに「空白2つ+album=」等が入ると崩れる。実害が出たら MainAiBox 側の値を直接取る方式へ
        rest=${line#reportMediaInfo duration=}
        duration=${rest%%  title=*}; rest=${rest#*  title=}
        title=${rest%%  album=*};    rest=${rest#*  album=}
        album=${rest%%  artist=*};   artist=${rest#*  artist=}
        have=1 ;;
    "reportMediaInfo totalLen="*"sendCQCmd=true")
        [ $have -eq 1 ] && send_now cq5 ;;
    "reportMediaInfo totalLen="*"sendCQCmd=false")
        # つなぎ直し・初回・前回送れなかったときだけ送る(毎秒は送らない)
        if [ $have -eq 1 ] && conn=$("$AAMETA" conn) && [ "$conn" != "$sent_conn" ]; then send_now reconnect; fi ;;
    "reportMediaInfoCr"*"isPlay="*)
        # 例: reportMediaInfoCr======== isPlay=true  position=44661(ミリ秒)。毎秒来る
        pos=${line##*position=}; pos=$(( ${pos%%[!0-9]*}0 / 10000 ))
        case "$line" in *isPlay=true*) st=2 ;; *) st=3 ;; esac
        if [ "$st" != "$last_st" ] || [ $pos -lt $last_pos ] || { [ $st -eq 2 ] && [ $((pos - last_pos)) -ge $POS_SEC ]; }; then
            send_state $st $pos
        fi ;;
    esac
done
