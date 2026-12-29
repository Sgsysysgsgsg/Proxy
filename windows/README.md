# RbxLink for Windows

Target: Windows 10 (19041+) and Windows 11, x64.

This is the lightweight desktop UI shell only. It intentionally does not report
CONNECTED or claim to route traffic. The current MASQUE native runtime in the
upstream source has an Android-only TUN implementation; its non-Android
start_session path returns START_PLATFORM_FAILURE.

## Required before a functional release

1. Integrate a supported Windows packet adapter (Wintun) and its redistribution
   requirements.
2. Implement the Windows TUN read/write pump and lifecycle.
3. Reuse the MASQUE core without the Android JNI boundary, with protected
   physical egress sockets to avoid a tunnel loop.
4. Implement full-tunnel routes, DNS handling, recovery and clean teardown.
5. Verify public IP/ISP changes and test Roblox normal and private-server joins.

The UI remains intentionally small and idle-light: no continuous animation,
polling, or background worker is started by this shell.
