# Windows native packet adapter

This crate is the Wintun boundary for RbxLink. It dynamically loads the
official side-by-side `wintun.dll`, creates a stable RbxLink adapter, starts
the packet ring and provides owned receive/send packet operations.

It deliberately does **not** install full-tunnel routes or report VPN connected.
Those operations must be coordinated with a working MASQUE CONNECT-IP runtime,
physical-interface-bound egress sockets, DNS configuration and rollback-safe
route management. Do not ship this crate as a standalone VPN.

Runtime dependency: the official Wintun `wintun.dll` matching the process
architecture must be distributed beside the application, subject to Wintun's
redistribution terms. Adapter creation/configuration requires elevation.
