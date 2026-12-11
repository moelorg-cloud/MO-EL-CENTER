# MO.EL Browser

MO.EL Browser is a personal Android browser project using Mozilla GeckoView, with a VPN dashboard and an integrated WireGuard tunnel.

## Current branch work

- Premium dark/purple VPN dashboard and browser controls.
- GeckoView browser with address/search, back, forward, reload, bookmarks and history.
- WireGuard configuration import, validation, VPN permission flow and tunnel start/stop.
- Import of common sing-box share-link formats and HTTP(S) subscription URLs.
- Local profile list with basic inspection and removal.
- Subscription import is limited to 1 MB and uses connection/read timeouts.
- ARM64 build; Android 8.0 (API 26) minimum; application ID remains `com.moelorg.center`.

## Important VPN status

WireGuard is the only VPN engine currently wired into the app's connection lifecycle. A valid WireGuard configuration and a reachable VPN server are required.

The other imported share links (VLESS, VMess, Trojan, Shadowsocks, Hysteria2, TUIC, SOCKS and related formats) are currently recognized and stored as profiles only. They are **not yet connectable**. The sing-box Android library dependency is present for the next integration phase, but the app does not yet include the complete libbox command-server, Android PlatformInterface, foreground VPN service, TUN descriptor lifecycle, or profile-to-runtime conversion. Do not treat successful APK compilation as proof of multi-protocol VPN support.

The intended next phase is to integrate the sing-box Android service lifecycle based on the upstream Android implementation, then validate each protocol and routing on a physical device. No VPN servers or free VPN service are bundled.

## Build

GitHub Actions workflow **Build MO.EL Browser APK** produces the `MO-EL-BROWSER-APK` artifact. The current development branch is `feature/premium-ui-multiprotocol-vpn`; its changes are in draft PR #1 and have not been merged into main.

## Device testing

The app has not yet been verified on a physical phone. Test browser rendering, Android VPN consent, WireGuard connection, DNS, IPv4/IPv6 routing, disconnect/reconnect, and battery/background behavior on the target device before relying on it.
