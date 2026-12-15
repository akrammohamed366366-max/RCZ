package com.example.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AuthManager {
    private const val TAG = "Auth"

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: (FirebaseUser) -> Unit,
        onUnauthenticated: () -> Unit,
    ) {
        val existing = Firebase.auth.currentUser
        if (existing != null) {
            onAuthSuccess(existing)
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        if (clientId.isBlank()) {
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val user = authResult.user
                    if (user != null) {
                        onAuthSuccess(user)
                    } else {
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        languageCode: String = "ar",
        onAuthSuccess: (FirebaseUser) -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {},
        onAuthResultDetails: (user: FirebaseUser, isNewUser: Boolean) -> Unit = { _, _ -> },
    ) {
        val isEn = languageCode == "en"
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError(
                if (isEn) "Google Sign-In configuration is incomplete (default_web_client_id)."
                else "إعداد تسجيل الدخول بحساب Google غير مكتمل (default_web_client_id).",
            )
            return
        }
        if (clientId.isBlank()) {
            onAuthError(
                if (isEn) "Google Sign-In configuration is incomplete."
                else "إعداد تسجيل الدخول بحساب Google غير مكتمل.",
            )
            return
        }

        val activity = context as? Activity
        if (activity == null) {
            onAuthError(
                if (isEn) "Unable to open Google Sign-In dialog from this context."
                else "تعذر فتح نافذة تسجيل الدخول من هذا السياق.",
            )
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .await()
                    val user = authResult.user
                    if (user != null) {
                        val isNew = authResult.additionalUserInfo?.isNewUser ?: false
                        onAuthResultDetails(user, isNew)
                        onAuthSuccess(user)
                    } else {
                        onAuthError(
                            if (isEn) "Failed to complete Google Sign-In."
                            else "تعذر إتمام تسجيل الدخول عبر Google.",
                        )
                    }
                } else {
                    onAuthError(
                        if (isEn) "Unexpected credential type returned."
                        else "نوع بيانات الاعتماد غير متوقع.",
                    )
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(mapAuthError(e, isEn, fallbackAr = "فشل تسجيل الدخول بحساب Google.", fallbackEn = "Google Sign-In failed."))
            }
        }
    }

    fun signInWithEmailPassword(
        email: String,
        password: String,
        scope: CoroutineScope,
        languageCode: String = "ar",
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit,
    ) {
        val isEn = languageCode == "en"
        scope.launch {
            try {
                val result = Firebase.auth
                    .signInWithEmailAndPassword(email.trim(), password)
                    .await()
                val user = result.user
                if (user != null) {
                    onSuccess(user)
                } else {
                    onError(
                        if (isEn) "Unable to complete sign-in."
                        else "تعذر إتمام تسجيل الدخول.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Email sign-in failed", e)
                onError(mapAuthError(e, isEn, fallbackAr = "فشل تسجيل الدخول بالبريد الإلكتروني.", fallbackEn = "Email sign-in failed."))
            }
        }
    }

    fun registerWithEmailPassword(
        fullName: String,
        email: String,
        password: String,
        scope: CoroutineScope,
        languageCode: String = "ar",
        onSuccess: (FirebaseUser) -> Unit,
        onError: (String) -> Unit,
    ) {
        val isEn = languageCode == "en"
        scope.launch {
            try {
                val result = Firebase.auth
                    .createUserWithEmailAndPassword(email.trim(), password)
                    .await()
                val user = result.user
                if (user != null) {
                    runCatching {
                        val profileUpdates = userProfileChangeRequest {
                            displayName = fullName.trim()
                        }
                        user.updateProfile(profileUpdates).await()
                    }
                    onSuccess(user)
                } else {
                    onError(
                        if (isEn) "Could not create Firebase account."
                        else "تعذر إنشاء الحساب في Firebase.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Email registration failed", e)
                onError(mapAuthError(e, isEn, fallbackAr = "فشل إنشاء الحساب.", fallbackEn = "Registration failed."))
            }
        }
    }

    fun sendPasswordReset(
        email: String,
        scope: CoroutineScope,
        languageCode: String = "ar",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val isEn = languageCode == "en"
        scope.launch {
            try {
                Firebase.auth.sendPasswordResetEmail(email.trim()).await()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Password reset failed", e)
                onError(mapAuthError(e, isEn, fallbackAr = "تعذر إرسال رابط استعادة كلمة المرور.", fallbackEn = "Failed to send password reset email."))
            }
        }
    }

    fun signInWithApple(
        context: Context,
        scope: CoroutineScope,
        languageCode: String = "ar",
        onSuccess: (FirebaseUser, Boolean) -> Unit,
        onError: (String) -> Unit,
    ) {
        val isEn = languageCode == "en"
        val activity = context as? Activity
        if (activity == null) {
            onError(
                if (isEn) "Unable to open Apple Sign-In from this context."
                else "تعذر فتح نافذة تسجيل الدخول عبر Apple من هذا السياق.",
            )
            return
        }
        scope.launch {
            try {
                val provider = OAuthProvider.newBuilder("apple.com")
                    .setScopes(listOf("email", "name"))
                    .build()
                val pending = Firebase.auth.pendingAuthResult
                val result = if (pending != null) {
                    pending.await()
                } else {
                    Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
                }
                val user = result.user
                if (user != null) {
                    val isNew = result.additionalUserInfo?.isNewUser ?: false
                    onSuccess(user, isNew)
                } else {
                    onError(
                        if (isEn) "Failed to complete Apple Sign-In."
                        else "تعذر إتمام تسجيل الدخول عبر Apple.",
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Apple Sign-In failed", e)
                onError(mapAuthError(e, isEn, fallbackAr = "فشل تسجيل الدخول عبر Apple.", fallbackEn = "Apple Sign-In failed."))
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onBeforeAuthSignOut: () -> Unit = {},
        onSignOutComplete: () -> Unit = {},
    ) {
        scope.launch {
            withContext(NonCancellable) {
                onBeforeAuthSignOut()
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }

    private fun mapAuthError(
        e: Exception,
        isEn: Boolean,
        fallbackAr: String,
        fallbackEn: String,
    ): String = when (e) {
        is FirebaseAuthInvalidUserException -> when (e.errorCode) {
            "ERROR_USER_DISABLED" ->
                if (isEn) "This account has been disabled." else "تم إيقاف هذا الحساب."
            else ->
                if (isEn) "No account found with this email." else "لا يوجد حساب مسجل بهذا البريد الإلكتروني."
        }
        is FirebaseAuthInvalidCredentialsException ->
            if (isEn) "Incorrect email or password." else "البريد الإلكتروني أو كلمة المرور غير صحيحة."
        is FirebaseAuthUserCollisionException ->
            if (isEn) "This email is already registered." else "هذا البريد الإلكتروني مستخدم بالفعل."
        is FirebaseAuthWeakPasswordException ->
            if (isEn) "Password is too weak (use at least 6 characters)." else "كلمة المرور ضعيفة جداً (استخدم 6 أحرف على الأقل)."
        is FirebaseNetworkException ->
            if (isEn) "Network error — check your internet connection." else "تعذر الاتصال بالإنترنت؛ تحقق من الشبكة."
        else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: if (isEn) fallbackEn else fallbackAr
    }
}
