# REPAIR_AUDIT.md - Ray OS Windows 11 Transformation

## Baseline
- Project: `/data/data/com.termux/files/home/rayosdesktop`
- Package: `com.sneezerray.rayosdesktop`
- Current APK: `signed/RayOSDesktop.apk` v1.1.0
- Target TV: `192.168.8.3:5555` (HiDPTAndroid Hi3751V350, Android SDK 31, 1920x1080 physical, 160dpi/240 override)
- Backup: `/data/data/com.termux/files/home/rayosdesktop_backup_20261201_*` (created before major changes)

## Audit Summary
| Area | Status | Notes |
|---|---|---|
| Desktop | Partial | Wallpaper/desktop icons exist; not full Win11 shell, limited context menu/drag/rearrange persistence. |
| Taskbar | Partial | Centered custom taskbar exists; not full Win11 behavior (auto-hide, drag reorder persistence, dynamic task view integration). |
| Start Menu | Partial | Functional start with real apps/pinned/recommended/all apps; needs Win11 layout/sections/refinement and full search integration. |
| Window manager | Partial | In-app windows exist (min/max/restore/close/drag/resize basic). No true Android app embedding; third-party apps launch as activities. |
| File Explorer | Partial | Basic in-app explorer exists; missing full Win11 toolbar/command behavior/context menus/properties/USB/SAF grants. |
| Settings | Partial | Custom settings exists but incomplete categories/real controls and Win11 layout fidelity. |
| Search | Partial | Basic panel exists; needs Win11 categories, file/settings/web indexing and live behavior. |
| Quick Settings/Notifications | Partial | Panels exist; many controls are placeholders/handoffs; real notification listener feed incomplete in UI. |
| Widgets/Task View | Missing | Not implemented as Win11 widgets/task view. |
| First-run/setup | Partial | Wizard exists with legal acceptance; not Win11 OOBE style. |

## Android TV Limitations / Strategy
- **Third-party app embedding in desktop windows**: Android TV/SDK 31 and OEM restrictions generally prevent embedding arbitrary third-party app activities in a custom window manager. Strategy: Ray OS-managed window chrome for Ray OS apps; external Android apps launch via intents with honest desktop-managed fallback (taskbar running indicator, recent, restore focus to Ray OS). No fake embedded window.
- **Power/brightness/Wi-Fi/Bluetooth direct control**: may require privileged/system APIs. Strategy: read real state where possible; use official system settings/intents for restricted actions; never fake toggles.
- **Default Home**: use RoleManager/HOME settings intent; verify actual state.

## Phase Plan (must test on TV per phase)
1. Audit/backup/baseline build+install - in progress.
2. Fullscreen Win11 desktop foundation.
3. Win11 taskbar.
4. Desktop icons/context menus.
5. Window manager + app launch behavior/fallback.
6. Start Menu.
7. Search.
8. Settings.
9. File Explorer.
10. Quick Settings/Notifications.
11. Widgets/News.
12. Task View/context menus.
13. Polish/perf/accessibility.
14. Final TV acceptance + report.
