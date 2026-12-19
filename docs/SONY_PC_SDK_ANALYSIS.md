# Sony Windows Remote Play package: Android porting notes

## What was inspected

The uploaded archive contains the 2011 Windows application package, including:

- `VRP.exe`
- `VRPSDK.dll`
- `VRPMFMGR.dll`
- `VRPMapping.dll`
- `UFCore.dll`
- `sonyjvtd.dll`
- localized `VRP.chm` help files

Binary inspection identifies `VRPSDK.dll` and `VRPMFMGR.dll` as PE32/i386 Windows DLLs. The SDK DLL exports the standard COM entry points (`DllGetClassObject`, `DllRegisterServer`, etc.); the Remote Play method names are exposed through its embedded type-library strings, not as ordinary exported C functions.

Names visible in the SDK type-library strings include:

- `StartRegistration`
- `StartRemotePlay`
- `StopRemotePlay`
- `SendKey`
- `GetVideoBitrate` / `SetVideoBitrate`
- `SetAVCDecodeMode` / `GetAVCDecodeMode`
- `RegisterAudioCallback`
- `RegisterNetworkCallback`

These names are useful evidence about the Windows client's feature surface. They do **not** reveal the full method signatures, packet framing, registration cryptography, or a portable wire protocol by themselves.

## Porting decision

The Windows DLLs cannot be loaded by Android: they are 32-bit Windows PE/COM binaries and depend on Windows APIs and Media Foundation. Do not copy them into Android `jniLibs` or attempt to load them with `System.loadLibrary`.

The portable work is to reimplement the underlying behavior with Android APIs after the protocol is verified:

- Android networking for the PREMO transport.
- Android `MediaCodec` for AVC/H.264 decoding.
- Android `AudioTrack` for decoded audio playback.
- Android recording/muxing APIs after the incoming media formats and timestamps are known.

## Current Android implementation added

`AvcSurfaceDecoder.kt` is a small Android AVC decoder adapter. It accepts complete, already-decrypted H.264 access units plus verified codec-specific data and renders them to an Android `Surface`.

It is intentionally not connected to the network yet. PREMO packet framing, registration, decryption, SPS/PPS extraction, dimensions, timestamps, and audio format remain unverified. The class must not be treated as evidence that PS3 streaming currently works.

## Next protocol evidence required

1. A repeatable, legitimate registration trace or authoritative implementation evidence for the missing 8-byte registration context.
2. Verified PREMO session packet format and authentication/decryption.
3. Verified video access-unit boundaries, AVC codec configuration, dimensions, and presentation timestamps.
4. Verified audio codec, sample rate, channel count, and timestamps.

Do not guess these values and do not modify the PS3 registry as a workaround.
