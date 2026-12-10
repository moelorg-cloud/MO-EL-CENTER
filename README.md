# MO.EL CENTER

Android client based on the official open-source Hiddify app and its sing-box-powered networking core.

## Build
The GitHub Actions workflow `Build MO.EL CENTER APK (Hiddify engine)` checks out the pinned upstream Hiddify release `v5.9.15`, prepares its official Android core and builds APKs with the Android application ID `com.moelorg.center` and launcher label `MO.EL CENTER`.

Run it from **Actions → Build MO.EL CENTER APK (Hiddify engine) → Run workflow**. The resulting APKs are uploaded as the `MO-EL-CENTER-HIDDIFY-APK` artifact.

## Important
- The networking implementation is inherited from upstream Hiddify; this is not a custom-written VPN tunnel.
- A working VPN connection still requires a valid profile/subscription or an available built-in profile. The build itself cannot supply a private working server.
- This build currently pins upstream Hiddify `v5.9.15` for reproducibility. Updating the upstream version requires reviewing Android compatibility and repeating the build/test process.
- The upstream project is GPL-3.0. Preserve its license and source notices and comply with the license when distributing modified binaries. See https://github.com/hiddify/hiddify-app/tree/v5.9.15.
- Android 6 / API 23 compatibility must be confirmed from the actual produced APK and runtime test; do not assume it from the MO.EL package name. The target test phone (Galaxy A20s / Android 11) is newer.
