package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.BlueprintBlue
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ReformaOrange
import com.example.util.formatDateTime
import com.example.util.openWhatsApp
import com.example.viewmodel.ReformaWorkspaceData
import java.util.Calendar

enum class MoreSection {
    HUB, CLIENTS, SERVICES, AGENDA, SETTINGS
}

@Composable
fun MoreHubScreen(
    data: ReformaWorkspaceData,
    section: MoreSection,
    openNewClientInitially: Boolean = false,
    openNewServiceInitially: Boolean = false,
    openNewAppointmentInitially: Boolean = false,
    onConsumedInitialAction: () -> Unit = {},
    onSelectSection: (MoreSection) -> Unit,
    onSaveClient: (Client) -> Unit,
    onDeleteClient: (String) -> Unit,
    onCreateQuoteForClient: (Client) -> Unit,
    onSaveService: (ServiceItem) -> Unit,
    onDeleteService: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    onSaveAppointment: (Appointment) -> Unit,
    onDeleteAppointment: (String) -> Unit,
    onSaveCompanyProfile: (CompanyProfile) -> Unit,
    userEmail: String?,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (section) {
        MoreSection.CLIENTS -> ClientsScreen(
            data = data,
            openNewClientInitially = openNewClientInitially,
            onConsumedInitialAction = onConsumedInitialAction,
            onSaveClient = onSaveClient,
            onDeleteClient = onDeleteClient,
            onCreateQuoteForClient = onCreateQuoteForClient,
            onBack = { onSelectSection(MoreSection.HUB) },
            modifier = modifier
        )

        MoreSection.SERVICES -> ServicesScreen(
            data = data,
            openNewServiceInitially = openNewServiceInitially,
            onConsumedInitialAction = onConsumedInitialAction,
            onSaveService = onSaveService,
            onDeleteService = onDeleteService,
            onAddCategory = onAddCategory,
            onBack = { onSelectSection(MoreSection.HUB) },
            modifier = modifier
        )

        MoreSection.AGENDA -> AgendaScreen(
            data = data,
            openNewInitially = openNewAppointmentInitially,
            onConsumedInitialAction = onConsumedInitialAction,
            onSaveAppointment = onSaveAppointment,
            onDeleteAppointment = onDeleteAppointment,
            onBack = { onSelectSection(MoreSection.HUB) },
            modifier = modifier
        )

        MoreSection.SETTINGS -> CompanySettingsScreen(
            profile = data.companyProfile,
            userEmail = userEmail,
            onBack = { onSelectSection(MoreSection.HUB) },
            onSave = onSaveCompanyProfile,
            onSignOut = onSignOut,
            modifier = modifier
        )

        MoreSection.HUB -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Cadastros e Agenda",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gerencie clientes, catálogo de serviços, visitas e configurações do PDF",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    HubMenuCard(
                        icon = Icons.Default.People,
                        accent = ReformaOrange,
                        title = "Clientes",
                        subtitle = "${data.clients.size} cadastrado(s) • Ficha completa e histórico",
                        onClick = { onSelectSection(MoreSection.CLIENTS) },
                        testTag = "hub_clients_card"
                    )
                }
                item {
                    HubMenuCard(
                        icon = Icons.Default.Handyman,
                        accent = BlueprintBlue,
                        title = "Catálogo de Serviços",
                        subtitle = "${data.services.size} serviço(s) • Categorias e preços padrão",
                        onClick = { onSelectSection(MoreSection.SERVICES) },
                        testTag = "hub_services_card"
                    )
                }
                item {
                    val scheduledCount = data.appointments.count { it.status == AppointmentStatus.AGENDADO.name }
                    HubMenuCard(
                        icon = Icons.Default.CalendarMonth,
                        accent = EmeraldSuccess,
                        title = "Agenda e Visitas Técnicas",
                        subtitle = "$scheduledCount compromisso(s) agendado(s)",
                        onClick = { onSelectSection(MoreSection.AGENDA) },
                        testTag = "hub_agenda_card"
                    )
                }
                item {
                    HubMenuCard(
                        icon = Icons.Default.Business,
                        accent = Color(0xFF6B7280),
                        title = "Dados da Empresa e Conta",
                        subtitle = "${data.companyProfile.companyName} • Rodapé e cabeçalho de PDF",
                        onClick = { onSelectSection(MoreSection.SETTINGS) },
                        testTag = "hub_settings_card"
                    )
                }
            }
        }
    }
}

