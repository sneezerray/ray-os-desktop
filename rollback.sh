#!/usr/bin/env bash
# Rollback — uninstalls the normal app. No reboot, no launcher or system changes.
set -e
PKG="com.sneezerray.rayosdesktop"
adb connect 192.168.8.3:5555 >/dev/null 2>&1 || true
adb uninstall "$PKG" || true
echo "RAY OS Desktop removed. Original launcher (com.sid.tvos) was never modified."
