package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.model.PayoutMethod
import com.example.ui.components.RczBackButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentMethodsScreen(
    state: RczUiState,
    onBack: () -> Unit,
    onAddMethod: (type: String, label: String, accountNumber: String, holderName: String, isDefault: Boolean, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteMethod: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.paymentMethodsTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                },
                navigationIcon = {
                    RczBackButton(
                        onClick = onBack,
                        contentDescription = strings.back,
                        modifier = Modifier.testTag("payment_methods_back_button"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = colors.brandBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_payment_method_fab"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addPaymentMethod)
            }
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
                    .testTag("payment_methods_screen"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.paymentMethods.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CreditCard,
                                    contentDescription = null,
                                    tint = colors.brandBlue,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = strings.noPaymentMethods,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = if (strings.isArabic) {
                                        "أضف فودافون كاش أو إنستا باي أو حسابك البنكي لاستلام أرباح المتجر."
                                    } else {
                                        "Add Vodafone Cash, InstaPay, or a bank account to withdraw marketplace earnings."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceMuted,
                                )
                                Button(
                                    onClick = { showAddDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandBlue),
                                    modifier = Modifier.testTag("empty_add_payment_method_button"),
                                ) {
                                    Text(strings.addPaymentMethod)
                                }
                            }
                        }
                    }
                } else {
                    items(state.paymentMethods, key = { it.id }) { method ->
                        PayoutMethodCard(
                            method = method,
                            onDelete = { onDeleteMethod(method.id) },
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddPaymentMethodDialog(
            isSubmitting = state.isSubmittingSupport,
            onDismiss = { showAddDialog = false },
            onSubmit = { type, label, account, holder, isDefault ->
                onAddMethod(type, label, account, holder, isDefault) { ok ->
                    if (ok) showAddDialog = false
                }
            },
        )
    }
}

@Composable
private fun PayoutMethodCard(
    method: PayoutMethod,
    onDelete: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val icon = when (method.type) {
        "bank" -> Icons.Filled.AccountBalance
        "instapay" -> Icons.Filled.CreditCard
        else -> Icons.Filled.PhoneAndroid
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (method.isDefault) colors.brandBlue else colors.border.copy(alpha = 0.5f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = colors.brandBlue)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = method.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                        if (method.isDefault) {
                            Surface(
                                color = colors.brandBlue.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(
                                    text = if (strings.isArabic) "افتراضي" else "Default",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.brandBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = method.accountNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                    )
                    if (method.holderName.isNotBlank()) {
                        Text(
                            text = method.holderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceMuted,
                        )
                    }
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("delete_payment_method_${method.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = strings.delete,
                    tint = colors.dangerRed,
                )
            }
        }
    }
}

@Composable
private fun AddPaymentMethodDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (type: String, label: String, accountNumber: String, holderName: String, isDefault: Boolean) -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    var selectedType by remember { mutableStateOf("vodafone_cash") }
    var accountNumber by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf("") }
    var isDefault by remember { mutableStateOf(true) }

    val typeOptions = remember(strings.isArabic) {
        listOf(
            "vodafone_cash" to strings.vodafoneCash,
            "instapay" to strings.instaPay,
            "bank" to strings.bankTransfer,
        )
    }
    val selectedLabel = typeOptions.first { it.first == selectedType }.second

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceSubtle,
        title = {
            Text(
                text = strings.addPaymentMethod,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    typeOptions.forEach { (typeKey, label) ->
                        FilterChip(
                            selected = selectedType == typeKey,
                            onClick = { selectedType = typeKey },
                            label = { Text(label, maxLines = 1) },
                        )
                    }
                }
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = { Text(strings.accountNumberInput) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_method_account_input"),
                )
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = { Text(strings.holderNameInput) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_method_holder_input"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isDefault = !isDefault },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.setAsDefault, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                    Switch(checked = isDefault, onCheckedChange = { isDefault = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedType, selectedLabel, accountNumber, holderName, isDefault) },
                enabled = !isSubmitting && accountNumber.trim().length >= 4 && holderName.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.brandBlue),
                modifier = Modifier.testTag("save_payment_method_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text(strings.save)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = colors.onSurfaceMuted)
            }
        },
    )
}
