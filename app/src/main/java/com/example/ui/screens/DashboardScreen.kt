package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppointmentType
import com.example.model.WorkOrderStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.formatCurrency
import com.example.util.formatDateTime
import com.example.viewmodel.ReformaWorkspaceData

data class QuickShortcutItem(
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun DashboardScreen(
    data: ReformaWorkspaceData,
    onQuickNewClient: () -> Unit,
    onQuickNewQuote: () -> Unit,
    onQuickNewService: () -> Unit,
    onQuickRegisterPayment: () -> Unit,
    onQuickRegisterExpense: () -> Unit,
    onQuickScheduleVisit: () -> Unit,
    onNavigateQuotes: () -> Unit,
    onNavigateWorks: () -> Unit,
    onNavigateFinance: () -> Unit,
    onNavigateAgenda: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dash = data.dashboard

    val shortcuts = listOf(
        QuickShortcutItem("Novo cliente", Icons.Default.PersonAdd, "shortcut_new_client", onQuickNewClient),
        QuickShortcutItem("Novo orçamento", Icons.AutoMirrored.Filled.ReceiptLong, "shortcut_new_quote", onQuickNewQuote),
        QuickShortcutItem("Novo serviço", Icons.Default.Handyman, "shortcut_new_service", onQuickNewService),
        QuickShortcutItem("Registrar pagamento", Icons.Default.Payments, "shortcut_new_payment", onQuickRegisterPayment),
        QuickShortcutItem("Registrar despesa", Icons.Default.MoneyOff, "shortcut_new_expense", onQuickRegisterExpense),
        QuickShortcutItem("Agendar visita", Icons.Default.Event, "shortcut_schedule_visit", onQuickScheduleVisit)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Executive Hero Header
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = Graphite900,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(Graphite900, Graphite800)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = data.companyProfile.companyName.ifBlank { "Reforma Pro" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Resumo operacional e financeiro",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("dashboard_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Configurações da empresa",
                                    tint = Color.White
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Faturamento do mês",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1)
                                )
                                Text(
                                    text = formatCurrency(dash.monthlyRevenue),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ReformaOrange
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Lucro estimado (mês)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1)
                                )
                                Text(
                                    text = formatCurrency(dash.estimatedProfit),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dash.estimatedProfit >= 0) EmeraldSuccess else CoralDanger
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Shortcuts Row
        item {
            SectionHeader(title = "Acesso rápido")
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(shortcuts) { item ->
                    Surface(
                        onClick = item.onClick,
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .width(124.dp)
                            .heightIn(min = 90.dp)
                            .testTag(item.tag)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Financial KPIs Grid (2x2)
        item {
            SectionHeader(
                title = "Indicadores financeiros",
                actionLabel = "Ver financeiro",
                onActionClick = onNavigateFinance
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Valores recebidos",
                        value = formatCurrency(dash.receivedValues),
                        subtitle = "Total acumulado",
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = EmeraldSuccess,
                        onClick = onNavigateFinance,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Pendente de receb.",
                        value = formatCurrency(dash.pendingReceivables),
                        subtitle = "Contas a receber",
                        icon = Icons.Default.Schedule,
                        accentColor = ReformaOrange,
                        onClick = onNavigateFinance,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Despesas do mês",
                        value = formatCurrency(dash.monthlyExpenses),
                        subtitle = "Custos operacionais",
                        icon = Icons.Default.TrendingDown,
                        accentColor = CoralDanger,
                        onClick = onNavigateFinance,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Lucro estimado",
                        value = formatCurrency(dash.estimatedProfit),
                        subtitle = "Receita - Despesas",
                        icon = Icons.Default.TrendingUp,
                        accentColor = if (dash.estimatedProfit >= 0) EmeraldSuccess else CoralDanger,
                        onClick = onNavigateFinance,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quotes & Works Summary Grid
        item {
            SectionHeader(title = "Orçamentos e Obras")
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Orç. enviados",
                        value = dash.quotesSent.toString(),
                        subtitle = "${dash.quotesAwaitingApproval} aguardando aprov.",
                        icon = Icons.Default.Description,
                        accentColor = BlueprintBlue,
                        onClick = onNavigateQuotes,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Orç. aprovados",
                        value = dash.quotesApproved.toString(),
                        subtitle = "Prontos para obra",
                        icon = Icons.Default.ThumbUp,
                        accentColor = EmeraldSuccess,
                        onClick = onNavigateQuotes,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiMetricCard(
                        title = "Obras em andamento",
                        value = dash.activeWorks.toString(),
                        subtitle = "Em execução/agendadas",
                        icon = Icons.Default.Construction,
                        accentColor = ReformaOrange,
                        onClick = onNavigateWorks,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Serviços concluídos",
                        value = dash.completedWorks.toString(),
                        subtitle = "Obras finalizadas",
                        icon = Icons.Default.TaskAlt,
                        accentColor = EmeraldSuccess,
                        onClick = onNavigateWorks,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Charts: Revenue, Expenses, Profit + Quotes Outcome + Services Evolution
        item {
            MonthlyFinancialChartCard(points = dash.monthlySeries)
        }
        item {
            QuotesOutcomeChartCard(
                approved = dash.quotesApproved,
                rejected = dash.quotesRejected,
                awaiting = dash.quotesAwaitingApproval
            )
        }
        item {
            ServicesEvolutionChartCard(points = dash.monthlySeries)
        }

        // Upcoming Scheduled Services & Visits
        item {
            SectionHeader(
                title = "Próximos serviços agendados",
                actionLabel = "Ver agenda",
                onActionClick = onNavigateAgenda
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (dash.upcomingAppointments.isEmpty() && dash.upcomingWorks.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.EventAvailable,
                    title = "Nenhum serviço agendado",
                    subtitle = "Agende visitas técnicas ou inicie uma obra para acompanhar aqui.",
                    actionLabel = "Agendar visita",
                    onAction = onQuickScheduleVisit
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dash.upcomingAppointments.forEach { apt ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onNavigateAgenda),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = ReformaOrange.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Event, contentDescription = null, tint = ReformaOrange)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = apt.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${AppointmentType.fromName(apt.type).label} • ${apt.clientName.ifBlank { "Sem cliente" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDateTime(apt.dateTimeMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ReformaOrange
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    dash.upcomingWorks.take(3).forEach { wo ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onNavigateWorks),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = BlueprintBlue.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Construction, contentDescription = null, tint = BlueprintBlue)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${wo.orderNumber} • ${wo.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = wo.clientName.ifBlank { wo.address.ifBlank { "Obra sem cliente" } },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                StatusBadge(
                                    label = WorkOrderStatus.fromName(wo.status).label,
                                    color = workStatusColor(wo.status)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
