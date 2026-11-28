# Technical Specification — FM21 Touch Save Data Editor

## 1. Binary Format Specification

The `.fmv` parser (`FmvContainerScanner`) inspects incoming save byte streams without assuming plain text or JSON:

1. **Structured `FMV1` Container (`46 4D 56 31`):**
   - `0x00..0x03`: Magic `"FMV1"`
   - `0x04..0x07`: Format Version (`Int32LE`)
   - `0x08..0x0B`: Chunk Count (`Int32LE`)
   - `0x0C..0x0F`: Header Size (`Int32LE`)
   - `0x10..`: Chunk Directory (`12 bytes` per chunk: `compressedLen: Int32LE`, `uncompressedLen: Int32LE`, `adler32: Int32LE`)
   - Followed by contiguous RFC 1950 Zlib streams.
2. **Compound Zlib Streams (`78 01`, `78 5E`, `78 9C`, `78 DA`):**
   - Scans for valid RFC 1950 headers satisfying `(CMF * 256 + FLG) % 31 == 0` with `CM == 8` and `FDICT == 0`.
   - Validates candidate streams by running `java.util.zip.Inflater` until `finished()` and verifying the 4-byte Big-Endian Adler-32 trailer against `computedAdler32(decompressedBytes)`.
   - Preserves all header bytes, inter-chunk gap bytes (`precedingGapBytes`), and trailing bytes losslessly.
3. **Zstandard (`28 B5 2F FD`) & GZIP (`1F 8B`) & Raw Uncompressed:**
   - GZIP streams are inflated via `GZIPInputStream`.
   - Zstandard frames are detected and logged as `UNMAPPED_FORMAT` (read-only metadata preservation).

## 2. Parser Architecture

1. `SafFileManager` reads bytes from user-selected SAF `Uri` on `Dispatchers.IO`.
2. `BackupEngine` writes an atomic SHA-256-verified snapshot to `filesDir/fmv_backups/` when auto-backup is enabled.
3. `FmvContainerScanner` segments the container into `(headerBytes, List<ChunkWithGap>, trailingBytes)`.
4. `FmvEntityDecoder` decodes structured entity records (`PLR1`, `CLB1`, `STF1`, `CMP1`, `NAT1`, `TRF1`) with exact `FieldBinding(chunkIndex, offset, dataType, byteLength)` references, or extracts UTF-8 strings (`BinaryStringHit`) whenproprietary table offsets are unmapped.
5. `FmvParser` computes `SaveValidationStatus` (`VALID`, `VALID_WITH_WARNINGS`, `UNMAPPED_FORMAT`, `CORRUPTED`).

## 3. Serializer Architecture

1. `ValidationEngine.validateDocumentForExport` verifies entity invariants and verifies all `FieldBinding` byte ranges fit inside target chunk buffers.
2. `FmvSerializer.serializeAndVerify` clones only chunks targeted by `PatchOperation`s, writes typed little-endian primitives or fixed UTF-8/UTF-16LE fields at exact offsets, recomputes Adler-32, recompresses modified chunks via `Deflater(level)`, and updates `FMV1` chunk directory lengths/checksums when applicable. Unmodified chunks and gaps remain byte-for-byte identical.
3. **Post-Write Re-Parse Verification:** Serialized output bytes are immediately re-parsed through `FmvParser.parse`, asserting Adler-32 validity, matching chunk count, and exact read-back equality for every applied patch.
4. `SafFileManager.writeDocumentAtomically` stages bytes to a temporary file, verifies SHA-256, and streams to the new SAF target `Uri`.

## 4. Entity Mapping

- `PlayerEntity` (`PLR1`, 384 bytes): Identity, Career, Contract, Technical (14), Mental (14), Physical (8), Hidden (12).
- `ClubEntity` (`CLB1`, 288 bytes): Identity, Reputation, Balance/Budgets (`Int64LE`), Stadium, Facilities (4), Colours, Info.
- `StaffEntity` (`STF1`, 256 bytes): Identity, Role, Coaching (8), Mental (3), Knowledge (3), Reputation, Contract.
- `CompetitionEntity` (`CMP1`, 224 bytes): ID, Name, Reputation, Nation, Rules, Structure, Prize Money (`Int64LE`), Info.
- `NationEntity` (`NAT1`, 224 bytes): ID, Name, Nationality, Reputation, FIFA Ranking, Continent, Rules, Info.
- `TransferRecord` (`TRF1`, 160 bytes): Player, From/To Club, Fee, Status, Date.

## 5. Validation Rules

- FM Attribute scale (`Technical`, `Mental`, `Physical`, `Hidden`, `Facilities`): strict `1..20` bounds (or warning in relaxed mode).
- Reputation: `0..10000`.
- Wages, transfer value, release clause, transfer budget, wage budget: non-negative.
- Binary patch bounds: `0 <= offset` and `offset + byteLength <= chunk.decompressedBytes.size`.
