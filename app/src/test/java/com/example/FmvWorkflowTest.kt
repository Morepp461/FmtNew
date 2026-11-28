package com.example

import com.example.domain.model.CompressionType
import com.example.domain.model.EntityCategory
import com.example.domain.model.FieldBinding
import com.example.domain.model.FieldDataType
import com.example.domain.model.PatchOperation
import com.example.domain.model.SaveValidationStatus
import com.example.domain.validation.ValidationEngine
import com.example.engine.BinaryUtils
import com.example.engine.FmvDiffEngine
import com.example.engine.FmvEntityDecoder
import com.example.engine.FmvParser
import com.example.engine.FmvSerializer
import com.github.luben.zstd.Zstd
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class FmvWorkflowTest {

    @Test
    fun compoundZlibWithHeaderAndInterChunkGaps_preservesUntouchedBytes() {
        val siHeader = "SI_FM21_TOUCH_SAVE\u0000\u0001\u0002\u0003".toByteArray(Charsets.ISO_8859_1)
        val interGap = byteArrayOf(0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(), 0xDD.toByte())
        val trailing = byteArrayOf(0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte())

        val chunk0 = ByteArray(FmvEntityDecoder.STAFF_RECORD_SIZE)
        "STF1".toByteArray().copyInto(chunk0, 0)
        BinaryUtils.writeInt32LE(chunk0, 4, 55)
        BinaryUtils.writeFixedUtf8(chunk0, 8, 40, "Ian Evatt")
        BinaryUtils.writeUInt8(chunk0, 148, 14) // attacking

        val chunk1 = ByteArray(FmvEntityDecoder.NATION_RECORD_SIZE)
        "NAT1".toByteArray().copyInto(chunk1, 0)
        BinaryUtils.writeInt32LE(chunk1, 4, 765)
        BinaryUtils.writeFixedUtf8(chunk1, 8, 36, "England")
        BinaryUtils.writeInt16LE(chunk1, 78, 4) // FIFA ranking

        val raw = ByteArrayOutputStream().apply {
            write(siHeader)
            write(FmvSerializer.deflateZlib(chunk0, 6))
            write(interGap)
            write(FmvSerializer.deflateZlib(chunk1, 6))
            write(trailing)
        }.toByteArray()

        val parsed = FmvParser.parse("Coach Morepp - Bolton.fmv", null, raw)
        val doc = parsed.document

        assertEquals(2, doc.chunks.size)
        assertArrayEquals(siHeader, doc.headerBytes)
        assertArrayEquals(trailing, doc.trailingBytes)
        assertEquals("Ian Evatt", doc.staff.first().fullName)
        assertEquals(4, doc.nations.first().fifaRanking)

        // Edit staff attacking coaching from 14 -> 18, leaving chunk 1 untouched
        val staff = doc.staff.first()
        val patch = PatchOperation(
            id = "s1",
            category = EntityCategory.STAFF,
            entityId = staff.id,
            entityName = staff.fullName,
            fieldKey = "coachingAttacking",
            fieldLabel = "Attacking",
            originalValue = "14",
            newValue = "18",
            binding = staff.fieldBindings["coachingAttacking"],
            timestampMillis = 123L
        )

        val outcome = FmvSerializer.serializeAndVerify(doc, parsed.chunkGaps, listOf(patch), "edited.fmv")
        assertTrue(outcome.messages.joinToString(), outcome.success)

        val reDoc = outcome.reParsedDocument!!
        assertEquals(18, reDoc.staff.first().coachingAttacking)
        assertEquals(4, reDoc.nations.first().fifaRanking)
        assertArrayEquals(siHeader, reDoc.headerBytes)
        assertArrayEquals(trailing, reDoc.trailingBytes)

        val diff = FmvDiffEngine.compare(doc, reDoc)
        assertEquals(1, diff.chunkDiffs.size)
        assertEquals(0, diff.chunkDiffs.first().chunkIndex)
    }

    @Test
    fun corruptedAdler32Trailer_flagsCorruptedStatusAndBlocksExport() {
        val payload = ByteArray(FmvEntityDecoder.CLUB_RECORD_SIZE)
        "CLB1".toByteArray().copyInto(payload, 0)
        BinaryUtils.writeInt32LE(payload, 4, 1)
        BinaryUtils.writeFixedUtf8(payload, 8, 40, "Bolton")
        val zlib = FmvSerializer.deflateZlib(payload, 6)
        // Corrupt last byte of Adler-32 trailer
        zlib[zlib.size - 1] = (zlib[zlib.size - 1].toInt() xor 0xFF).toByte()

        val header = ByteArray(28)
        "FMV1".toByteArray().copyInto(header, 0)
        BinaryUtils.writeInt32LE(header, 4, 2140)
        BinaryUtils.writeInt32LE(header, 8, 1)
        BinaryUtils.writeInt32LE(header, 12, 28)
        BinaryUtils.writeInt32LE(header, 16, zlib.size)
        BinaryUtils.writeInt32LE(header, 20, payload.size)
        BinaryUtils.writeInt32LE(header, 24, BinaryUtils.computeAdler32(payload).toInt())

        val doc = FmvParser.parse("corrupted.fmv", null, header + zlib).document
        assertEquals(SaveValidationStatus.CORRUPTED, doc.metadata.validationStatus)
        val exportValidation = ValidationEngine.validateDocumentForExport(doc, emptyList(), strict = true)
        assertFalse(exportValidation.isValid)
    }

    @Test
    fun gzipSave_parsesAndExtractsStrings() {
        val textPayload = "Bolton Wanderers FC\u0000University of Bolton Stadium\u0000Eoin Doyle\u0000".toByteArray()
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(textPayload) }

        val doc = FmvParser.parse("gzip_save.fmv", null, baos.toByteArray()).document
        assertEquals(CompressionType.GZIP, doc.metadata.compressionType)
        assertTrue(doc.extractedStrings.any { it.text.contains("Bolton") })
    }

    @Test
    fun outOfBoundsPatch_isRejectedByValidationEngine() {
        val payload = ByteArray(FmvEntityDecoder.PLAYER_RECORD_SIZE)
        "PLR1".toByteArray().copyInto(payload, 0)
        BinaryUtils.writeInt32LE(payload, 4, 10)
        BinaryUtils.writeFixedUtf8(payload, 8, 28, "Test")
        BinaryUtils.writeFixedUtf8(payload, 36, 28, "Player")
        for (a in 0 until 48) BinaryUtils.writeUInt8(payload, 336 + a, 10)
        val zlib = FmvSerializer.deflateZlib(payload, 6)
        val doc = FmvParser.parse("valid.fmv", null, zlib).document

        val badPatch = PatchOperation(
            id = "bad",
            category = EntityCategory.PLAYER,
            entityId = 10,
            entityName = "Test Player",
            fieldKey = "invalid",
            fieldLabel = "Invalid Offset",
            originalValue = "10",
            newValue = "15",
            binding = FieldBinding(0, 99999, FieldDataType.UINT8, 1),
            timestampMillis = 0L
        )
        val res = ValidationEngine.validateDocumentForExport(doc, listOf(badPatch), strict = true)
        assertFalse(res.isValid)
    }

    @Test
    fun zstandardCompoundSave_decompressesFramesAndExtractsRealStrings() {
        val header = byteArrayOf(0x02, 0x01, 0x66, 0x6d, 0x66, 0x2e, 0x08, 0x00)
        val firstPayload = "tad.\u0000FM21 Touch 21.4.0-0\u0000".toByteArray()
        val secondPayload = "Coach Morepp\u0000Bolton Wanderers\u0000Eoin Doyle\u0000".toByteArray()
        val first = Zstd.compress(firstPayload)
        val second = Zstd.compress(secondPayload)
        val raw = ByteArrayOutputStream().apply {
            write(header)
            write(first)
            write(second.size)
            write(byteArrayOf(0, 0, 0))
            write(second)
        }.toByteArray()

        val parsed = FmvParser.parse("Coach Morepp - Bolton.fmv", null, raw)
        val doc = parsed.document

        assertEquals(CompressionType.ZSTD, doc.metadata.compressionType)
        assertEquals(2, doc.chunks.size)
        assertEquals(firstPayload.size.toLong() + secondPayload.size.toLong(), doc.metadata.decompressedTotalBytes)
        assertTrue(doc.chunks.all { it.decompressedBytes.isNotEmpty() })
        assertTrue(doc.extractedStrings.any { it.text.contains("Bolton Wanderers") })
        assertTrue(doc.extractedStrings.any { it.text.contains("Eoin Doyle") })
    }



    @Test
    fun zstandardManifest_mapsArchiveMembersToChunks() {
        fun put32(out: ByteArrayOutputStream, value: Int) {
            out.write(byteArrayOf(value.toByte(), (value ushr 8).toByte(), (value ushr 16).toByte(), (value ushr 24).toByte()))
        }
        fun put64(out: ByteArrayOutputStream, value: Long) {
            repeat(8) { out.write(((value ushr (8 * it)) and 0xFF).toInt()) }
        }
        fun putString(out: ByteArrayOutputStream, value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            put32(out, bytes.size); out.write(bytes)
        }
        val header = ByteArray(26).also {
            it[0] = 0x02; it[1] = 0x01
            "fmf.".toByteArray().copyInto(it, 2)
        }
        val a = Zstd.compress("game_info payload".toByteArray())
        val b = Zstd.compress("save summary payload".toByteArray())
        val manifestOut = ByteArrayOutputStream()
        putString(manifestOut, "Test Save")
        put32(manifestOut, 2)
        fun member(name: String, offset: Long, stored: Long, plain: Long) {
            putString(manifestOut, name); putString(manifestOut, ".dat")
            put64(manifestOut, offset); put64(manifestOut, stored); put64(manifestOut, plain)
            repeat(16) { manifestOut.write(0) }
        }
        member("game_info", 0, (a.size + 4).toLong(), "game_info payload".length.toLong())
        member("save_game_summary", (a.size + 4).toLong(), (b.size + 4).toLong(), "save summary payload".length.toLong())
        put32(manifestOut, 0)
        val manifestFrame = Zstd.compress(manifestOut.toByteArray())
        val raw = ByteArrayOutputStream().apply {
            write(header)
            put32(this, a.size); write(a)
            put32(this, b.size); write(b)
            put32(this, manifestFrame.size); write(manifestFrame)
        }.toByteArray()

        val doc = FmvParser.parse("manifest.fmv", null, raw).document
        assertEquals("game_info.dat", doc.chunks[0].info.memberName)
        assertEquals("save_game_summary.dat", doc.chunks[1].info.memberName)
    }


}
