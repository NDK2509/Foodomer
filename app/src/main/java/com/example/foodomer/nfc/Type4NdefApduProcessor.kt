package com.example.foodomer.nfc

/**
 * Pure Kotlin ISO 7816-4 NFC Forum Type 4 Tag APDU state machine for sharing NDEF URIs over HCE.
 */
class Type4NdefApduProcessor {

    private var aidSelected: Boolean = false
    private var selectedFile: Int? = null
    private var sessionNdefFile: ByteArray? = null

    fun reset() {
        aidSelected = false
        selectedFile = null
        sessionNdefFile = null
    }

    /**
     * Processes a single C-APDU and returns the R-APDU bytes.
     *
     * Snapshots [activeNdefFile] atomically upon `SELECT AID` so a mid-tap URI replacement
     * cannot mix NLEN and payload bytes from two different shares, while still verifying
     * `[activeNdefFile] != null` on every APDU so `stopSharing()` aborts immediately with `69 85`.
     */
    fun processCommandApdu(commandApdu: ByteArray?, activeNdefFile: ByteArray?): ByteArray {
        if (commandApdu == null || commandApdu.size < 4) {
            return SW_WRONG_LENGTH
        }

        val cla = commandApdu[0].toInt() and 0xFF
        val ins = commandApdu[1].toInt() and 0xFF
        val p1 = commandApdu[2].toInt() and 0xFF
        val p2 = commandApdu[3].toInt() and 0xFF

        if (cla != CLA_ISO7816) {
            return SW_CLA_NOT_SUPPORTED
        }

        return when (ins) {
            INS_SELECT -> handleSelect(commandApdu, p1, p2, activeNdefFile)
            INS_READ_BINARY -> handleReadBinary(commandApdu, p1, p2, activeNdefFile)
            else -> SW_INS_NOT_SUPPORTED
        }
    }

    private fun handleSelect(
        apdu: ByteArray,
        p1: Int,
        p2: Int,
        activeNdefFile: ByteArray?
    ): ByteArray {
        if (apdu.size < 5) return SW_WRONG_LENGTH
        val lc = apdu[4].toInt() and 0xFF
        if (apdu.size < 5 + lc) return SW_WRONG_LENGTH

        val data = apdu.copyOfRange(5, 5 + lc)

        return when (p1) {
            P1_SELECT_BY_NAME -> {
                if (!data.contentEquals(NDEF_TAG_AID)) {
                    reset()
                    SW_FILE_NOT_FOUND
                } else if (activeNdefFile == null) {
                    reset()
                    SW_CONDITIONS_NOT_SATISFIED
                } else {
                    aidSelected = true
                    selectedFile = null
                    sessionNdefFile = activeNdefFile.copyOf()
                    SW_OK
                }
            }

            P1_SELECT_BY_FILE_ID -> {
                if (p2 != 0x0C && p2 != 0x00) {
                    return SW_WRONG_P1_P2
                }
                if (!aidSelected || activeNdefFile == null || sessionNdefFile == null) {
                    reset()
                    return SW_CONDITIONS_NOT_SATISFIED
                }
                if (lc != 2) {
                    return SW_WRONG_LENGTH
                }
                val fileId = ((data[0].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
                when (fileId) {
                    FILE_CC -> {
                        selectedFile = FILE_CC
                        SW_OK
                    }
                    FILE_NDEF -> {
                        selectedFile = FILE_NDEF
                        SW_OK
                    }
                    else -> SW_FILE_NOT_FOUND
                }
            }

            else -> SW_WRONG_P1_P2
        }
    }

    private fun handleReadBinary(
        apdu: ByteArray,
        p1: Int,
        p2: Int,
        activeNdefFile: ByteArray?
    ): ByteArray {
        val currentSessionFile = sessionNdefFile
        if (!aidSelected || activeNdefFile == null || currentSessionFile == null || selectedFile == null) {
            if (activeNdefFile == null) {
                reset()
            }
            return SW_CONDITIONS_NOT_SATISFIED
        }
        if (apdu.size != 5) {
            return SW_WRONG_LENGTH
        }

        val offset = ((p1 and 0xFF) shl 8) or (p2 and 0xFF)
        val leRaw = apdu[4].toInt() and 0xFF
        val le = if (leRaw == 0) 256 else leRaw

        val target = when (selectedFile) {
            FILE_CC -> CC_FILE
            FILE_NDEF -> currentSessionFile
            else -> return SW_CONDITIONS_NOT_SATISFIED
        }

        if (offset < 0 || offset >= target.size) {
            return SW_OFFSET_OUT_OF_RANGE
        }
        if (le <= 0 || offset + le > target.size) {
            return SW_WRONG_LENGTH
        }

        val slice = target.copyOfRange(offset, offset + le)
        return slice + SW_OK
    }

    companion object {
        private const val CLA_ISO7816 = 0x00
        private const val INS_SELECT = 0xA4
        private const val INS_READ_BINARY = 0xB0

        private const val P1_SELECT_BY_FILE_ID = 0x00
        private const val P1_SELECT_BY_NAME = 0x04

        const val FILE_CC = 0xE103
        const val FILE_NDEF = 0xE104

        val NDEF_TAG_AID = byteArrayOf(
            0xD2.toByte(), 0x76, 0x00, 0x00, 0x85.toByte(), 0x01, 0x01
        )

        /**
         * Capability Container (CC) for Type 4 Tag Mapping v2.0 (15 bytes):
         * - CCLEN = 0x000F (15 bytes)
         * - Version = 0x20 (v2.0)
         * - MLe = 0x00FF (255 bytes), MLc = 0x00FF (255 bytes)
         * - NDEF File Control TLV: Tag=0x04, Len=0x06, FileID=0xE104, MaxSize=0x0800 (2048), Read=0x00, Write=0xFF
         */
        val CC_FILE = byteArrayOf(
            0x00, 0x0F,
            0x20,
            0x00, 0xFF.toByte(),
            0x00, 0xFF.toByte(),
            0x04, 0x06,
            0xE1.toByte(), 0x04,
            0x08, 0x00,
            0x00,
            0xFF.toByte()
        )

        val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        val SW_WRONG_LENGTH = byteArrayOf(0x67, 0x00)
        val SW_CONDITIONS_NOT_SATISFIED = byteArrayOf(0x69, 0x85.toByte())
        val SW_FILE_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        val SW_WRONG_P1_P2 = byteArrayOf(0x6A.toByte(), 0x86.toByte())
        val SW_OFFSET_OUT_OF_RANGE = byteArrayOf(0x6B, 0x00)
        val SW_INS_NOT_SUPPORTED = byteArrayOf(0x6D, 0x00)
        val SW_CLA_NOT_SUPPORTED = byteArrayOf(0x6E, 0x00)
    }
}
