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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import com.example.model.DefaultServiceCategories
import com.example.model.MeasureUnit
import com.example.model.ServiceItem
import com.example.ui.components.*
import com.example.ui.theme.ReformaOrange
import com.example.util.formatCurrency
import com.example.util.parseDecimalInput
import com.example.viewmodel.ReformaWorkspaceData

@Composable
fun ServicesScreen(
    data: ReformaWorkspaceData,
    openNewServiceInitially: Boolean = false,
    onConsumedInitialAction: () -> Unit = {},
    onSaveService: (ServiceItem) -> Unit,
    onDeleteService: (String) -> Unit,
    onAddCategory: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val allCategories = remember(data.customCategories) {
        (DefaultServiceCategories.presets + data.customCategories.map { it.name }).distinct()
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var editingService by remember { mutableStateOf<ServiceItem?>(null) }
    var deletingService by remember { mutableStateOf<ServiceItem?>(null) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openNewServiceInitially) {
        if (openNewServiceInitially) {
            editingService = ServiceItem()
            onConsumedInitialAction()
        }
    }

    val filtered = remember(data.services, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        data.services.filter { srv ->
            val matchCat = selectedCategory == "Todas" || srv.category.equals(selectedCategory, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                srv.name.lowercase().contains(q) ||
                srv.category.lowercase().contains(q) ||
                srv.description.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingService = ServiceItem() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Novo serviço") },
                modifier = Modifier.testTag("add_service_fab")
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
                        text = "Catálogo de Serviços",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${data.services.size} serviço(s) cadastrado(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showNewCategoryDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Categoria")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            SearchInputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Pesquisar serviço ou categoria...",
                testTag = "services_search_input"
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == "Todas",
                        onClick = { selectedCategory = "Todas" },
                        label = { Text("Todas") }
                    )
                }
                items(allCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Handyman,
                    title = "Nenhum serviço encontrado",
                    subtitle = "Cadastre os serviços da sua empresa com valores padrão de mão de obra, material estimado e unidade de medida.",
                    actionLabel = "Cadastrar serviço",
                    onAction = { editingService = ServiceItem() }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { srv ->
                        Surface(
                            onClick = { editingService = srv },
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
                                    Text(
                                        text = srv.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = { deletingService = srv },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Excluir serviço",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(label = srv.category, color = ReformaOrange)
                                    Text(
                                        text = srv.unit,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (srv.estimatedDuration.isNotBlank()) {
                                        Text(
                                            text = "• ${srv.estimatedDuration}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (srv.description.isNotBlank()) {
                                    Text(
                                        text = srv.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Mão de obra: ${formatCurrency(srv.defaultLaborPrice)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (srv.estimatedMaterialPrice > 0.0) {
                                        Text(
                                            text = "Mat. est.: ${formatCurrency(srv.estimatedMaterialPrice)}",
                                            style = MaterialTheme.typography.labelMedium,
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

    if (editingService != null) {
        ServiceFormDialog(
            initial = editingService!!,
            categories = allCategories,
            onDismiss = { editingService = null },
            onSave = { saved ->
                onSaveService(saved)
                editingService = null
            }
        )
    }

    if (deletingService != null) {
        ConfirmDeleteDialog(
            title = "Excluir serviço",
            message = "Deseja excluir o serviço \"${deletingService!!.name}\"?",
            onConfirm = {
                onDeleteService(deletingService!!.id)
                deletingService = null
            },
            onDismiss = { deletingService = null }
        )
    }

    if (showNewCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Nova Categoria", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it },
                    label = { Text("Nome da categoria") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCategory(catName)
                        showNewCategoryDialog = false
                    },
                    enabled = catName.isNotBlank()
                ) {
                    Text("Adicionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ServiceFormDialog(
    initial: ServiceItem,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (ServiceItem) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category.ifBlank { categories.first() }) }
    var description by remember { mutableStateOf(initial.description) }
    var unit by remember { mutableStateOf(initial.unit.ifBlank { MeasureUnit.METRO_QUADRADO.label }) }
    var laborText by remember { mutableStateOf(if (initial.defaultLaborPrice > 0) initial.defaultLaborPrice.toString() else "") }
    var matText by remember { mutableStateOf(if (initial.estimatedMaterialPrice > 0) initial.estimatedMaterialPrice.toString() else "") }
    var duration by remember { mutableStateOf(initial.estimatedDuration) }
    var notes by remember { mutableStateOf(initial.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Novo Serviço" else "Editar Serviço", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do serviço *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DropdownSelectorField(
                    label = "Categoria",
                    selectedText = category,
                    options = categories,
                    optionLabel = { it },
                    onOptionSelected = { category = it }
                )
                DropdownSelectorField(
                    label = "Unidade de medida",
                    selectedText = unit,
                    options = MeasureUnit.entries.map { it.label },
                    optionLabel = { it },
                    onOptionSelected = { unit = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = laborText,
                        onValueChange = { laborText = it },
                        label = { Text("Mão de obra (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = matText,
                        onValueChange = { matText = it },
                        label = { Text("Material est. (R$)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Tempo estimado (ex.: 2 dias)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição técnica") },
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
                    onSave(
                        initial.copy(
                            name = name,
                            category = category,
                            description = description,
                            unit = unit,
                            defaultLaborPrice = parseDecimalInput(laborText),
                            estimatedMaterialPrice = parseDecimalInput(matText),
                            estimatedDuration = duration,
                            notes = notes
                        )
                    )
                },
                enabled = name.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
