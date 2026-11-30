package com.example.foodomer.ui.components.share

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.nfc.NfcAdapter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.foodomer.R
import com.example.foodomer.database.entities.Food
import com.example.foodomer.nfc.NfcShareManager
import com.example.foodomer.qr.QrCodeGenerator
import com.example.foodomer.share.FoodSharePayloadCodec
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.capitalize
import com.example.foodomer.utils.thousandGroupByDot

@Composable
fun ShareFoodBottomSheet(
    isOpen: Boolean,
    food: Food,
    categoryName: String,
    nfcShareManager: NfcShareManager?,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    if (!isOpen) return

    BackHandler(enabled = true, onBack = onDismiss)

    val context = LocalContext.current
    val extendedColors = FoodomerThemeTokens.colors
    val shareUri = remember(food, categoryName) {
        runCatching { FoodSharePayloadCodec.encode(food, categoryName) }.getOrNull()
    }
    var qrBitmap by remember(shareUri) { mutableStateOf<Bitmap?>(null) }
    var isGeneratingQr by remember(shareUri) { mutableStateOf(shareUri != null) }
    var nfcSessionActive by remember(shareUri, nfcShareManager) { mutableStateOf(false) }

    val nfcAdapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }

    LaunchedEffect(shareUri) {
        if (shareUri != null) {
            isGeneratingQr = true
            qrBitmap = QrCodeGenerator.generateQrBitmap(shareUri, sizePx = 512)
            isGeneratingQr = false
        } else {
            qrBitmap = null
            isGeneratingQr = false
        }
    }

    DisposableEffect(shareUri, nfcShareManager) {
        val started = if (shareUri != null && nfcShareManager != null) {
            nfcShareManager.startSharing(shareUri)
        } else {
            false
        }
        nfcSessionActive = started
        onDispose {
            nfcShareManager?.stopSharing()
            nfcSessionActive = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colors.surface,
                elevation = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = DEFAULT_PADDING, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(extendedColors.divider)
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Share Dish",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colors.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${food.name.capitalize()}  •  $categoryName  •  ${food.price.thousandGroupByDot()} đ",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = extendedColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    Box(
                        modifier = Modifier
                            .size(224.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(22.dp))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isGeneratingQr -> {
                                CircularProgressIndicator(color = MaterialTheme.colors.primary)
                            }
                            qrBitmap != null -> {
                                Image(
                                    bitmap = qrBitmap!!.asImageBitmap(),
                                    contentDescription = "QR code for ${food.name}",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Text(
                                    text = "Unable to generate QR code for this dish.",
                                    color = extendedColors.textSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    val nfcStatusText = when {
                        nfcAdapter == null -> "NFC hardware unavailable — use QR code or Share Text."
                        !nfcAdapter.isEnabled -> "NFC is off in system settings — scan the QR code to share."
                        nfcSessionActive -> "NFC HCE active — hold phones back-to-back to share."
                        else -> "Scan this QR code from Foodomer to import."
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(extendedColors.cardAccent)
                            .border(1.dp, extendedColors.cardAccentBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = nfcStatusText,
                            color = MaterialTheme.colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, extendedColors.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                backgroundColor = MaterialTheme.colors.surface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                        ) {
                            Text(
                                text = "Close",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colors.onSurface
                            )
                        }

                        CommonButton(
                            label = "Share Text",
                            modifier = Modifier.weight(1.2f),
                            fillMaxWidth = true,
                            textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            icon = {
                                Icon(
                                    painter = painterResource(R.drawable.icon_share),
                                    contentDescription = null,
                                    tint = LocalContentColor.current,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = {
                                val shareText = buildString {
                                    appendLine(food.name.capitalize())
                                    appendLine("Category: $categoryName")
                                    appendLine("Price: ${food.price.thousandGroupByDot()} đ")
                                    if (food.restaurantName.isNotBlank()) {
                                        appendLine("Place: ${food.restaurantName}")
                                    }
                                    if (food.address.isNotBlank()) {
                                        appendLine("Address: ${food.address}")
                                    }
                                    if (food.description.isNotBlank()) {
                                        appendLine()
                                        appendLine(food.description)
                                    }
                                    if (shareUri != null) {
                                        appendLine()
                                        append(shareUri)
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, food.name.capitalize())
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share dish via"))
                                } catch (_: ActivityNotFoundException) {
                                    onMessage("No app available to share this dish.")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
