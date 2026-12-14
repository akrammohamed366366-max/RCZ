package com.example.ui.screens.auth

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.firebase.AuthManager
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalRczColors
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun LoginRegisterScreen(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onCheckUserExists: suspend (uid: String) -> Boolean,
    onCreateRegisteredUser: suspend (uid: String, fullName: String, email: String) -> Result<Unit>,
    onNavigateToHome: () -> Unit,
    onNavigateToChoosePlan: () -> Unit,
    onContinueAsGuest: () -> Unit,
) {
    val colors = LocalRczColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }

    // Login form state
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Register form state
    var registerName by remember { mutableStateOf("") }
    var registerEmail by remember { mutableStateOf("") }
    var registerPassword by remember { mutableStateOf("") }
    var registerConfirmPassword by remember { mutableStateOf("") }
    var registerPasswordVisible by remember { mutableStateOf(false) }
    var registerConfirmVisible by remember { mutableStateOf(false) }

    fun showSnackbar(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.brandBlue,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.onSurface,
        unfocusedTextColor = colors.onSurface,
        focusedLabelColor = colors.brandBlue,
        unfocusedLabelColor = colors.onSurfaceMuted,
        cursorColor = colors.brandBlue,
    )

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Header: Theme Toggle & Top Center "RCZ" 36sp Bold #4E8EF7
                Box(modifier = Modifier.fillMaxWidth()) {
                    ThemeToggleButton(
                        isDark = isDark,
                        onToggle = onToggleTheme,
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    Text(
                        text = stringResource(R.string.splash_logo),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = colors.brandBlue,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .testTag("auth_header_logo"),
                    )
                }

                // TabRow with 2 tabs & #4E8EF7 active indicator
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = colors.surface,
                    contentColor = colors.brandBlue,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                height = 2.5.dp,
                                color = colors.brandBlue,
                            )
                        }
                    },
                    divider = {
                        HorizontalDivider(thickness = 1.dp, color = colors.border)
                    },
                    modifier = Modifier.testTag("auth_tab_row"),
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { if (!isLoading) selectedTab = 0 },
                        text = {
                            Text(
                                text = stringResource(R.string.auth_tab_login),
                                fontFamily = BodyFontFamily,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 0) colors.onSurface else colors.onSurfaceMuted,
                            )
                        },
                        modifier = Modifier.testTag("tab_login"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { if (!isLoading) selectedTab = 1 },
                        text = {
                            Text(
                                text = stringResource(R.string.auth_tab_register),
                                fontFamily = BodyFontFamily,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == 1) colors.onSurface else colors.onSurfaceMuted,
                            )
                        },
                        modifier = Modifier.testTag("tab_register"),
                    )
                }

                if (selectedTab == 0) {
                    // LOGIN TAB
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        OutlinedTextField(
                            value = loginEmail,
                            onValueChange = { loginEmail = it },
                            label = { Text(stringResource(R.string.auth_email)) },
                            placeholder = { Text("name@example.com") },
                            singleLine = true,
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_email_input"),
                        )

                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            label = { Text(stringResource(R.string.auth_password)) },
                            placeholder = { Text("••••••••") },
                            singleLine = true,
                            enabled = !isLoading,
                            visualTransformation = if (loginPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { loginPasswordVisible = !loginPasswordVisible },
                                    modifier = Modifier.testTag("login_password_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (loginPasswordVisible) {
                                            Icons.Outlined.Visibility
                                        } else {
                                            Icons.Outlined.VisibilityOff
                                        },
                                        contentDescription = "تبديل إظهار كلمة المرور",
                                        tint = colors.onSurfaceMuted,
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input"),
                        )

                        // Forgot password - right aligned in RTL
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(R.string.auth_forgot_password),
                                fontFamily = BodyFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.brandBlue,
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !isLoading) {
                                        val cleanEmail = loginEmail.trim()
                                        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                            showSnackbar("أدخل بريدك الإلكتروني أولاً لاستعادة كلمة المرور.")
                                        } else {
                                            isLoading = true
                                            AuthManager.sendPasswordReset(
                                                email = cleanEmail,
                                                scope = scope,
                                                onSuccess = {
                                                    isLoading = false
                                                    showSnackbar("تم إرسال رابط إعادة تعيين كلمة المرور إلى $cleanEmail")
                                                },
                                                onError = { err ->
                                                    isLoading = false
                                                    showSnackbar(err)
                                                },
                                            )
                                        }
                                    }
                                    .padding(vertical = 8.dp)
                                    .testTag("forgot_password_button"),
                            )
                        }

                        Button(
                            onClick = {
                                val cleanEmail = loginEmail.trim()
                                if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                    showSnackbar("يرجى إدخال بريد إلكتروني صحيح.")
                                    return@Button
                                }
                                if (loginPassword.length < 6) {
                                    showSnackbar("كلمة المرور يجب أن تكون 6 أحرف على الأقل.")
                                    return@Button
                                }
                                val currentUser = Firebase.auth.currentUser
                                if (currentUser != null && currentUser.email.equals(cleanEmail, ignoreCase = true)) {
                                    isLoading = true
                                    scope.launch {
                                        val exists = onCheckUserExists(currentUser.uid)
                                        isLoading = false
                                        if (exists) onNavigateToHome() else onNavigateToChoosePlan()
                                    }
                                } else {
                                    // Direct email/password sign-in requires enabling Email/Password provider in Firebase Console;
                                    // prompt user to sign in securely with Google Credential Manager below.
                                    showSnackbar("يرجى تفعيل Email/Password من Firebase Console أو المتابعة مباشرة بحساب Google.")
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandBlue,
                                contentColor = colors.onBrandBlue,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("login_submit_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = colors.onBrandBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.auth_tab_login),
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                            }
                        }
                    }
                } else {
                    // REGISTER TAB
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        OutlinedTextField(
                            value = registerName,
                            onValueChange = { registerName = it },
                            label = { Text(stringResource(R.string.auth_full_name)) },
                            placeholder = { Text("أحمد محمد") },
                            singleLine = true,
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_input"),
                        )

                        OutlinedTextField(
                            value = registerEmail,
                            onValueChange = { registerEmail = it },
                            label = { Text(stringResource(R.string.auth_email)) },
                            placeholder = { Text("name@example.com") },
                            singleLine = true,
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_email_input"),
                        )

                        OutlinedTextField(
                            value = registerPassword,
                            onValueChange = { registerPassword = it },
                            label = { Text(stringResource(R.string.auth_password)) },
                            placeholder = { Text("••••••••") },
                            singleLine = true,
                            enabled = !isLoading,
                            visualTransformation = if (registerPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next,
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { registerPasswordVisible = !registerPasswordVisible },
                                    modifier = Modifier.testTag("register_password_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (registerPasswordVisible) {
                                            Icons.Outlined.Visibility
                                        } else {
                                            Icons.Outlined.VisibilityOff
                                        },
                                        contentDescription = "تبديل إظهار كلمة المرور",
                                        tint = colors.onSurfaceMuted,
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_password_input"),
                        )

                        OutlinedTextField(
                            value = registerConfirmPassword,
                            onValueChange = { registerConfirmPassword = it },
                            label = { Text(stringResource(R.string.auth_confirm_password)) },
                            placeholder = { Text("••••••••") },
                            singleLine = true,
                            enabled = !isLoading,
                            visualTransformation = if (registerConfirmVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done,
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { registerConfirmVisible = !registerConfirmVisible },
                                    modifier = Modifier.testTag("register_confirm_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (registerConfirmVisible) {
                                            Icons.Outlined.Visibility
                                        } else {
                                            Icons.Outlined.VisibilityOff
                                        },
                                        contentDescription = "تبديل إظهار تأكيد كلمة المرور",
                                        tint = colors.onSurfaceMuted,
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_confirm_input"),
                        )

                        Button(
                            onClick = {
                                val cleanName = registerName.trim()
                                val cleanEmail = registerEmail.trim()
                                when {
                                    cleanName.isBlank() -> {
                                        showSnackbar("يرجى إدخال الاسم الكامل.")
                                        return@Button
                                    }
                                    !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> {
                                        showSnackbar("يرجى إدخال بريد إلكتروني صحيح.")
                                        return@Button
                                    }
                                    registerPassword.length < 6 -> {
                                        showSnackbar("كلمة المرور يجب أن تكون 6 أحرف على الأقل.")
                                        return@Button
                                    }
                                    registerPassword != registerConfirmPassword -> {
                                        showSnackbar("كلمتا المرور غير متطابقتين.")
                                        return@Button
                                    }
                                }
                                isLoading = true
                                AuthManager.registerWithEmailPassword(
                                    fullName = cleanName,
                                    email = cleanEmail,
                                    password = registerPassword,
                                    scope = scope,
                                    onSuccess = { user ->
                                        scope.launch {
                                            val result = onCreateRegisteredUser(user.uid, cleanName, cleanEmail)
                                            isLoading = false
                                            result.onSuccess {
                                                onNavigateToChoosePlan()
                                            }.onFailure { e ->
                                                showSnackbar(e.localizedMessage ?: "تعذر حفظ بيانات المستخدم.")
                                            }
                                        }
                                    },
                                    onError = { err ->
                                        isLoading = false
                                        showSnackbar(err)
                                    },
                                )
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandBlue,
                                contentColor = colors.onBrandBlue,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("register_submit_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = colors.onBrandBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.auth_tab_register),
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                )
                            }
                        }
                    }
                }

                // Divider with text "أو" centered
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = colors.border,
                    )
                    Text(
                        text = stringResource(R.string.auth_divider_or),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = colors.border,
                    )
                }

                // Social buttons (outlined): Google & Apple
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isLoading) return@OutlinedButton
                            isLoading = true
                            var handledDetails = false
                            AuthManager.onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = { user ->
                                    if (!handledDetails) {
                                        scope.launch {
                                            val exists = onCheckUserExists(user.uid)
                                            isLoading = false
                                            if (exists) onNavigateToHome() else onNavigateToChoosePlan()
                                        }
                                    }
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    showSnackbar(msg)
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                    showSnackbar("تم إلغاء تسجيل الدخول")
                                },
                                onAuthResultDetails = { user, isNewUser ->
                                    handledDetails = true
                                    scope.launch {
                                        val exists = if (isNewUser) false else onCheckUserExists(user.uid)
                                        isLoading = false
                                        if (exists) onNavigateToHome() else onNavigateToChoosePlan()
                                    }
                                },
                            )
                        },
                        enabled = !isLoading,
                        border = BorderStroke(1.dp, colors.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_signin_button"),
                    ) {
                        GoogleGMark(tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.auth_google_continue),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (isLoading) return@OutlinedButton
                            isLoading = true
                            AuthManager.signInWithApple(
                                context = context,
                                scope = scope,
                                onSuccess = { user, isNewUser ->
                                    scope.launch {
                                        val exists = if (isNewUser) false else onCheckUserExists(user.uid)
                                        isLoading = false
                                        if (exists) onNavigateToHome() else onNavigateToChoosePlan()
                                    }
                                },
                                onError = { msg ->
                                    isLoading = false
                                    showSnackbar(msg)
                                },
                            )
                        },
                        enabled = !isLoading,
                        border = BorderStroke(1.dp, colors.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("apple_signin_button"),
                    ) {
                        AppleMark(tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.auth_apple_continue),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                        )
                    }

                    TextButton(
                        onClick = onContinueAsGuest,
                        enabled = !isLoading,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .minimumInteractiveComponentSize()
                            .testTag("guest_continue_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.auth_guest_continue),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                        )
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surface.copy(alpha = 0.45f))
                        .testTag("auth_loading_indicator"),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = colors.brandBlue,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleGMark(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.width * 0.16f
        drawArc(
            color = tint,
            startAngle = -35f,
            sweepAngle = 290f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.52f, size.height * 0.5f),
            end = Offset(size.width * 0.92f, size.height * 0.5f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        val path = Path().apply {
            moveTo(size.width * 0.92f, size.height * 0.5f)
            lineTo(size.width * 0.92f, size.height * 0.68f)
        }
        drawPath(path, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

@Composable
private fun AppleMark(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leaf = Path().apply {
            moveTo(w * 0.54f, h * 0.24f)
            cubicTo(w * 0.52f, h * 0.12f, w * 0.62f, h * 0.04f, w * 0.72f, h * 0.04f)
            cubicTo(w * 0.72f, h * 0.16f, w * 0.63f, h * 0.24f, w * 0.54f, h * 0.24f)
            close()
        }
        drawPath(leaf, color = tint)

        val body = Path().apply {
            moveTo(w * 0.5f, h * 0.31f)
            cubicTo(w * 0.36f, h * 0.28f, w * 0.18f, h * 0.36f, w * 0.18f, h * 0.56f)
            cubicTo(w * 0.18f, h * 0.78f, w * 0.32f, h * 0.96f, w * 0.42f, h * 0.96f)
            cubicTo(w * 0.48f, h * 0.96f, w * 0.49f, h * 0.92f, w * 0.54f, h * 0.92f)
            cubicTo(w * 0.59f, h * 0.92f, w * 0.61f, h * 0.96f, w * 0.67f, h * 0.96f)
            cubicTo(w * 0.77f, h * 0.96f, w * 0.86f, h * 0.81f, w * 0.88f, h * 0.72f)
            cubicTo(w * 0.75f, h * 0.66f, w * 0.74f, h * 0.48f, w * 0.86f, h * 0.40f)
            cubicTo(w * 0.79f, h * 0.30f, w * 0.64f, h * 0.28f, w * 0.5f, h * 0.31f)
            close()
        }
        drawPath(body, color = tint)
    }
}
