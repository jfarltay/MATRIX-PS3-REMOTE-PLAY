# Android PCM audio output adapter

## Added component

`PcmAudioPlayer.kt` provides a lifecycle-managed Android `AudioTrack` sink for signed 16-bit little-endian PCM.

Supported input:
- Mono or stereo interleaved PCM.
- Sample rates from 8 kHz to 192 kHz.
- Blocking writes with input-range and complete-frame validation.

## Important boundary

This is an audio output adapter, not a PS3 audio decoder or PREMO receiver. The PS3 audio codec, packet framing, decryption, sample rate, channel layout, and timestamps are still unverified. Do not feed network packets directly to `writePcm16()`.

Integration sequence once the wire format is established:
1. Receive and authenticate PREMO audio packets.
2. Extract and decode the verified audio codec to PCM.
3. Start `PcmAudioPlayer` with the verified sample rate and channel count.
4. Write timestamped decoded PCM while handling discontinuities and session teardown.

Build success only confirms Android compilation; real PS3 audio playback remains untested.
