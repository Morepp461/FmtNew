package com.example

import com.example.domain.model.CompressionType
import com.example.domain.model.EntityCategory
import com.example.domain.model.PatchOperation
import com.example.domain.model.SaveValidationStatus
import com.example.domain.validation.ValidationEngine
import com.example.engine.BinaryUtils
import com.example.engine.FmvDiffEngine
import com.example.engine.FmvEntityDecoder
import com.example.engine.FmvParser
import com.example.engine.FmvSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class FmvEngineTest {

    /**
     * Builds a real binary FMV1 container with zlib-compressed chunks containing
     * PLR1, CLB1, STF1, CMP1, NAT1, and TRF1 records.
     */
    private fun buildBinaryFmvFixture(): ByteArray {
        val chunk0Payload = ByteArray(
            FmvEntityDecoder.PLAYER_RECORD_SIZE +
                FmvEntityDecoder.CLUB_RECORD_SIZE +
                FmvEntityDecoder.STAFF_RECORD_SIZE
        )
        // PLR1 at offset 0
        writeTag(chunk0Payload, 0, "PLR1")
        BinaryUtils.writeInt32LE(chunk0Payload, 4, 1001)
        BinaryUtils.writeFixedUtf8(chunk0Payload, 8, 28, "Eoin")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 36, 28, "Doyle")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 64, 24, "")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 88, 12, "1988-03-12")
        BinaryUtils.writeUInt8(chunk0Payload, 100, 32)
        BinaryUtils.writeFixedUtf8(chunk0Payload, 101, 24, "Ireland")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 125, 24, "")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 149, 24, "Dublin")
        BinaryUtils.writeInt16LE(chunk0Payload, 173, 180)
        BinaryUtils.writeInt16LE(chunk0Payload, 175, 76)
        BinaryUtils.writeFixedUtf8(chunk0Payload, 177, 12, "Right")
        BinaryUtils.writeInt32LE(chunk0Payload, 189, 2001)
        BinaryUtils.writeFixedUtf8(chunk0Payload, 193, 32, "Bolton Wanderers")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 225, 12, "2020-07-01")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 237, 12, "2023-06-30")
        BinaryUtils.writeInt32LE(chunk0Payload, 249, 3200)
        BinaryUtils.writeInt32LE(chunk0Payload, 253, 450)
        BinaryUtils.writeInt32LE(chunk0Payload, 257, 1200000)
        BinaryUtils.writeInt32LE(chunk0Payload, 261, 450000)
        BinaryUtils.writeInt16LE(chunk0Payload, 265, 4200)
        BinaryUtils.writeInt16LE(chunk0Payload, 267, 0)
        BinaryUtils.writeInt16LE(chunk0Payload, 269, 0)
        BinaryUtils.writeFixedUtf8(chunk0Payload, 271, 20, "Important Player")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 291, 16, "ST")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 307, 16, "ST")
        BinaryUtils.writeFixedUtf8(chunk0Payload, 323, 13, "None")
        for (a in 0 until 48) {
            BinaryUtils.writeUInt8(chunk0Payload, 336 + a, 12)
        }
        BinaryUtils.writeUInt8(chunk0Payload, 336 + 3, 15) // Finishing = 15

        // CLB1 at offset PLAYER_RECORD_SIZE
        val clbBase = FmvEntityDecoder.PLAYER_RECORD_SIZE
        writeTag(chunk0Payload, clbBase, "CLB1")
        BinaryUtils.writeInt32LE(chunk0Payload, clbBase + 4, 2001)
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 8, 40, "Bolton Wanderers")
        BinaryUtils.writeInt32LE(chunk0Payload, clbBase + 48, 765)
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 52, 28, "England")
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 80, 28, "Bolton")
        BinaryUtils.writeInt16LE(chunk0Payload, clbBase + 108, 5200)
        BinaryUtils.writeInt64LE(chunk0Payload, clbBase + 110, 2500000L)
        BinaryUtils.writeInt64LE(chunk0Payload, clbBase + 118, 850000L)
        BinaryUtils.writeInt64LE(chunk0Payload, clbBase + 126, 75000L)
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 134, 40, "University of Bolton Stadium")
        BinaryUtils.writeInt32LE(chunk0Payload, clbBase + 174, 28723)
        BinaryUtils.writeUInt8(chunk0Payload, clbBase + 178, 13)
        BinaryUtils.writeUInt8(chunk0Payload, clbBase + 179, 12)
        BinaryUtils.writeUInt8(chunk0Payload, clbBase + 180, 12)
        BinaryUtils.writeUInt8(chunk0Payload, clbBase + 181, 11)
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 182, 10, "#FFFFFF")
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 192, 10, "#002B5C")
        BinaryUtils.writeFixedUtf8(chunk0Payload, clbBase + 202, 86, "EFL League Two Club")

        // STF1 at offset PLAYER_RECORD_SIZE + CLUB_RECORD_SIZE
        val stfBase = clbBase + FmvEntityDecoder.CLUB_RECORD_SIZE
        writeTag(chunk0Payload, stfBase, "STF1")
        BinaryUtils.writeInt32LE(chunk0Payload, stfBase + 4, 3001)
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 8, 40, "Ian Evatt")
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 48, 24, "England")
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 72, 12, "1981-11-19")
        BinaryUtils.writeInt32LE(chunk0Payload, stfBase + 84, 2001)
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 88, 32, "Bolton Wanderers")
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 120, 28, "Manager")
        for (k in 0 until 14) BinaryUtils.writeUInt8(chunk0Payload, stfBase + 148 + k, 13)
        BinaryUtils.writeInt16LE(chunk0Payload, stfBase + 162, 4100)
        BinaryUtils.writeInt32LE(chunk0Payload, stfBase + 164, 4500)
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 168, 12, "2020-07-01")
        BinaryUtils.writeFixedUtf8(chunk0Payload, stfBase + 180, 12, "2023-06-30")

        // Chunk 1: CMP1 + NAT1 + TRF1
        val chunk1Payload = ByteArray(
            FmvEntityDecoder.COMP_RECORD_SIZE +
                FmvEntityDecoder.NATION_RECORD_SIZE +
                FmvEntityDecoder.TRANSFER_RECORD_SIZE
        )
        writeTag(chunk1Payload, 0, "CMP1")
        BinaryUtils.writeInt32LE(chunk1Payload, 4, 4001)
        BinaryUtils.writeFixedUtf8(chunk1Payload, 8, 44, "Sky Bet League Two")
        BinaryUtils.writeInt16LE(chunk1Payload, 52, 5500)
        BinaryUtils.writeInt32LE(chunk1Payload, 54, 765)
        BinaryUtils.writeFixedUtf8(chunk1Payload, 58, 28, "England")
        BinaryUtils.writeFixedUtf8(chunk1Payload, 86, 48, "Max 5 Loan Players in Match Squad")
        BinaryUtils.writeFixedUtf8(chunk1Payload, 134, 32, "24 Teams League")
        BinaryUtils.writeInt64LE(chunk1Payload, 166, 500000L)
        BinaryUtils.writeFixedUtf8(chunk1Payload, 174, 50, "Fourth Tier English Football")

        val natBase = FmvEntityDecoder.COMP_RECORD_SIZE
        writeTag(chunk1Payload, natBase, "NAT1")
        BinaryUtils.writeInt32LE(chunk1Payload, natBase + 4, 765)
        BinaryUtils.writeFixedUtf8(chunk1Payload, natBase + 8, 36, "England")
        BinaryUtils.writeFixedUtf8(chunk1Payload, natBase + 44, 32, "English")
        BinaryUtils.writeInt16LE(chunk1Payload, natBase + 76, 9100)
        BinaryUtils.writeInt16LE(chunk1Payload, natBase + 78, 4)
        BinaryUtils.writeFixedUtf8(chunk1Payload, natBase + 80, 32, "UEFA (Europe)")
        BinaryUtils.writeFixedUtf8(chunk1Payload, natBase + 112, 56, "Work Permit Required for Non-UK")
        BinaryUtils.writeFixedUtf8(chunk1Payload, natBase + 168, 56, "Developed Football Nation")

        val trfBase = natBase + FmvEntityDecoder.NATION_RECORD_SIZE
        writeTag(chunk1Payload, trfBase, "TRF1")
        BinaryUtils.writeInt32LE(chunk1Payload, trfBase + 4, 5001)
        BinaryUtils.writeInt32LE(chunk1Payload, trfBase + 8, 1001)
        BinaryUtils.writeFixedUtf8(chunk1Payload, trfBase + 12, 36, "Eoin Doyle")
        BinaryUtils.writeInt32LE(chunk1Payload, trfBase + 48, 2002)
        BinaryUtils.writeFixedUtf8(chunk1Payload, trfBase + 52, 32, "Swindon Town")
        BinaryUtils.writeInt32LE(chunk1Payload, trfBase + 84, 2001)
        BinaryUtils.writeFixedUtf8(chunk1Payload, trfBase + 88, 32, "Bolton Wanderers")
        BinaryUtils.writeInt32LE(chunk1Payload, trfBase + 120, 0)
        BinaryUtils.writeFixedUtf8(chunk1Payload, trfBase + 124, 20, "Free Transfer")
        BinaryUtils.writeFixedUtf8(chunk1Payload, trfBase + 144, 16, "2020-07-10")

        val comp0 = FmvSerializer.deflateZlib(chunk0Payload, 6)
        val comp1 = FmvSerializer.deflateZlib(chunk1Payload, 6)

        val headerSize = 16 + 2 * 12
        val header = ByteArray(headerSize)
        writeTag(header, 0, "FMV1")
        BinaryUtils.writeInt32LE(header, 4, 2140)
        BinaryUtils.writeInt32LE(header, 8, 2)
        BinaryUtils.writeInt32LE(header, 12, headerSize)

        BinaryUtils.writeInt32LE(header, 16, comp0.size)
        BinaryUtils.writeInt32LE(header, 20, chunk0Payload.size)
        BinaryUtils.writeInt32LE(header, 24, BinaryUtils.computeAdler32(chunk0Payload).toInt())

        BinaryUtils.writeInt32LE(header, 28, comp1.size)
        BinaryUtils.writeInt32LE(header, 32, chunk1Payload.size)
        BinaryUtils.writeInt32LE(header, 36, BinaryUtils.computeAdler32(chunk1Payload).toInt())

        val out = ByteArrayOutputStream()
        out.write(header)
        out.write(comp0)
        out.write(comp1)
        return out.toByteArray()
    }

    private fun writeTag(buf: ByteArray, offset: Int, tag: String) {
        val b = tag.toByteArray(Charsets.US_ASCII)
        System.arraycopy(b, 0, buf, offset, b.size)
    }

    @Test
    fun parseAndExtractAllEntities_succeeds() {
        val raw = buildBinaryFmvFixture()
        val parsed = FmvParser.parse("test_bolton.fmv", null, raw)
        val doc = parsed.document

        assertEquals(SaveValidationStatus.VALID, doc.metadata.validationStatus)
        assertEquals(CompressionType.ZLIB, doc.metadata.compressionType)
        assertEquals(2, doc.chunks.size)
        assertTrue(doc.chunks.all { it.info.adlerValid })

        assertEquals(1, doc.players.size)
        assertEquals("Eoin Doyle", doc.players[0].fullName)
        assertEquals(15, doc.players[0].technical.finishing)

        assertEquals(1, doc.clubs.size)
        assertEquals("Bolton Wanderers", doc.clubs[0].name)
        assertEquals(2500000L, doc.clubs[0].balance)

        assertEquals(1, doc.staff.size)
        assertEquals("Ian Evatt", doc.staff[0].fullName)

        assertEquals(1, doc.competitions.size)
        assertEquals("Sky Bet League Two", doc.competitions[0].name)

        assertEquals(1, doc.nations.size)
        assertEquals("England", doc.nations[0].name)
        assertEquals(4, doc.nations[0].fifaRanking)

        assertEquals(1, doc.transfers.size)
    }

    @Test
    fun editSerializeAndReParse_preservesUnmodifiedDataAndVerifiesChecksums() {
        val raw = buildBinaryFmvFixture()
        val parsed = FmvParser.parse("main.fmv", null, raw)
        val doc = parsed.document
        val player = doc.players.first()
        val club = doc.clubs.first()

        val patches = listOf(
            PatchOperation(
                id = "p1",
                category = EntityCategory.PLAYER,
                entityId = player.id,
                entityName = player.fullName,
                fieldKey = "tech_finishing",
                fieldLabel = "Finishing",
                originalValue = "15",
                newValue = "19",
                binding = player.fieldBindings["tech_finishing"],
                timestampMillis = 100L
            ),
            PatchOperation(
                id = "p2",
                category = EntityCategory.CLUB,
                entityId = club.id,
                entityName = club.name,
                fieldKey = "transferBudget",
                fieldLabel = "Transfer Budget",
                originalValue = "850000",
                newValue = "5000000",
                binding = club.fieldBindings["transferBudget"],
                timestampMillis = 100L
            )
        )

        val outcome = FmvSerializer.serializeAndVerify(
            document = doc,
            chunkGaps = parsed.chunkGaps,
            patches = patches,
            targetFileName = "main_edited.fmv"
        )

        assertTrue(outcome.messages.joinToString(), outcome.success)
        assertNotNull(outcome.reParsedDocument)

        val reDoc = outcome.reParsedDocument!!
        assertEquals(SaveValidationStatus.VALID, reDoc.metadata.validationStatus)
        assertEquals(19, reDoc.players.first().technical.finishing)
        assertEquals(5000000L, reDoc.clubs.first().transferBudget)
        // Unedited fields remain identical
        assertEquals("Ian Evatt", reDoc.staff.first().fullName)
        assertEquals("Sky Bet League Two", reDoc.competitions.first().name)
        assertEquals(4, reDoc.nations.first().fifaRanking)

        // Diff original vs edited
        val diff = FmvDiffEngine.compare(doc, reDoc)
        assertFalse(diff.identicalFiles)
        assertEquals(1, diff.chunkDiffs.size) // only chunk 0 changed!
        assertTrue(diff.totalChangedBytes > 0)
    }

    @Test
    fun validationEngine_enforcesFmAttributeRange() {
        assertTrue(ValidationEngine.validateAttribute(20, strict = true).isValid)
        assertFalse(ValidationEngine.validateAttribute(21, strict = true).isValid)
        assertFalse(ValidationEngine.validateAttribute(0, strict = true).isValid)
        assertTrue(ValidationEngine.validateAttribute(21, strict = false).warnings.isNotEmpty())
    }

    @Test
    fun zstdContainer_isDetectedWithoutCorruption() {
        val zstdSample = byteArrayOf(0x53, 0x49, 0x28, 0xB5.toByte(), 0x2F, 0xFD.toByte(), 0x00, 0x00, 0x01)
        val parsed = FmvParser.parse("zstd_save.fmv", null, zstdSample).document
        assertEquals(CompressionType.ZSTD, parsed.metadata.compressionType)
        assertEquals(SaveValidationStatus.UNMAPPED_FORMAT, parsed.metadata.validationStatus)
    }

    @Test
    fun utf16LeStrings_areExtractedFromUnmappedBinary() {
        val utf16Text = "Bolton Wanderers".toByteArray(Charsets.UTF_16LE)
        val payload = byteArrayOf(0x01, 0x00, 0x02, 0x00) + utf16Text + byteArrayOf(0x00, 0x00)
        val parsed = FmvParser.parse("unmapped_utf16.fmv", null, payload).document
        assertEquals(SaveValidationStatus.UNMAPPED_FORMAT, parsed.metadata.validationStatus)
        assertTrue(parsed.extractedStrings.any { it.text == "Bolton Wanderers" && it.encoding == "UTF-16LE" })
    }

    @Test
    fun corruptedStandaloneZlibStream_isFlaggedCorrupted() {
        // Starts with valid RFC 1950 Zlib CMF/FLG (78 9C) followed by truncated/garbage bytes
        val corruptedZlib = byteArrayOf(0x78, 0x9C.toByte(), 0xFF.toByte(), 0xAA.toByte(), 0x01, 0x02, 0x03, 0x04)
        val parsed = FmvParser.parse("corrupt_zlib.fmv", null, corruptedZlib).document
        assertEquals(CompressionType.ZLIB, parsed.metadata.compressionType)
        assertEquals(SaveValidationStatus.CORRUPTED, parsed.metadata.validationStatus)
    }
}
