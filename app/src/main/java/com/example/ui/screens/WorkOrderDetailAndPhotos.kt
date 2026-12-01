package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DropdownSelectorField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.workStatusColor
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ReformaOrange
import com.example.util.copyFileToPermanentPhotoFile
import com.example.util.copyUriToPermanentPhotoFile
import com.example.util.createCameraTempUri
import com.example.util.formatCurrency
import com.example.util.formatDate
import com.example.viewmodel.ReformaWorkspaceData
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkOrderDetailScreen(
    order: WorkOrder,
    data: ReformaWorkspaceData,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleStage: (String) -> Unit,
    onSaveWorkOrder: (WorkOrder) -> Unit,
    onSavePhoto: (PhotoRecord) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    val workPhotos = remember(data.photos, order.id) {
        data.photos.filter { it.workOrderId == order.id }
    }
    val workPayments = remember(data.payments, order.id) {
        data.payments.filter { it.workOrderId == order.id && it.status == PaymentStatus.RECEBIDO.name }
    }
    val workExpenses = remember(data.expenses, order.id) {
        data.expenses.filter { it.workOrderId == order.id }
    }

    val totalReceived = workPayments.sumOf { it.amount }
    val totalExpenses = workExpenses.sumOf { it.amount }
    val remainingBalance = (order.contractedValue - totalReceived).coerceAtLeast(0.0)

    var photoStageFilter by remember { mutableStateOf<String?>(null) }
    var pendingCapturePath by remember { mutableStateOf<String?>(null) }
    var cameraTempFile by remember { mutableStateOf<File?>(null) }
    var showAddStageDialog by remember { mutableStateOf(false) }
    var showCompareBeforeAfter by remember { mutableStateOf(false) }
    var deletingPhoto by remember { mutableStateOf<PhotoRecord?>(null) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = copyUriToPermanentPhotoFile(context, uri)
            if (savedPath != null) {
                pendingCapturePath = savedPath
            } else {
                onShowMessage("Não foi possível importar a foto.")
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = cameraTempFile
        if (success && file != null) {
            val savedPath = copyFileToPermanentPhotoFile(context, file)
            if (savedPath != null) {
                pendingCapturePath = savedPath
            } else {
                onShowMessage("Falha ao salvar foto da câmera.")
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, file) = createCameraTempUri(context)
            cameraTempFile = file
            cameraLauncher.launch(uri)
        } else {
            onShowMessage("Permissão de câmera necessária para fotografar a obra.")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(order.orderNumber, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar obra")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Excluir obra", tint = CoralDanger)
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
            // Header Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                label = WorkOrderStatus.fromName(order.status).label,
                                color = workStatusColor(order.status)
                            )
                            if (order.quoteNumber.isNotBlank()) {
                                Text(
                                    text = "Origem: ${order.quoteNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = order.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (order.clientName.isNotBlank()) {
                            Text("Cliente: ${order.clientName}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (order.address.isNotBlank()) {
                            Text("Endereço: ${order.address}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (order.responsibleName.isNotBlank() || order.teamMembers.isNotBlank()) {
                            Text(
                                text = "Responsável: ${order.responsibleName.ifBlank { "—" }} • Equipe: ${order.teamMembers.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Início: ${formatDate(order.startDateMillis)} • Previsão: ${formatDate(order.expectedEndDateMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Progresso", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${order.progressPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = ReformaOrange
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (order.progressPercent / 100f).coerceIn(0f, 1f) },
                            color = if (order.progressPercent >= 100L) EmeraldSuccess else ReformaOrange,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(10.dp)
                        )
                    }
                }
            }

            // Financial Summary of Work Order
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
                        Text("Financeiro da Obra", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Valor contratado", style = MaterialTheme.typography.bodySmall)
                            Text(formatCurrency(order.contractedValue), fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pagamentos recebidos", style = MaterialTheme.typography.bodySmall)
                            Text(formatCurrency(totalReceived), fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Saldo restante a receber", style = MaterialTheme.typography.bodySmall)
                            Text(formatCurrency(remainingBalance), fontWeight = FontWeight.Bold, color = ReformaOrange)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Despesas da obra", style = MaterialTheme.typography.bodySmall)
                            Text(formatCurrency(totalExpenses), fontWeight = FontWeight.Bold, color = CoralDanger)
                        }
                    }
                }
            }

            // Stages Checklist
            item {
                SectionHeader(
                    title = "Etapas da Obra (${order.stages.count { it.completed }}/${order.stages.size})",
                    actionLabel = "+ Etapa",
                    onActionClick = { showAddStageDialog = true }
                )
            }
            if (order.stages.isEmpty()) {
                item {
                    Text(
                        text = "Nenhuma etapa cadastrada. Adicione etapas para acompanhar o progresso automaticamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(order.stages, key = { it.id }) { st ->
                    Surface(
                        onClick = { onToggleStage(st.id) },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = st.completed,
                                onCheckedChange = { onToggleStage(st.id) }
                            )
                            Text(
                                text = st.name,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (st.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (st.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Materials Used
            if (order.materialsUsed.isNotBlank()) {
                item {
                    SectionHeader(title = "Materiais Utilizados")
                    Text(order.materialsUsed, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Photographic Registry inside Work Order
            item {
                SectionHeader(
                    title = "Registro Fotográfico (${workPhotos.size})",
                    actionLabel = if (workPhotos.any { it.stage == PhotoStage.ANTES.name } && workPhotos.any { it.stage == PhotoStage.DEPOIS.name }) {
                        "Comparar"
                    } else null,
                    onActionClick = { showCompareBeforeAfter = true }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                val (uri, file) = createCameraTempUri(context)
                                cameraTempFile = file
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tirar Foto")
                    }
                    OutlinedButton(
                        onClick = {
                            galleryPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galeria")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = photoStageFilter == null,
                            onClick = { photoStageFilter = null },
                            label = { Text("Todas") }
                        )
                    }
                    items(PhotoStage.entries) { st ->
                        FilterChip(
                            selected = photoStageFilter == st.name,
                            onClick = { photoStageFilter = if (photoStageFilter == st.name) null else st.name },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            val visiblePhotos = workPhotos.filter { photoStageFilter == null || it.stage == photoStageFilter }
            if (visiblePhotos.isEmpty()) {
                item {
                    Text(
                        text = "Nenhuma foto registrada para esta etapa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(visiblePhotos, key = { it.id }) { photo ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            AsyncImage(
                                model = File(photo.localPath),
                                contentDescription = photo.description.ifBlank { photo.stage },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusBadge(
                                            label = PhotoStage.fromName(photo.stage).label,
                                            color = when (photo.stage) {
                                                PhotoStage.DEPOIS.name -> EmeraldSuccess
                                                PhotoStage.DURANTE.name -> ReformaOrange
                                                else -> Color(0xFF6B7280)
                                            }
                                        )
                                        Text(
                                            text = formatDate(photo.capturedAtMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (photo.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = photo.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { deletingPhoto = photo }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir foto")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingCapturePath != null) {
        var selectedStage by remember { mutableStateOf(PhotoStage.DURANTE) }
        var photoDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingCapturePath = null },
            title = { Text("Registrar Foto na Obra", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AsyncImage(
                        model = File(pendingCapturePath!!),
                        contentDescription = "Prévia da foto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    DropdownSelectorField(
                        label = "Fase da obra",
                        selectedText = selectedStage.label,
                        options = PhotoStage.entries,
                        optionLabel = { it.label },
                        onOptionSelected = { selectedStage = it }
                    )
                    OutlinedTextField(
                        value = photoDesc,
                        onValueChange = { photoDesc = it },
                        label = { Text("Descrição da foto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePhoto(
                            PhotoRecord(
                                workOrderId = order.id,
                                workOrderTitle = order.title,
                                clientId = order.clientId,
                                clientName = order.clientName,
                                stage = selectedStage.name,
                                localPath = pendingCapturePath!!,
                                description = photoDesc,
                                capturedAtMillis = System.currentTimeMillis()
                            )
                        )
                        pendingCapturePath = null
                    }
                ) {
                    Text("Salvar Foto")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCapturePath = null }) { Text("Cancelar") }
            }
        )
    }

    if (showAddStageDialog) {
        var stageName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddStageDialog = false },
            title = { Text("Nova Etapa da Obra", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = stageName,
                    onValueChange = { stageName = it },
                    label = { Text("Descrição da etapa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newStages = order.stages + WorkStage(
                            id = "st_${UUID.randomUUID().toString().take(8)}",
                            name = stageName.trim(),
                            completed = false
                        )
                        onSaveWorkOrder(order.copy(stages = newStages))
                        showAddStageDialog = false
                    },
                    enabled = stageName.isNotBlank()
                ) {
                    Text("Adicionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStageDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showCompareBeforeAfter) {
        val beforePhoto = workPhotos.firstOrNull { it.stage == PhotoStage.ANTES.name }
        val afterPhoto = workPhotos.firstOrNull { it.stage == PhotoStage.DEPOIS.name }
        AlertDialog(
            onDismissRequest = { showCompareBeforeAfter = false },
            title = { Text("Comparação Antes e Depois", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (beforePhoto != null) {
                        Text("ANTES", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        AsyncImage(
                            model = File(beforePhoto.localPath),
                            contentDescription = "Antes",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    if (afterPhoto != null) {
                        Text("DEPOIS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                        AsyncImage(
                            model = File(afterPhoto.localPath),
                            contentDescription = "Depois",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCompareBeforeAfter = false }) { Text("Fechar") }
            }
        )
    }

    if (deletingPhoto != null) {
        ConfirmDeleteDialog(
            title = "Excluir foto",
            message = "Deseja remover esta foto do registro da obra?",
            onConfirm = {
                onDeletePhoto(deletingPhoto!!.id)
                deletingPhoto = null
            },
            onDismiss = { deletingPhoto = null }
        )
    }
}
