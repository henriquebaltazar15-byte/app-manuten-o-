package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.*
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ReformaOrange
import com.example.util.QuotePdfGenerator
import com.example.util.formatCurrency
import com.example.util.formatNumberBr
import com.example.util.parseDecimalInput
import com.example.viewmodel.ReformaWorkspaceData
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteEditorScreen(
    initial: Quote,
    data: ReformaWorkspaceData,
    onBack: () -> Unit,
    onSave: (Quote) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var selectedClientId by remember { mutableStateOf(initial.clientId) }
    var clientName by remember { mutableStateOf(initial.clientName) }
    var clientPhone by remember { mutableStateOf(initial.clientPhone) }
    var clientWhatsapp by remember { mutableStateOf(initial.clientWhatsapp) }
    var serviceAddress by remember { mutableStateOf(initial.serviceAddress) }
    var issueDateMillis by remember { mutableStateOf(initial.issueDateMillis) }
    var validUntilMillis by remember { mutableStateOf(initial.validUntilMillis) }
    var generalDescription by remember { mutableStateOf(initial.generalDescription) }
    var materialResponsibility by remember { mutableStateOf(initial.materialResponsibility) }
    var items by remember { mutableStateOf(initial.items) }
    var discountText by remember { mutableStateOf(if (initial.discount > 0) initial.discount.toString() else "") }
    var additionsText by remember { mutableStateOf(if (initial.additions > 0) initial.additions.toString() else "") }
    var estimatedDeadline by remember { mutableStateOf(initial.estimatedDeadline) }
    var paymentMethod by remember { mutableStateOf(initial.paymentMethod) }
    var warranty by remember { mutableStateOf(initial.warranty) }
    var notes by remember { mutableStateOf(initial.notes) }
    var status by remember { mutableStateOf(initial.status) }
    var templateFlag by remember { mutableStateOf(initial.templateFlag) }

    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    val laborTotal = remember(items) { items.sumOf { it.quantity * it.laborUnitPrice } }
    val materialTotal = remember(items, materialResponsibility) {
        if (materialResponsibility == MaterialResponsibility.CLIENTE.name) 0.0
        else items.sumOf { it.quantity * it.materialUnitPrice }
    }
    val subtotal = laborTotal + materialTotal
    val discount = parseDecimalInput(discountText).coerceAtLeast(0.0)
    val additions = parseDecimalInput(additionsText).coerceAtLeast(0.0)
    val totalFinal = (subtotal - discount + additions).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initial.id.isBlank()) "Novo Orçamento" else "Editar ${initial.quoteNumber}",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            onSave(
                                initial.copy(
                                    title = title,
                                    clientId = selectedClientId,
                                    clientName = clientName,
                                    clientPhone = clientPhone,
                                    clientWhatsapp = clientWhatsapp,
                                    serviceAddress = serviceAddress,
                                    issueDateMillis = issueDateMillis,
                                    validUntilMillis = validUntilMillis,
                                    generalDescription = generalDescription,
                                    materialResponsibility = materialResponsibility,
                                    items = items,
                                    laborTotal = laborTotal,
                                    materialTotal = materialTotal,
                                    subtotal = subtotal,
                                    discount = discount,
                                    additions = additions,
                                    totalAmount = totalFinal,
                                    estimatedDeadline = estimatedDeadline,
                                    paymentMethod = paymentMethod,
                                    warranty = warranty,
                                    notes = notes,
                                    status = status,
                                    templateFlag = templateFlag,
                                    templateName = if (templateFlag) title else ""
                                )
                            )
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier.testTag("save_quote_button")
                    ) {
                        Text("SALVAR", fontWeight = FontWeight.Bold)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título do orçamento * (ex.: Reforma do Banheiro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("quote_title_input")
                )
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Salvar como modelo reutilizável", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = templateFlag, onCheckedChange = { templateFlag = it })
                }
            }

            if (!templateFlag) {
                item {
                    DropdownSelectorField(
                        label = "Cliente vinculado",
                        selectedText = clientName.ifBlank { "Selecione um cliente..." },
                        options = data.clients,
                        optionLabel = { "${it.fullName} (${it.phone.ifBlank { it.city }})" },
                        onOptionSelected = { c ->
                            selectedClientId = c.id
                            clientName = c.fullName
                            clientPhone = c.phone
                            clientWhatsapp = c.whatsapp
                            if (serviceAddress.isBlank()) {
                                serviceAddress = c.formattedAddress()
                            }
                        }
                    )
                }

                item {
                    OutlinedTextField(
                        value = serviceAddress,
                        onValueChange = { serviceAddress = it },
                        label = { Text("Endereço do serviço") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerField(
                            label = "Emissão",
                            dateMillis = issueDateMillis,
                            onDateSelected = { issueDateMillis = it },
                            modifier = Modifier.weight(1f)
                        )
                        DatePickerField(
                            label = "Validade",
                            dateMillis = validUntilMillis,
                            onDateSelected = { validUntilMillis = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    DropdownSelectorField(
                        label = "Status do orçamento",
                        selectedText = QuoteStatus.fromName(status).label,
                        options = QuoteStatus.entries,
                        optionLabel = { it.label },
                        onOptionSelected = { status = it.name }
                    )
                }
            }

            item {
                DropdownSelectorField(
                    label = "Fornecimento de materiais",
                    selectedText = MaterialResponsibility.fromName(materialResponsibility).label,
                    options = MaterialResponsibility.entries,
                    optionLabel = { it.label },
                    onOptionSelected = { materialResponsibility = it.name }
                )
            }

            item {
                OutlinedTextField(
                    value = generalDescription,
                    onValueChange = { generalDescription = it },
                    label = { Text("Descrição geral do trabalho") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                SectionHeader(
                    title = "Serviços por Etapa (${items.size})",
                    actionLabel = "+ Adicionar item",
                    onActionClick = { showAddItemDialog = true }
                )
            }

            itemsIndexed(items) { index, item ->
                val matPrice = if (materialResponsibility == MaterialResponsibility.CLIENTE.name) 0.0 else item.materialUnitPrice
                val itemTotal = item.quantity * (item.laborUnitPrice + matPrice)
                Surface(
                    onClick = { editingItemIndex = index },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.stageName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ReformaOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.serviceName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${formatNumberBr(item.quantity)} ${MeasureUnit.fromLabel(item.unit).shortLabel} • M.O.: ${formatCurrency(item.laborUnitPrice)} • Mat.: ${formatCurrency(matPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatCurrency(itemTotal), fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = {
                                    items = items.toMutableList().also { it.removeAt(index) }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remover item")
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it },
                        label = { Text("Desconto (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = additionsText,
                        onValueChange = { additionsText = it },
                        label = { Text("Acréscimos (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SummaryRow("Total mão de obra", formatCurrency(laborTotal))
                        SummaryRow("Total materiais", formatCurrency(materialTotal))
                        SummaryRow("Subtotal", formatCurrency(subtotal))
                        if (discount > 0) SummaryRow("Desconto", "-${formatCurrency(discount)}")
                        if (additions > 0) SummaryRow("Acréscimos", "+${formatCurrency(additions)}")
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("VALOR FINAL", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                formatCurrency(totalFinal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ReformaOrange
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = estimatedDeadline,
                    onValueChange = { estimatedDeadline = it },
                    label = { Text("Prazo estimado de execução") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = paymentMethod,
                    onValueChange = { paymentMethod = it },
                    label = { Text("Forma de pagamento (ex.: 50% entrada + 50% entrega)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = warranty,
                    onValueChange = { warranty = it },
                    label = { Text("Garantia dos serviços") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showAddItemDialog || editingItemIndex != null) {
        val current = editingItemIndex?.let { items.getOrNull(it) } ?: QuoteLineItem(
            stageName = items.lastOrNull()?.stageName ?: "Etapa 1 - Serviços"
        )
        QuoteLineItemDialog(
            initial = current,
            services = data.services,
            onDismiss = {
                showAddItemDialog = false
                editingItemIndex = null
            },
            onSave = { item ->
                val list = items.toMutableList()
                val idx = editingItemIndex
                if (idx != null && idx in list.indices) {
                    list[idx] = item
                } else {
                    list.add(item)
                }
                items = list
                showAddItemDialog = false
                editingItemIndex = null
            }
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun QuoteLineItemDialog(
    initial: QuoteLineItem,
    services: List<ServiceItem>,
    onDismiss: () -> Unit,
    onSave: (QuoteLineItem) -> Unit
) {
    var stageName by remember { mutableStateOf(initial.stageName) }
    var serviceName by remember { mutableStateOf(initial.serviceName) }
    var description by remember { mutableStateOf(initial.description) }
    var unit by remember { mutableStateOf(initial.unit) }
    var qtyText by remember { mutableStateOf(initial.quantity.toString()) }
    var laborText by remember { mutableStateOf(if (initial.laborUnitPrice > 0) initial.laborUnitPrice.toString() else "") }
    var matText by remember { mutableStateOf(if (initial.materialUnitPrice > 0) initial.materialUnitPrice.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Item do Orçamento", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (services.isNotEmpty()) {
                    DropdownSelectorField(
                        label = "Importar da biblioteca (opcional)",
                        selectedText = "Selecionar serviço cadastrado...",
                        options = services,
                        optionLabel = { "${it.name} (${formatCurrency(it.defaultLaborPrice)})" },
                        onOptionSelected = { srv ->
                            serviceName = srv.name
                            description = srv.description
                            unit = srv.unit
                            laborText = srv.defaultLaborPrice.toString()
                            matText = srv.estimatedMaterialPrice.toString()
                        }
                    )
                }
                OutlinedTextField(
                    value = stageName,
                    onValueChange = { stageName = it },
                    label = { Text("Etapa (ex.: Serviço 1 - Banheiro)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serviceName,
                    onValueChange = { serviceName = it },
                    label = { Text("Nome do serviço *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Qtd") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.weight(1.4f)) {
                        DropdownSelectorField(
                            label = "Unidade",
                            selectedText = unit,
                            options = MeasureUnit.entries.map { it.label },
                            optionLabel = { it },
                            onOptionSelected = { unit = it }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = laborText,
                        onValueChange = { laborText = it },
                        label = { Text("Mão de obra un.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = matText,
                        onValueChange = { matText = it },
                        label = { Text("Material un.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Detalhamento (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = parseDecimalInput(qtyText).coerceAtLeast(0.01)
                    val l = parseDecimalInput(laborText).coerceAtLeast(0.0)
                    val m = parseDecimalInput(matText).coerceAtLeast(0.0)
                    onSave(
                        initial.copy(
                            stageName = stageName.ifBlank { "Etapa Geral" },
                            serviceName = serviceName,
                            description = description,
                            unit = unit,
                            quantity = q,
                            laborUnitPrice = l,
                            materialUnitPrice = m,
                            totalPrice = q * (l + m)
                        )
                    )
                },
                enabled = serviceName.isNotBlank()
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotePdfPreviewDialog(
    quote: Quote,
    pdfFile: File,
    onDismiss: () -> Unit,
    onSavedToDownloads: (String) -> Unit
) {
    val context = LocalContext.current
    val pages = remember(pdfFile) { QuotePdfGenerator.renderPdfPages(pdfFile) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("PDF • ${quote.quoteNumber}", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar visualização")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val uri = QuotePdfGenerator.savePdfToDownloads(context, pdfFile)
                                onSavedToDownloads(
                                    if (uri != null) "PDF baixado em Downloads/ReformaPro"
                                    else "Erro ao salvar PDF."
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Baixar")
                        }
                        OutlinedButton(
                            onClick = {
                                QuotePdfGenerator.sharePdf(context, pdfFile, "Orçamento ${quote.quoteNumber}")
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Compartilhar")
                        }
                        Button(
                            onClick = {
                                val wa = quote.clientWhatsapp.ifBlank { quote.clientPhone }
                                QuotePdfGenerator.sendPdfViaWhatsApp(
                                    context,
                                    pdfFile,
                                    wa,
                                    "Olá ${quote.clientName}, segue o orçamento ${quote.quoteNumber} (${quote.title})."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF2B303A))
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(pages) { idx, bmp ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Página ${idx + 1} do orçamento",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
