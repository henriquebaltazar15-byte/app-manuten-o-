package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ReformaOrange
import com.example.util.formatCurrency
import com.example.util.formatDate
import com.example.viewmodel.ReformaWorkspaceData

enum class FinanceTab(val label: String) {
    RECEITAS("Receitas"),
    A_RECEBER("A Receber"),
    DESPESAS("Despesas")
}

@Composable
fun FinanceScreen(
    data: ReformaWorkspaceData,
    initialTab: FinanceTab = FinanceTab.RECEITAS,
    openNewPaymentInitially: Boolean = false,
    openNewExpenseInitially: Boolean = false,
    onConsumedInitialAction: () -> Unit = {},
    onSavePayment: (PaymentRecord) -> Unit,
    onDeletePayment: (String) -> Unit,
    onSaveReceivable: (ReceivableRecord) -> Unit,
    onRegisterReceivablePayment: (ReceivableRecord, Double, PaymentMethod) -> Unit,
    onDeleteReceivable: (String) -> Unit,
    onSaveExpense: (ExpenseRecord) -> Unit,
    onDeleteExpense: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(initialTab) }
    var editingPayment by remember { mutableStateOf<PaymentRecord?>(null) }
    var editingReceivable by remember { mutableStateOf<ReceivableRecord?>(null) }
    var payingReceivable by remember { mutableStateOf<ReceivableRecord?>(null) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var expenseCategoryFilter by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialTab, openNewPaymentInitially, openNewExpenseInitially) {
        activeTab = initialTab
        if (openNewPaymentInitially) {
            activeTab = FinanceTab.RECEITAS
            editingPayment = PaymentRecord()
            onConsumedInitialAction()
        } else if (openNewExpenseInitially) {
            activeTab = FinanceTab.DESPESAS
            editingExpense = ExpenseRecord()
            onConsumedInitialAction()
        }
    }

    val totalReceived = remember(data.payments) {
        data.payments.filter { it.status == PaymentStatus.RECEBIDO.name }.sumOf { it.amount }
    }
    val totalPendingReceivable = remember(data.receivables) {
        data.receivables.filter { it.status != ReceivableStatus.PAGO.name }
            .sumOf { (it.contractedAmount - it.paidAmount).coerceAtLeast(0.0) }
    }
    val totalExpenses = remember(data.expenses) {
        data.expenses.sumOf { it.amount }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    when (activeTab) {
                        FinanceTab.RECEITAS -> editingPayment = PaymentRecord()
                        FinanceTab.A_RECEBER -> editingReceivable = ReceivableRecord()
                        FinanceTab.DESPESAS -> editingExpense = ExpenseRecord()
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = {
                    Text(
                        when (activeTab) {
                            FinanceTab.RECEITAS -> "Nova receita"
                            FinanceTab.A_RECEBER -> "Nova conta"
                            FinanceTab.DESPESAS -> "Nova despesa"
                        }
                    )
                },
                modifier = Modifier.testTag("finance_add_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Controle Financeiro",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniFinanceStat("Recebido", formatCurrency(totalReceived), EmeraldSuccess, Modifier.weight(1f))
                MiniFinanceStat("A Receber", formatCurrency(totalPendingReceivable), ReformaOrange, Modifier.weight(1f))
                MiniFinanceStat("Despesas", formatCurrency(totalExpenses), CoralDanger, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                FinanceTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = FinanceTab.entries.size)
                    ) {
                        Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (activeTab) {
                FinanceTab.RECEITAS -> {
                    if (data.payments.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.Payments,
                            title = "Nenhuma receita registrada",
                            subtitle = "Registre pagamentos recebidos via Pix, dinheiro, cartão ou transferência.",
                            actionLabel = "Registrar pagamento",
                            onAction = { editingPayment = PaymentRecord() }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(data.payments, key = { it.id }) { pay ->
                                Surface(
                                    onClick = { editingPayment = pay },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pay.description.ifBlank { "Recebimento" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${pay.clientName.ifBlank { "Cliente avulso" }} • ${PaymentMethod.fromName(pay.paymentMethod).label} • ${formatDate(pay.dateMillis)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (pay.workOrderTitle.isNotBlank()) {
                                                Text(
                                                    text = "Obra: ${pay.workOrderTitle}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ReformaOrange
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatCurrency(pay.amount),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldSuccess
                                            )
                                            IconButton(
                                                onClick = { onDeletePayment(pay.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir receita")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FinanceTab.A_RECEBER -> {
                    if (data.receivables.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.RequestQuote,
                            title = "Nenhuma conta a receber",
                            subtitle = "Controle valores contratados, entrada, parcelas, vencimentos e pagamentos parciais.",
                            actionLabel = "Cadastrar conta a receber",
                            onAction = { editingReceivable = ReceivableRecord() }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(data.receivables, key = { it.id }) { rec ->
                                val owed = (rec.contractedAmount - rec.paidAmount).coerceAtLeast(0.0)
                                val displayStatus = if (owed > 0.01 && rec.dueDateMillis < System.currentTimeMillis() && rec.status != ReceivableStatus.PAGO.name) {
                                    ReceivableStatus.ATRASADO.name
                                } else rec.status
                                Surface(
                                    onClick = { editingReceivable = rec },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rec.description,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            StatusBadge(
                                                label = ReceivableStatus.fromName(displayStatus).label,
                                                color = receivableStatusColor(displayStatus)
                                            )
                                        }
                                        Text(
                                            text = "${rec.clientName.ifBlank { "Sem cliente" }} • ${rec.installmentCount}x de ${formatCurrency(rec.installmentValue)} • Venc. ${formatDate(rec.dueDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Pago: ${formatCurrency(rec.paidAmount)} / ${formatCurrency(rec.contractedAmount)}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                Text(
                                                    text = "Saldo devedor: ${formatCurrency(owed)}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (owed > 0.01) ReformaOrange else EmeraldSuccess
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (owed > 0.01) {
                                                    Button(
                                                        onClick = { payingReceivable = rec },
                                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                                        modifier = Modifier.heightIn(min = 42.dp)
                                                    ) {
                                                        Text("Receber")
                                                    }
                                                }
                                                IconButton(onClick = { onDeleteReceivable(rec.id) }) {
                                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir conta")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                FinanceTab.DESPESAS -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = expenseCategoryFilter == null,
                                onClick = { expenseCategoryFilter = null },
                                label = { Text("Todas") }
                            )
                        }
                        items(ExpenseCategory.entries) { cat ->
                            FilterChip(
                                selected = expenseCategoryFilter == cat.name,
                                onClick = {
                                    expenseCategoryFilter = if (expenseCategoryFilter == cat.name) null else cat.name
                                },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val filteredExp = data.expenses.filter {
                        expenseCategoryFilter == null || it.category == expenseCategoryFilter
                    }
                    if (filteredExp.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.MoneyOff,
                            title = "Nenhuma despesa lançada",
                            subtitle = "Registre compras de materiais, ferramentas, combustível, ajudantes e terceirizados.",
                            actionLabel = "Registrar despesa",
                            onAction = { editingExpense = ExpenseRecord() }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 88.dp)
                        ) {
                            items(filteredExp, key = { it.id }) { exp ->
                                Surface(
                                    onClick = { editingExpense = exp },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            StatusBadge(
                                                label = ExpenseCategory.fromName(exp.category).label,
                                                color = CoralDanger
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = exp.description,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${formatDate(exp.dateMillis)} • ${PaymentMethod.fromName(exp.paymentMethod).label}${if (exp.workOrderTitle.isNotBlank()) " • ${exp.workOrderTitle}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "-${formatCurrency(exp.amount)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = CoralDanger
                                            )
                                            IconButton(
                                                onClick = { onDeleteExpense(exp.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir despesa")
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
    }

    if (editingPayment != null) {
        PaymentFormDialog(
            initial = editingPayment!!,
            clients = data.clients,
            workOrders = data.workOrders,
            onDismiss = { editingPayment = null },
            onSave = {
                onSavePayment(it)
                editingPayment = null
            }
        )
    }

    if (editingReceivable != null) {
        ReceivableFormDialog(
            initial = editingReceivable!!,
            clients = data.clients,
            workOrders = data.workOrders,
            onDismiss = { editingReceivable = null },
            onSave = {
                onSaveReceivable(it)
                editingReceivable = null
            }
        )
    }

    if (payingReceivable != null) {
        RegisterReceivablePaymentDialog(
            receivable = payingReceivable!!,
            onDismiss = { payingReceivable = null },
            onConfirm = { amount, method ->
                onRegisterReceivablePayment(payingReceivable!!, amount, method)
                payingReceivable = null
            }
        )
    }

    if (editingExpense != null) {
        ExpenseFormDialog(
            initial = editingExpense!!,
            workOrders = data.workOrders,
            onDismiss = { editingExpense = null },
            onSave = {
                onSaveExpense(it)
                editingExpense = null
            }
        )
    }
}

@Composable
private fun MiniFinanceStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
