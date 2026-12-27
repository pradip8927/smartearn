package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.UserProfile
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SunsetOrange

@Composable
fun KycVerificationScreen(
    profile: UserProfile?,
    busy: Boolean,
    onSubmitKyc: (
        aadhaarNumber: String,
        panNumber: String,
        aadhaarSelected: Boolean,
        panSelected: Boolean,
        faceCaptured: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var aadhaarNumber by remember { mutableStateOf("") }
    var panNumber by remember { mutableStateOf("") }
    var aadhaarUri by remember { mutableStateOf<Uri?>(null) }
    var panUri by remember { mutableStateOf<Uri?>(null) }
    var faceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var faceUri by remember { mutableStateOf<Uri?>(null) }
    var localError by remember { mutableStateOf<String?>(null) }

    val aadhaarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) aadhaarUri = uri }

    val panPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) panUri = uri }

    val facePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            faceUri = uri
            faceBitmap = null
        }
    }

    val selfieCamera = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            faceBitmap = bitmap
            faceUri = null
        }
    }

    val kycStatus = profile?.kycStatus ?: "PENDING"
    val isVerified = kycStatus == "VERIFIED"
    val hasFace = faceBitmap != null || faceUri != null
    val hasAadhaar = aadhaarUri != null
    val hasPan = panUri != null
    val aadhaarValid = aadhaarNumber.length == 12 && aadhaarNumber.all(Char::isDigit)
    val panRegex = remember { Regex("^[A-Z]{5}[0-9]{4}[A-Z]$") }
    val panValid = panRegex.matches(panNumber)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("kyc_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("KYC Verification", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Status Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            if (isVerified) listOf(Color(0xFF047857), EmeraldSuccess)
                            else listOf(DeepSapphire, RoyalBlue, SunsetOrange)
                        )
                    )
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isVerified) Icons.Rounded.VerifiedUser else Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVerified) "KYC Verified (Success)" else "Identity Verification",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = when (kycStatus) {
                                "VERIFIED" -> "Approved by Admin. Eligible for withdrawals."
                                "SUBMITTED" -> "Documents received. Awaiting Admin / e-KYC verification."
                                "REJECTED" -> profile?.kycRejectionReason?.ifBlank { "Please re-upload valid clear documents." }
                                    ?: "Please re-upload valid clear documents."
                                else -> "Upload Aadhaar, PAN, and a live selfie to submit KYC."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    StatusPill(kycStatus)
                }
            }
        }

        // Privacy & Real Verification Notice
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Privacy-safe: only masked Aadhaar (last 4 digits) & PAN metadata are stored in Firestore. Live UIDAI e-KYC & biometric face matching require a licensed provider API, so submissions move to SUBMITTED until verified by Admin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Step 1: Aadhaar Card
        item {
            KycStepCard(
                stepNumber = 1,
                title = "Aadhaar Card",
                subtitle = "12-digit number & front photo",
                icon = Icons.Rounded.Badge,
                completed = hasAadhaar && aadhaarValid
            ) {
                OutlinedTextField(
                    value = aadhaarNumber,
                    onValueChange = { aadhaarNumber = it.filter(Char::isDigit).take(12) },
                    label = { Text("Aadhaar Number (12 digits)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = aadhaarNumber.isNotEmpty() && !aadhaarValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_aadhaar_input")
                )
                Spacer(Modifier.height(10.dp))
                UploadPreviewBox(
                    uri = aadhaarUri,
                    label = "Upload Aadhaar Photo (Photo Picker)",
                    onClick = {
                        aadhaarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    testTag = "kyc_upload_aadhaar_button"
                )
            }
        }

        // Step 2: PAN Card
        item {
            KycStepCard(
                stepNumber = 2,
                title = "PAN Card",
                subtitle = "10-character PAN (e.g. ABCDE1234F) & photo",
                icon = Icons.Rounded.CreditCard,
                completed = hasPan && panValid
            ) {
                OutlinedTextField(
                    value = panNumber,
                    onValueChange = { panNumber = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10) },
                    label = { Text("PAN Number") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    singleLine = true,
                    isError = panNumber.isNotEmpty() && !panValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kyc_pan_input")
                )
                Spacer(Modifier.height(10.dp))
                UploadPreviewBox(
                    uri = panUri,
                    label = "Upload PAN Photo (Photo Picker)",
                    onClick = {
                        panPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    testTag = "kyc_upload_pan_button"
                )
            }
        }

        // Step 3: Live Face Selfie
        item {
            KycStepCard(
                stepNumber = 3,
                title = "Live Face Selfie",
                subtitle = "Take a clear front-facing photo",
                icon = Icons.Rounded.FaceRetouchingNatural,
                completed = hasFace
            ) {
                if (faceBitmap != null) {
                    Image(
                        bitmap = faceBitmap!!.asImageBitmap(),
                        contentDescription = "Captured selfie preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                } else if (faceUri != null) {
                    AsyncImage(
                        model = faceUri,
                        contentDescription = "Selected selfie preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { selfieCamera.launch(null) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kyc_capture_selfie_button")
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera Selfie")
                    }
                    OutlinedButton(
                        onClick = {
                            facePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kyc_pick_selfie_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery")
                    }
                }
            }
        }

        if (localError != null) {
            item {
                Text(
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseError
                )
            }
        }

        // Submit Button
        item {
            Button(
                onClick = {
                    when {
                        !aadhaarValid -> localError = "Enter a valid 12-digit Aadhaar number."
                        !hasAadhaar -> localError = "Please upload your Aadhaar card photo."
                        !panValid -> localError = "Enter a valid 10-character PAN (e.g. ABCDE1234F)."
                        !hasPan -> localError = "Please upload your PAN card photo."
                        !hasFace -> localError = "Please capture or upload a live face selfie."
                        else -> {
                            localError = null
                            onSubmitKyc(aadhaarNumber, panNumber, true, true, true, onBack)
                        }
                    }
                },
                enabled = !busy && !isVerified,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("kyc_submit_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = if (isVerified) "Already Verified" else "Submit KYC for Verification",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun KycStepCard(
    stepNumber: Int,
    title: String,
    subtitle: String,
    icon: ImageVector,
    completed: Boolean,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (completed) EmeraldSuccess.copy(alpha = 0.16f) else RoyalBlue.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (completed) Icons.Rounded.CheckCircle else icon,
                            contentDescription = null,
                            tint = if (completed) EmeraldSuccess else RoyalBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Step $stepNumber: $title", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun UploadPreviewBox(
    uri: Uri?,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (uri != null) 140.dp else 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = if (uri != null) EmeraldSuccess else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Text(
                    "Change photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.UploadFile, null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = RoyalBlue)
            }
        }
    }
}
