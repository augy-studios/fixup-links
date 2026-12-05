uwuFix now cleans Netflix links: a title or episode shared from the Netflix app comes out as just its address, without the share and tracking tags it picks up on the way.

## Download

| Device | File |
|---|---|
| Android 7.0 or newer | `uwufix-1.2.0.apk` |
| Windows 10 or 11 (x64 or Arm) | `uwufix-1.2.0-setup.exe`, or `uwufix-1.2.0.msi` |
| macOS 12 or newer, Apple silicon | `uwufix-1.2.0-mac-arm64.dmg` |
| macOS 12 or newer, Intel | `uwufix-1.2.0-mac-x64.dmg` |
| Debian, Ubuntu, Mint | `uwufix-1.2.0-amd64.deb` (or `-arm64.deb`) |
| Fedora, openSUSE | `uwufix-1.2.0-x86_64.rpm` (or `-aarch64.rpm`) |
| Any other Linux | `uwufix-1.2.0-x86_64.AppImage` (or `-arm64.AppImage`) |

## Updating

**Android**: tap **Update** on the bar at the top of the app, or the download-arrow button in the Edge Tray. New to the app? Download the `.apk` on your phone and open it. If Play Protect asks about the app, tap **More details** > **Install anyway**.

**Already have uwuFix on your computer?** It updates itself: restart it when it says 1.2.0 is ready, or pick **Check for updates** in the tray.

**Windows**: run the `-setup.exe`. If SmartScreen warns, tap **More info** > **Run anyway**.

**macOS**: open the `.dmg` and drag uwuFix to Applications. The first time, right-click uwuFix > **Open**.

**Linux**: the `.deb` or `.rpm` installs uwuFix in your menu; the AppImage runs from anywhere and updates itself.

Your history and settings stay when you update.

## What's new

### Everywhere
- **Netflix links**: title and watch links lose everything after the address (the share sheet's tracking, share IDs, language and clip tags), since the title's number is all a link needs. Browse links keep the title they open, and searches keep what was searched for.
- **Netflix on the list**: Netflix joins the platforms shown on the site and in the app. The Telegram and Discord bots clean Netflix links too.
