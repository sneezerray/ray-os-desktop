# Ray OS Desktop

Windows-style Android TV launcher/desktop shell developed by Sneezer Ray.

## Features
- Windows-inspired desktop UI with taskbar, Start menu, windowed apps
- 4-step Microsoft-style setup wizard
- Local web setup over network (`http://<tv-ip>:8765`) for configuring all settings
- Dark/light theme
- Weather widget/settings (Open-Meteo)
- Built-in Search mini app and browser window
- Original Android app icons for installed apps
- Desktop shortcuts, notifications panel, quick settings, file explorer

## Build
Requires Android SDK build-tools/platforms and JDK 17.

```bash
./build.sh
```

Output: `signed/RayOSDesktop.apk`

## Install
```bash
adb install -r signed/RayOSDesktop.apk
adb shell am start -n com.sneezerray.rayosdesktop/.DesktopActivity
```

## Web Setup
When web setup is started from the wizard or Settings > System > Web setup, open the displayed local URL on a device on the same network to modify settings.

## License/Legal
See in-app legal documents. Developed by Sneezer Ray (sneezerray@gmail.com).
