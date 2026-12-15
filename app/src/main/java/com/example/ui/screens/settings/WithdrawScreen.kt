package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.PayoutMethod
import com.example.ui.components.RczBackButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawScreen(
    state: RczUiState,
    onBack: () -> Unit,
    onManagePaymentMethods: () -> Unit,
    onSubmitWithdrawal: (amountEgp: Int, method: PayoutMethod, onDone: (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val availableBalance = state.profile.withdrawableEgp
    val minWithdraw = state.appConfig.minWithdrawalEgp.coerceAtLeast(1)

    var amountInput by remember(availableBalance, minWithdraw) {
        mutableStateOf(if (availableBalance >= minWithdraw) availableBalance.toString() else "")
    }
    var selectedMethodId by remember(state.paymentMethods) {
        mutableStateOf(
            state.paymentMethods.firstOrNull { it.isDefault }?.id
                ?: state.paymentMethods.firstOrNull()?.id,
        )
    }

    val selectedMethod = state.paymentMethods.find { it.id == selectedMethodId } ?: state.paymentMethods.firstOrNull()
    val parsedAmount = amountInput.trim().toIntOrNull() ?: 0
    val amountValid = parsedAmount >= minWithdraw && parsedAmount <= availableBalance

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.withdrawTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                },
                navigationIcon = {
                    RczBackButton(
                        onClick = onBack,
                        contentDescription = strings.back,
                        modifier = Modifier.testTag("withdraw_back_button"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .testTag("withdraw_screen"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!state.appConfig.withdrawalsEnabled) {
                    item {
                        Surface(
                            color = colors.dangerRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.dangerRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.withdrawalsDisabledMsg,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.dangerRed,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.successGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = colors.successGreen,
                                )
                                Text(
                                    text = strings.availableToWithdraw,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                            Text(
                                text = "$availableBalance ${strings.currencyEgp}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.successGreen,
                            )
                            Text(
                                text = "${strings.totalEarningsStat}: ${state.profile.sellerEarningsEgp} ${strings.currencyEgp} • ${strings.minWithdrawHintPrefix} $minWithdraw ${strings.currencyEgp}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            amountInput = raw.filter { it.isDigit() }.take(6)
                        },
                        label = { Text(strings.amountToWithdraw) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = amountInput.isNotBlank() && !amountValid,
                        supportingText = {
                            if (amountInput.isNotBlank() && parsedAmount < minWithdraw) {
                                Text("${strings.minWithdrawHintPrefix} $minWithdraw ${strings.currencyEgp}")
                            } else if (parsedAmount > availableBalance) {
                                Text("${strings.insufficientBalanceError} ($availableBalance ${strings.currencyEgp})")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input"),
                    )
                }

                item {
                    Text(
                        text = strings.selectPayoutMethod,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                }

                if (state.paymentMethods.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.noPaymentMethods,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceMuted,
                                )
                                OutlinedButton(
                                    onClick = onManagePaymentMethods,
                                    modifier = Modifier.testTag("withdraw_add_method_button"),
                                ) {
                                    Text(strings.addPaymentMethod)
                                }
                            }
                        }
                    }
                } else {
                    items(state.paymentMethods, key = { it.id }) { method ->
                        val selected = selectedMethod?.id == method.id
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) colors.brandBlue.copy(alpha = 0.1f) else colors.surfaceSubtle,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (selected) colors.brandBlue else colors.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMethodId = method.id },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { selectedMethodId = method.id },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = method.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = method.accountNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val targetMethod = selectedMethod ?: return@Button
                            onSubmitWithdrawal(parsedAmount, targetMethod) { ok ->
                                if (ok) amountInput = ""
                            }
                        },
                        enabled = state.appConfig.withdrawalsEnabled && !state.isSubmittingSupport && amountValid && selectedMethod != null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandBlue,
                            contentColor = colors.onBrandBlue,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("withdraw_submit_button"),
                    ) {
                        if (state.isSubmittingSupport) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                text = strings.submitWithdrawRequest,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                if (state.withdrawals.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.withdrawHistoryTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                    }
                    items(state.withdrawals, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${item.amountEgp} ${strings.currencyEgp} • ${item.methodLabel}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = "${item.accountMask} • ${item.dateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                                val isDone = item.status == "completed"
                                val isRejected = item.status == "rejected"
                                val badgeColor = when {
                                    isDone -> colors.successGreen
                                    isRejected -> colors.dangerRed
                                    else -> colors.streakOrange
                                }
                                val badgeLabel = when {
                                    isDone -> if (strings.isArabic) "تم التحويل" else "Paid"
                                    isRejected -> if (strings.isArabic) "مرفوض" else "Rejected"
                                    else -> if (strings.isArabic) "قيد المراجعة" else "Pending"
                                }
                                Surface(
                                    color = badgeColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (isDone) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = colors.successGreen,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        } else if (isRejected) {
                                            Icon(
                                                Icons.Filled.Cancel,
                                                contentDescription = null,
                                                tint = colors.dangerRed,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = badgeColor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
