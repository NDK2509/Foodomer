package com.example.foodomer

import android.content.Intent
import android.graphics.Color
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import com.example.foodomer.navigation.MainNavigation
import com.example.foodomer.share.FoodSharePayloadCodec
import com.example.foodomer.ui.theme.FoodomerTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : ComponentActivity() {

    private val _pendingShareUri = MutableStateFlow<String?>(null)
    private val pendingShareUri = _pendingShareUri.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            extractShareUri(intent)?.let { _pendingShareUri.value = it }
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT
            )
        )
        setContent {
            FoodomerTheme {
                MainNavigation(
                    pendingShareUriFlow = pendingShareUri,
                    onConsumePendingShareUri = { _pendingShareUri.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractShareUri(intent)?.let { _pendingShareUri.value = it }
    }

    private fun extractShareUri(intent: Intent?): String? {
        if (intent == null) return null
        val action = intent.action ?: return null
        if (action != NfcAdapter.ACTION_NDEF_DISCOVERED && action != Intent.ACTION_VIEW) {
            return null
        }

        val dataString = intent.dataString
        if (isShareSchemeUri(dataString)) {
            return dataString
        }

        if (action == NfcAdapter.ACTION_NDEF_DISCOVERED) {
            val messages = IntentCompat.getParcelableArrayExtra(
                intent,
                NfcAdapter.EXTRA_NDEF_MESSAGES,
                NdefMessage::class.java
            )
            messages?.forEach { parcelable ->
                val message = parcelable as? NdefMessage ?: return@forEach
                for (record in message.records) {
                    val uri = record.toUri()?.toString()
                    if (isShareSchemeUri(uri)) {
                        return uri
                    }
                }
            }
        }
        return null
    }

    private fun isShareSchemeUri(uri: String?): Boolean {
        if (uri.isNullOrBlank()) return false
        return uri.startsWith(
            "${FoodSharePayloadCodec.SCHEME}://${FoodSharePayloadCodec.HOST}",
            ignoreCase = true
        )
    }
}
