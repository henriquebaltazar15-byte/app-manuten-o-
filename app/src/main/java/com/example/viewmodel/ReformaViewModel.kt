package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ReformaRepository
import com.example.model.*
import com.example.util.formatMonthYear
import com.example.util.isInSameMonth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MonthlyChartPoint(
    val label: String,
    val revenue: Double,
    val expenses: Double,
    val profit: Double,
    val completedServices: Int
)

data class DashboardSummary(
    val monthlyRevenue: Double = 0.0,
    val receivedValues: Double = 0.0,
    val pendingReceivables: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val quotesSent: Int = 0,
    val quotesApproved: Int = 0,
    val quotesAwaitingApproval: Int = 0,
    val quotesRejected: Int = 0,
    val activeWorks: Int = 0,
    val completedWorks: Int = 0,
    val upcomingAppointments: List<Appointment> = emptyList(),
    val upcomingWorks: List<WorkOrder> = emptyList(),
    val monthlySeries: List<MonthlyChartPoint> = emptyList()
)

data class ReformaWorkspaceData(
    val companyProfile: CompanyProfile = CompanyProfile(),
    val clients: List<Client> = emptyList(),
    val services: List<ServiceItem> = emptyList(),
    val customCategories: List<ServiceCategory> = emptyList(),
    val quotes: List<Quote> = emptyList(),
    val workOrders: List<WorkOrder> = emptyList(),
    val photos: List<PhotoRecord> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val receivables: List<ReceivableRecord> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val appointments: List<Appointment> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary()
)

