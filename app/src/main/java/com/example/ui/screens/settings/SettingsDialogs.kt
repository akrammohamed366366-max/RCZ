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
import com.example.ui.theme.LocalRczColors
import java.util.Locale

enum class PolicyType(val titleAr: String) {
    PRIVACY("سياسة الخصوصية"),
    TERMS("الشروط والأحكام"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerDialog(
    initialTimeHHmm: String,
    onDismiss: () -> Unit,
    onConfirmTime: (String) -> Unit,
) {
    val colors = LocalRczColors.current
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
                    text = "اختر وقت تذكير المذاكرة اليومي",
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
                        Text("إلغاء", color = colors.onSurfaceMuted)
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
                        Text("تأكيد")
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
    onDismiss: () -> Unit,
) {
    val colors = LocalRczColors.current
    val htmlBody = remember(policyType, isDarkTheme) {
        buildPolicyHtml(policyType, isDarkTheme)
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
                            text = policyType.titleAr,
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
                                contentDescription = "إغلاق",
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
                    text = "هل أنت متأكد؟",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            }
        },
        text = {
            Text(
                text = "هيتحذف كل بياناتك بشكل نهائي",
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
                Text("حذف")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_account_button"),
            ) {
                Text("إلغاء", color = colors.onSurfaceMuted)
            }
        },
    )
}

private fun buildPolicyHtml(policyType: PolicyType, isDarkTheme: Boolean): String {
    val bg = if (isDarkTheme) "#0F0F14" else "#F8F9FC"
    val fg = if (isDarkTheme) "#F3F4F6" else "#111827"
    val muted = if (isDarkTheme) "#9CA3AF" else "#6B7280"
    val cardBg = if (isDarkTheme) "#171722" else "#FFFFFF"
    val accent = "#4E8EF7"

    val body = when (policyType) {
        PolicyType.PRIVACY -> """
            <h2>جمع البيانات واستخدامها</h2>
            <p>يحفظ تطبيق RCZ مجموعات المذاكرة والبطاقات والإحصائيات الخاصة بك في حسابك على Firebase Firestore لتوفير المزامنة الفورية عبر أجهزتك.</p>
            <h2>حماية الخصوصية</h2>
            <p>تظل بياناتك الدراسية خاصة بك، ولا تتم مشاركة بريدك الإلكتروني أو معلومات حسابك مع أي طرف خارجي. يتم تشفير الملفات المرفوعة في المتجر عبر Firebase Storage.</p>
            <h2>حذف الحساب والبيانات</h2>
            <p>يمكنك حذف حسابك وجميع بياناتك بشكل نهائي في أي وقت من صفحة الإعدادات داخل التطبيق.</p>
        """.trimIndent()
        PolicyType.TERMS -> """
            <h2>استخدام منصة RCZ</h2>
            <p>تتيح منصة RCZ أدوات البطاقات التعليمية والتكرار المتباعد مجاناً، بينما تتوفر أدوات الذكاء الاصطناعي ووضع الاختبار والبطولات عبر اشتراك RCZ Premium.</p>
            <h2>متجر المحتوى التعليمي</h2>
            <p>يحتفظ البائعون بنسبة 87% من صافي مبيعات الملخصات المعتمدة مقابل 13% عمولة تشغيل للمنصة. تخضع جميع الملفات المرفوعة للمراجعة الإدارية للتأكد من جودة المحتوى وأصالته.</p>
            <h2>التواصل والدعم</h2>
            <p>للاستفسارات أو طلبات السحب والدعم الفني، تواصل معنا عبر البريد: support@rcz.study</p>
        """.trimIndent()
    }

    return """
        <!DOCTYPE html>
        <html lang="ar" dir="rtl">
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
            <h1>${policyType.titleAr} - RCZ</h1>
            $body
          </div>
        </body>
        </html>
    """.trimIndent()
}
