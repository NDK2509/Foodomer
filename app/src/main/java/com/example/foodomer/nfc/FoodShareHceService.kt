package com.example.foodomer.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import com.example.foodomer.MainApplication

class FoodShareHceService : HostApduService() {

    private val processor = Type4NdefApduProcessor()

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        val manager = (applicationContext as? MainApplication)?.container?.nfcShareManager
        val activeFile = manager?.getActiveNdefFileBytes()
        return processor.processCommandApdu(commandApdu, activeFile)
    }

    override fun onDeactivated(reason: Int) {
        processor.reset()
    }
}
