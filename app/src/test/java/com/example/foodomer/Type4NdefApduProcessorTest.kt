package com.example.foodomer

import com.example.foodomer.nfc.NdefRecordBuilder
import com.example.foodomer.nfc.Type4NdefApduProcessor
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class Type4NdefApduProcessorTest {

    private fun selectAidApdu(aid: ByteArray = Type4NdefApduProcessor.NDEF_TAG_AID): ByteArray {
        return byteArrayOf(0x00, 0xA4.toByte(), 0x04, 0x00, aid.size.toByte()) + aid
    }

    private fun selectFileApdu(fileId: Int): ByteArray {
        return byteArrayOf(
            0x00, 0xA4.toByte(), 0x00, 0x0C, 0x02,
            ((fileId shr 8) and 0xFF).toByte(),
            (fileId and 0xFF).toByte()
        )
    }

    private fun readBinaryApdu(offset: Int, le: Int): ByteArray {
        return byteArrayOf(
            0x00, 0xB0.toByte(),
            ((offset shr 8) and 0xFF).toByte(),
            (offset and 0xFF).toByte(),
            (le and 0xFF).toByte()
        )
    }

    private fun statusOf(response: ByteArray): ByteArray {
        return response.copyOfRange(response.size - 2, response.size)
    }

    private fun dataOf(response: ByteArray): ByteArray {
        return response.copyOfRange(0, response.size - 2)
    }

    @Test
    fun selectAid_returns6985WhenSharingInactive() {
        val processor = Type4NdefApduProcessor()
        val response = processor.processCommandApdu(selectAidApdu(), activeNdefFile = null)
        assertArrayEquals(Type4NdefApduProcessor.SW_CONDITIONS_NOT_SATISFIED, response)
    }

    @Test
    fun fullType4Session_readsCapabilityContainerAndUriNdefRecord() {
        val uri = "foodomer://share?v=1&data=eyJuYW1lIjoiUGhvIn0"
        val ndefFile = NdefRecordBuilder.buildType4NdefFile(uri)
        val processor = Type4NdefApduProcessor()

        // 1. Select NDEF Tag AID
        assertArrayEquals(
            Type4NdefApduProcessor.SW_OK,
            processor.processCommandApdu(selectAidApdu(), ndefFile)
        )

        // 2. Select CC file (E103) and read all 15 bytes
        assertArrayEquals(
            Type4NdefApduProcessor.SW_OK,
            processor.processCommandApdu(selectFileApdu(Type4NdefApduProcessor.FILE_CC), ndefFile)
        )
        val ccResp = processor.processCommandApdu(readBinaryApdu(0, 15), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_OK, statusOf(ccResp))
        assertArrayEquals(Type4NdefApduProcessor.CC_FILE, dataOf(ccResp))

        // 3. Select NDEF file (E104), read NLEN (2 bytes), then read NDEF payload
        assertArrayEquals(
            Type4NdefApduProcessor.SW_OK,
            processor.processCommandApdu(selectFileApdu(Type4NdefApduProcessor.FILE_NDEF), ndefFile)
        )
        val nlenResp = processor.processCommandApdu(readBinaryApdu(0, 2), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_OK, statusOf(nlenResp))
        val nlenData = dataOf(nlenResp)
        val nlen = ((nlenData[0].toInt() and 0xFF) shl 8) or (nlenData[1].toInt() and 0xFF)
        assertEquals(ndefFile.size - 2, nlen)

        val ndefResp = processor.processCommandApdu(readBinaryApdu(2, nlen), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_OK, statusOf(ndefResp))
        val record = dataOf(ndefResp)

        // Verify Well-Known URI header (0xD1, typeLen=1, type='U', prefix=0x00) + URI UTF-8
        assertEquals(0xD1.toByte(), record[0])
        assertEquals(0x01.toByte(), record[1])
        assertEquals(0x55.toByte(), record[3])
        assertEquals(0x00.toByte(), record[4])
        val decodedUri = String(record.copyOfRange(5, record.size), StandardCharsets.UTF_8)
        assertEquals(uri, decodedUri)
    }

    @Test
    fun readBinary_enforcesBoundsChecksAndResetClearsSession() {
        val ndefFile = NdefRecordBuilder.buildType4NdefFile("foodomer://share?v=1&data=abc")
        val processor = Type4NdefApduProcessor()

        processor.processCommandApdu(selectAidApdu(), ndefFile)
        processor.processCommandApdu(selectFileApdu(Type4NdefApduProcessor.FILE_NDEF), ndefFile)

        // Out-of-bounds offset
        val badOffsetResp = processor.processCommandApdu(readBinaryApdu(999, 2), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_OFFSET_OUT_OF_RANGE, badOffsetResp)

        // Le extending past EOF
        val badLeResp = processor.processCommandApdu(readBinaryApdu(0, ndefFile.size + 5), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_WRONG_LENGTH, badLeResp)

        // Reset clears selected AID and file
        processor.reset()
        val afterReset = processor.processCommandApdu(readBinaryApdu(0, 2), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_CONDITIONS_NOT_SATISFIED, afterReset)

        // Unknown file returns 6A 82
        processor.processCommandApdu(selectAidApdu(), ndefFile)
        val unknownFile = processor.processCommandApdu(selectFileApdu(0x9999), ndefFile)
        assertArrayEquals(Type4NdefApduProcessor.SW_FILE_NOT_FOUND, unknownFile)
    }

    @Test
    fun sessionSnapshot_preventsMidTapMixAndAbortsImmediatelyWhenSharingStops() {
        val uri1 = "foodomer://share?v=1&data=first"
        val uri2 = "foodomer://share?v=1&data=second_longer_payload"
        val file1 = NdefRecordBuilder.buildType4NdefFile(uri1)
        val file2 = NdefRecordBuilder.buildType4NdefFile(uri2)
        val processor = Type4NdefApduProcessor()

        assertArrayEquals(Type4NdefApduProcessor.SW_OK, processor.processCommandApdu(selectAidApdu(), file1))
        assertArrayEquals(
            Type4NdefApduProcessor.SW_OK,
            processor.processCommandApdu(selectFileApdu(Type4NdefApduProcessor.FILE_NDEF), file1)
        )

        // Even if active file swaps to file2 mid-tap, the session snapshot keeps file1 consistent
        val nlenResp = processor.processCommandApdu(readBinaryApdu(0, 2), file2)
        val nlen = ((nlenResp[0].toInt() and 0xFF) shl 8) or (nlenResp[1].toInt() and 0xFF)
        assertEquals(file1.size - 2, nlen)

        val ndefResp = processor.processCommandApdu(readBinaryApdu(2, nlen), file2)
        assertArrayEquals(Type4NdefApduProcessor.SW_OK, statusOf(ndefResp))
        val decodedUri = String(dataOf(ndefResp).copyOfRange(5, nlen), StandardCharsets.UTF_8)
        assertEquals(uri1, decodedUri)

        // Stopping sharing aborts immediately with 69 85 on the next APDU
        val abortedResp = processor.processCommandApdu(readBinaryApdu(0, 2), activeNdefFile = null)
        assertArrayEquals(Type4NdefApduProcessor.SW_CONDITIONS_NOT_SATISFIED, abortedResp)
    }

    @Test(expected = IllegalArgumentException::class)
    fun ndefRecordBuilder_rejectsOversizedUriAbove2048Bytes() {
        val oversized = "foodomer://share?v=1&data=" + "x".repeat(2050)
        assertTrue(oversized.length > NdefRecordBuilder.MAX_NDEF_FILE_BYTES)
        NdefRecordBuilder.buildType4NdefFile(oversized)
    }
}
