# uwuFix - Link Fixer

Clean URLs, remove trackers, and fix embeds - all in your browser.

## Features

- **Tracker Removal** - Strips UTM parameters, click IDs, Klaviyo tracking (`_kx`, `tw_source`), and platform-specific tracking from any URL. Every parameter starting with `utm_` or `_branch_` is removed on every host, so UTM variants beyond the named list (`utm_creative`, `utm_pubreferrer`, `utm_swu`, ...) and Branch.io attribution blobs (`_branch_match_id`, `_branch_referrer`, `~channel`, ...) are caught too; Branch's routing params (`$deeplink_path`, `$fallback_url`, ...) are kept since they decide where the link goes. Matching is case-insensitive and the `#fragment` is preserved
- **Embed Fixing** - Converts links to embed-friendly domains for better previews on Discord, Telegram, and more:
  - X/Twitter → `fixupx.com` (usernames replaced with `i`)
  - Instagram → `oginstagram.com`
  - TikTok → `tnktok.com` (`vm.` / `vt.` share links keep their subdomain)
  - YouTube Shorts → `koutube.com` (regular watch links stay on `youtube.com`)
  - Facebook → `facebed.com`
  - Reddit → `vxreddit.com`
  - Threads → `fixthreads.seria.moe`
  - Bluesky → `fxbsky.app`
  - Twitch → `fxtwitch.seria.moe`
  - Spotify → `fxspotify.com`
  - Pixiv → `phixiv.net`
  - Tumblr → `tpmblr.com`
  - BiliBili → `vxbilibili.com`
  - DeviantArt → `fixdeviantart.com` (art / journal pages)
  - Newgrounds → `fixnewgrounds.com` (art pages)
  - Fur Affinity → `xfuraffinity.net` (submission pages)
  - Mastodon → `fx.zillanlabs.tech/<instance>/@user/<id>` (10 supported instances)
  - `youtu.be` → `youtube.com` (normalized for consistency)
- **Platform Support** - X/Twitter, Instagram, TikTok, Reddit, Bluesky, Threads, YouTube (including Shorts), Twitch, Facebook, LinkedIn, Substack, GitHub, Discord, Pinterest, Snapchat, Spotify, Tumblr, Pixiv, BiliBili, Mastodon, DeviantArt, Newgrounds, Fur Affinity, Amazon, eBay, AliExpress, Workday and Eightfold job postings, Netflix, and more
- **Discord Cleanup** - Normalizes `canary.discord.com` and `ptb.discord.com` links to `discord.com`
- **Google Search Extraction** - Pulls the actual destination URL from Google Search redirect links
- **Redirect Detection** - Follows redirect chains (e.g. email click-trackers like `ctrk.klclick.com`, URL shorteners) to the final destination and cleans that URL too; requires an internet connection - basic cleaning still works fully offline
- **History** - Keeps a local log of cleaned URLs with page titles fetched automatically for easier identification; supports per-entry deletion
- **QR Code** - Generate a QR code for any cleaned URL with one click
- **Themes** - Multiple color themes, in light, dark, or time-based mode (light 09:00 to 18:00 on the device clock, dark otherwise)
- **Edge Tray** - The Telegram, Discord, coffee, Report a bug, Show me around and theme buttons sit in a column pinned to the top right, tucked off the edge with its arrow tab and remembered per browser (`js/tray.js`, spec in `docs/edge-tray-spec.md`)
- **Share history** - Send your history to another device, or take theirs, with a six-letter code or QR code: the two connect directly (PeerJS over WebRTC, STUN only), nothing is stored on a server, and the host says yes before anything is added to its history (`js/p2p.js`, `js/sync.js`, `js/history-merge.js`; spec in `docs/STUN-p2p-spec.md`)
- **Page tours** - A short tour the first time you open the site and each page, lighting each thing it talks about and scrolling to it; **Show me around** in the Edge Tray plays any of them again (`js/tour.js`; spec in `docs/page-tour-spec.md`)
- **Report a bug** - What went wrong, an optional contact, and up to three pictures (**Screenshot this page** takes the whole page), sent to Augy on Telegram with a report ID like `20261114-K7QM` to quote (`js/bug-report.js`, `api/bug-report.js`). Setup: [BUG-REPORT-SETUP.md](BUG-REPORT-SETUP.md)
- **PWA** - Installable as a progressive web app, works offline, and appears in your system share sheet so you can send URLs directly from other apps. When a new version has downloaded, a bar at the top offers to reload; nothing updates until you press it
- **Apps** - uwuFix for Android, Windows, macOS and Linux (`flutter/`, from 1.1.0), with the site's features in the device's own screens: Android's share sheet and text selection menu ("Fix link", with Replace in place), Material You or the UwU Apps look, updates from GitHub Releases with an updates page, and opt-in notifications for new versions and news. See `flutter/README.md`
- **No ads** - The site loads no ad scripts

## How to Use

1. Paste a URL into the input field (or use the clipboard paste button)
2. Click **Clean URL** (or press Enter)
3. Copy, open, share, or generate a **QR code** for the cleaned result
4. Use **View History** to revisit previously cleaned URLs (titles load automatically)

You can also pass a URL via query string:

```text
https://fixup.uwuapps.org/?url=https://example.com/...
https://fixup.uwuapps.org/?link=https://example.com/...
```

Or share any URL directly to the app from your device's share menu (requires the PWA to be installed).
