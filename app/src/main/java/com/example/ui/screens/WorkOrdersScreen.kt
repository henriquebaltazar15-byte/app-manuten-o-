package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ReformaOrange
import com.example.util.formatCurrency
import com.example.util.parseDecimalInput
import com.example.viewmodel.ReformaWorkspaceData

@Composable
fun WorkOrdersScreen(
    data: ReformaWorkspaceData,
    onSaveWorkOrder: (WorkOrder) -> Unit,
    onDeleteWorkOrder: (String) -> Unit,
    onToggleStage: (WorkOrder, String) -> Unit,
    onSavePhoto: (PhotoRecord) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var selectedWorkId by remember { mutableStateOf<String?>(null) }
    var editingWorkOrder by remember { mutableStateOf<WorkOrder?>(null) }
    var deletingWorkOrder by remember { mutableStateOf<WorkOrder?>(null) }

    val selectedWork = remember(data.workOrders, selectedWorkId) {
        data.workOrders.firstOrNull { it.id == selectedWorkId }
    }

    if (selectedWork != null) {
        WorkOrderDetailScreen(
            order = selectedWork,
            data = data,
            onBack = { selectedWorkId = null },
            onEdit = { editingWorkOrder = selectedWork },
            onDelete = { deletingWorkOrder = selectedWork },
            onToggleStage = { stageId -> onToggleStage(selectedWork, stageId) },
            onSaveWorkOrder = onSaveWorkOrder,
            onSavePhoto = onSavePhoto,
            onDeletePhoto = onDeletePhoto,
            onShowMessage = onShowMessage
        )
    } else {
        val filtered = remember(data.workOrders, searchQuery, selectedStatus) {
            val q = searchQuery.trim().lowercase()
            data.workOrders.filter { wo ->
                val matchStatus = selectedStatus == null || wo.status == selectedStatus
                val matchQuery = q.isEmpty() ||
                    wo.title.lowercase().contains(q) ||
                    wo.orderNumber.lowercase().contains(q) ||
                    wo.clientName.lowercase().contains(q) ||
                    wo.responsibleName.lowercase().contains(q)
                matchStatus && matchQuery
            }
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { editingWorkOrder = WorkOrder() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nova obra") },
                    modifier = Modifier.testTag("add_work_fab")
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
                    text = "Obras e Ordens de Serviço",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${data.workOrders.size} obra(s) • ${data.workOrders.count { it.status == WorkOrderStatus.EM_ANDAMENTO.name }} em andamento",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                SearchInputField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Buscar por número, título, cliente ou responsável...",
                    testTag = "works_search_input"
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text("Todas") }
                        )
                    }
                    items(WorkOrderStatus.entries) { st ->
                        FilterChip(
                            selected = selectedStatus == st.name,
                            onClick = { selectedStatus = if (selectedStatus == st.name) null else st.name },
                            label = { Text(st.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.Construction,
                        title = "Nenhuma obra registrada",
                        subtitle = "Converta um orçamento aprovado ou crie uma nova ordem de serviço para acompanhar etapas, fotos e despesas.",
                        actionLabel = "Nova obra",
                        onAction = { editingWorkOrder = WorkOrder() }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filtered, key = { it.id }) { wo ->
                            val paidForWork = data.payments
                                .filter { it.workOrderId == wo.id && it.status == PaymentStatus.RECEBIDO.name }
                                .sumOf { it.amount }
                            val remaining = (wo.contractedValue - paidForWork).coerceAtLeast(0.0)
                            val photosCount = data.photos.count { it.workOrderId == wo.id }

                            Surface(
                                onClick = { selectedWorkId = wo.id },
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
                                            text = wo.orderNumber,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ReformaOrange
                                        )
                                        StatusBadge(
                                            label = WorkOrderStatus.fromName(wo.status).label,
                                            color = workStatusColor(wo.status)
                                        )
                                    }

                                    Text(
                                        text = wo.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = "${wo.clientName.ifBlank { "Sem cliente" }}${if (wo.responsibleName.isNotBlank()) " • Resp.: ${wo.responsibleName}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Progress Bar
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Progresso da obra",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${wo.progressPercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (wo.progressPercent >= 100L) EmeraldSuccess else ReformaOrange
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { (wo.progressPercent / 100f).coerceIn(0f, 1f) },
                                            color = if (wo.progressPercent >= 100L) EmeraldSuccess else ReformaOrange,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Contratado: ${formatCurrency(wo.contractedValue)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Saldo: ${formatCurrency(remaining)} • $photosCount foto(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (editingWorkOrder != null) {
        WorkOrderFormDialog(
            initial = editingWorkOrder!!,
            clients = data.clients,
            onDismiss = { editingWorkOrder = null },
            onSave = { saved ->
                onSaveWorkOrder(saved)
                editingWorkOrder = null
            }
        )
    }

    if (deletingWorkOrder != null) {
        ConfirmDeleteDialog(
            title = "Excluir obra",
            message = "Deseja excluir ${deletingWorkOrder!!.orderNumber} - ${deletingWorkOrder!!.title}?",
            onConfirm = {
                if (selectedWorkId == deletingWorkOrder!!.id) selectedWorkId = null
                onDeleteWorkOrder(deletingWorkOrder!!.id)
                deletingWorkOrder = null
            },
            onDismiss = { deletingWorkOrder = null }
        )
    }
}

@Composable
private fun WorkOrderFormDialog(
    initial: WorkOrder,
    clients: List<Client>,
    onDismiss: () -> Unit,
    onSave: (WorkOrder) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var clientId by remember { mutableStateOf(initial.clientId) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var clientPhone by remember { mutableStateOf(initial.clientPhone) }
    var clientWhatsapp by remember { mutableStateOf(initial.clientWhatsapp) }
    var address by remember { mutableStateOf(initial.address) }
    var description by remember { mutableStateOf(initial.description) }
    var startDateMillis by remember { mutableStateOf(initial.startDateMillis) }
    var expectedEndMillis by remember { mutableStateOf(if (initial.expectedEndDateMillis > 0L) initial.expectedEndDateMillis else System.currentTimeMillis() + 7L * 86_400_000L) }
    var responsible by remember { mutableStateOf(initial.responsibleName) }
    var teamMembers by remember { mutableStateOf(initial.teamMembers) }
    var materialsUsed by remember { mutableStateOf(initial.materialsUsed) }
    var valueText by remember { mutableStateOf(if (initial.contractedValue > 0) initial.contractedValue.toString() else "") }
    var status by remember { mutableStateOf(initial.status) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nova Obra / OS" else "Editar ${initial.orderNumber}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título da obra *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (clients.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Cliente",
                        selectedText = clientName.ifBlank { "Selecione um cliente..." },
                        options = clients,
                        optionLabel = { it.fullName },
                        onOptionSelected = { c ->
                            clientId = c.id
                            clientName = c.fullName
                            clientPhone = c.phone
                            clientWhatsapp = c.whatsapp
                            if (address.isBlank()) address = c.formattedAddress()
                        }
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Endereço da obra") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Status da obra",
                    selectedText = WorkOrderStatus.fromName(status).label,
                    options = WorkOrderStatus.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { status = it.name }
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Valor contratado (R$)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatePickerField(
                        label = "Início",
                        dateMillis = startDateMillis,
                        onDateSelected = { startDateMillis = it },
                        modifier = Modifier.weight(1f)
                    )
                    DatePickerField(
                        label = "Previsão término",
                        dateMillis = expectedEndMillis,
                        onDateSelected = { expectedEndMillis = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = responsible,
                    onValueChange = { responsible = it },
                    label = { Text("Responsável técnico / encarregado") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = teamMembers,
                    onValueChange = { teamMembers = it },
                    label = { Text("Equipe alocada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = materialsUsed,
                    onValueChange = { materialsUsed = it },
                    label = { Text("Materiais utilizados") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição") },
                    minLines = 2,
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
            Button(
                onClick = {
                    val completedAt = if (status == WorkOrderStatus.CONCLUIDA.name && initial.completedDateMillis == 0L) {
                        System.currentTimeMillis()
                    } else initial.completedDateMillis
                    onSave(
                        initial.copy(
                            title = title,
                            clientId = clientId,
                            clientName = clientName,
                            clientPhone = clientPhone,
                            clientWhatsapp = clientWhatsapp,
                            address = address,
                            description = description,
                            startDateMillis = startDateMillis,
                            expectedEndDateMillis = expectedEndMillis,
                            completedDateMillis = completedAt,
                            responsibleName = responsible,
                            teamMembers = teamMembers,
                            materialsUsed = materialsUsed,
                            contractedValue = parseDecimalInput(valueText),
                            status = status,
                            notes = notes
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
