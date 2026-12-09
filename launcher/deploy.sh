#!/bin/sh
# Usage: sh deploy.sh IP:PORT   (installs home.apk, pushes fon/, makes it the home screen)
set -e
[ -n "$1" ] || { echo "usage: sh deploy.sh IP:PORT" >&2; exit 1; }
cd "$(dirname "$0")"
ADB="/home/xusandev/tv-maintenance/tools/platform-tools/adb -P 5038 -s $1"
$ADB install -r home.apk
$ADB shell pm grant uz.tv.home android.permission.READ_EXTERNAL_STORAGE
$ADB shell mkdir -p /sdcard/Pictures/Fon
$ADB push fon/. /sdcard/Pictures/Fon/
$ADB shell cmd package set-home-activity uz.tv.home/.Home
# Zeasn is not needed: Televizor/SOURCE open the source menu via com.hikeen.tvsettings HotkeyService.
$ADB shell pm disable-user --user 0 com.zeasn.launcher
$ADB shell pm disable-user --user 0 zeasn.open.technical.tv.store
$ADB shell input keyevent KEYCODE_HOME

# Rollback (adb -P 5038 -s SERIAL shell <line>), or on the TV: Settings > Apps > system apps > Zeasn > Enable:
# pm enable com.zeasn.launcher
# pm enable zeasn.open.technical.tv.store
# cmd package set-home-activity com.zeasn.launcher/.ui.MainActivity
