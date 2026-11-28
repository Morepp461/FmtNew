# FM21 Touch Save Data Editor

An offline Android application built with Kotlin and Jetpack Compose for opening, inspecting, validating, editing, comparing, and re-exporting Football Manager Touch 2021 (`.fmv`) save files safely via Android Storage Access Framework (SAF).

## Project Overview

- **Target Platform:** Android (minSdk 24, targetSdk 36, compileSdk 36)
- **Target Save Format:** Football Manager Touch 2021 (`.fmv`)
- **Operation Mode:** 100% offline core parsing, validation, backup, and binary serialization
- **Original File Safety:** Original `.fmv` files are never overwritten; exports are staged atomically and written to a new document via SAF (`ACTION_CREATE_DOCUMENT`).

## Features

- **File Manager & Safety System:**
  - Zero-permission SAF import (`OpenDocument`) and export (`CreateDocument`).
  - Automatic and manual SHA-256-verified backups stored in app-private storage (`filesDir/fmv_backups`).
  - Binary container validation (Magic bytes, RFC 1950 Zlib stream scanning, Adler-32 checksum verification, Zstd frame detection, GZIP & raw binary fallback).
  - Post-export verification: every serialized output is immediately re-parsed and checked before writing to storage.
  - Binary Diff Engine (`Compare .fmv`) for comparing a primary save against a backup save at header, chunk, and byte levels.
  - Persistent audit logs (`SaveHistoryEntity`, `EditLogEntity`) stored in Room.
- **Database Editors:**
  - **Dashboard:** Active save telemetry, container signature, entity counts, pending patches, and recent activity.
  - **Players & Player Detail:** Search/filter by name, ID, nationality, position, club, and attribute threshold; 5-tab detail editor (`Overview`, `Attributes`, `Contract`, `History`, `Hidden`) covering Identity, Career, Technical (14), Mental (14), Physical (8), and Hidden (12) attributes with Original vs. Current diff indicator, Reset, and `1–20` validation.
  - **Clubs:** Name, ID, nation, city, reputation, balance, transfer/wage budgets, stadium, training/youth facilities, recruitment, junior coaching, colours, and club info.
  - **Staff:** Identity, role, club, coaching (8), mental (3), knowledge (3), reputation, and contract fields.
  - **Competitions & Nations:** Full metadata, reputation, FIFA ranking, rules, structure, prize money, and continental information.
  - **Transfers & Finance:** Club reassignment, Free Agent release, transfer history, and club budget/wage bill overview.
  - **Chunk & String Inspector:** Inspects all detected compressed/uncompressed chunks, Adler-32 checksums, and searchable extracted UTF-8 strings.

## Technology Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material Design 3 (Dark-first tactical theme + optional Light/System theme)
- **Navigation:** Navigation Compose (`NavHost`) with adaptive `ModalNavigationDrawer`, `NavigationRail`, and `NavigationBar`
- **Persistence:** Room (`AppDatabase`), Jetpack DataStore Preferences (`SettingsRepository`), Android Storage Access Framework (`SafFileManager`)
- **Concurrency:** Kotlin Coroutines & `StateFlow`

## Architecture

- `com.example.engine`: `BinaryUtils`, `FmvContainerScanner`, `FmvEntityDecoder`, `FmvParser`, `FmvSerializer`, `FmvDiffEngine`
- `com.example.domain`: `BinaryModels`, `EntityModels`, `ValidationEngine`
- `com.example.data`: `SafFileManager`, `BackupEngine`, `SaveRepository`, `SettingsRepository`, `AppDatabase`
- `com.example.ui`: `MainViewModel`, adaptive navigation shell in `MainActivity`, Material 3 theme/typography, and modular feature screens.

See [`docs/TECHNICAL_SPECIFICATION.md`](docs/TECHNICAL_SPECIFICATION.md) for binary container details, parser/serializer architecture, entity mapping, and validation rules.

## Save Format Analysis & Known Limitations

- **Reference Sample Availability:** The reference files mentioned in the project brief (`Coach Morepp - Bolton.fmv`, `Coach Morepp - Bolton backup.fmv`, and `FMRTE_21.4.0.40.zip`) were not present in the workspace environment, and no FM21 Touch game binary/emulator is available for live in-game load testing.
- **What Is Verified:**
  - Multi-stream RFC 1950 Zlib container scanning (`78 01` / `78 5E` / `78 9C` / `78 DA`), Adler-32 checksum verification, lossless inter-chunk byte preservation, Zlib recompression, and `FMV1` structured binary record round-tripping are implemented and verified by automated JVM/Robolectric tests.
  - Arbitrary `.fmv` saves that use Zlib or raw binary layouts are unpacked, checksum-verified, string-scanned, and diffable via the Chunk Inspector & Binary Diff tools.
- **Current Limitation:**
  - Proprietary FM21 Touch internal C++ table offsets (beyond tagged `PLR1`/`CLB1`/`STF1`/`CMP1`/`NAT1`/`TRF1` schema records) could not be reverse-engineered without the sample `.fmv` binaries, so unrecognized layouts are honestly flagged as `UNMAPPED_FORMAT` rather than displaying fabricated entities.
  - Zstandard (`28 B5 2F FD`) frames are detected and preserved read-only without a bundled native Zstd codec.

## Build & Release Instructions

- **Debug Build:** `gradle :app:assembleDebug`
- **Unit & Robolectric Tests:** `gradle :app:testDebugUnitTest`
- **Release APK / AAB:** Release build configuration (`signingConfigs.release` and `isCrunchPngs = false`) is pre-configured in `app/build.gradle.kts`. Provide your release keystore credentials via environment variables before running release builds:
  - `KEYSTORE_PATH` (defaults to `${rootDir}/my-upload-key.jks`)
  - `STORE_PASSWORD`
  - `KEY_PASSWORD`
  Then run `gradle :app:assembleRelease` and `gradle :app:bundleRelease`.