@Composable
private fun HubMenuCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    data: ReformaWorkspaceData,
    openNewInitially: Boolean = false,
    onConsumedInitialAction: () -> Unit = {},
    onSaveAppointment: (Appointment) -> Unit,
    onDeleteAppointment: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var statusFilter by remember { mutableStateOf<String?>(AppointmentStatus.AGENDADO.name) }
    var editingAppointment by remember { mutableStateOf<Appointment?>(null) }

    LaunchedEffect(openNewInitially) {
        if (openNewInitially) {
            editingAppointment = Appointment()
            onConsumedInitialAction()
        }
    }

    val filtered = remember(data.appointments, statusFilter) {
        data.appointments.filter { statusFilter == null || it.status == statusFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Agenda e Visitas", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingAppointment = Appointment() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Agendar visita") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Todos") }
                    )
                }
                items(AppointmentStatus.entries) { st ->
                    FilterChip(
                        selected = statusFilter == st.name,
                        onClick = { statusFilter = if (statusFilter == st.name) null else st.name },
                        label = { Text(st.label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Event,
                    title = "Nenhum compromisso encontrado",
                    subtitle = "Agende visitas técnicas, orçamentos presenciais, vistorias ou execução de serviços.",
                    actionLabel = "Agendar agora",
                    onAction = { editingAppointment = Appointment() }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { apt ->
                        Surface(
                            onClick = { editingAppointment = apt },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(
                                        label = AppointmentType.fromName(apt.type).label,
                                        color = ReformaOrange
                                    )
                                    StatusBadge(
                                        label = AppointmentStatus.fromName(apt.status).label,
                                        color = when (apt.status) {
                                            AppointmentStatus.CONCLUIDO.name -> EmeraldSuccess
                                            AppointmentStatus.CANCELADO.name -> CoralDanger
                                            else -> BlueprintBlue
                                        }
                                    )
                                }
                                Text(apt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${formatDateTime(apt.dateTimeMillis)} • ${apt.clientName.ifBlank { "Sem cliente" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (apt.address.isNotBlank()) {
                                    Text(apt.address, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    if (apt.clientPhone.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                openWhatsApp(
                                                    context,
                                                    apt.clientPhone,
                                                    "Olá ${apt.clientName}, confirmando nossa visita (${apt.title}) em ${formatDateTime(apt.dateTimeMillis)}."
                                                )
                                            }
                                        ) {
                                            Text("WhatsApp", color = EmeraldSuccess)
                                        }
                                    }
                                    if (apt.status == AppointmentStatus.AGENDADO.name) {
                                        TextButton(
                                            onClick = {
                                                onSaveAppointment(apt.copy(status = AppointmentStatus.CONCLUIDO.name))
                                            }
                                        ) {
                                            Text("Concluir")
                                        }
                                    }
                                    IconButton(onClick = { onDeleteAppointment(apt.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir agendamento")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingAppointment != null) {
        AppointmentFormDialog(
            initial = editingAppointment!!,
            clients = data.clients,
            onDismiss = { editingAppointment = null },
            onSave = {
                onSaveAppointment(it)
                editingAppointment = null
            }
        )
    }
}

@Composable
private fun AppointmentFormDialog(
    initial: Appointment,
    clients: List<Client>,
    onDismiss: () -> Unit,
    onSave: (Appointment) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var type by remember { mutableStateOf(AppointmentType.fromName(initial.type)) }
    var status by remember { mutableStateOf(AppointmentStatus.fromName(initial.status)) }
    var clientId by remember { mutableStateOf(initial.clientId) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var clientPhone by remember { mutableStateOf(initial.clientPhone) }
    var address by remember { mutableStateOf(initial.address) }
    var dateMillis by remember { mutableStateOf(initial.dateTimeMillis) }
    val initCal = remember(initial.dateTimeMillis) {
        Calendar.getInstance().apply { timeInMillis = initial.dateTimeMillis }
    }
    var hourText by remember { mutableStateOf(initCal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')) }
    var minText by remember { mutableStateOf(initCal.get(Calendar.MINUTE).toString().padStart(2, '0')) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Novo Agendamento" else "Editar Agendamento", fontWeight = FontWeight.Bold) },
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
                    label = { Text("Título * (ex.: Visita técnica apartamento)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Tipo",
                    selectedText = type.label,
                    options = AppointmentType.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { type = it }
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
                            clientPhone = it.whatsapp.ifBlank { it.phone }
                            if (address.isBlank()) address = it.formattedAddress()
                        }
                    )
                }
                DatePickerField(
                    label = "Data",
                    dateMillis = dateMillis,
                    onDateSelected = { dateMillis = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Hora (00-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Minuto (00-59)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Endereço") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Status",
                    selectedText = status.label,
                    options = AppointmentStatus.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { status = it }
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
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = dateMillis
                        set(Calendar.HOUR_OF_DAY, (hourText.toIntOrNull() ?: 9).coerceIn(0, 23))
                        set(Calendar.MINUTE, (minText.toIntOrNull() ?: 0).coerceIn(0, 59))
                        set(Calendar.SECOND, 0)
                    }
                    onSave(
                        initial.copy(
                            clientId = clientId,
                            clientName = clientName,
                            clientPhone = clientPhone,
                            title = title,
                            type = type.name,
                            address = address,
                            dateTimeMillis = cal.timeInMillis,
                            notes = notes,
                            status = status.name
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySettingsScreen(
    profile: CompanyProfile,
    userEmail: String?,
    onBack: () -> Unit,
    onSave: (CompanyProfile) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var companyName by remember(profile) { mutableStateOf(profile.companyName) }
    var docNumber by remember(profile) { mutableStateOf(profile.documentNumber) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var whatsapp by remember(profile) { mutableStateOf(profile.whatsapp) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var defaultTerms by remember(profile) { mutableStateOf(profile.defaultTerms) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Empresa e Conta", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Esses dados aparecem automaticamente no cabeçalho e rodapé dos orçamentos em PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = companyName,
                onValueChange = { companyName = it },
                label = { Text("Nome da empresa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = docNumber,
                onValueChange = { docNumber = it },
                label = { Text("CNPJ / CPF") },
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
                label = { Text("E-mail comercial") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Endereço da empresa") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = defaultTerms,
                onValueChange = { defaultTerms = it },
                label = { Text("Termos padrão de aprovação (PDF)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            companyName = companyName,
                            documentNumber = docNumber,
                            phone = phone,
                            whatsapp = whatsapp,
                            email = email,
                            address = address,
                            defaultTerms = defaultTerms
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Text("Salvar dados da empresa")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Conta conectada (Firebase)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(userEmail ?: "Sessão Google ativa", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralDanger),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sair")
                    }
                }
            }
        }
    }
}
