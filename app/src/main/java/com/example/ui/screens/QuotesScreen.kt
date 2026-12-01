package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Client
import com.example.model.MaterialResponsibility
import com.example.model.Quote
import com.example.model.QuoteStatus
import com.example.ui.components.*
import com.example.ui.theme.BlueprintBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ReformaOrange
import com.example.util.QuotePdfGenerator
import com.example.util.formatCurrency
import com.example.util.formatDate
import com.example.viewmodel.ReformaWorkspaceData
import java.io.File

@Composable
fun QuotesScreen(
    data: ReformaWorkspaceData,
    openNewQuoteInitially: Boolean = false,
    initialClientForQuote: Client? = null,
    onConsumedInitialAction: () -> Unit = {},
    onSaveQuote: (Quote) -> Unit,
    onDuplicateQuote: (Quote, Boolean) -> Unit,
    onUseTemplate: (Quote, Client?) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onConvertToWorkOrder: (Quote) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showTemplatesOnly by remember { mutableStateOf(false) }
    var selectedStatusFilter by remember { mutableStateOf<String?>(null) }
    var editingQuote by remember { mutableStateOf<Quote?>(null) }
    var deletingQuote by remember { mutableStateOf<Quote?>(null) }
    var pdfPreviewPair by remember { mutableStateOf<Pair<Quote, File>?>(null) }
    var templateClientPickerFor by remember { mutableStateOf<Quote?>(null) }

    LaunchedEffect(openNewQuoteInitially, initialClientForQuote) {
        if (openNewQuoteInitially || initialClientForQuote != null) {
            val c = initialClientForQuote
            editingQuote = Quote(
                clientId = c?.id.orEmpty(),
                clientName = c?.fullName.orEmpty(),
                clientPhone = c?.phone.orEmpty(),
                clientWhatsapp = c?.whatsapp.orEmpty(),
                serviceAddress = c?.formattedAddress().orEmpty(),
                notes = data.companyProfile.defaultTerms
            )
            onConsumedInitialAction()
        }
    }

    if (editingQuote != null) {
        QuoteEditorScreen(
            initial = editingQuote!!,
            data = data,
            onBack = { editingQuote = null },
            onSave = { saved ->
                onSaveQuote(saved)
                editingQuote = null
            }
        )
        return
    }

    val filtered = remember(data.quotes, searchQuery, showTemplatesOnly, selectedStatusFilter) {
        val q = searchQuery.trim().lowercase()
        data.quotes.filter { quote ->
            val matchType = if (showTemplatesOnly) quote.templateFlag else !quote.templateFlag
            val matchStatus = selectedStatusFilter == null || quote.status == selectedStatusFilter
            val matchSearch = q.isEmpty() ||
                quote.title.lowercase().contains(q) ||
                quote.quoteNumber.lowercase().contains(q) ||
                quote.clientName.lowercase().contains(q)
            matchType && matchStatus && matchSearch
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingQuote = Quote(
                        templateFlag = showTemplatesOnly,
                        notes = data.companyProfile.defaultTerms
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (showTemplatesOnly) "Novo modelo" else "Novo orçamento") },
                modifier = Modifier.testTag("add_quote_fab")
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Orçamentos",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${data.quotes.count { !it.templateFlag }} orçamento(s) • ${data.quotes.count { it.templateFlag }} modelo(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showTemplatesOnly,
                    onClick = { showTemplatesOnly = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Orçamentos")
                }
                SegmentedButton(
                    selected = showTemplatesOnly,
                    onClick = {
                        showTemplatesOnly = true
                        selectedStatusFilter = null
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Modelos Reutilizáveis")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            SearchInputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar por número, cliente ou título...",
                testTag = "quotes_search_input"
            )

            if (!showTemplatesOnly) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatusFilter == null,
                            onClick = { selectedStatusFilter = null },
                            label = { Text("Todos") }
                        )
                    }
                    items(QuoteStatus.entries) { st ->
                        FilterChip(
                            selected = selectedStatusFilter == st.name,
                            onClick = {
                                selectedStatusFilter = if (selectedStatusFilter == st.name) null else st.name
                            },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = if (showTemplatesOnly) "Nenhum modelo salvo" else "Nenhum orçamento encontrado",
                    subtitle = if (showTemplatesOnly) {
                        "Salve orçamentos frequentes como modelo (ex.: Reforma de Banheiro) para reutilizar com qualquer cliente."
                    } else {
                        "Crie orçamentos organizados por etapas, gere o PDF profissional e envie direto no WhatsApp."
                    },
                    actionLabel = if (showTemplatesOnly) "Criar modelo" else "Novo orçamento",
                    onAction = {
                        editingQuote = Quote(templateFlag = showTemplatesOnly)
                    }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { quote ->
                        QuoteCard(
                            quote = quote,
                            onEdit = { editingQuote = quote },
                            onPdf = {
                                val pdfFile = QuotePdfGenerator.generateQuotePdf(
                                    context,
                                    quote,
                                    data.companyProfile
                                )
                                pdfPreviewPair = quote to pdfFile
                            },
                            onDuplicate = { onDuplicateQuote(quote, false) },
                            onSaveAsTemplate = { onDuplicateQuote(quote, true) },
                            onUseTemplate = { templateClientPickerFor = quote },
                            onConvertToWork = {
                                onConvertToWorkOrder(quote)
                            },
                            onDelete = { deletingQuote = quote },
                            onQuickStatusChange = { newStatus ->
                                onSaveQuote(quote.copy(status = newStatus.name))
                            },
                            onDownloadedPdf = { file ->
                                val uri = QuotePdfGenerator.savePdfToDownloads(context, file)
                                onShowMessage(
                                    if (uri != null) "PDF salvo em Downloads/ReformaPro."
                                    else "Não foi possível salvar o PDF."
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (pdfPreviewPair != null) {
        QuotePdfPreviewDialog(
            quote = pdfPreviewPair!!.first,
            pdfFile = pdfPreviewPair!!.second,
            onDismiss = { pdfPreviewPair = null },
            onSavedToDownloads = { msg -> onShowMessage(msg) }
        )
    }

    if (deletingQuote != null) {
        ConfirmDeleteDialog(
            title = "Excluir orçamento",
            message = "Deseja excluir ${deletingQuote!!.quoteNumber} - ${deletingQuote!!.title}?",
            onConfirm = {
                onDeleteQuote(deletingQuote!!.id)
                deletingQuote = null
            },
            onDismiss = { deletingQuote = null }
        )
    }

    if (templateClientPickerFor != null) {
        TemplateClientPickerDialog(
            clients = data.clients,
            onDismiss = { templateClientPickerFor = null },
            onSelectClient = { client ->
                onUseTemplate(templateClientPickerFor!!, client)
                templateClientPickerFor = null
                showTemplatesOnly = false
            }
        )
    }
}

@Composable
private fun QuoteCard(
    quote: Quote,
    onEdit: () -> Unit,
    onPdf: () -> Unit,
    onDuplicate: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onUseTemplate: () -> Unit,
    onConvertToWork: () -> Unit,
    onDelete: () -> Unit,
    onQuickStatusChange: (QuoteStatus) -> Unit,
    onDownloadedPdf: (File) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onEdit,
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (quote.templateFlag) "MODELO" else quote.quoteNumber,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ReformaOrange
                    )
                    if (!quote.templateFlag) {
                        StatusBadge(
                            label = QuoteStatus.fromName(quote.status).label,
                            color = quoteStatusColor(quote.status)
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Ações do orçamento")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar") },
                            leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Visualizar / Enviar PDF") },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, null) },
                            onClick = { menuExpanded = false; onPdf() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicar orçamento") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                            onClick = { menuExpanded = false; onDuplicate() }
                        )
                        if (!quote.templateFlag) {
                            DropdownMenuItem(
                                text = { Text("Salvar como modelo") },
                                leadingIcon = { Icon(Icons.Default.BookmarkAdd, null) },
                                onClick = { menuExpanded = false; onSaveAsTemplate() }
                            )
                            if (quote.convertedWorkOrderId.isBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Converter em obra") },
                                    leadingIcon = { Icon(Icons.Default.Construction, null) },
                                    onClick = { menuExpanded = false; onConvertToWork() }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Marcar como Enviado") },
                                onClick = { menuExpanded = false; onQuickStatusChange(QuoteStatus.ENVIADO) }
                            )
                            DropdownMenuItem(
                                text = { Text("Marcar como Aprovado") },
                                onClick = { menuExpanded = false; onQuickStatusChange(QuoteStatus.APROVADO) }
                            )
                            DropdownMenuItem(
                                text = { Text("Marcar como Recusado") },
                                onClick = { menuExpanded = false; onQuickStatusChange(QuoteStatus.RECUSADO) }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Usar modelo para cliente") },
                                leadingIcon = { Icon(Icons.Default.PersonAdd, null) },
                                onClick = { menuExpanded = false; onUseTemplate() }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Excluir", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }

            Text(
                text = quote.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!quote.templateFlag) {
                Text(
                    text = "${quote.clientName.ifBlank { "Cliente não vinculado" }} • Emissão ${formatDate(quote.issueDateMillis)} • Validade ${formatDate(quote.validUntilMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${quote.items.size} item(ns) • ${MaterialResponsibility.fromName(quote.materialResponsibility).label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatCurrency(quote.totalAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onPdf,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF")
                    }
                    if (!quote.templateFlag && quote.convertedWorkOrderId.isBlank() &&
                        (quote.status == QuoteStatus.APROVADO.name || quote.status == QuoteStatus.ENVIADO.name || quote.status == QuoteStatus.AGUARDANDO_APROVACAO.name)
                    ) {
                        Button(
                            onClick = onConvertToWork,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Icon(Icons.Default.Construction, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gerar Obra")
                        }
                    } else if (quote.templateFlag) {
                        Button(
                            onClick = onUseTemplate,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text("Usar modelo")
                        }
                    } else if (quote.convertedWorkOrderId.isNotBlank()) {
                        StatusBadge(label = "Convertido em obra", color = BlueprintBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateClientPickerDialog(
    clients: List<Client>,
    onDismiss: () -> Unit,
    onSelectClient: (Client?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Selecionar Cliente para o Modelo", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSelectClient(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Criar sem cliente vinculado")
                }
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(clients, key = { it.id }) { c ->
                        ListItem(
                            headlineContent = { Text(c.fullName, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(c.phone.ifBlank { c.formattedAddress() }) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .let {
                                    it
                                },
                            trailingContent = {
                                TextButton(onClick = { onSelectClient(c) }) {
                                    Text("Selecionar")
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}
