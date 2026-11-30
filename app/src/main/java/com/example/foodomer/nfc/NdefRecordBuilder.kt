package com.example.foodomer.nfc

import java.nio.charset.StandardCharsets

object NdefRecordBuilder {
    const val MAX_NDEF_FILE_BYTES = 2048

    private const val URI_PREFIX_NONE: Byte = 0x00
    private const val RECORD_TYPE_URI: Byte = 0x55 // 'U'

    /**
     * Builds an NFC Forum Type 4 Tag NDEF file payload consisting of a 2-byte big-endian
     * NLEN prefix followed by a single Well-Known URI NDEF record (`0x00` no-prefix byte + UTF-8 URI).
     *
     * @throws IllegalArgumentException if [uri] is blank or total NDEF file exceeds [MAX_NDEF_FILE_BYTES].
     */
    fun buildType4NdefFile(uri: String): ByteArray {
        val trimmed = uri.trim()
        require(trimmed.isNotEmpty()) { "URI cannot be blank." }

        val uriBytes = trimmed.toByteArray(StandardCharsets.UTF_8)
        val payloadLength = 1 + uriBytes.size
        val isShortRecord = payloadLength <= 255

        val headerSize = if (isShortRecord) 4 else 7
        val ndefMessageLength = headerSize + payloadLength
        val totalFileLength = 2 + ndefMessageLength

        require(totalFileLength <= MAX_NDEF_FILE_BYTES) {
            "NDEF file length ($totalFileLength) exceeds Type 4 Tag limit ($MAX_NDEF_FILE_BYTES bytes)."
        }

        val file = ByteArray(totalFileLength)
        var pos = 0

        // 2-byte big-endian NLEN
        file[pos++] = ((ndefMessageLength shr 8) and 0xFF).toByte()
        file[pos++] = (ndefMessageLength and 0xFF).toByte()

        // NDEF Record header: MB=1, ME=1, CF=0, SR=isShortRecord, IL=0, TNF=0x01 (Well-Known)
        file[pos++] = if (isShortRecord) 0xD1.toByte() else 0xC1.toByte()
        file[pos++] = 0x01 // Type length = 1 ('U')

        if (isShortRecord) {
            file[pos++] = payloadLength.toByte()
        } else {
            file[pos++] = ((payloadLength ushr 24) and 0xFF).toByte()
            file[pos++] = ((payloadLength ushr 16) and 0xFF).toByte()
            file[pos++] = ((payloadLength ushr 8) and 0xFF).toByte()
            file[pos++] = (payloadLength and 0xFF).toByte()
        }

        file[pos++] = RECORD_TYPE_URI
        file[pos++] = URI_PREFIX_NONE
        System.arraycopy(uriBytes, 0, file, pos, uriBytes.size)

        return file
    }
}
