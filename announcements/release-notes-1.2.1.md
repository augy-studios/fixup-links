An Android release: the updates page comes to the Google Play app too, opened from **Updates** in the Edge Tray, with a switch to be told when a new version is out. The desktop apps are the same as 1.2.0, under the new version number.

## Download

| Device | File |
|---|---|
| Android 7.0 or newer | `uwufix-1.2.1.apk` |
| Windows 10 or 11 (x64 or Arm) | `uwufix-1.2.1-setup.exe`, or `uwufix-1.2.1.msi` |
| macOS 12 or newer, Apple silicon | `uwufix-1.2.1-mac-arm64.dmg` |
| macOS 12 or newer, Intel | `uwufix-1.2.1-mac-x64.dmg` |
| Debian, Ubuntu, Mint | `uwufix-1.2.1-amd64.deb` (or `-arm64.deb`) |
| Fedora, openSUSE | `uwufix-1.2.1-x86_64.rpm` (or `-aarch64.rpm`) |
| Any other Linux | `uwufix-1.2.1-x86_64.AppImage` (or `-arm64.AppImage`) |

## Updating

**Android**: tap **Update** on the bar at the top of the app, or the download-arrow button in the Edge Tray (from 1.2.1 it's **Updates**). From Google Play, Play updates it. New to the app? Download the `.apk` on your phone and open it. If Play Protect asks about the app, tap **More details** > **Install anyway**.

**Already have uwuFix on your computer?** It updates itself: restart it when it says 1.2.1 is ready, or pick **Check for updates** in the tray. Nothing changes on the desktop in this version.

**Windows**: run the `-setup.exe`. If SmartScreen warns, tap **More info** > **Run anyway**.

**macOS**: open the `.dmg` and drag uwuFix to Applications. The first time, right-click uwuFix > **Open**.

**Linux**: the `.deb` or `.rpm` installs uwuFix in your menu; the AppImage runs from anywhere and updates itself.

Your history and settings stay when you update.

## What's new

### Android app
- **Updates in the Edge Tray**: the download-arrow button is now **Updates**. It opens the updates page, in Material You, with every version's notes on a timeline, newest first.
- **An updates page on Google Play too**: the copy from Google Play gets the same page and update bar. Its **Update on Google Play** button opens uwuFix in the Play Store, as Play installs the update.
- **Notify me about new versions**: a switch on the updates page, the same setting as **New versions of the app** under the bell. The copy from GitHub hears the moment a release is out; the copy from Google Play checks GitHub once a day, and Play may offer it a day or two later.

## What's fixed
- **Samsung's Auto Blocker message**: when Auto Blocker stops an update, the explanation now names uwuFix.
