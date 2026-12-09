#!/bin/sh
# Usage: sh deploy.sh IP:PORT   (installs home.apk, pushes fon/, makes it the home screen)
set -e
[ -n "$1" ] || { echo "usage: sh deploy.sh IP:PORT" >&2; exit 1; }
cd "$(dirname "$0")"
ADB="../tools/platform-tools/adb -P 5038 -s $1"
$ADB install -r home.apk
$ADB shell pm grant uz.tv.home android.permission.READ_EXTERNAL_STORAGE
$ADB shell mkdir -p /sdcard/Pictures/Fon
$ADB push fon/. /sdcard/Pictures/Fon/
$ADB shell cmd package set-home-activity uz.tv.home/.Home
# Zeasn is not needed: Televizor/SOURCE open the source menu via com.hikeen.tvsettings HotkeyService.
$ADB shell pm disable-user --user 0 com.zeasn.launcher
$ADB shell pm disable-user --user 0 zeasn.open.technical.tv.store
# YouTube limit: qorovul.apk (own package, see qorovul/AndroidManifest.xml) needs usage log access and its
# accessibility service on. com.hisilicon.rmservice re-adds its own entries to this list at every boot but keeps ours.
# Its old package uz.tv.qorovul (before 2026-12-09) is replaced by com.android.qorovul.
$ADB shell pm uninstall uz.tv.qorovul || true
$ADB install -r qorovul.apk
$ADB shell appops set com.android.qorovul GET_USAGE_STATS allow
Q=com.android.qorovul/uz.tv.home.Qorovul
A11Y=$($ADB shell settings get secure enabled_accessibility_services | tr -d '\r' | tr ':' '\n' | grep -v -e '^uz.tv.qorovul/' -e "^$Q\$" -e '^null$' | paste -sd:)
$ADB shell settings put secure enabled_accessibility_services "${A11Y:+$A11Y:}$Q"
# Chrome: youtube.com never resolves, so YouTube is only in the app (with the limit). Chrome on this userdebug
# build reads /data/local/tmp/chrome-command-line at start; Telegram Web and other sites are not affected.
$ADB shell 'echo "_ --host-resolver-rules=\"MAP youtube.com ~NOTFOUND, MAP *.youtube.com ~NOTFOUND, MAP youtu.be ~NOTFOUND\"" > /data/local/tmp/chrome-command-line && chmod 644 /data/local/tmp/chrome-command-line'
$ADB shell input keyevent KEYCODE_HOME

# Rollback (adb -P 5038 -s SERIAL shell <line>), or on the TV: Settings > Apps > system apps > Zeasn > Enable:
# pm enable com.zeasn.launcher
# pm enable zeasn.open.technical.tv.store
# cmd package set-home-activity com.zeasn.launcher/.ui.MainActivity
# YouTube limit off: pm uninstall com.android.qorovul; rm /data/local/tmp/chrome-command-line && am force-stop com.android.chrome