class ReformaViewModel(
    private val repository: ReformaRepository,
    val currentUserId: String
) : ViewModel() {

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val baseDataFlow = combine(
        repository.observeCompanyProfile(currentUserId),
        repository.observeClients(currentUserId),
        repository.observeServices(currentUserId),
        repository.observeCategories(currentUserId),
        repository.observeQuotes(currentUserId)
    ) { profile, clients, services, categories, quotes ->
        Quint(
            profile,
            clients.sortedBy { it.fullName.lowercase() },
            services.sortedBy { it.name.lowercase() },
            categories.sortedBy { it.name.lowercase() },
            quotes.sortedByDescending { it.issueDateMillis }
        )
    }

    private val opsDataFlow = combine(
        repository.observeWorkOrders(currentUserId),
        repository.observePhotos(currentUserId),
        repository.observePayments(currentUserId),
        repository.observeReceivables(currentUserId),
        repository.observeExpenses(currentUserId)
    ) { works, photos, payments, receivables, expenses ->
        Quint(
            works.sortedByDescending { it.startDateMillis },
            photos.sortedByDescending { it.capturedAtMillis },
            payments.sortedByDescending { it.dateMillis },
            receivables.sortedBy { it.dueDateMillis },
            expenses.sortedByDescending { it.dateMillis }
        )
    }

    val workspaceState: StateFlow<UiState<ReformaWorkspaceData>> = combine(
        baseDataFlow,
        opsDataFlow,
        repository.observeAppointments(currentUserId)
    ) { base, ops, appointments ->
        val sortedAppointments = appointments.sortedBy { it.dateTimeMillis }
        val dashboard = buildDashboardSummary(
            quotes = base.fifth,
            works = ops.first,
            payments = ops.third,
            receivables = ops.fourth,
            expenses = ops.fifth,
            appointments = sortedAppointments
        )
        ReformaWorkspaceData(
            companyProfile = base.first,
            clients = base.second,
            services = base.third,
            customCategories = base.fourth,
            quotes = base.fifth,
            workOrders = ops.first,
            photos = ops.second,
            payments = ops.third,
            receivables = ops.fourth,
            expenses = ops.fifth,
            appointments = sortedAppointments,
            dashboard = dashboard
        )
    }
        .map<ReformaWorkspaceData, UiState<ReformaWorkspaceData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Erro ao observar dados do Reforma Pro", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Erro ao carregar dados do servidor."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun currentData(): ReformaWorkspaceData? =
        (workspaceState.value as? UiState.Success)?.data

    private fun buildDashboardSummary(
        quotes: List<Quote>,
        works: List<WorkOrder>,
        payments: List<PaymentRecord>,
        receivables: List<ReceivableRecord>,
        expenses: List<ExpenseRecord>,
        appointments: List<Appointment>
    ): DashboardSummary {
        val nowCal = Calendar.getInstance()
        val curYear = nowCal.get(Calendar.YEAR)
        val curMonth = nowCal.get(Calendar.MONTH)

        val receivedThisMonth = payments
            .filter {
                it.status == PaymentStatus.RECEBIDO.name &&
                    isInSameMonth(it.dateMillis, curYear, curMonth)
            }
            .sumOf { it.amount }

        val contractedThisMonth = works
            .filter {
                it.status != WorkOrderStatus.CANCELADA.name &&
                    isInSameMonth(it.startDateMillis, curYear, curMonth)
            }
            .sumOf { it.contractedValue }

        val monthlyRevenue = maxOf(receivedThisMonth, contractedThisMonth)
        val totalReceivedAll = payments
            .filter { it.status == PaymentStatus.RECEBIDO.name }
            .sumOf { it.amount }

        val pendingReceivables = receivables
            .filter { it.status != ReceivableStatus.PAGO.name }
            .sumOf { (it.contractedAmount - it.paidAmount).coerceAtLeast(0.0) }

        val monthlyExpenses = expenses
            .filter { isInSameMonth(it.dateMillis, curYear, curMonth) }
            .sumOf { it.amount }

        val estimatedProfit = receivedThisMonth - monthlyExpenses

        val nonTemplateQuotes = quotes.filter { !it.templateFlag }
        val quotesSent = nonTemplateQuotes.count {
            it.status in setOf(
                QuoteStatus.ENVIADO.name,
                QuoteStatus.AGUARDANDO_APROVACAO.name,
                QuoteStatus.APROVADO.name,
                QuoteStatus.RECUSADO.name
            )
        }
        val quotesApproved = nonTemplateQuotes.count { it.status == QuoteStatus.APROVADO.name }
        val quotesAwaiting = nonTemplateQuotes.count { it.status == QuoteStatus.AGUARDANDO_APROVACAO.name }
        val quotesRejected = nonTemplateQuotes.count { it.status == QuoteStatus.RECUSADO.name }

        val activeWorks = works.count {
            it.status in setOf(
                WorkOrderStatus.EM_ANDAMENTO.name,
                WorkOrderStatus.AGENDADA.name,
                WorkOrderStatus.AGUARDANDO_MATERIAL.name,
                WorkOrderStatus.AGUARDANDO_CLIENTE.name,
                WorkOrderStatus.PAUSADA.name
            )
        }
        val completedWorks = works.count { it.status == WorkOrderStatus.CONCLUIDA.name }

        val now = System.currentTimeMillis() - 3_600_000L
        val upcomingApts = appointments
            .filter { it.status == AppointmentStatus.AGENDADO.name && it.dateTimeMillis >= now }
            .sortedBy { it.dateTimeMillis }
            .take(5)

        val upcomingWorks = works
            .filter {
                it.status in setOf(
                    WorkOrderStatus.AGENDADA.name,
                    WorkOrderStatus.AGUARDANDO_INICIO.name,
                    WorkOrderStatus.EM_ANDAMENTO.name
                )
            }
            .sortedBy { it.scheduledDateMillis }
            .take(5)

        val series = (5 downTo 0).map { monthsAgo ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.MONTH, -monthsAgo)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val rev = payments
                .filter { it.status == PaymentStatus.RECEBIDO.name && isInSameMonth(it.dateMillis, y, m) }
                .sumOf { it.amount }
            val exp = expenses
                .filter { isInSameMonth(it.dateMillis, y, m) }
                .sumOf { it.amount }
            val doneWorks = works.count {
                it.status == WorkOrderStatus.CONCLUIDA.name &&
                    isInSameMonth(if (it.completedDateMillis > 0L) it.completedDateMillis else it.startDateMillis, y, m)
            }
            MonthlyChartPoint(
                label = formatMonthYear(cal.timeInMillis),
                revenue = rev,
                expenses = exp,
                profit = rev - exp,
                completedServices = doneWorks
            )
        }

        return DashboardSummary(
            monthlyRevenue = monthlyRevenue,
            receivedValues = totalReceivedAll,
            pendingReceivables = pendingReceivables,
            monthlyExpenses = monthlyExpenses,
            estimatedProfit = estimatedProfit,
            quotesSent = quotesSent,
            quotesApproved = quotesApproved,
            quotesAwaitingApproval = quotesAwaiting,
            quotesRejected = quotesRejected,
            activeWorks = activeWorks,
            completedWorks = completedWorks,
            upcomingAppointments = upcomingApts,
            upcomingWorks = upcomingWorks,
            monthlySeries = series
        )
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = block()
            _isSaving.value = false
            result.onSuccess {
                _snackbarMessage.tryEmit(successMessage)
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: "Não foi possível salvar os dados.")
            }
        }
    }

    fun saveCompanyProfile(profile: CompanyProfile) =
        runMutation("Dados da empresa atualizados.") {
            repository.saveCompanyProfile(currentUserId, profile)
        }

    fun saveClient(client: Client) =
        runMutation(if (client.id.isBlank()) "Cliente cadastrado." else "Cliente atualizado.") {
            repository.saveClient(currentUserId, client)
        }

    fun deleteClient(clientId: String) =
        runMutation("Cliente excluído.") {
            repository.deleteDocument(currentUserId, "clients", clientId)
        }

    fun saveService(service: ServiceItem) =
        runMutation(if (service.id.isBlank()) "Serviço cadastrado." else "Serviço atualizado.") {
            repository.saveService(currentUserId, service)
        }

    fun deleteService(serviceId: String) =
        runMutation("Serviço excluído.") {
            repository.deleteDocument(currentUserId, "services", serviceId)
        }

    fun saveCategory(name: String) =
        runMutation("Categoria adicionada.") {
            repository.saveCategory(currentUserId, name)
        }

    fun deleteCategory(categoryId: String) =
        runMutation("Categoria removida.") {
            repository.deleteDocument(currentUserId, "categories", categoryId)
        }

    fun saveQuote(quote: Quote) =
        runMutation(if (quote.id.isBlank()) "Orçamento salvo." else "Orçamento atualizado.") {
            repository.saveQuote(currentUserId, quote, currentData()?.companyProfile)
        }

    fun duplicateQuote(quote: Quote, asTemplate: Boolean = false) {
        val copy = quote.copy(
            id = "",
            quoteNumber = "",
            status = QuoteStatus.EM_ELABORACAO.name,
            issueDateMillis = System.currentTimeMillis(),
            validUntilMillis = System.currentTimeMillis() + 15L * 86_400_000L,
            templateFlag = asTemplate,
            templateName = if (asTemplate) quote.title else "",
            convertedWorkOrderId = "",
            createdAt = null,
            updatedAt = null
        )
        runMutation(if (asTemplate) "Modelo de orçamento salvo." else "Orçamento duplicado.") {
            repository.saveQuote(currentUserId, copy, currentData()?.companyProfile)
        }
    }

    fun useTemplateForClient(template: Quote, client: Client?) {
        val fresh = template.copy(
            id = "",
            quoteNumber = "",
            clientId = client?.id.orEmpty(),
            clientName = client?.fullName.orEmpty(),
            clientPhone = client?.phone.orEmpty(),
            clientWhatsapp = client?.whatsapp.orEmpty(),
            serviceAddress = client?.formattedAddress().orEmpty(),
            status = QuoteStatus.EM_ELABORACAO.name,
            issueDateMillis = System.currentTimeMillis(),
            validUntilMillis = System.currentTimeMillis() + 15L * 86_400_000L,
            templateFlag = false,
            templateName = "",
            convertedWorkOrderId = "",
            createdAt = null,
            updatedAt = null
        )
        runMutation("Orçamento criado a partir do modelo.") {
            repository.saveQuote(currentUserId, fresh, currentData()?.companyProfile)
        }
    }

    fun deleteQuote(quoteId: String) =
        runMutation("Orçamento excluído.") {
            repository.deleteDocument(currentUserId, "quotes", quoteId)
        }

    fun convertQuoteToWorkOrder(quote: Quote) =
        runMutation("Orçamento convertido em obra com sucesso.") {
            repository.convertQuoteToWorkOrder(currentUserId, quote, currentData()?.companyProfile)
        }

    fun saveWorkOrder(order: WorkOrder) =
        runMutation(if (order.id.isBlank()) "Obra registrada." else "Obra atualizada.") {
            repository.saveWorkOrder(currentUserId, order, currentData()?.companyProfile)
        }

    fun toggleWorkStage(order: WorkOrder, stageId: String) {
        val updatedStages = order.stages.map { stage ->
            if (stage.id == stageId) stage.copy(completed = !stage.completed) else stage
        }
        val doneCount = updatedStages.count { it.completed }
        val pct = if (updatedStages.isNotEmpty()) ((doneCount * 100.0) / updatedStages.size).toLong() else order.progressPercent
        val autoStatus = when {
            pct >= 100L -> WorkOrderStatus.CONCLUIDA.name
            doneCount > 0 && order.status == WorkOrderStatus.AGUARDANDO_INICIO.name -> WorkOrderStatus.EM_ANDAMENTO.name
            else -> order.status
        }
        val completedAt = if (autoStatus == WorkOrderStatus.CONCLUIDA.name && order.completedDateMillis == 0L) {
            System.currentTimeMillis()
        } else order.completedDateMillis

        runMutation("Etapa atualizada.") {
            repository.saveWorkOrder(
                currentUserId,
                order.copy(
                    stages = updatedStages,
                    progressPercent = pct,
                    status = autoStatus,
                    completedDateMillis = completedAt
                ),
                currentData()?.companyProfile
            )
        }
    }

    fun deleteWorkOrder(orderId: String) =
        runMutation("Obra excluída.") {
            repository.deleteDocument(currentUserId, "workOrders", orderId)
        }

    fun savePhoto(photo: PhotoRecord) =
        runMutation("Foto vinculada à obra.") {
            repository.savePhoto(currentUserId, photo)
        }

    fun deletePhoto(photoId: String) =
        runMutation("Foto removida.") {
            repository.deleteDocument(currentUserId, "photos", photoId)
        }

    fun savePayment(payment: PaymentRecord) =
        runMutation("Receita registrada.") {
            repository.savePayment(currentUserId, payment)
        }

    fun deletePayment(paymentId: String) =
        runMutation("Receita excluída.") {
            repository.deleteDocument(currentUserId, "payments", paymentId)
        }

    fun saveReceivable(receivable: ReceivableRecord) =
        runMutation("Conta a receber salva.") {
            repository.saveReceivable(currentUserId, receivable)
        }

    fun registerReceivablePayment(receivable: ReceivableRecord, amount: Double, method: PaymentMethod) =
        runMutation("Pagamento registrado na conta a receber.") {
            repository.registerReceivablePayment(currentUserId, receivable, amount, method)
        }

    fun deleteReceivable(receivableId: String) =
        runMutation("Conta a receber excluída.") {
            repository.deleteDocument(currentUserId, "receivables", receivableId)
        }

    fun saveExpense(expense: ExpenseRecord) =
        runMutation("Despesa registrada.") {
            repository.saveExpense(currentUserId, expense)
        }

    fun deleteExpense(expenseId: String) =
        runMutation("Despesa excluída.") {
            repository.deleteDocument(currentUserId, "expenses", expenseId)
        }

    fun saveAppointment(appointment: Appointment) =
        runMutation("Agendamento salvo.") {
            repository.saveAppointment(currentUserId, appointment)
        }

    fun deleteAppointment(appointmentId: String) =
        runMutation("Agendamento excluído.") {
            repository.deleteDocument(currentUserId, "appointments", appointmentId)
        }

    fun allCategories(custom: List<ServiceCategory>): List<String> =
        (DefaultServiceCategories.presets + custom.map { it.name }).distinct()

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    private companion object {
        const val TAG = "ReformaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
