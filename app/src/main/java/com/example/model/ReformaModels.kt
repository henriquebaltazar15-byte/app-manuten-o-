package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MeasureUnit(val label: String, val shortLabel: String) {
    UNIDADE("Unidade", "un"),
    METRO_LINEAR("Metro linear", "m"),
    METRO_QUADRADO("Metro quadrado", "m²"),
    METRO_CUBICO("Metro cúbico", "m³"),
    HORA("Hora", "h"),
    DIARIA("Diária", "dia"),
    SERVICO_FECHADO("Serviço fechado", "sv");

    companion object {
        fun fromLabel(raw: String): MeasureUnit =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name == raw } ?: UNIDADE
    }
}

object DefaultServiceCategories {
    val presets: List<String> = listOf(
        "Serviços elétricos",
        "Serviços hidráulicos",
        "Pintura",
        "Alvenaria",
        "Reboco",
        "Assentamento de pisos",
        "Revestimentos",
        "Instalação de portas e janelas",
        "Telhados",
        "Impermeabilização",
        "Reparos gerais",
        "Manutenção residencial",
        "Montagem e instalação",
        "Outros serviços personalizados"
    )
}

enum class MaterialResponsibility(val label: String) {
    EMPRESA("Fornecido pela empresa"),
    CLIENTE("Fornecido pelo cliente"),
    PARCIAL("Parcial (cliente e empresa)");

    companion object {
        fun fromName(raw: String): MaterialResponsibility =
            entries.firstOrNull { it.name == raw } ?: EMPRESA
    }
}

enum class QuoteStatus(val label: String) {
    EM_ELABORACAO("Em elaboração"),
    AGUARDANDO_ENVIO("Aguardando envio"),
    ENVIADO("Enviado ao cliente"),
    AGUARDANDO_APROVACAO("Aguardando aprovação"),
    APROVADO("Aprovado"),
    RECUSADO("Recusado"),
    EXPIRADO("Expirado"),
    CANCELADO("Cancelado");

    companion object {
        fun fromName(raw: String): QuoteStatus =
            entries.firstOrNull { it.name == raw } ?: EM_ELABORACAO
    }
}

enum class WorkOrderStatus(val label: String) {
    AGUARDANDO_INICIO("Aguardando início"),
    AGENDADA("Agendada"),
    EM_ANDAMENTO("Em andamento"),
    PAUSADA("Pausada"),
    AGUARDANDO_MATERIAL("Aguardando material"),
    AGUARDANDO_CLIENTE("Aguardando cliente"),
    CONCLUIDA("Concluída"),
    CANCELADA("Cancelada");

    companion object {
        fun fromName(raw: String): WorkOrderStatus =
            entries.firstOrNull { it.name == raw } ?: AGUARDANDO_INICIO
    }
}

enum class PhotoStage(val label: String) {
    ANTES("Antes"),
    DURANTE("Durante"),
    DEPOIS("Depois");

    companion object {
        fun fromName(raw: String): PhotoStage =
            entries.firstOrNull { it.name == raw } ?: ANTES
    }
}

enum class PaymentMethod(val label: String) {
    PIX("Pix"),
    DINHEIRO("Dinheiro"),
    CARTAO("Cartão"),
    TRANSFERENCIA("Transferência"),
    BOLETO("Boleto"),
    OUTROS("Outros");

    companion object {
        fun fromName(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: PIX
    }
}

enum class PaymentStatus(val label: String) {
    RECEBIDO("Recebido"),
    PENDENTE("Pendente"),
    CANCELADO("Cancelado");

    companion object {
        fun fromName(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: RECEBIDO
    }
}

enum class ReceivableStatus(val label: String) {
    PENDENTE("Pendente"),
    PAGO("Pago"),
    PARCIALMENTE_PAGO("Parcialmente pago"),
    ATRASADO("Atrasado");

