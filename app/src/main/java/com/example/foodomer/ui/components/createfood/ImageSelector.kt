package com.example.foodomer.ui.components.createfood

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.foodomer.R
import com.example.foodomer.ui.components.core.FoodAsyncImage
import com.example.foodomer.ui.theme.FoodomerTheme
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.example.foodomer.utils.createTempCameraPhotoUri

@Composable
fun ImageSelector(
    modifier: Modifier = Modifier,
    width: Dp = 148.dp,
    uri: Uri? = null,
    existingUriString: String = "",
    isError: Boolean = false,
    onSelected: (Uri?) -> Unit = {},
    onClear: () -> Unit = {}
) {
    val context = LocalContext.current
    val extendedColors = FoodomerThemeTokens.colors
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            onSelected(pickedUri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUriString?.toUri()
        pendingCameraUriString = null
        if (success && capturedUri != null) {
            onSelected(capturedUri)
        }
    }

    fun launchCameraCapture() {
        try {
            val outputUri = createTempCameraPhotoUri(context)
            pendingCameraUriString = outputUri.toString()
            cameraLauncher.launch(outputUri)
        } catch (_: ActivityNotFoundException) {
            pendingCameraUriString = null
            Toast.makeText(context, "No camera app available on this device.", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            pendingCameraUriString = null
            Toast.makeText(context, "Camera access denied.", Toast.LENGTH_SHORT).show()
        } catch (_: IllegalArgumentException) {
            pendingCameraUriString = null
            Toast.makeText(context, "Could not prepare camera file.", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            Toast.makeText(
                context,
                "Camera permission is needed to take a dish photo.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun onTakePhotoClick() {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCameraPermission) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val previewUriString = uri?.toString() ?: existingUriString
    val hasCustomPhoto = previewUriString.isNotBlank()
    val cardShape = RoundedCornerShape(24.dp)
    val previewBorderColor = if (isError) MaterialTheme.colors.error else extendedColors.cardBorder

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .aspectRatio(1f)
                .clip(cardShape)
                .background(MaterialTheme.colors.surface)
                .border(
                    width = if (isError) 1.5.dp else 1.dp,
                    color = previewBorderColor,
                    shape = cardShape
                )
                .semantics { role = Role.Button }
                .clickable {
                    singlePhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            FoodAsyncImage(
                uriString = previewUriString,
                contentDescription = if (hasCustomPhoto) "Selected food photo" else "Default Foodomer image",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colors.surface.copy(alpha = 0.92f))
                    .border(1.dp, extendedColors.cardBorder, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (hasCustomPhoto) "Custom photo" else "Default (optional)",
                    color = MaterialTheme.colors.onSurface,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(extendedColors.cardAccent)
                    .border(1.dp, extendedColors.cardAccentBorder, CircleShape)
                    .semantics { role = Role.Button }
                    .clickable(onClick = ::onTakePhotoClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_camera),
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Take Photo",
                    color = MaterialTheme.colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colors.surface)
                    .border(1.dp, extendedColors.cardBorder, CircleShape)
                    .semantics { role = Role.Button }
                    .clickable {
                        singlePhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.icon_picture),
                    contentDescription = null,
                    tint = MaterialTheme.colors.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Gallery",
                    color = MaterialTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (hasCustomPhoto) {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .semantics { role = Role.Button }
                    .clickable(onClick = onClear)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Use default image",
                    color = extendedColors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ImageSelectorPreview() {
    FoodomerTheme {
        ImageSelector()
    }
}
