package com.example.foodomer.ui.components.createfood

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.foodomer.R
import com.example.foodomer.ui.components.map.OsmLocationPickerView
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.CurrentLocationUtils
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LocationPickerDialog(
    isOpen: Boolean,
    initialLatitude: Double?,
    initialLongitude: Double?,
    onConfirm: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    BackHandler(enabled = true, onBack = onDismiss)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extendedColors = FoodomerThemeTokens.colors
    var pickedLat by remember(isOpen, initialLatitude) { mutableStateOf(initialLatitude) }
    var pickedLng by remember(isOpen, initialLongitude) { mutableStateOf(initialLongitude) }
    var hasLocationPermission by remember(isOpen) {
        mutableStateOf(CurrentLocationUtils.hasLocationPermission(context))
    }
    var userLocation by remember(isOpen) { mutableStateOf<Pair<Double, Double>?>(null) }
    var centerOnUserNonce by remember(isOpen) { mutableIntStateOf(0) }
    var isLocating by remember(isOpen) { mutableStateOf(false) }
    var locationNotice by remember(isOpen) { mutableStateOf<String?>(null) }

    fun locateAndPin() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            locationNotice = null
            try {
                val coords = CurrentLocationUtils.fetchCurrentLocation(context)
                if (coords != null) {
                    userLocation = coords
                    pickedLat = coords.first
                    pickedLng = coords.second
                    centerOnUserNonce += 1
                } else {
                    locationNotice = "Unable to get current location. Check GPS settings."
                }
            } finally {
                isLocating = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            CurrentLocationUtils.hasLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            locateAndPin()
        } else {
            locationNotice = "Location permission denied. Tap the map to pin manually."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colors.surface,
            elevation = 12.dp,
            border = BorderStroke(1.dp, extendedColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pin Restaurant Location",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colors.onSurface
                )
                Text(
                    text = "Tap anywhere on the map to drop or move the restaurant pin.",
                    fontSize = 13.sp,
                    color = extendedColors.textSecondary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 140.dp, max = 320.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(18.dp))
                ) {
                    OsmLocationPickerView(
                        pickedLatitude = pickedLat,
                        pickedLongitude = pickedLng,
                        onPickLocation = { lat, lng ->
                            pickedLat = lat
                            pickedLng = lng
                            locationNotice = null
                        },
                        userLocation = userLocation,
                        centerOnUserNonce = centerOnUserNonce,
                        showMyLocationOverlay = hasLocationPermission,
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics {
                                role = Role.Button
                                contentDescription = "Go to current location"
                            }
                            .clickable(enabled = !isLocating) {
                                if (CurrentLocationUtils.hasLocationPermission(context)) {
                                    hasLocationPermission = true
                                    locateAndPin()
                                } else {
                                    permissionLauncher.launch(CurrentLocationUtils.LOCATION_PERMISSIONS)
                                }
                            },
                        shape = CircleShape,
                        color = MaterialTheme.colors.surface.copy(alpha = 0.94f),
                        elevation = 6.dp,
                        border = BorderStroke(1.dp, extendedColors.cardBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.2.dp,
                                    color = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.icon_my_location),
                                    contentDescription = null,
                                    tint = MaterialTheme.colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extendedColors.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val notice = locationNotice
                    val coordText = when {
                        notice != null -> notice
                        pickedLat != null && pickedLng != null ->
                            String.format(Locale.US, "Selected: %.5f, %.5f", pickedLat, pickedLng)
                        else -> "No pin selected yet — tap the map or GPS icon"
                    }
                    Text(
                        text = coordText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            notice != null -> MaterialTheme.colors.error
                            pickedLat != null -> MaterialTheme.colors.primary
                            else -> extendedColors.textSecondary
                        }
                    )
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extendedColors.cardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            backgroundColor = MaterialTheme.colors.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colors.onSurface
                        )
                    }

                    Button(
                        onClick = {
                            val lat = pickedLat
                            val lng = pickedLng
                            if (lat != null && lng != null) {
                                onConfirm(lat, lng)
                            }
                        },
                        enabled = pickedLat != null && pickedLng != null,
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = MaterialTheme.colors.primary,
                            contentColor = MaterialTheme.colors.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Confirm Pin",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
