# PS3 SPRX Input Inspection

## Scope
This note records a non-invasive inspection of the three user-supplied files. No decryption, key extraction, firmware modification, or console writes were performed.

## Inputs and reproducibility

| File | Size (bytes) | SHA-256 |
|---|---:|---|
| `premo_plugin.sprx` | 98,681 | `c5ec7d0dc5a68a3112794f7aa0177ad9ef8a167c2d665a43bd98eba737f27583` |
| `premo_game_plugin.sprx` | 103,457 | `121e5ca60976337cd3926b195a0f6c1a22a94df15472f64f5e1225ab64d74841` |
| `sysconf_plugin.sprx` | 743,399 | `aea64c000bbd33b953bb4bd46eaecaadc88a35d2049e1d6b05aa280c7cb97502` |

All three begin with the byte sequence `53 43 45 00` (ASCII `SCE\0`). Their measured byte-distribution entropies are approximately 7.9942, 7.9952, and 7.9997 bits/byte respectively. A basic printable-ASCII scan produced no coherent API names or endpoint strings.

## What this establishes
- The supplied files use an SCE container/header, rather than being ordinary unwrapped ELF executables.
- A plain strings scan is not a usable way to recover their program logic.
- The high measured entropy is consistent with protected and/or compressed content, but entropy alone does not prove which protection or compression mechanism is present.
- The inspection does **not** identify the registration context, IV, key, registration fields, or PREMO packet format.

## Next evidence required
Continue with documented SCE/SELF metadata parsing and non-invasive structural identification. Any deeper analysis must use legitimately available symbols, SDK documentation, or a repeatable trace from the user's own registration session. Do not guess cryptographic values or label an unverified field as the missing 8-byte context.

## Project status impact
These files do not yet unblock Android pairing. Registration remains blocked; session, video, audio receive, controller input, and recording remain unverified as recorded in `PROTOCOL_STATUS.md`.
