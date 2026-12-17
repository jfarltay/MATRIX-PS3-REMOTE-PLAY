# Protocol research status

This document is deliberately conservative: it separates confirmed research notes from implementation that has not yet been demonstrated on hardware.

## Existing research baseline
The public research project `dsdmsa/PsOldRemotePlay` was inspected as a reference. Its research notes describe:

- UDP SRCH/RESP discovery on PREMO port 9293, as implemented by the reference Android discoverer.
- PREMO session setup and session-key derivation as researched.
- Video transport/decryption as incomplete.
- PS3 registration endpoint `/sce/premo/regist` as blocked by an unresolved 8-byte IV/context value; previously tried values were reported to fail.
- A possible xRegistry-based research direction, not a verified end-user procedure.

These are inherited research observations, not proof that this Android project can pair or stream.

## Required verification before claiming functionality
- Capture and document discovery request and response bytes.
- Confirm registration request fields and cryptographic context against repeatable hardware tests.
- Verify pairing on the intended CEX firmware.
- Verify session establishment and packet authentication.
- Confirm video codec, framing, decryption, and decoder configuration.
- Confirm audio format and timing.
- Measure latency and stability on the target Android device.

## Current implementation status
| Area | Status |
|---|---|
| Android project and APK workflow | Scaffold added |
| Basic app screen | Added |
| Wi-Fi/IP input and local network check | Implemented; subnet broadcast and direct-IP PS3 discovery with TCP 9293 diagnostic fallback |
| UDP discovery | Implemented in app: SRCH broadcast/subnet/direct-IP on UDP 9293; hardware verification pending |
| Registration/pairing | Blocked / not implemented |
| PREMO session | Not implemented |
| Video receive/decrypt/decode | Not implemented |
| Audio | Not implemented |
| Controller input | Not implemented |
| Recording | Not implemented |

## Engineering rule
Do not invent packet layouts, IV values, keys, endpoints, or registration steps. Add protocol code only when the format is supported by source evidence or repeatable captures, and keep hardware-tested status separate from compilation status.
