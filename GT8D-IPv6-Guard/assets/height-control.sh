#!/system/bin/sh

exec >/dev/null 2>&1

[ "$#" = 1 ] || exit 40
case "$1" in apply|restore) action=$1 ;; *) exit 40 ;; esac

export LC_ALL=C
package=local.gt8d.ipv6guard
overlay=com.android.shell:YLuncherTop446
newline='
'

# mksh's printf can be external. Keep the captured text inside the shell
# until it is written to a pipe, including any trailing newlines.
write_text() {
    if [ -n "${BASH_VERSION-}" ]; then
        builtin printf '%s' "$1"
    else
        print -rn -- "$1"
    fi
}

check_device() {
    local value users entry

    value=$(getprop ro.product.device) && [ "$value" = lito ] || return 1
    value=$(getprop ro.product.model) && [ "$value" = 'Lito for arm64' ] || return 1
    value=$(getprop ro.build.version.sdk) && [ "$value" = 35 ] || return 1
    value=$(id -u) && [ "$value" = 0 ] || return 1
    value=$(am get-current-user) && [ "$value" = 0 ] || return 1

    users=$(cmd user list) || return 1
    case "$users" in "Users:$newline"*) ;; *) return 1 ;; esac
    entry=${users#*"$newline"}
    case "$entry" in *"$newline"*) return 1 ;; esac
    write_text "$entry" | grep -Eq '^[[:blank:]]*UserInfo\{0:[^{}]+\}([[:blank:]]+running)?[[:blank:]]*$'
}

check_apk() {
    local relative parent suffix paths

    case "$apk" in /data/app/*/"$package"-*/base.apk) ;; *) return 1 ;; esac
    relative=${apk#/data/app/}
    parent=${relative%%/*}
    suffix=${relative#"$parent/$package-"}
    suffix=${suffix%/base.apk}
    case "$parent" in ''|*[!A-Za-z0-9_~=-]*) return 1 ;; esac
    case "$suffix" in ''|*[!A-Za-z0-9_=-]*) return 1 ;; esac

    # Preserve the full pm output so extra records or blank lines cannot match.
    paths=$(pm path "$package" && write_text .) || return 1
    case "$paths" in "package:$apk."|"package:$apk$newline.") return 0 ;; esac
    return 1
}

parse_listing() {
    local line overlay_id seen=' ' listed_state=absent

    IFS= read -r line || [ -n "$line" ] || return 1
    [ "$line" = android ] || return 1
    while IFS= read -r line || [ -n "$line" ]; do
        case "$line" in
            '[x] '*|'[ ] '*|'--- android.auto_generated_characteristics_rro')
                overlay_id=${line#????} ;;
            *) return 1 ;;
        esac
        case "$overlay_id" in ''|*[!A-Za-z0-9_.:]*|:*|*:|*:*:*) return 1 ;; esac
        case "$seen" in *" $overlay_id "*) return 1 ;; esac
        seen="$seen$overlay_id "
        case "$line" in
            "[x] $overlay") listed_state=enabled ;;
            "[ ] $overlay") listed_state=disabled ;;
        esac
    done
    write_text "$listed_state"
}

read_state() {
    local listed expected name value

    listed=$(cmd overlay list --user 0 android) || return 1
    state=$(write_text "$listed" | parse_listing) || return 1
    expected=24.0dip
    [ "$state" != enabled ] || expected=0.0dip
    for name in status_bar_height_default status_bar_height_portrait; do
        value=$(cmd overlay lookup --user 0 android "android:dimen/$name") || return 1
        [ "$value" = "$expected" ] || return 1
    done
}

field_is() {
    local label value

    case "$1" in *:*) ;; *) return 1 ;; esac
    label=${1%%:*}
    case "$label" in *[!.[:space:]]*) return 1 ;; esac
    value=${1#*:}
    value=${value#"${value%%[![:space:]]*}"}
    [ "$value" = "$2" ]
}

parse_dump() {
    local line target=0 fabricated=0 default_idmap=0 portrait_idmap=0

    while IFS= read -r line || [ -n "$line" ]; do
        line=${line#"${line%%[![:space:]]*}"}
        line=${line%"${line##*[![:space:]]}"}
        case "$line" in
            mTargetPackageName|mTargetPackageName[!A-Za-z0-9_]*)
                [ "$target" = 0 ] && field_is "${line#mTargetPackageName}" android || return 1
                target=1 ;;
            mIsFabricated|mIsFabricated[!A-Za-z0-9_]*)
                [ "$fabricated" = 0 ] && field_is "${line#mIsFabricated}" true || return 1
                fabricated=1 ;;
        esac
        case "$line" in
            '0x01050304 -> dimension 0x00000001 (dimen/status_bar_height_default)')
                [ "$default_idmap" = 0 ] || return 1
                default_idmap=1 ;;
            '0x01050306 -> dimension 0x00000001 (dimen/status_bar_height_portrait)')
                [ "$portrait_idmap" = 0 ] || return 1
                portrait_idmap=1 ;;
            *'->'*) return 1 ;;
        esac
    done
    [ "$target$fabricated$default_idmap$portrait_idmap" = 1111 ]
}

check_overlay() {
    local dump

    dump=$(cmd overlay dump --user 0 "$overlay") || return 1
    write_text "$dump" | parse_dump
}

check_device || exit 41
apk=${CLASSPATH-}
check_apk || exit 42
read_state || exit 43

if [ "$action" = restore ]; then
    [ "$state" = enabled ] || exit 0
    check_overlay || exit 44
    cmd overlay disable --user 0 "$overlay" || exit 46
    read_state && [ "$state" = disabled ] || exit 46
    exit 0
fi

[ "$state" != enabled ] || exit 0
if [ "$state" = absent ]; then
    CLASSPATH="$apk" app_process /system/bin Gt8dStatusHeight register0 || exit 45
    read_state || exit 43
    [ "$state" = disabled ] || exit 45
fi
check_overlay || exit 44

# Complete the extraction and check its exit status before the shell sees it.
script=$(unzip -p "$apk" assets/apply-height.sh && write_text .) || exit 47
script=${script%.}
case "$script" in *[![:space:]]*) ;; *) exit 47 ;; esac
write_text "$script" | /system/bin/sh -s
exit "$?"
