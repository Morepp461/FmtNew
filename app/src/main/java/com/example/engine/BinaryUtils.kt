package com.example.engine

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.Adler32

object BinaryUtils {

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun toHexString(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size): String {
        if (bytes.isEmpty() || offset >= bytes.size) return ""
        val end = minOf(bytes.size, offset + length)
        val sb = StringBuilder((end - offset) * 3)
        for (i in offset until end) {
            if (i > offset) sb.append(' ')
            sb.append("%02X".format(bytes[i]))
        }
        return sb.toString()
    }

    fun toAsciiPreview(bytes: ByteArray, offset: Int = 0, length: Int = bytes.size): String {
        if (bytes.isEmpty() || offset >= bytes.size) return ""
        val end = minOf(bytes.size, offset + length)
        val sb = StringBuilder(end - offset)
        for (i in offset until end) {
            val c = bytes[i].toInt() and 0xFF
            sb.append(if (c in 32..126) c.toChar() else '.')
        }
        return sb.toString()
    }

    fun computeAdler32(bytes: ByteArray): Long {
        val adler = Adler32()
        adler.update(bytes)
        return adler.value
    }

    fun readUInt8(bytes: ByteArray, offset: Int): Int {
        return bytes[offset].toInt() and 0xFF
    }

    fun writeUInt8(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value and 0xFF).toByte()
    }

    fun readInt16LE(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()
    }

    fun writeInt16LE(bytes: ByteArray, offset: Int, value: Int) {
        ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.LITTLE_ENDIAN).putShort(value.toShort())
    }

    fun readInt32LE(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
    }

    fun writeInt32LE(bytes: ByteArray, offset: Int, value: Int) {
        ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(value)
    }

    fun readInt64LE(bytes: ByteArray, offset: Int): Long {
        return ByteBuffer.wrap(bytes, offset, 8).order(ByteOrder.LITTLE_ENDIAN).long
    }

    fun writeInt64LE(bytes: ByteArray, offset: Int, value: Long) {
        ByteBuffer.wrap(bytes, offset, 8).order(ByteOrder.LITTLE_ENDIAN).putLong(value)
    }

    fun readUInt32BE(bytes: ByteArray, offset: Int): Long {
        return ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.BIG_ENDIAN).int.toLong() and 0xFFFFFFFFL
    }

    fun readFixedUtf8(bytes: ByteArray, offset: Int, maxLength: Int): String {
        val slice = bytes.copyOfRange(offset, minOf(bytes.size, offset + maxLength))
        val nullIndex = slice.indexOf(0.toByte())
        val effective = if (nullIndex >= 0) slice.copyOfRange(0, nullIndex) else slice
        return String(effective, StandardCharsets.UTF_8).trim()
    }

    fun writeFixedUtf8(bytes: ByteArray, offset: Int, maxLength: Int, value: String) {
        val encoded = value.toByteArray(StandardCharsets.UTF_8)
        for (i in 0 until maxLength) {
            bytes[offset + i] = if (i < encoded.size) encoded[i] else 0
        }
    }

    fun readFixedUtf16LE(bytes: ByteArray, offset: Int, maxBytes: Int): String {
        val slice = bytes.copyOfRange(offset, minOf(bytes.size, offset + maxBytes))
        var end = slice.size - (slice.size % 2)
        for (i in 0 until end step 2) {
            if (slice[i] == 0.toByte() && slice[i + 1] == 0.toByte()) {
                end = i
                break
            }
        }
        return String(slice, 0, end, StandardCharsets.UTF_16LE).trim()
    }

    fun writeFixedUtf16LE(bytes: ByteArray, offset: Int, maxBytes: Int, value: String) {
        val encoded = value.toByteArray(StandardCharsets.UTF_16LE)
        val usable = maxBytes - (maxBytes % 2)
        for (i in 0 until usable) {
            bytes[offset + i] = if (i < encoded.size) encoded[i] else 0
        }
    }
}
