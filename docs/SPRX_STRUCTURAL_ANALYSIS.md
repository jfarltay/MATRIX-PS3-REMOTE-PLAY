# PS3 SPRX Structural Analysis (Non-invasive)

## Inputs
The three files and SHA-256 hashes are recorded in `SPRX_INPUT_INSPECTION.md`.

## Structural findings
A deeper header inspection found an ELF header embedded at file offset `0x90` in all three inputs. The first 16 bytes at that offset are:

```
7f 45 4c 46 02 02 01 66 00 00 00 00 00 00 00 00
```

A standard ELF header parser identifies:
- ELF class: ELF64
- Byte order: big-endian
- Machine: PowerPC64
- OS/ABI byte: `0x66` (platform-specific / not named by generic ELF tooling)
- ELF type: `0xffa4` (processor-specific)
- Program header count: 3
- No ordinary ELF section-header table

This is consistent with a PS3-specific executable container with an embedded PowerPC64 ELF header. It is not an Android ELF and cannot be loaded by Android's runtime.

## Program-header observations
A generic ELF parser can decode three program-header records, including two LOAD records and one processor-specific `LOPROC+0xa4` record. However, the reported segment file offsets/sizes do not map as a simple standalone ELF image inside the outer file. The outer SCE container's segment representation must be interpreted before attempting ordinary ELF disassembly. Treating the bytes after `0x90` as a normal flat ELF would be incorrect.

## What this does and does not tell us
It confirms platform/architecture metadata, but it does not reveal PREMO registration logic, symbols, endpoints, the missing 8-byte registration context, or cryptographic material. No encrypted section was decrypted and no firmware was modified.

## Next safe analysis step
Use a format-aware SCE/SELF metadata parser to enumerate outer-container metadata and segment descriptors. Only after segment boundaries and protection metadata are understood should any static inspection be attempted. For protocol behavior, prefer legitimate SDK documentation and a repeatable capture of the user's own registration exchange. Do not infer IV/key bytes from opaque header fields.
