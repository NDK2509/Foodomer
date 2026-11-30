package com.example.foodomer.nfc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NfcShareManager {
    private val _activeShareUri = MutableStateFlow<String?>(null)
    val activeShareUri: StateFlow<String?> = _activeShareUri.asStateFlow()

    @Volatile
    private var activeNdefFile: ByteArray? = null

    fun startSharing(uri: String): Boolean {
        return try {
            val ndefBytes = NdefRecordBuilder.buildType4NdefFile(uri)
            activeNdefFile = ndefBytes
            _activeShareUri.value = uri
            true
        } catch (_: IllegalArgumentException) {
            stopSharing()
            false
        }
    }

    fun stopSharing() {
        activeNdefFile = null
        _activeShareUri.value = null
    }

    fun getActiveNdefFileBytes(): ByteArray? = activeNdefFile
}
