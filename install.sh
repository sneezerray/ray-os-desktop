#!/usr/bin/env bash
# Standalone install — normal Android app. Does not touch the launcher or system.
set -e
BASE="$(cd "$(dirname "$0")" && pwd)"
APK="$BASE/signed/RayOSDesktop.apk"
PKG="com.sneezerray.rayosdesktop"
[ -f "$APK" ] || { echo "missing $APK — run ./build.sh first"; exit 1; }
adb connect 192.168.8.3:5555 >/dev/null 2>&1 || true
adb install -r "$APK"
adb shell "am force-stop $PKG" || true
adb shell "am start -n $PKG/.DesktopActivity"
echo "RAY OS Desktop installed as a normal app. Launcher unchanged."
