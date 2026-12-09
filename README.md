# Food Tracker

A personal Android app: one tap per snack or meal eaten out, with a heat-map grid,
a graph and a home-screen widget. Sideloaded; no accounts, no network.

## How a new version reaches the phone

1. Every push to `main` makes GitHub Actions build a signed APK and publish it as
   the **Latest** release (tag `v0.1.<run number>`).
2. On the phone, open the bookmarked page
   `https://github.com/iademarcoprojects/snacktracker/releases/latest` (signed in to GitHub),
   download the `.apk`, open it and tap **Update**. Never uninstall first:
   uninstalling deletes all logged data.

## The signing key: read before touching `keystore/`

`keystore/release.jks` signs every release. Its passwords are in
`app/build.gradle.kts`. It is committed on purpose; the owner accepted that the key
is not secret for this app.

- **Never regenerate or replace it.** Android only installs an update signed with
  the same key; a new key means uninstalling, which deletes all data.
- If the file is missing, the build fails on purpose. Restore it from the repo
  history or from the owner's Google Drive copy.
- SHA-256 fingerprint of the correct key:
  `48:0D:B1:98:F5:CA:72:BE:B5:94:AD:DD:BE:52:49:27:28:18:05:8E:20:03:E0:02:49:7B:BC:E9:83:00:71:05`

## Stack

Kotlin, Jetpack Compose (Material 3), Glance (widget), Room, DataStore.
minSdk 29, compileSdk/targetSdk 36.
