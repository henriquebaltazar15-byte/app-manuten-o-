package com.example.data

import android.content.Context
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ReformaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário não autenticado com Google.")
        if (expectedUid != null && expectedUid != uid) {
            throw IllegalStateException("Sessão alterada; operação recusada.")
        }
        return uid
    }

    private fun userCol(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private inline fun <reified T> observeSubcollection(
        userId: String,
        collectionName: String
    ): Flow<List<T>> = flow {
        require(userId.isNotBlank()) { "UID inválido para consulta." }
        val path = "users/$userId/$collectionName"
        emitAll(
            userCol(userId, collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCompanyProfile(userId: String): Flow<CompanyProfile> = flow {
        require(userId.isNotBlank()) { "UID inválido." }
        val path = "users/$userId/settings/company"
        emitAll(
            userCol(userId, "settings").document("company")
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        CompanyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: CompanyProfile(userId = userId)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeClients(userId: String): Flow<List<Client>> = observeSubcollection(userId, "clients")
    fun observeServices(userId: String): Flow<List<ServiceItem>> = observeSubcollection(userId, "services")
    fun observeCategories(userId: String): Flow<List<ServiceCategory>> = observeSubcollection(userId, "categories")
    fun observeQuotes(userId: String): Flow<List<Quote>> = observeSubcollection(userId, "quotes")
    fun observeWorkOrders(userId: String): Flow<List<WorkOrder>> = observeSubcollection(userId, "workOrders")
    fun observePhotos(userId: String): Flow<List<PhotoRecord>> = observeSubcollection(userId, "photos")
    fun observePayments(userId: String): Flow<List<PaymentRecord>> = observeSubcollection(userId, "payments")
    fun observeReceivables(userId: String): Flow<List<ReceivableRecord>> = observeSubcollection(userId, "receivables")
    fun observeExpenses(userId: String): Flow<List<ExpenseRecord>> = observeSubcollection(userId, "expenses")
    fun observeAppointments(userId: String): Flow<List<Appointment>> = observeSubcollection(userId, "appointments")

    private suspend fun upsertDocument(
        userId: String,
        collectionName: String,
        docId: String,
        fields: Map<String, Any>
    ): Result<String> {
        val isCreate = docId.isBlank()
        var docPath = "users/$userId/$collectionName"
        return try {
            val uid = requireUserId(userId)
            val colRef = userCol(uid, collectionName)
            val docRef = if (isCreate) colRef.document() else colRef.document(docId)
            docPath = docRef.path
            if (isCreate) {
                val payload = fields.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val payload = fields.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isCreate) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(userId: String, collectionName: String, docId: String): Result<Unit> {
        var docPath = "users/$userId/$collectionName/$docId"
        return try {
            val uid = requireUserId(userId)
            require(docId.isNotBlank()) { "ID inválido para exclusão." }
            val docRef = userCol(uid, collectionName).document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCompanyProfile(userId: String, profile: CompanyProfile): Result<Unit> {
        val docPath = "users/$userId/settings/company"
        return try {
            val uid = requireUserId(userId)
            val docRef = userCol(uid, "settings").document("company")
            val snapshot = docRef.get().await()
            val fields = mapOf(
                "companyName" to profile.companyName.trim().ifBlank { "Reforma Pro" }.take(120),
                "phone" to profile.phone.trim().take(40),
                "whatsapp" to profile.whatsapp.trim().take(40),
                "email" to profile.email.trim().take(120),
                "documentNumber" to profile.documentNumber.trim().take(40),
                "address" to profile.address.trim().take(300),
                "defaultTerms" to profile.defaultTerms.trim().take(2000),
                "nextQuoteSeq" to profile.nextQuoteSeq.coerceAtLeast(1L),
                "nextWorkOrderSeq" to profile.nextWorkOrderSeq.coerceAtLeast(1L)
            )
            if (!snapshot.exists()) {
                docRef.set(
                    fields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(fields + ("updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveClient(userId: String, client: Client): Result<String> {
        val name = client.fullName.trim().take(160)
        if (name.isBlank()) return Result.failure(IllegalArgumentException("Nome do cliente é obrigatório."))
        return upsertDocument(
            userId = userId,
            collectionName = "clients",
            docId = client.id,
            fields = mapOf(
                "fullName" to name,
                "documentNumber" to client.documentNumber.trim().take(40),
                "phone" to client.phone.trim().take(40),
                "whatsapp" to client.whatsapp.trim().take(40),
                "email" to client.email.trim().take(120),
                "cep" to client.cep.trim().take(20),
                "street" to client.street.trim().take(160),
                "number" to client.number.trim().take(30),
                "complement" to client.complement.trim().take(120),
                "neighborhood" to client.neighborhood.trim().take(120),
                "city" to client.city.trim().take(120),
                "state" to client.state.trim().take(40),
                "notes" to client.notes.trim().take(2000)
            )
        )
    }

    suspend fun saveService(userId: String, service: ServiceItem): Result<String> {
        val name = service.name.trim().take(160)
        if (name.isBlank()) return Result.failure(IllegalArgumentException("Nome do serviço é obrigatório."))
        return upsertDocument(
            userId = userId,
            collectionName = "services",
            docId = service.id,
            fields = mapOf(
                "name" to name,
                "category" to service.category.trim().ifBlank { DefaultServiceCategories.presets.first() }.take(100),
                "description" to service.description.trim().take(1000),
                "unit" to service.unit.trim().ifBlank { MeasureUnit.UNIDADE.label }.take(60),
                "defaultLaborPrice" to service.defaultLaborPrice.coerceAtLeast(0.0),
                "estimatedMaterialPrice" to service.estimatedMaterialPrice.coerceAtLeast(0.0),
                "estimatedDuration" to service.estimatedDuration.trim().take(80),
                "notes" to service.notes.trim().take(1000)
            )
        )
    }

    suspend fun saveCategory(userId: String, name: String): Result<String> {
        val clean = name.trim().take(100)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Nome da categoria é obrigatório."))
        return upsertDocument(
            userId = userId,
            collectionName = "categories",
            docId = "",
            fields = mapOf("name" to clean)
        )
    }

    suspend fun saveQuote(userId: String, quote: Quote, currentProfile: CompanyProfile?): Result<String> {
        val title = quote.title.trim().take(200)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Título do orçamento é obrigatório."))
        val items = quote.items.take(80)
        val laborTotal = items.sumOf { it.quantity * it.laborUnitPrice }.coerceAtLeast(0.0)
        val materialTotal = when (MaterialResponsibility.fromName(quote.materialResponsibility)) {
            MaterialResponsibility.CLIENTE -> 0.0
            else -> items.sumOf { it.quantity * it.materialUnitPrice }.coerceAtLeast(0.0)
        }
        val subtotal = (laborTotal + materialTotal).coerceAtLeast(0.0)
        val discount = quote.discount.coerceAtLeast(0.0)
        val additions = quote.additions.coerceAtLeast(0.0)
        val total = (subtotal - discount + additions).coerceAtLeast(0.0)

        val isCreate = quote.id.isBlank()
        val seq = (currentProfile?.nextQuoteSeq ?: 1L).coerceAtLeast(1L)
        val quoteNum = if (isCreate && quote.quoteNumber.isBlank()) {
            "ORC-${seq.toString().padStart(4, '0')}"
        } else {
            quote.quoteNumber.ifBlank { "ORC-${seq.toString().padStart(4, '0')}" }.take(40)
        }

        val res = upsertDocument(
            userId = userId,
            collectionName = "quotes",
            docId = quote.id,
            fields = mapOf(
                "quoteNumber" to quoteNum,
                "clientId" to quote.clientId.take(128),
                "clientName" to quote.clientName.trim().take(160),
                "clientPhone" to quote.clientPhone.trim().take(40),
                "clientWhatsapp" to quote.clientWhatsapp.trim().take(40),
                "serviceAddress" to quote.serviceAddress.trim().take(300),
                "issueDateMillis" to quote.issueDateMillis.coerceAtLeast(0L),
                "validUntilMillis" to quote.validUntilMillis.coerceAtLeast(0L),
                "title" to title,
                "generalDescription" to quote.generalDescription.trim().take(2000),
                "materialResponsibility" to MaterialResponsibility.fromName(quote.materialResponsibility).name,
                "items" to items.mapIndexed { idx, item -> item.copy(orderIndex = idx.toLong()).toMap() },
                "laborTotal" to laborTotal,
                "materialTotal" to materialTotal,
                "subtotal" to subtotal,
                "discount" to discount,
                "additions" to additions,
                "totalAmount" to total,
                "estimatedDeadline" to quote.estimatedDeadline.trim().take(120),
                "paymentMethod" to quote.paymentMethod.trim().take(200),
                "notes" to quote.notes.trim().take(2000),
                "warranty" to quote.warranty.trim().take(500),
                "status" to QuoteStatus.fromName(quote.status).name,
                "templateFlag" to quote.templateFlag,
                "templateName" to quote.templateName.trim().take(160),
                "convertedWorkOrderId" to quote.convertedWorkOrderId.take(128)
            )
        )

        if (res.isSuccess && isCreate && currentProfile != null) {
            saveCompanyProfile(userId, currentProfile.copy(nextQuoteSeq = seq + 1L))
        }
        return res
    }

    suspend fun saveWorkOrder(
        userId: String,
        order: WorkOrder,
        currentProfile: CompanyProfile?
    ): Result<String> {
        val title = order.title.trim().take(200)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Título da obra é obrigatório."))
        val stages = order.stages.take(50)
        val computedProgress = if (stages.isNotEmpty()) {
            val done = stages.count { it.completed }
            ((done * 100.0) / stages.size).toLong().coerceIn(0L, 100L)
        } else {
            order.progressPercent.coerceIn(0L, 100L)
        }

        val isCreate = order.id.isBlank()
        val seq = (currentProfile?.nextWorkOrderSeq ?: 1L).coerceAtLeast(1L)
        val orderNum = if (isCreate && order.orderNumber.isBlank()) {
            "OBRA-${seq.toString().padStart(4, '0')}"
        } else {
            order.orderNumber.ifBlank { "OBRA-${seq.toString().padStart(4, '0')}" }.take(40)
        }

        val res = upsertDocument(
            userId = userId,
            collectionName = "workOrders",
            docId = order.id,
            fields = mapOf(
                "orderNumber" to orderNum,
                "clientId" to order.clientId.take(128),
                "clientName" to order.clientName.trim().take(160),
                "clientPhone" to order.clientPhone.trim().take(40),
                "clientWhatsapp" to order.clientWhatsapp.trim().take(40),
                "address" to order.address.trim().take(300),
                "quoteId" to order.quoteId.take(128),
                "quoteNumber" to order.quoteNumber.take(40),
                "title" to title,
                "description" to order.description.trim().take(2000),
                "scheduledDateMillis" to order.scheduledDateMillis.coerceAtLeast(0L),
                "startDateMillis" to order.startDateMillis.coerceAtLeast(0L),
                "expectedEndDateMillis" to order.expectedEndDateMillis.coerceAtLeast(0L),
                "completedDateMillis" to order.completedDateMillis.coerceAtLeast(0L),
                "responsibleName" to order.responsibleName.trim().take(160),
                "teamMembers" to order.teamMembers.trim().take(500),
                "materialsUsed" to order.materialsUsed.trim().take(2000),
                "contractedValue" to order.contractedValue.coerceAtLeast(0.0),
                "status" to WorkOrderStatus.fromName(order.status).name,
                "stages" to stages.map { it.toMap() },
                "progressPercent" to computedProgress,
                "notes" to order.notes.trim().take(2000)
            )
        )

        if (res.isSuccess && isCreate && currentProfile != null) {
            saveCompanyProfile(userId, currentProfile.copy(nextWorkOrderSeq = seq + 1L))
        }
        return res
    }

    suspend fun convertQuoteToWorkOrder(
        userId: String,
        quote: Quote,
        currentProfile: CompanyProfile?
    ): Result<String> {
        val stages = quote.items.mapIndexed { idx, item ->
            WorkStage(
                id = "etapa_${idx + 1}",
                name = if (item.stageName.isNotBlank()) "${item.stageName}: ${item.serviceName}" else item.serviceName,
                completed = false,
                notes = item.description
            )
        }.ifEmpty {
            listOf(
                WorkStage(id = "etapa_1", name = "Preparação e execução", completed = false),
                WorkStage(id = "etapa_2", name = "Acabamento e entrega", completed = false)
            )
        }

        val order = WorkOrder(
            clientId = quote.clientId,
            clientName = quote.clientName,
            clientPhone = quote.clientPhone,
            clientWhatsapp = quote.clientWhatsapp,
            address = quote.serviceAddress,
            quoteId = quote.id,
            quoteNumber = quote.quoteNumber,
            title = quote.title,
            description = quote.generalDescription,
            scheduledDateMillis = System.currentTimeMillis(),
            startDateMillis = System.currentTimeMillis(),
            contractedValue = quote.totalAmount,
            status = WorkOrderStatus.AGUARDANDO_INICIO.name,
            stages = stages,
            progressPercent = 0L,
            notes = quote.notes
        )

        val woRes = saveWorkOrder(userId, order, currentProfile)
        if (woRes.isSuccess && quote.id.isNotBlank()) {
            val woId = woRes.getOrNull().orEmpty()
            val updatedQuote = quote.copy(
                status = QuoteStatus.APROVADO.name,
                convertedWorkOrderId = woId
            )
            saveQuote(userId, updatedQuote, currentProfile)
        }
        return woRes
    }

    suspend fun savePhoto(userId: String, photo: PhotoRecord): Result<String> =
        upsertDocument(
            userId = userId,
            collectionName = "photos",
            docId = photo.id,
            fields = mapOf(
                "workOrderId" to photo.workOrderId.take(128),
                "workOrderTitle" to photo.workOrderTitle.trim().take(200),
                "clientId" to photo.clientId.take(128),
                "clientName" to photo.clientName.trim().take(160),
                "stage" to PhotoStage.fromName(photo.stage).name,
                "localPath" to photo.localPath.take(500),
                "description" to photo.description.trim().take(500),
                "capturedAtMillis" to photo.capturedAtMillis.coerceAtLeast(0L)
            )
        )

    suspend fun savePayment(userId: String, payment: PaymentRecord): Result<String> =
        upsertDocument(
            userId = userId,
            collectionName = "payments",
            docId = payment.id,
            fields = mapOf(
                "clientId" to payment.clientId.take(128),
                "clientName" to payment.clientName.trim().take(160),
                "workOrderId" to payment.workOrderId.take(128),
                "workOrderTitle" to payment.workOrderTitle.trim().take(200),
                "receivableId" to payment.receivableId.take(128),
                "amount" to payment.amount.coerceAtLeast(0.0),
                "dateMillis" to payment.dateMillis.coerceAtLeast(0L),
                "paymentMethod" to PaymentMethod.fromName(payment.paymentMethod).name,
                "description" to payment.description.trim().take(500),
                "status" to PaymentStatus.fromName(payment.status).name
            )
        )

    suspend fun saveReceivable(userId: String, rec: ReceivableRecord): Result<String> {
        val desc = rec.description.trim().take(300)
        if (desc.isBlank()) return Result.failure(IllegalArgumentException("Descrição da conta a receber é obrigatória."))
        val installments = rec.installments.take(60)
        val nextDue = installments
            .firstOrNull { it.status != ReceivableStatus.PAGO.name }
            ?.dueDateMillis ?: rec.dueDateMillis
        return upsertDocument(
            userId = userId,
            collectionName = "receivables",
            docId = rec.id,
            fields = mapOf(
                "clientId" to rec.clientId.take(128),
                "clientName" to rec.clientName.trim().take(160),
                "workOrderId" to rec.workOrderId.take(128),
                "workOrderTitle" to rec.workOrderTitle.trim().take(200),
                "description" to desc,
                "contractedAmount" to rec.contractedAmount.coerceAtLeast(0.0),
                "downPayment" to rec.downPayment.coerceAtLeast(0.0),
                "installmentCount" to rec.installmentCount.coerceIn(1L, 60L),
                "installmentValue" to rec.installmentValue.coerceAtLeast(0.0),
                "paidAmount" to rec.paidAmount.coerceAtLeast(0.0),
                "dueDateMillis" to nextDue.coerceAtLeast(0L),
                "status" to ReceivableStatus.fromName(rec.status).name,
                "installments" to installments.map { it.toMap() }
            )
        )
    }

    suspend fun registerReceivablePayment(
        userId: String,
        receivable: ReceivableRecord,
        paidAmount: Double,
        method: PaymentMethod
    ): Result<Unit> {
        if (paidAmount <= 0.0) return Result.failure(IllegalArgumentException("Valor deve ser maior que zero."))
        var remainingToApply = paidAmount
        val updatedInstallments = receivable.installments.map { inst ->
            if (remainingToApply <= 0.0 || inst.status == ReceivableStatus.PAGO.name) {
                inst
            } else {
                val owed = (inst.amount - inst.paidAmount).coerceAtLeast(0.0)
                val applied = minOf(remainingToApply, owed)
                remainingToApply -= applied
                val newPaid = inst.paidAmount + applied
                val newStatus = if (newPaid + 0.01 >= inst.amount) ReceivableStatus.PAGO.name else ReceivableStatus.PARCIALMENTE_PAGO.name
                inst.copy(paidAmount = newPaid, status = newStatus)
            }
        }
        val totalPaid = (receivable.paidAmount + paidAmount).coerceAtMost(receivable.contractedAmount)
        val newStatus = when {
            totalPaid + 0.01 >= receivable.contractedAmount -> ReceivableStatus.PAGO.name
            totalPaid > 0.0 -> ReceivableStatus.PARCIALMENTE_PAGO.name
            else -> receivable.status
        }
        val recResult = saveReceivable(
            userId,
            receivable.copy(
                paidAmount = totalPaid,
                status = newStatus,
                installments = updatedInstallments
            )
        )
        if (recResult.isFailure) return Result.failure(recResult.exceptionOrNull()!!)
        val payResult = savePayment(
            userId,
            PaymentRecord(
                clientId = receivable.clientId,
                clientName = receivable.clientName,
                workOrderId = receivable.workOrderId,
                workOrderTitle = receivable.workOrderTitle,
                receivableId = receivable.id,
                amount = paidAmount,
                dateMillis = System.currentTimeMillis(),
                paymentMethod = method.name,
                description = "Recebimento: ${receivable.description}",
                status = PaymentStatus.RECEBIDO.name
            )
        )
        return if (payResult.isSuccess) Result.success(Unit) else Result.failure(payResult.exceptionOrNull()!!)
    }

    suspend fun saveExpense(userId: String, expense: ExpenseRecord): Result<String> {
        val desc = expense.description.trim().take(300)
        if (desc.isBlank()) return Result.failure(IllegalArgumentException("Descrição da despesa é obrigatória."))
        return upsertDocument(
            userId = userId,
            collectionName = "expenses",
            docId = expense.id,
            fields = mapOf(
                "workOrderId" to expense.workOrderId.take(128),
                "workOrderTitle" to expense.workOrderTitle.trim().take(200),
                "category" to ExpenseCategory.fromName(expense.category).name,
                "description" to desc,
                "supplier" to expense.supplier.trim().take(160),
                "amount" to expense.amount.coerceAtLeast(0.0),
                "dateMillis" to expense.dateMillis.coerceAtLeast(0L),
                "paymentMethod" to PaymentMethod.fromName(expense.paymentMethod).name,
                "notes" to expense.notes.trim().take(1000)
            )
        )
    }

    suspend fun saveAppointment(userId: String, appointment: Appointment): Result<String> {
        val title = appointment.title.trim().take(200)
        if (title.isBlank()) return Result.failure(IllegalArgumentException("Título do agendamento é obrigatório."))
        return upsertDocument(
            userId = userId,
            collectionName = "appointments",
            docId = appointment.id,
            fields = mapOf(
                "clientId" to appointment.clientId.take(128),
                "clientName" to appointment.clientName.trim().take(160),
                "clientPhone" to appointment.clientPhone.trim().take(40),
                "workOrderId" to appointment.workOrderId.take(128),
                "title" to title,
                "type" to AppointmentType.fromName(appointment.type).name,
                "address" to appointment.address.trim().take(300),
                "dateTimeMillis" to appointment.dateTimeMillis.coerceAtLeast(0L),
                "notes" to appointment.notes.trim().take(1000),
                "status" to AppointmentStatus.fromName(appointment.status).name
            )
        )
    }
}
