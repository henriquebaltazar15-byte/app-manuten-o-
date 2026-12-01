package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectorField
import com.example.util.formatCurrency
import com.example.util.parseDecimalInput
import java.util.Calendar

@Composable
fun PaymentFormDialog(
    initial: PaymentRecord,
    clients: List<Client>,
    workOrders: List<WorkOrder>,
    onDismiss: () -> Unit,
    onSave: (PaymentRecord) -> Unit
) {
    var clientId by remember { mutableStateOf(initial.clientId) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var workOrderId by remember { mutableStateOf(initial.workOrderId) }
    var workOrderTitle by remember { mutableStateOf(initial.workOrderTitle) }
    var amountText by remember { mutableStateOf(if (initial.amount > 0) initial.amount.toString() else "") }
    var dateMillis by remember { mutableStateOf(initial.dateMillis) }
    var method by remember { mutableStateOf(PaymentMethod.fromName(initial.paymentMethod)) }
    var status by remember { mutableStateOf(PaymentStatus.fromName(initial.status)) }
    var description by remember { mutableStateOf(initial.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Registrar Pagamento" else "Editar Receita", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (clients.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Cliente",
                        selectedText = clientName.ifBlank { "Selecione um cliente (opcional)" },
                        options = clients,
                        optionLabel = { it.fullName },
                        onOptionSelected = {
                            clientId = it.id
                            clientName = it.fullName
                        }
                    )
                }
                if (workOrders.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Obra vinculada",
                        selectedText = workOrderTitle.ifBlank { "Selecione uma obra (opcional)" },
                        options = workOrders,
                        optionLabel = { "${it.orderNumber} - ${it.title}" },
                        onOptionSelected = {
                            workOrderId = it.id
                            workOrderTitle = it.title
                            if (clientId.isBlank() && it.clientId.isNotBlank()) {
                                clientId = it.clientId
                                clientName = it.clientName
                            }
                        }
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Valor (R$) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(
                    label = "Data de recebimento",
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )
                DropdownSelectorField(
                    label = "Forma de pagamento",
                    selectedText = method.label,
                    options = PaymentMethod.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { method = it }
                )
                DropdownSelectorField(
                    label = "Situação",
                    selectedText = status.label,
                    options = PaymentStatus.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { status = it }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = parseDecimalInput(amountText)
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            clientId = clientId,
                            clientName = clientName,
                            workOrderId = workOrderId,
                            workOrderTitle = workOrderTitle,
                            amount = amount,
                            dateMillis = dateMillis,
                            paymentMethod = method.name,
                            description = description.ifBlank { "Pagamento recebido" },
                            status = status.name
                        )
                    )
                },
                enabled = amount > 0.0
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun ReceivableFormDialog(
    initial: ReceivableRecord,
    clients: List<Client>,
    workOrders: List<WorkOrder>,
    onDismiss: () -> Unit,
    onSave: (ReceivableRecord) -> Unit
) {
    var clientId by remember { mutableStateOf(initial.clientId) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var workOrderId by remember { mutableStateOf(initial.workOrderId) }
    var workOrderTitle by remember { mutableStateOf(initial.workOrderTitle) }
    var description by remember { mutableStateOf(initial.description) }
    var contractedText by remember { mutableStateOf(if (initial.contractedAmount > 0) initial.contractedAmount.toString() else "") }
    var downPaymentText by remember { mutableStateOf(if (initial.downPayment > 0) initial.downPayment.toString() else "") }
    var installmentCountText by remember { mutableStateOf(initial.installmentCount.coerceAtLeast(1L).toString()) }
    var firstDueMillis by remember { mutableStateOf(initial.dueDateMillis) }

    val contracted = parseDecimalInput(contractedText)
    val down = parseDecimalInput(downPaymentText).coerceAtMost(contracted)
    val count = (installmentCountText.toLongOrNull() ?: 1L).coerceIn(1L, 60L)
    val perInstallment = ((contracted - down).coerceAtLeast(0.0)) / count

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nova Conta a Receber" else "Editar Conta", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição * (ex.: Reforma Cozinha)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (clients.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Cliente",
                        selectedText = clientName.ifBlank { "Selecione um cliente..." },
                        options = clients,
                        optionLabel = { it.fullName },
                        onOptionSelected = {
                            clientId = it.id
                            clientName = it.fullName
                        }
                    )
                }
                if (workOrders.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Obra vinculada",
                        selectedText = workOrderTitle.ifBlank { "Selecione uma obra (opcional)" },
                        options = workOrders,
                        optionLabel = { "${it.orderNumber} - ${it.title}" },
                        onOptionSelected = {
                            workOrderId = it.id
                            workOrderTitle = it.title
                            if (contractedText.isBlank() && it.contractedValue > 0) {
                                contractedText = it.contractedValue.toString()
                            }
                            if (clientId.isBlank() && it.clientId.isNotBlank()) {
                                clientId = it.clientId
                                clientName = it.clientName
                            }
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = contractedText,
                        onValueChange = { contractedText = it },
                        label = { Text("Valor total *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = downPaymentText,
                        onValueChange = { downPaymentText = it },
                        label = { Text("Entrada (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = installmentCountText,
                        onValueChange = { installmentCountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Parcelas") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.weight(1.5f)) {
                        DatePickerField(
                            label = "1º Vencimento",
                            dateMillis = firstDueMillis,
                            onDateSelected = { firstDueMillis = it }
                        )
                    }
                }
                Text(
                    text = "Parcelas: ${count}x de ${formatCurrency(perInstallment)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val generatedInstallments = if (initial.id.isNotBlank() && initial.installments.size.toLong() == count) {
                        initial.installments
                    } else {
                        (1..count).map { num ->
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = firstDueMillis
                                add(Calendar.MONTH, (num - 1).toInt())
                            }
                            InstallmentItem(
                                number = num,
                                amount = perInstallment,
                                dueDateMillis = cal.timeInMillis,
                                paidAmount = 0.0,
                                status = ReceivableStatus.PENDENTE.name
                            )
                        }
                    }
                    val paid = if (initial.id.isBlank()) down else initial.paidAmount
                    val status = when {
                        paid + 0.01 >= contracted && contracted > 0 -> ReceivableStatus.PAGO.name
                        paid > 0 -> ReceivableStatus.PARCIALMENTE_PAGO.name
                        else -> ReceivableStatus.PENDENTE.name
                    }
                    onSave(
                        initial.copy(
                            clientId = clientId,
                            clientName = clientName,
                            workOrderId = workOrderId,
                            workOrderTitle = workOrderTitle,
                            description = description,
                            contractedAmount = contracted,
                            downPayment = down,
                            installmentCount = count,
                            installmentValue = perInstallment,
                            paidAmount = paid,
                            dueDateMillis = firstDueMillis,
                            status = status,
                            installments = generatedInstallments
                        )
                    )
                },
                enabled = description.isNotBlank() && contracted > 0.0
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun RegisterReceivablePaymentDialog(
    receivable: ReceivableRecord,
    onDismiss: () -> Unit,
    onConfirm: (Double, PaymentMethod) -> Unit
) {
    val remaining = (receivable.contractedAmount - receivable.paidAmount).coerceAtLeast(0.0)
    val defaultVal = minOf(receivable.installmentValue.takeIf { it > 0 } ?: remaining, remaining)
    var amountText by remember { mutableStateOf(String.format("%.2f", defaultVal)) }
    var method by remember { mutableStateOf(PaymentMethod.PIX) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Recebimento", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saldo devedor: ${formatCurrency(remaining)}", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Valor recebido (pode ser parcial)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Forma de pagamento",
                    selectedText = method.label,
                    options = PaymentMethod.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { method = it }
                )
            }
        },
        confirmButton = {
            val valParsed = parseDecimalInput(amountText)
            Button(
                onClick = { onConfirm(valParsed, method) },
                enabled = valParsed > 0.0
            ) {
                Text("Confirmar Baixa")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun ExpenseFormDialog(
    initial: ExpenseRecord,
    workOrders: List<WorkOrder>,
    onDismiss: () -> Unit,
    onSave: (ExpenseRecord) -> Unit
) {
    var category by remember { mutableStateOf(ExpenseCategory.fromName(initial.category)) }
    var description by remember { mutableStateOf(initial.description) }
    var supplier by remember { mutableStateOf(initial.supplier) }
    var amountText by remember { mutableStateOf(if (initial.amount > 0) initial.amount.toString() else "") }
    var dateMillis by remember { mutableStateOf(initial.dateMillis) }
    var method by remember { mutableStateOf(PaymentMethod.fromName(initial.paymentMethod)) }
    var workOrderId by remember { mutableStateOf(initial.workOrderId) }
    var workOrderTitle by remember { mutableStateOf(initial.workOrderTitle) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Registrar Despesa" else "Editar Despesa", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DropdownSelectorField(
                    label = "Categoria da despesa",
                    selectedText = category.label,
                    options = ExpenseCategory.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { category = it }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Valor (R$) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(
                    label = "Data da despesa",
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )
                DropdownSelectorField(
                    label = "Forma de pagamento",
                    selectedText = method.label,
                    options = PaymentMethod.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { method = it }
                )
                if (workOrders.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Obra vinculada (opcional)",
                        selectedText = workOrderTitle.ifBlank { "Despesa geral da empresa" },
                        options = workOrders,
                        optionLabel = { "${it.orderNumber} - ${it.title}" },
                        onOptionSelected = {
                            workOrderId = it.id
                            workOrderTitle = it.title
                        }
                    )
                }
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Fornecedor / Beneficiário") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = parseDecimalInput(amountText)
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            category = category.name,
                            description = description,
                            supplier = supplier,
                            amount = amount,
                            dateMillis = dateMillis,
                            paymentMethod = method.name,
                            workOrderId = workOrderId,
                            workOrderTitle = workOrderTitle,
                            notes = notes
                        )
                    )
                },
                enabled = description.isNotBlank() && amount > 0.0
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
