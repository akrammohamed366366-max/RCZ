package com.example.ui.screens.settings

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.notifications.StudyReminderScheduler
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalRczColors
import java.util.Locale

enum class PolicyType {
    PRIVACY,
    TERMS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerDialog(
    initialTimeHHmm: String,
    onDismiss: () -> Unit,
    onConfirmTime: (String) -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val (initHour, initMinute) = remember(initialTimeHHmm) {
        StudyReminderScheduler.parseTime(initialTimeHHmm)
    }
    val timePickerState = rememberTimePickerState(
        initialHour = initHour,
        initialMinute = initMinute,
        is24Hour = true,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = colors.surfaceSubtle,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.6f)),
            modifier = Modifier.testTag("reminder_time_picker_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = strings.dailyStudyReminder,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )

                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = colors.surface,
                        selectorColor = colors.brandBlue,
                        timeSelectorSelectedContainerColor = colors.brandBlue.copy(alpha = 0.2f),
                        timeSelectorSelectedContentColor = colors.brandBlue,
                        timeSelectorUnselectedContainerColor = colors.surface,
                        timeSelectorUnselectedContentColor = colors.onSurface,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel, color = colors.onSurfaceMuted)
                    }
                    Button(
                        onClick = {
                            val formatted = String.format(
                                Locale.US,
                                "%02d:%02d",
                                timePickerState.hour,
                                timePickerState.minute,
                            )
                            onConfirmTime(formatted)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandBlue,
                            contentColor = colors.onBrandBlue,
                        ),
                        modifier = Modifier.testTag("reminder_time_confirm_button"),
                    ) {
                        Text(strings.confirm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolicyWebViewDialog(
    policyType: PolicyType,
    isDarkTheme: Boolean,
    commissionPercent: Int = 13,
    onDismiss: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val titleText = when (policyType) {
        PolicyType.PRIVACY -> strings.privacyPolicy
        PolicyType.TERMS -> strings.termsConditions
    }
    val htmlBody = remember(policyType, isDarkTheme, strings.isArabic, commissionPercent) {
        buildPolicyHtml(policyType, isDarkTheme, strings.isArabic, commissionPercent)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("policy_webview_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.close,
                                tint = colors.onSurface,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
                )
            },
        ) { innerPadding ->
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = false
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = WebViewClient()
                        loadDataWithBaseURL(
                            "https://rcz.study",
                            htmlBody,
                            "text/html",
                            "UTF-8",
                            null,
                        )
                    }
                },
                update = { webView ->
                    webView.loadDataWithBaseURL(
                        "https://rcz.study",
                        htmlBody,
                        "text/html",
                        "UTF-8",
                        null,
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("policy_webview"),
            )
        }
    }
}

@Composable
fun DeleteAccountConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceSubtle,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = colors.dangerRed)
                Text(
                    text = strings.deleteAccountTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            }
        },
        text = {
            Text(
                text = strings.deleteAccountWarning,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceMuted,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.dangerRed,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("confirm_delete_account_button"),
            ) {
                Text(strings.delete)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_account_button"),
            ) {
                Text(strings.cancel, color = colors.onSurfaceMuted)
            }
        },
    )
}

private fun buildPolicyHtml(
    policyType: PolicyType,
    isDarkTheme: Boolean,
    isArabic: Boolean,
    commissionPercent: Int,
): String {
    val bg = if (isDarkTheme) "#0F0F14" else "#F8F9FC"
    val fg = if (isDarkTheme) "#F3F4F6" else "#111827"
    val muted = if (isDarkTheme) "#9CA3AF" else "#6B7280"
    val cardBg = if (isDarkTheme) "#171722" else "#FFFFFF"
    val accent = "#4E8EF7"
    val safeCommission = commissionPercent.coerceIn(0, 50)
    val sellerShare = 100 - safeCommission

    val title = when (policyType) {
        PolicyType.PRIVACY -> if (isArabic) "سياسة الخصوصية - RCZ" else "Privacy Policy - RCZ"
        PolicyType.TERMS -> if (isArabic) "الشروط والأحكام - RCZ" else "Terms & Conditions - RCZ"
    }

    val body = when (policyType) {
        PolicyType.PRIVACY -> if (isArabic) {
            """
                <h2>جمع البيانات واستخدامها</h2>
                <p>يحفظ تطبيق RCZ مجموعات المذاكرة والبطاقات والإحصائيات الخاصة بك في حسابك على Firebase Firestore لتوفير المزامنة الفورية عبر أجهزتك.</p>
                <h2>حماية الخصوصية</h2>
                <p>تظل بياناتك الدراسية خاصة بك، ولا تتم مشاركة بريدك الإلكتروني أو معلومات حسابك مع أي طرف خارجي.</p>
                <h2>حذف الحساب والبيانات</h2>
                <p>يمكنك حذف حسابك وجميع بياناتك بشكل نهائي في أي وقت من صفحة الإعدادات داخل التطبيق.</p>
            """.trimIndent()
        } else {
            """
                <h2>Data Collection & Sync</h2>
                <p>RCZ stores your flashcard decks, study progress, and statistics in Firebase Firestore for real-time cross-device sync.</p>
                <h2>Privacy & Security</h2>
                <p>Your study materials stay private to your account and uploaded files are encrypted via Firebase Storage.</p>
                <h2>Account Deletion</h2>
                <p>You can permanently delete your account and associated data anytime from Settings.</p>
            """.trimIndent()
        }
        PolicyType.TERMS -> if (isArabic) {
            """
                <h2>استخدام منصة RCZ</h2>
                <p>تتيح منصة RCZ أدوات البطاقات التعليمية والتكرار المتباعد مجاناً، بينما تتوفر أدوات الذكاء الاصطناعي ووضع الاختبار والبطولات عبر اشتراك RCZ Premium.</p>
                <h2>متجر المحتوى التعليمي</h2>
                <p>يحتفظ البائعون بنسبة $sellerShare% من صافي مبيعات الملخصات المعتمدة مقابل $safeCommission% عمولة تشغيل للمنصة.</p>
                <h2>التواصل والدعم</h2>
                <p>للاستفسارات أو طلبات السحب والدعم الفني، تواصل معنا عبر البريد: support@rcz.study</p>
            """.trimIndent()
        } else {
            """
                <h2>Using RCZ</h2>
                <p>RCZ provides flashcard decks and spaced repetition for free, while AI Generator, Exam Mode, and Tournaments are available with RCZ Premium.</p>
                <h2>Marketplace Creator Split</h2>
                <p>Creators keep $sellerShare% of approved study pack sales with a $safeCommission% platform fee.</p>
                <h2>Support</h2>
                <p>For inquiries or payout support, email us at support@rcz.study.</p>
            """.trimIndent()
        }
    }

    val langAttr = if (isArabic) "ar" else "en"
    val dirAttr = if (isArabic) "rtl" else "ltr"

    return """
        <!DOCTYPE html>
        <html lang="$langAttr" dir="$dirAttr">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <style>
            body { background: $bg; color: $fg; font-family: sans-serif; padding: 20px; line-height: 1.7; margin: 0; }
            .card { background: $cardBg; border-radius: 14px; padding: 18px; margin-bottom: 14px; }
            h1 { color: $accent; font-size: 20px; margin-top: 0; }
            h2 { font-size: 16px; color: $accent; margin: 14px 0 6px; }
            p { color: $muted; font-size: 14px; margin: 0 0 10px; }
          </style>
        </head>
        <body>
          <div class="card">
            <h1>$title</h1>
            $body
          </div>
        </body>
        </html>
    """.trimIndent()
}