    companion object {
        fun fromName(raw: String): ReceivableStatus =
            entries.firstOrNull { it.name == raw } ?: PENDENTE
    }
}

enum class ExpenseCategory(val label: String) {
    COMPRA_MATERIAIS("Compra de materiais"),
    FERRAMENTAS("Ferramentas"),
    COMBUSTIVEL("Combustível"),
    TRANSPORTE("Transporte"),
    ALIMENTACAO("Alimentação"),
    AJUDANTES("Pagamento de ajudantes"),
    TERCEIRIZADOS("Terceirizados"),
    MANUTENCAO("Manutenção"),
    OUTROS("Outros");

    companion object {
        fun fromName(raw: String): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: COMPRA_MATERIAIS
    }
}

enum class AppointmentType(val label: String) {
    VISITA_TECNICA("Visita técnica"),
    EXECUCAO_SERVICO("Execução de serviço"),
    VISTORIA("Vistoria"),
    ORCAMENTO("Orçamento");

    companion object {
        fun fromName(raw: String): AppointmentType =
            entries.firstOrNull { it.name == raw } ?: VISITA_TECNICA
    }
}

enum class AppointmentStatus(val label: String) {
    AGENDADO("Agendado"),
    CONCLUIDO("Concluído"),
    CANCELADO("Cancelado");

