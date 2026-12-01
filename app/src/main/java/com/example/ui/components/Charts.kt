package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import com.example.viewmodel.MonthlyChartPoint
import com.example.util.formatCurrency

@Composable
fun MonthlyFinancialChartCard(
    points: List<MonthlyChartPoint>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Faturamento, Despesas e Lucro Mensal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendDot(color = ReformaOrange, label = "Faturamento")
                ChartLegendDot(color = CoralDanger, label = "Despesas")
                ChartLegendDot(color = EmeraldSuccess, label = "Lucro")
            }

            if (points.isEmpty() || points.all { it.revenue == 0.0 && it.expenses == 0.0 }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Registre recebimentos e despesas para visualizar a evolução mensal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val maxVal = points.maxOf { maxOf(it.revenue, it.expenses, kotlin.math.abs(it.profit), 1.0) }
                val gridColor = MaterialTheme.colorScheme.outline

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    val count = points.size
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.26f).coerceAtMost(26f)
                    val bottomY = size.height - 10f
                    val chartHeight = size.height - 24f

                    // Grid lines
                    for (i in 0..3) {
                        val y = 10f + (chartHeight / 3f) * i
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.5f
                        )
                    }

                    val profitPoints = mutableListOf<Offset>()
                    points.forEachIndexed { idx, pt ->
                        val centerX = slotWidth * idx + slotWidth / 2f
                        val revH = ((pt.revenue / maxVal) * chartHeight).toFloat().coerceAtLeast(3f)
                        val expH = ((pt.expenses / maxVal) * chartHeight).toFloat().coerceAtLeast(3f)

                        // Revenue bar
                        drawRoundRect(
                            color = ReformaOrange,
                            topLeft = Offset(centerX - barWidth - 3f, bottomY - revH),
                            size = Size(barWidth, revH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        // Expense bar
                        drawRoundRect(
                            color = CoralDanger,
                            topLeft = Offset(centerX + 3f, bottomY - expH),
                            size = Size(barWidth, expH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )

                        val profitY = bottomY - ((pt.profit.coerceAtLeast(0.0) / maxVal) * chartHeight).toFloat()
                        profitPoints.add(Offset(centerX, profitY))
                    }

                    // Profit trend line
                    if (profitPoints.size > 1) {
                        val linePath = Path().apply {
                            moveTo(profitPoints.first().x, profitPoints.first().y)
                            profitPoints.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = EmeraldSuccess,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )
                    }
                    profitPoints.forEach { pt ->
                        drawCircle(color = EmeraldSuccess, radius = 7f, center = pt)
                        drawCircle(color = Color.White, radius = 3.5f, center = pt)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { pt ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatCurrency(pt.profit),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pt.profit >= 0) EmeraldSuccess else CoralDanger
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuotesOutcomeChartCard(
    approved: Int,
    rejected: Int,
    awaiting: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Orçamentos Aprovados vs Recusados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val total = approved + rejected + awaiting
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(116.dp)
                ) {
                    val emptyTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 20f
                        if (total == 0) {
                            drawArc(
                                color = emptyTrackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke)
                            )
                        } else {
                            var startAngle = -90f
                            val segments = listOf(
                                approved to EmeraldSuccess,
                                rejected to CoralDanger,
                                awaiting to ReformaOrange
                            )
                            segments.forEach { (count, col) ->
                                if (count > 0) {
                                    val sweep = (count.toFloat() / total) * 360f
                                    drawArc(
                                        color = col,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val approvalPct = if (approved + rejected > 0) {
                            ((approved * 100f) / (approved + rejected)).toInt()
                        } else 0
                        Text(
                            text = "$approvalPct%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Aprovação",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OutcomeStatRow("Aprovados", approved, EmeraldSuccess)
                    OutcomeStatRow("Recusados", rejected, CoralDanger)
                    OutcomeStatRow("Aguardando", awaiting, ReformaOrange)
                }
            }
        }
    }
}

@Composable
fun ServicesEvolutionChartCard(
    points: List<MonthlyChartPoint>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Evolução dos Serviços Realizados",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val maxCount = points.maxOfOrNull { it.completedServices }?.coerceAtLeast(1) ?: 1
            if (points.isEmpty() || points.all { it.completedServices == 0 }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Conclua obras para acompanhar a evolução mensal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val slotW = size.width / points.size
                    val coords = points.mapIndexed { idx, pt ->
                        val x = slotW * idx + slotW / 2f
                        val y = size.height - 16f - ((pt.completedServices.toFloat() / maxCount) * (size.height - 30f))
                        Offset(x, y)
                    }
                    if (coords.size > 1) {
                        val areaPath = Path().apply {
                            moveTo(coords.first().x, size.height - 10f)
                            coords.forEach { lineTo(it.x, it.y) }
                            lineTo(coords.last().x, size.height - 10f)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                listOf(BlueprintBlue.copy(alpha = 0.28f), BlueprintBlue.copy(alpha = 0.02f))
                            )
                        )
                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            coords.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = linePath,
                            color = BlueprintBlue,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )
                    }
                    coords.forEach { c ->
                        drawCircle(color = BlueprintBlue, radius = 7f, center = c)
                        drawCircle(color = Color.White, radius = 3.5f, center = c)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    points.forEach { pt ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${pt.completedServices}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BlueprintBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OutcomeStatRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(color, CircleShape)
            )
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
