# ANDROID PS2 APP

Android PS2 emulator frontend built on the GPL-3.0 ARMSX2 core (`-sdk26` / ARMv8.0 compatible build for devices without ARMv8.1 LSE atomics).

## Features
- Native ARM64 core integration (`libemucore.so` from `ARMSX2-3.1-sdk26.apk`)
- In-app BIOS import + validation
- In-app Core importer + bundled core loading
- Game library scanner (ISO, CHD, CSO, BIN, CUE)
- Auto-Tune closed-loop performance optimizer for 3 GB RAM devices
- Presets (Safe / Balanced / Performance)
- OpenGL ES 3.x default renderer + Vulkan / Software options
- 1x–5x internal resolution scaling
- Touch controls + Bluetooth/USB gamepad mapping
- Streaming ZSTD save states + 8 MB virtual memory cards
- Per-title settings persistence
- Widescreen patches, no-interlacing, texture filtering, mipmapping

## Core Requirement
Use `libemucore.so` extracted from **`ARMSX2-3.1-sdk26.apk`** (NOT `armv8.2` / `sdk30` which requires LSE atomics / ARMv8.1).

## Developer Contact
The APK manifest includes `SSERUNJOGI SHARIF` as the developer and `+256709868378` as the developer phone. This is descriptive metadata, not a cryptographic APK signature.

## Legal
- GPL-3.0 licensed.
- No BIOS or game ROMs are bundled. User must import own legally obtained BIOS and games.
