package com.example.ui.screens.marketplace

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.firebase.AuthManager
import com.example.ui.components.RczBackButton
import com.example.ui.components.ThemeToggleButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeSubject
import com.example.ui.theme.LocalRczColors
import java.util.Locale

private const val MAX_FILE_SIZE_BYTES = 50L * 1024L * 1024L

private data class PickedFileMeta(
    val name: String,
    val sizeBytes: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadSellScreen(
    isSignedIn: Boolean,
    isDarkTheme: Boolean,
    uploadCoverUrl: String?,
    uploadFileUrl: String?,
    uploadCoverProgress: Float,
    uploadFileProgress: Float,
    isUploadingCover: Boolean,
    isUploadingFile: Boolean,
    isSubmittingUpload: Boolean,
    uploadErrorMessage: String?,
    onResetUploadState: () -> Unit,
    onUploadCover: (Uri) -> Unit,
    onUploadFile: (Uri, String) -> Unit,
    onBack: () -> Unit,
    onBackToMarketplace: () -> Unit,
    onToggleTheme: () -> Unit,
    onSubmitUpload: (
        title: String,
        subject: String,
        description: String,
        priceEgp: Int,
        fileName: String,
        coverUrl: String?,
        fileUrl: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    commissionPercent: Int = 13,
    languageCode: String = "ar",
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val subjects = remember { listOf("أحياء", "رياضيات", "فيزياء", "علوم", "تاريخ", "لغة عربية", "لغة إنجليزية") }

    var currentStep by remember { mutableIntStateOf(0) }
    var isSubmitted by remember { mutableStateOf(false) }
    var isAuthenticating by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Step 1 state
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("أحياء") }
    var subjectExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var priceError by remember { mutableStateOf(false) }

    // Step 2 state
    var selectedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileSizeLabel by remember { mutableStateOf<String?>(null) }
    var fileSizeError by remember { mutableStateOf<String?>(null) }

    // Step 3 state
    var agreedToTerms by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onResetUploadState()
    }

    val safeCommission = commissionPercent.coerceIn(0, 50)
    val sellerSharePercent = 100 - safeCommission
    val numericPrice = priceText.toDoubleOrNull() ?: 0.0
    val netEarnings = numericPrice * (sellerSharePercent / 100.0)
    val formattedEarnings = remember(netEarnings) { String.format(Locale.US, "%.2f", netEarnings) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            selectedCoverUri = uri
            fileSizeError = null
            if (isSignedIn) {
                onUploadCover(uri)
            } else {
                isAuthenticating = true
                AuthManager.onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    languageCode = languageCode,
                    onAuthSuccess = {
                        isAuthenticating = false
                        onUploadCover(uri)
                    },
                    onAuthError = { msg ->
                        isAuthenticating = false
                        authError = msg
                    },
                    onAuthCancelled = {
                        isAuthenticating = false
                        authError = strings.mustSignInFirst
                    },
                )
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            val meta = resolvePickedFileMeta(context, uri)
            if (meta.sizeBytes > MAX_FILE_SIZE_BYTES) {
                fileSizeError = "${strings.fileTooLargeError} (${formatFileSize(meta.sizeBytes)})"
                selectedFileName = null
                selectedFileSizeLabel = null
                return@rememberLauncherForActivityResult
            }
            fileSizeError = null
            selectedFileName = meta.name
            selectedFileSizeLabel = if (meta.sizeBytes > 0L) formatFileSize(meta.sizeBytes) else strings.readyToUpload
            if (isSignedIn) {
                onUploadFile(uri, meta.name)
            } else {
                isAuthenticating = true
                AuthManager.onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    languageCode = languageCode,
                    onAuthSuccess = {
                        isAuthenticating = false
                        onUploadFile(uri, meta.name)
                    },
                    onAuthError = { msg ->
                        isAuthenticating = false
                        authError = msg
                    },
                    onAuthCancelled = {
                        isAuthenticating = false
                        authError = strings.mustSignInFirst
                    },
                )
            }
        }
    }

    BackHandler(enabled = !isSubmitted && currentStep > 0) {
        currentStep -= 1
    }

    if (isSubmitted) {
        Scaffold(
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = modifier.fillMaxSize(),
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
                    .testTag("upload_success_view"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(colors.successGreen.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = strings.sentForReviewTitle,
                            tint = colors.successGreen,
                            modifier = Modifier.size(56.dp),
                        )
                    }

                    Text(
                        text = strings.sentForReviewTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = strings.sentForReviewSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                    )
                }

                Button(
                    onClick = onBackToMarketplace,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandBlue,
                        contentColor = colors.onBrandBlue,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("upload_done_button"),
                ) {
                    Text(
                        text = strings.continueLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        RczBackButton(onClick = onBack, contentDescription = strings.back)
                        Text(
                            text = strings.uploadSellTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    ThemeToggleButton(isDark = isDarkTheme, onToggle = onToggleTheme)
                }

                StepIndicatorRow(
                    currentStep = currentStep,
                    steps = listOf(strings.stepDetails, strings.stepFile, strings.stepReview),
                )
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep -= 1 },
                        enabled = !isSubmittingUpload,
                        border = BorderStroke(1.dp, colors.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("upload_prev_button"),
                    ) {
                        Text(strings.previous, color = colors.onSurface)
                    }
                }

                when (currentStep) {
                    0 -> {
                        Button(
                            onClick = {
                                val titleValid = title.trim().isNotEmpty()
                                val priceValid = numericPrice >= 1.0
                                titleError = !titleValid
                                priceError = !priceValid
                                if (titleValid && priceValid) {
                                    currentStep = 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandBlue,
                                contentColor = colors.onBrandBlue,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("upload_next_button"),
                        ) {
                            Text(
                                text = strings.next,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    1 -> {
                        val bothUploadsDone = !uploadCoverUrl.isNullOrBlank() &&
                            !uploadFileUrl.isNullOrBlank() &&
                            !isUploadingCover &&
                            !isUploadingFile
                        Button(
                            onClick = { currentStep = 2 },
                            enabled = bothUploadsDone,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandBlue,
                                contentColor = colors.onBrandBlue,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("upload_next_button"),
                        ) {
                            Text(
                                text = strings.next,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }

                    else -> {
                        Button(
                            enabled = agreedToTerms && !isAuthenticating && !isSubmittingUpload,
                            onClick = {
                                authError = null
                                val submitNow = {
                                    onSubmitUpload(
                                        title.trim(),
                                        subject,
                                        description.trim(),
                                        numericPrice.toInt().coerceAtLeast(1),
                                        selectedFileName ?: "notes.pdf",
                                        uploadCoverUrl,
                                        uploadFileUrl,
                                    ) {
                                        isSubmitted = true
                                    }
                                }
                                if (isSignedIn) {
                                    submitNow()
                                } else {
                                    isAuthenticating = true
                                    AuthManager.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        languageCode = languageCode,
                                        onAuthSuccess = {
                                            isAuthenticating = false
                                            submitNow()
                                        },
                                        onAuthError = { msg ->
                                            isAuthenticating = false
                                            authError = msg
                                        },
                                        onAuthCancelled = {
                                            isAuthenticating = false
                                            authError = strings.mustSignInFirst
                                        },
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.streakOrange,
                                contentColor = colors.onBrandBlue,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("upload_submit_button"),
                        ) {
                            if (isSubmittingUpload) {
                                CircularProgressIndicator(
                                    color = colors.onBrandBlue,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Text(
                                    text = if (isAuthenticating) strings.loading else strings.sendForReview,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("upload_sell_screen"),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (currentStep) {
                0 -> {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError && it.trim().isNotEmpty()) titleError = false
                        },
                        label = { Text(strings.contentTitleLabel) },
                        placeholder = { Text(strings.contentTitlePlaceholder) },
                        isError = titleError,
                        supportingText = if (titleError) {
                            { Text(strings.contentTitleRequired) }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.brandBlue,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_title_input"),
                    )

                    ExposedDropdownMenuBox(
                        expanded = subjectExpanded,
                        onExpandedChange = { subjectExpanded = !subjectExpanded },
                    ) {
                        OutlinedTextField(
                            value = localizeSubject(subject, strings.isArabic),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.subjectLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceSubtle,
                                unfocusedContainerColor = colors.surfaceSubtle,
                                focusedBorderColor = colors.brandBlue,
                                unfocusedBorderColor = colors.border,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("upload_subject_dropdown"),
                        )
                        ExposedDropdownMenu(
                            expanded = subjectExpanded,
                            onDismissRequest = { subjectExpanded = false },
                            containerColor = colors.surfaceSubtle,
                        ) {
                            subjects.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(localizeSubject(item, strings.isArabic), color = colors.onSurface) },
                                    onClick = {
                                        subject = item
                                        subjectExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.shortDescriptionLabel) },
                        placeholder = { Text(strings.shortDescriptionLabel) },
                        minLines = 4,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.brandBlue,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_description_input"),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() } && input.length <= 5) {
                                    priceText = input
                                    if (priceError && (input.toDoubleOrNull() ?: 0.0) >= 1.0) {
                                        priceError = false
                                    }
                                }
                            },
                            label = { Text(strings.priceEgpLabel) },
                            placeholder = { Text("50") },
                            isError = priceError,
                            supportingText = if (priceError) {
                                { Text(strings.priceRequiredError) }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceSubtle,
                                unfocusedContainerColor = colors.surfaceSubtle,
                                focusedBorderColor = colors.brandBlue,
                                unfocusedBorderColor = colors.border,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_price_input"),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.youWillReceivePrefix} $formattedEarnings ${strings.currencyEgp}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.successGreen,
                                modifier = Modifier.testTag("seller_earnings_text"),
                            )
                            Text(
                                text = "${strings.rczCommissionLabel} $safeCommission%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }
                }

                1 -> {
                    Text(
                        text = strings.coverImageTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceSubtle)
                            .dashedBorder(
                                strokeWidth = 1.5.dp,
                                color = if (uploadCoverUrl != null) colors.successGreen else colors.border,
                                cornerRadius = 14.dp,
                            )
                            .clickable(enabled = !isUploadingCover && !isAuthenticating) {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .testTag("pick_cover_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selectedCoverUri != null || uploadCoverUrl != null) {
                            AsyncImage(
                                model = selectedCoverUri ?: uploadCoverUrl,
                                contentDescription = strings.coverImageTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface.copy(alpha = 0.85f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (uploadCoverUrl != null) strings.coverUploaded else strings.changeCover,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (uploadCoverUrl != null) colors.successGreen else colors.onSurface,
                                )
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = strings.pickCoverImage,
                                    tint = colors.brandBlue,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = strings.pickCoverImage,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = strings.coverFormatsHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }
                    }

                    if (isUploadingCover) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${strings.loading} ${(uploadCoverProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.brandBlue,
                            )
                            LinearProgressIndicator(
                                progress = { uploadCoverProgress.coerceIn(0f, 1f) },
                                color = colors.brandBlue,
                                trackColor = colors.surfaceSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .testTag("cover_upload_progress"),
                            )
                        }
                    }

                    Text(
                        text = strings.contentFileTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceSubtle)
                            .dashedBorder(
                                strokeWidth = 1.5.dp,
                                color = if (uploadFileUrl != null) colors.successGreen else colors.border,
                                cornerRadius = 14.dp,
                            )
                            .clickable(enabled = !isUploadingFile && !isAuthenticating) {
                                filePickerLauncher.launch("*/*")
                            }
                            .padding(24.dp)
                            .testTag("pick_document_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (selectedFileName != null) Icons.Filled.Description else Icons.Filled.CloudUpload,
                                contentDescription = strings.uploadFileHere,
                                tint = if (uploadFileUrl != null) colors.successGreen else colors.brandBlue,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = selectedFileName ?: strings.uploadFileHere,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = selectedFileSizeLabel?.let { size ->
                                    if (uploadFileUrl != null) "$size ✓" else size
                                } ?: strings.fileLimitHint,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uploadFileUrl != null) colors.successGreen else colors.onSurfaceMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (isUploadingFile) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${strings.loading} ${(uploadFileProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.brandBlue,
                            )
                            LinearProgressIndicator(
                                progress = { uploadFileProgress.coerceIn(0f, 1f) },
                                color = colors.brandBlue,
                                trackColor = colors.surfaceSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .testTag("file_upload_progress"),
                            )
                        }
                    }

                    if (fileSizeError != null) {
                        Text(
                            text = fileSizeError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dangerRed,
                            modifier = Modifier.testTag("file_size_error"),
                        )
                    }
                    val step2Error = uploadErrorMessage ?: authError
                    if (step2Error != null) {
                        Text(
                            text = step2Error,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dangerRed,
                        )
                    }
                }

                else -> {
                    OutlinedCard(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        colors = CardDefaults.outlinedCardColors(containerColor = colors.surfaceSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_summary_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = strings.contentSummaryTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            SummaryRow("${strings.contentTitleLabel}:", title.ifBlank { "-" })
                            SummaryRow("${strings.subjectLabel}:", localizeSubject(subject, strings.isArabic))
                            SummaryRow("${strings.priceEgpLabel}:", "${numericPrice.toInt()} ${strings.currencyEgp}")
                            HorizontalDivider(thickness = 1.dp, color = colors.border)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${strings.youWillReceivePrefix} $formattedEarnings ${strings.currencyEgp}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.successGreen,
                                )
                                Text(
                                    text = "${strings.rczCommissionLabel} $safeCommission%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }
                    }

                    OutlinedCard(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        colors = CardDefaults.outlinedCardColors(containerColor = colors.surfaceSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .testTag("seller_terms_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.sellerAgreementTitle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            Text(
                                text = if (strings.isArabic) {
                                    """
                                        1. ملكية المحتوى: أقر بأن الملفات والملخصات المرفوعة من إعدادي الأصلي ولا تنتهك حقوق النشر أو الملكية الفكرية لأي جهة.
                                        2. منع مشاركة بيانات التواصل: يُمنع إدراج أرقام هواتف أو روابط تواصل خارجية أو طلب تحويلات مالية خارج منصة RCZ.
                                        3. العمولة والأرباح: تحصل منصة RCZ على عمولة $safeCommission% من كل عملية بيع ويُضاف صافي الأرباح ($sellerSharePercent%) إلى رصيدك القابل للسحب.
                                        4. سياسة المراجعة: تحتفظ إدارة RCZ بالحق في قبول أو رفض أو حذف أي محتوى مخالف.
                                    """.trimIndent()
                                } else {
                                    """
                                        1. Ownership: I confirm all uploaded notes and decks are original work and do not infringe copyright.
                                        2. No Off-Platform Links: Sharing phone numbers, external payment links, or off-platform contact details is prohibited.
                                        3. Commission & Payouts: RCZ applies a $safeCommission% platform fee; $sellerSharePercent% net revenue is credited to your withdrawable balance.
                                        4. Moderation: RCZ Admins reserve the right to reject or remove any non-compliant listing.
                                    """.trimIndent()
                                },
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { agreedToTerms = !agreedToTerms }
                            .padding(vertical = 4.dp)
                            .testTag("agree_terms_row"),
                    ) {
                        Checkbox(
                            checked = agreedToTerms,
                            onCheckedChange = { agreedToTerms = it },
                            colors = CheckboxDefaults.colors(checkedColor = colors.brandBlue),
                            modifier = Modifier.testTag("agree_terms_checkbox"),
                        )
                        Text(
                            text = strings.agreeToTerms,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                        )
                    }

                    val step3Error = uploadErrorMessage ?: authError
                    if (step3Error != null) {
                        Text(
                            text = step3Error,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.dangerRed,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepIndicatorRow(
    currentStep: Int,
    steps: List<String>,
) {
    val colors = LocalRczColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upload_step_indicator"),
        verticalAlignment = Alignment.Top,
    ) {
        steps.forEachIndexed { index, label ->
            val isCompleted = index < currentStep
            val isActive = index == currentStep
            val circleFill = when {
                isCompleted -> colors.successGreen
                isActive -> colors.brandBlue
                else -> Color.Transparent
            }
            val circleBorder = when {
                isCompleted -> colors.successGreen
                isActive -> colors.brandBlue
                else -> colors.border
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.width(64.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(circleFill)
                        .border(2.dp, circleBorder, CircleShape)
                        .testTag("step_circle_$index"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.onBrandBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isActive) colors.onBrandBlue else colors.onSurfaceMuted,
                        )
                    }
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isActive || isCompleted) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = when {
                        isCompleted -> colors.successGreen
                        isActive -> colors.onSurface
                        else -> colors.onSurfaceMuted
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }

            if (index < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 14.dp)
                        .height(2.dp)
                        .background(if (index < currentStep) colors.successGreen else colors.border),
                )
            }
        }
    }
}

private fun Modifier.dashedBorder(
    strokeWidth: Dp,
    color: Color,
    cornerRadius: Dp,
): Modifier = drawBehind {
    val strokePx = strokeWidth.toPx()
    val radiusPx = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
        ),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
    )
}

@Composable
private fun SummaryRow(label: String, value: String) {
    val colors = LocalRczColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.onSurface,
        )
    }
}

private fun resolvePickedFileMeta(context: Context, uri: Uri): PickedFileMeta {
    var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "study_notes.pdf"
    var sizeBytes = -1L

    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) {
                    cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
            }
        }
    }

    if (sizeBytes < 0L) {
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length >= 0L) {
                    sizeBytes = afd.length
                }
            }
        }
    }
    return PickedFileMeta(name = displayName, sizeBytes = sizeBytes)
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.2f MB", mb)
    } else {
        String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }
}
