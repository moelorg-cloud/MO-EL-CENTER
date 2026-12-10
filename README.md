# MO.EL CENTER

**MO.EL CENTER is an independent Android application. It is not a renamed or repackaged Hiddify app.**

## Architecture

- The Android interface, navigation, browser and profile-management screens live in this repository under `app/`.
- Hiddify Core (sing-box based) is built as an Android library (AAR) and bundled as an engine dependency. The upstream Hiddify Flutter application is **not** checked out or built.
- The VPN service and engine bridge must be implemented and runtime-tested before VPN connection can be advertised as functional. Merely bundling an AAR or requesting Android's VPN permission does not create a working tunnel.
- Android minimum is currently configured as API 23 (Android 6). Actual device compatibility still requires APK and runtime verification.

## Build

GitHub Actions workflow **Build MO.EL CENTER APK** builds the pinned Hiddify Core library, then builds this repository's independent Android app and publishes the APK as artifact `MO-EL-CENTER-APK`.

## Engine source and licensing

The engine source is pinned to Hiddify Core commit `b736fe9926bea6680b429e0900f040eed2aeee45`, the submodule revision referenced by Hiddify App v5.9.15. The upstream Hiddify App itself is not used as the app shell. Preserve the Hiddify Core and its dependency license notices and comply with their licenses when distributing binaries or modified source.

## Current development status

This is the independent app shell + engine-library integration stage. The profile UI currently stores user-entered profile text locally; protocol parsing, profile conversion, VPN service lifecycle, tunnel routing, subscription refresh, QR/file import, download manager and APK installer are subsequent implementation tasks. Do not treat this development build as a working VPN until those tasks are completed and tested.
