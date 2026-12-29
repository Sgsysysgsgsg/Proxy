# RbxLink

A Roblox-focused Android connectivity app. The product is intentionally separate from Mirrly's Telegram proxy UI.

## Product direction
- Roblox-only per-app VPN routing.
- Cloudflare WARP MASQUE transport (HTTP/3 with HTTP/2 fallback) using the upstream engine in the source project.
- No location picker, proxy catalog, Telegram features, or marketing/info cards.
- Lightweight native Compose interface; no continuously running video or 3D scene.
- Connection state must be driven by the VPN service and native engine telemetry. Never show Connected based only on a button press.

## Build
GitHub Actions builds a debug APK on pushes to `rbxlink-native`.

## Current status
The repository currently contains the standalone UI foundation and CI build workflow. The MASQUE runtime, Android VpnService integration, Roblox package routing, identity persistence, and on-device verification are not yet complete. Do not distribute this build as a working VPN.

## Performance targets
- Keep UI animations short and pause them when the app is not visible.
- Poll tunnel telemetry at a low frequency while connected only.
- Avoid background work when disconnected.
- Keep the VPN TUN scope restricted to `com.roblox.client`.

## Licensing
The eventual MASQUE engine integration must retain all upstream notices and comply with the licenses of the source components.