    companion object {
        fun fromName(raw: String): AppointmentStatus =
            entries.firstOrNull { it.name == raw } ?: AGENDADO
    }
}

@Keep
@IgnoreExtraProperties
data class CompanyProfile(
    @DocumentId val id: String = "company",
    val userId: String = "",
    val companyName: String = "Reforma Pro",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val documentNumber: String = "",
    val address: String = "",
    val defaultTerms: String = "Orçamento sujeito à aprovação. Alterações de escopo serão orçadas à parte.",
    val nextQuoteSeq: Long = 1L,
    val nextWorkOrderSeq: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Client(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val documentNumber: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val email: String = "",
    val cep: String = "",
    val street: String = "",
    val number: String = "",
    val complement: String = "",
    val neighborhood: String = "",
    val city: String = "",
    val state: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedAddress(): String {
        val parts = listOfNotNull(
            street.takeIf { it.isNotBlank() }?.let { st ->
                if (number.isNotBlank()) "$st, $number" else st
            },
            complement.takeIf { it.isNotBlank() },
            neighborhood.takeIf { it.isNotBlank() },
            listOfNotNull(city.takeIf { it.isNotBlank() }, state.takeIf { it.isNotBlank() })
                .joinToString(" - ")
                .takeIf { it.isNotBlank() },
            cep.takeIf { it.isNotBlank() }?.let { "CEP $it" }
        )
        return parts.joinToString(", ")
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = DefaultServiceCategories.presets.first(),
    val description: String = "",
    val unit: String = MeasureUnit.UNIDADE.label,
    val defaultLaborPrice: Double = 0.0,
    val estimatedMaterialPrice: Double = 0.0,
    val estimatedDuration: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuoteLineItem(
    val stageName: String = "Etapa 1",
    val serviceName: String = "",
    val description: String = "",
    val unit: String = MeasureUnit.UNIDADE.label,
    val quantity: Double = 1.0,
    val laborUnitPrice: Double = 0.0,
    val materialUnitPrice: Double = 0.0,
    val totalPrice: Double = 0.0,
    val orderIndex: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "stageName" to stageName.take(120),
        "serviceName" to serviceName.take(160),
        "description" to description.take(500),
        "unit" to unit.take(60),
        "quantity" to quantity.coerceAtLeast(0.0),
        "laborUnitPrice" to laborUnitPrice.coerceAtLeast(0.0),
        "materialUnitPrice" to materialUnitPrice.coerceAtLeast(0.0),
        "totalPrice" to totalPrice.coerceAtLeast(0.0),
        "orderIndex" to orderIndex
    )
}

@Keep
@IgnoreExtraProperties
data class Quote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quoteNumber: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val clientWhatsapp: String = "",
    val serviceAddress: String = "",
    val issueDateMillis: Long = System.currentTimeMillis(),
    val validUntilMillis: Long = System.currentTimeMillis() + 15L * 86_400_000L,
    val title: String = "",
    val generalDescription: String = "",
    val materialResponsibility: String = MaterialResponsibility.EMPRESA.name,
    val items: List<QuoteLineItem> = emptyList(),
    val laborTotal: Double = 0.0,
    val materialTotal: Double = 0.0,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val additions: Double = 0.0,
    val totalAmount: Double = 0.0,
    val estimatedDeadline: String = "",
    val paymentMethod: String = "",
    val notes: String = "",
    val warranty: String = "",
    val status: String = QuoteStatus.EM_ELABORACAO.name,
    val templateFlag: Boolean = false,
    val templateName: String = "",
    val convertedWorkOrderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkStage(
    val id: String = "",
    val name: String = "",
    val completed: Boolean = false,
    val notes: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id.take(80),
        "name" to name.take(160),
        "completed" to completed,
        "notes" to notes.take(400)
    )
}

@Keep
@IgnoreExtraProperties
data class WorkOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val clientWhatsapp: String = "",
    val address: String = "",
    val quoteId: String = "",
    val quoteNumber: String = "",
    val title: String = "",
    val description: String = "",
    val scheduledDateMillis: Long = System.currentTimeMillis(),
    val startDateMillis: Long = System.currentTimeMillis(),
    val expectedEndDateMillis: Long = 0L,
    val completedDateMillis: Long = 0L,
    val responsibleName: String = "",
    val teamMembers: String = "",
    val materialsUsed: String = "",
    val contractedValue: Double = 0.0,
    val status: String = WorkOrderStatus.AGUARDANDO_INICIO.name,
    val stages: List<WorkStage> = emptyList(),
    val progressPercent: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhotoRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workOrderId: String = "",
    val workOrderTitle: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val stage: String = PhotoStage.ANTES.name,
    val localPath: String = "",
    val description: String = "",
    val capturedAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val workOrderId: String = "",
    val workOrderTitle: String = "",
    val receivableId: String = "",
    val amount: Double = 0.0,
    val dateMillis: Long = System.currentTimeMillis(),
    val paymentMethod: String = PaymentMethod.PIX.name,
    val description: String = "",
    val status: String = PaymentStatus.RECEBIDO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstallmentItem(
    val number: Long = 1L,
    val amount: Double = 0.0,
    val dueDateMillis: Long = System.currentTimeMillis(),
    val paidAmount: Double = 0.0,
    val status: String = ReceivableStatus.PENDENTE.name
) {
    fun toMap(): Map<String, Any> = mapOf(
        "number" to number,
        "amount" to amount.coerceAtLeast(0.0),
        "dueDateMillis" to dueDateMillis.coerceAtLeast(0L),
        "paidAmount" to paidAmount.coerceAtLeast(0.0),
        "status" to status
    )
}

@Keep
@IgnoreExtraProperties
data class ReceivableRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val workOrderId: String = "",
    val workOrderTitle: String = "",
    val description: String = "",
    val contractedAmount: Double = 0.0,
    val downPayment: Double = 0.0,
    val installmentCount: Long = 1L,
    val installmentValue: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueDateMillis: Long = System.currentTimeMillis(),
    val status: String = ReceivableStatus.PENDENTE.name,
    val installments: List<InstallmentItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val workOrderId: String = "",
    val workOrderTitle: String = "",
    val category: String = ExpenseCategory.COMPRA_MATERIAIS.name,
    val description: String = "",
    val supplier: String = "",
    val amount: Double = 0.0,
    val dateMillis: Long = System.currentTimeMillis(),
    val paymentMethod: String = PaymentMethod.PIX.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val workOrderId: String = "",
    val title: String = "",
    val type: String = AppointmentType.VISITA_TECNICA.name,
    val address: String = "",
    val dateTimeMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String = AppointmentStatus.AGENDADO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun serverTime(): Any = FieldValue.serverTimestamp()
