package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.formatCurrency
import com.example.util.formatDate
import com.example.util.openDialer
import com.example.util.openWhatsApp
import com.example.viewmodel.ReformaWorkspaceData
import java.io.File

@Composable
fun ClientsScreen(
    data: ReformaWorkspaceData,
    openNewClientInitially: Boolean = false,
    onConsumedInitialAction: () -> Unit = {},
    onSaveClient: (Client) -> Unit,
    onDeleteClient: (String) -> Unit,
    onCreateQuoteForClient: (Client) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var deletingClient by remember { mutableStateOf<Client?>(null) }

    LaunchedEffect(openNewClientInitially) {
        if (openNewClientInitially) {
            editingClient = Client()
            onConsumedInitialAction()
        }
    }

    val selectedClient = remember(data.clients, selectedClientId) {
        data.clients.firstOrNull { it.id == selectedClientId }
    }

    if (selectedClient != null) {
        ClientProfileDetailView(
            client = selectedClient,
            data = data,
            onBack = { selectedClientId = null },
            onEdit = { editingClient = selectedClient },
            onDelete = { deletingClient = selectedClient },
            onCreateQuote = { onCreateQuoteForClient(selectedClient) }
        )
    } else {
        val filtered = remember(data.clients, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) data.clients
            else data.clients.filter { c ->
                c.fullName.lowercase().contains(q) ||
                    c.phone.lowercase().contains(q) ||
                    c.whatsapp.lowercase().contains(q) ||
                    c.formattedAddress().lowercase().contains(q)
            }
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { editingClient = Client() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    text = { Text("Novo cliente") },
                    modifier = Modifier.testTag("add_client_fab")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clientes",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${data.clients.size} cadastrado(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                SearchInputField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Buscar por nome, telefone ou endereço...",
                    testTag = "clients_search_input"
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.PeopleOutline,
                        title = if (searchQuery.isBlank()) "Nenhum cliente cadastrado" else "Nenhum resultado",
                        subtitle = if (searchQuery.isBlank()) {
                            "Cadastre seus clientes para vincular orçamentos, obras, fotos e histórico de pagamentos."
                        } else {
                            "Tente buscar por outro nome, telefone ou endereço."
                        },
                        actionLabel = if (searchQuery.isBlank()) "Cadastrar cliente" else null,
                        onAction = { editingClient = Client() }
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filtered, key = { it.id }) { client ->
                            val waNumber = client.whatsapp.ifBlank { client.phone }
                            val clientWorksCount = data.workOrders.count { it.clientId == client.id }
                            val clientQuotesCount = data.quotes.count { it.clientId == client.id && !it.templateFlag }
                            Surface(
                                onClick = { selectedClientId = client.id },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("client_card_${client.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = client.fullName.take(2).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = client.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val contact = client.whatsapp.ifBlank { client.phone }.ifBlank { client.email }
                                        if (contact.isNotBlank()) {
                                            Text(
                                                text = contact,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        val addr = client.formattedAddress()
                                        if (addr.isNotBlank()) {
                                            Text(
                                                text = addr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "$clientQuotesCount orçamento(s) • $clientWorksCount obra(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ReformaOrange
                                        )
                                    }
                                    if (waNumber.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                openWhatsApp(
                                                    context,
                                                    waNumber,
                                                    "Olá ${client.fullName}, aqui é da ${data.companyProfile.companyName.ifBlank { "Reforma Pro" }}."
                                                )
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Chat,
                                                contentDescription = "Abrir WhatsApp",
                                                tint = EmeraldSuccess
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

    if (editingClient != null) {
        ClientFormDialog(
            initial = editingClient!!,
            onDismiss = { editingClient = null },
            onSave = { saved ->
                onSaveClient(saved)
                editingClient = null
            }
        )
    }

    if (deletingClient != null) {
        ConfirmDeleteDialog(
            title = "Excluir cliente",
            message = "Deseja excluir ${deletingClient!!.fullName}? Os registros vinculados permanecerão salvos no histórico.",
            onConfirm = {
                if (selectedClientId == deletingClient!!.id) selectedClientId = null
                onDeleteClient(deletingClient!!.id)
                deletingClient = null
            },
            onDismiss = { deletingClient = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientProfileDetailView(
    client: Client,
    data: ReformaWorkspaceData,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCreateQuote: () -> Unit
) {
    val context = LocalContext.current
    val clientQuotes = remember(data.quotes, client.id) {
        data.quotes.filter { it.clientId == client.id && !it.templateFlag }
    }
    val clientWorks = remember(data.workOrders, client.id) {
        data.workOrders.filter { it.clientId == client.id }
    }
    val clientPayments = remember(data.payments, client.id) {
        data.payments.filter { it.clientId == client.id }
    }
    val clientPhotos = remember(data.photos, client.id) {
        data.photos.filter { it.clientId == client.id }
    }
    val waNumber = client.whatsapp.ifBlank { client.phone }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ficha do Cliente", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar cliente")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Excluir cliente", tint = CoralDanger)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = client.fullName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (client.documentNumber.isNotBlank()) {
                            Text("CPF/CNPJ: ${client.documentNumber}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (client.phone.isNotBlank()) {
                            Text("Telefone: ${client.phone}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (client.whatsapp.isNotBlank()) {
                            Text("WhatsApp: ${client.whatsapp}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (client.email.isNotBlank()) {
                            Text("E-mail: ${client.email}", style = MaterialTheme.typography.bodyMedium)
                        }
                        val addr = client.formattedAddress()
                        if (addr.isNotBlank()) {
                            Text("Endereço: $addr", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (client.notes.isNotBlank()) {
                            Text(
                                text = "Obs.: ${client.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val regMillis = client.createdAt?.toDate()?.time ?: 0L
                        if (regMillis > 0L) {
                            Text(
                                text = "Cadastrado em: ${formatDate(regMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (waNumber.isNotBlank()) {
                                Button(
                                    onClick = {
                                        openWhatsApp(
                                            context,
                                            waNumber,
                                            "Olá ${client.fullName}, tudo bem?"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WhatsApp")
                                }
                            }
                            if (client.phone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openDialer(context, client.phone) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ligar")
                                }
                            }
                            Button(
                                onClick = onCreateQuote,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Orçamento")
                            }
                        }
                    }
                }
            }

            item { SectionHeader(title = "Orçamentos (${clientQuotes.size})") }
            if (clientQuotes.isEmpty()) {
                item {
                    Text(
                        "Nenhum orçamento registrado para este cliente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(clientQuotes, key = { "q_${it.id}" }) { quote ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${quote.quoteNumber} • ${quote.title}", fontWeight = FontWeight.SemiBold)
                                Text(formatDate(quote.issueDateMillis), style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatCurrency(quote.totalAmount), fontWeight = FontWeight.Bold)
                                StatusBadge(
                                    label = QuoteStatus.fromName(quote.status).label,
                                    color = quoteStatusColor(quote.status)
                                )
                            }
                        }
                    }
                }
            }

            item { SectionHeader(title = "Obras e Serviços (${clientWorks.size})") }
            if (clientWorks.isEmpty()) {
                item {
                    Text(
                        "Nenhuma obra vinculada a este cliente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(clientWorks, key = { "w_${it.id}" }) { wo ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${wo.orderNumber} • ${wo.title}", fontWeight = FontWeight.SemiBold)
                                Text("Progresso: ${wo.progressPercent}%", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusBadge(
                                label = WorkOrderStatus.fromName(wo.status).label,
                                color = workStatusColor(wo.status)
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "Pagamentos (${clientPayments.size})") }
            if (clientPayments.isEmpty()) {
                item {
                    Text(
                        "Nenhum pagamento registrado para este cliente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(clientPayments, key = { "p_${it.id}" }) { pay ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.description.ifBlank { "Pagamento" }, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${formatDate(pay.dateMillis)} • ${PaymentMethod.fromName(pay.paymentMethod).label}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                text = formatCurrency(pay.amount),
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                        }
                    }
                }
            }

            item { SectionHeader(title = "Fotos de serviços anteriores (${clientPhotos.size})") }
            if (clientPhotos.isEmpty()) {
                item {
                    Text(
                        "Nenhuma foto registrada para este cliente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(clientPhotos, key = { it.id }) { ph ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.width(136.dp)
                            ) {
                                Column {
                                    AsyncImage(
                                        model = File(ph.localPath),
                                        contentDescription = ph.description.ifBlank { ph.stage },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(100.dp)
                                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                    )
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = PhotoStage.fromName(ph.stage).label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ReformaOrange,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = ph.workOrderTitle.ifBlank { "Obra" },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

@Composable
private fun ClientFormDialog(
    initial: Client,
    onDismiss: () -> Unit,
    onSave: (Client) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var docNumber by remember { mutableStateOf(initial.documentNumber) }
    var phone by remember { mutableStateOf(initial.phone) }
    var whatsapp by remember { mutableStateOf(initial.whatsapp) }
    var email by remember { mutableStateOf(initial.email) }
    var cep by remember { mutableStateOf(initial.cep) }
    var street by remember { mutableStateOf(initial.street) }
    var number by remember { mutableStateOf(initial.number) }
    var complement by remember { mutableStateOf(initial.complement) }
    var neighborhood by remember { mutableStateOf(initial.neighborhood) }
    var city by remember { mutableStateOf(initial.city) }
    var state by remember { mutableStateOf(initial.state) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Novo Cliente" else "Editar Cliente", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nome completo *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("client_name_input")
                )
                OutlinedTextField(
                    value = docNumber,
                    onValueChange = { docNumber = it },
                    label = { Text("CPF ou CNPJ (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Telefone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it },
                        label = { Text("WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("E-mail") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cep,
                        onValueChange = { cep = it },
                        label = { Text("CEP") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Número") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it },
                    label = { Text("Rua / Logradouro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = complement,
                    onValueChange = { complement = it },
                    label = { Text("Complemento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = neighborhood,
                    onValueChange = { neighborhood = it },
                    label = { Text("Bairro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("Cidade") },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = { Text("UF") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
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
                    onSave(
                        initial.copy(
                            fullName = fullName,
                            documentNumber = docNumber,
                            phone = phone,
                            whatsapp = whatsapp,
                            email = email,
                            cep = cep,
                            street = street,
                            number = number,
                            complement = complement,
                            neighborhood = neighborhood,
                            city = city,
                            state = state,
                            notes = notes
                        )
                    )
                },
                enabled = fullName.isNotBlank(),
                modifier = Modifier.testTag("save_client_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
