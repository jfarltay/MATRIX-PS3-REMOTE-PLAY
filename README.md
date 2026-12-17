# MATRIX PS3 Remote Play

Android companion project for researching a direct PS3 Remote Play client.

**Current status: early development scaffold — NOT a working Remote Play client yet.**

## Target setup
- PS3: CFW 4.93 CEX (the target device reported for development)
- Android: ARM64 phone, Android 15
- Phone and PS3 connected to the same Wi-Fi network
- Build output: Android debug APK from GitHub Actions

## What is in this first build
- Native Android application shell with MATRIX branding.
- Network permission declarations and a basic local Wi-Fi/IP format check.
- GitHub Actions workflow that builds and uploads a debug APK artifact.
- Protocol research notes documenting known blockers.

## What is not implemented yet
- PS3 registration/pairing.
- A complete PREMO session handshake.
- Authenticated/decrypted video and audio transport.
- Video decoding and on-screen rendering.
- Audio playback, controller input, and gameplay recording.

The current screen is an engineering scaffold only. It does not connect to the PS3 or display gameplay. A successful APK build must not be confused with a successful Remote Play implementation.

## Build
The workflow **Android APK** runs on pushes to `main` and can also be started manually from the Actions tab. The output artifact is named `MATRIX-PS3-REMOTE-PLAY-debug`.

## Research baseline
See [docs/PROTOCOL_STATUS.md](docs/PROTOCOL_STATUS.md). The project is being developed incrementally; unknown protocol values must be established from reproducible evidence rather than guessed.

## Planned milestones
1. Reproduce device discovery and document the exact request/response format.
2. Complete registration/pairing with a real PS3 and verify the session credentials.
3. Establish and validate the PREMO session.
4. Receive, authenticate, decrypt, decode, and render video.
5. Add audio playback and latency handling.
6. Add controller input and optional local recording.
7. Test on the target PS3 CEX firmware and Android device.


## Latest UI work
- Added a custom MATRIX blue/neon launcher icon (vector/adaptive icon resources).
