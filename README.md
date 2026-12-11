# MO.EL Browser

MO.EL Browser is an independent Android browser using Mozilla GeckoView and an optional WireGuard VPN tunnel.

## Initial integrated build

- GeckoView browser engine (not Android WebView).
- Address/search field, back, forward, reload, bookmarks and browsing history.
- Import and validation of standard WireGuard configuration files.
- WireGuard userspace tunnel integration using the official embeddable Android tunnel library.
- Black and purple interface with light panels and yellow highlights.
- Android 8.0 (API 26) minimum; Android 15/API 35 target.
- ARM64 APK build, intended for modern 64-bit Android phones including the Samsung Galaxy A20s.
- Existing application ID retained as `com.moelorg.center` for package continuity.

## Engine versions and compatibility

This build pins GeckoView 152.0.20260617213557 and WireGuard Tunnel 1.0.20260102. GeckoView 162 requires Android API 37 at compile time, but that SDK platform is not available from the stable Android SDK package channel used by this build runner. The compatible GeckoView 152 release is used for this reproducible build; upgrade it when a compatible SDK/toolchain is available.

## VPN requirements

The WireGuard library is an engine, not a free VPN service or server provider. A valid WireGuard configuration from a VPN provider or a server you control is required. No public VPN endpoints are bundled and free VPN access is not promised. Android's VPN consent dialog is shown before the first connection.

Import a standard WireGuard `.conf` file. The configuration is parsed before saving. Connection success must still be verified on a real device with a working server.

## Build

GitHub Actions workflow **Build MO.EL Browser APK** runs on pushes to `main` and manual dispatch. The debug APK is published as the `MO-EL-BROWSER-APK` artifact.

## Third-party components

- GeckoView 152.0.20260617213557 — Mozilla Public License 2.0.
- WireGuard Tunnel 1.0.20260102 — Apache License 2.0.

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Keep upstream notices with redistributed builds.

## Testing notes

This is an initial integration build. Compilation is not proof of correct VPN routing or device stability. Test on a physical Android device with a valid WireGuard endpoint. Multi-tab/private browsing UI, download manager, automatic subscription updates, and release signing are not included yet.
