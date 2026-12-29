//! Windows packet-adapter boundary for RbxLink.
//!
//! This crate owns Wintun's dynamic API and safe packet-buffer lifetimes.
//! It does not claim to provide a VPN by itself: the MASQUE session pump,
//! protected physical egress sockets and route lifecycle are integrated by
//! the desktop runtime in a later layer.

#![cfg(windows)]

use libloading::Library;
use std::{
    ffi::c_void,
    io,
    ptr::{self, NonNull},
};

type Adapter = *mut c_void;
type Session = *mut c_void;
type Guid = [u8; 16];

type OpenAdapter = unsafe extern "system" fn(*const u16) -> Adapter;
type CreateAdapter = unsafe extern "system" fn(*const u16, *const u16, *const Guid) -> Adapter;
type CloseAdapter = unsafe extern "system" fn(Adapter);
type StartSession = unsafe extern "system" fn(Adapter, u32) -> Session;
type EndSession = unsafe extern "system" fn(Session);
type GetReadWaitEvent = unsafe extern "system" fn(Session) -> *mut c_void;
type ReceivePacket = unsafe extern "system" fn(Session, *mut u32) -> *const u8;
type ReleaseReceivePacket = unsafe extern "system" fn(Session, *const u8);
type AllocateSendPacket = unsafe extern "system" fn(Session, u32) -> *mut u8;
type SendPacket = unsafe extern "system" fn(Session, *const u8);

const ERROR_NO_MORE_ITEMS: i32 = 259;
const RING_CAPACITY: u32 = 0x400000;
const ADAPTER_GUID: Guid = [0x52,0x42,0x58,0x4c,0x49,0x4e,0x4b,0x10,0x80,0x00,0x00,0x00,0x00,0x00,0x00,0x01];

/// Owns the loaded Wintun DLL, adapter and packet ring.
pub struct WintunDevice {
    // Keep the DLL loaded until after all function-backed handles are closed.
    _library: Library,
    close_adapter: CloseAdapter,
    get_read_wait_event: GetReadWaitEvent,
    end_session: EndSession,
    receive_packet: ReceivePacket,
    release_receive_packet: ReleaseReceivePacket,
    allocate_send_packet: AllocateSendPacket,
    send_packet: SendPacket,
    session: Session,
    adapter: Adapter,
}

impl WintunDevice {
    /// Loads the side-by-side wintun.dll and creates/reopens the RbxLink adapter.
    ///
    /// The process must be elevated for adapter installation/configuration.
    pub fn open() -> io::Result<Self> {
        let library = unsafe { Library::new("wintun.dll") }
            .map_err(|e| io::Error::new(io::ErrorKind::NotFound, format!("Unable to load wintun.dll: {e}")))?;

        unsafe {
            let open: OpenAdapter = *library.get(b"WintunOpenAdapter\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let get_event: GetReadWaitEvent = *library.get(b"WintunGetReadWaitEvent\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let create: CreateAdapter = *library.get(b"WintunCreateAdapter\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let close: CloseAdapter = *library.get(b"WintunCloseAdapter\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let start: StartSession = *library.get(b"WintunStartSession\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let end: EndSession = *library.get(b"WintunEndSession\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let receive: ReceivePacket = *library.get(b"WintunReceivePacket\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let release: ReleaseReceivePacket = *library.get(b"WintunReleaseReceivePacket\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let allocate: AllocateSendPacket = *library.get(b"WintunAllocateSendPacket\0")
                .map_err(|e| io::Error::other(e.to_string()))?;
            let send: SendPacket = *library.get(b"WintunSendPacket\0")
                .map_err(|e| io::Error::other(e.to_string()))?;

            let name: Vec<u16> = "RbxLink".encode_utf16().chain(Some(0)).collect();
            let kind: Vec<u16> = "Wintun".encode_utf16().chain(Some(0)).collect();
            // Reuse an existing adapter on reconnect instead of failing because
            // the stable RbxLink adapter name is already registered.
            let adapter = open(name.as_ptr());
            let adapter = if adapter.is_null() {
                create(name.as_ptr(), kind.as_ptr(), &ADAPTER_GUID)
            } else {
                adapter
            };
            let adapter = NonNull::new(adapter)
                .ok_or_else(io::Error::last_os_error)?.as_ptr();

            let session = start(adapter, RING_CAPACITY);
            let Some(session) = NonNull::new(session) else {
                close(adapter);
                return Err(io::Error::last_os_error());
            };

            Ok(Self {
                _library: library,
                close_adapter: close,
                get_read_wait_event: get_event,
                end_session: end,
                receive_packet: receive,
                release_receive_packet: release,
                allocate_send_packet: allocate,
                send_packet: send,
                session: session.as_ptr(),
                adapter,
            })
        }
    }

    /// Kernel event signalled when the receive ring becomes readable.
    /// The runtime should wait on this handle instead of polling the ring.
    pub fn read_wait_event(&self) -> *mut c_void {
        unsafe { (self.get_read_wait_event)(self.session) }
    }

    /// Returns the next IPv4/IPv6 layer-3 packet, or None when the ring is empty.
    pub fn receive(&self) -> io::Result<Option<Vec<u8>>> {
        let mut length = 0u32;
        let packet = unsafe { (self.receive_packet)(self.session, &mut length) };
        let Some(packet) = NonNull::new(packet as *mut u8) else {
            let error = io::Error::last_os_error();
            if error.raw_os_error() == Some(ERROR_NO_MORE_ITEMS) {
                return Ok(None);
            }
            return Err(error);
        };
        let result = unsafe { std::slice::from_raw_parts(packet.as_ptr(), length as usize).to_vec() };
        unsafe { (self.release_receive_packet)(self.session, packet.as_ptr()) };
        Ok(Some(result))
    }

    /// Injects one complete IPv4/IPv6 layer-3 packet into the Windows network stack.
    pub fn send(&self, packet: &[u8]) -> io::Result<()> {
        if packet.is_empty() || packet.len() > 0xffff {
            return Err(io::Error::new(io::ErrorKind::InvalidInput, "invalid IP packet length"));
        }
        let buffer = unsafe { (self.allocate_send_packet)(self.session, packet.len() as u32) };
        let Some(buffer) = NonNull::new(buffer) else {
            return Err(io::Error::last_os_error());
        };
        unsafe {
            ptr::copy_nonoverlapping(packet.as_ptr(), buffer.as_ptr(), packet.len());
            (self.send_packet)(self.session, buffer.as_ptr());
        }
        Ok(())
    }
}

impl Drop for WintunDevice {
    fn drop(&mut self) {
        unsafe {
            (self.end_session)(self.session);
            (self.close_adapter)(self.adapter);
        }
    }
}
