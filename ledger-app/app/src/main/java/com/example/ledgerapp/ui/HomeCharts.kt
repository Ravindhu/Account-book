package com.example.ledgerapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ledgerapp.networth.MonthPoint
import kotlin.math.abs

private const val CHART_PAGES = 3
private val MonthColumnWidth = 60.dp

/** Compact rupee text for chart labels, for example 1.25 L or 3.4 k. */
fun formatCompact(minor: Long): String {
    val rupees = minor / 100.0
    val sign = if (rupees < 0) "-" else ""
    val size = abs(rupees)
    return when {
        size >= 1_00_00_000 -> "%s₹%.2f Cr".format(sign, size / 1_00_00_000)
        size >= 1_00_000 -> "%s₹%.2f L".format(sign, size / 1_00_000)
        size >= 1_000 -> "%s₹%.1f k".format(sign, size / 1_000)
        else -> "%s₹%.0f".format(sign, size)
    }
}

/**
 * Three swipeable pages on the home screen: where income went (pie), income and expenses for
 * twelve months (bars), and the net worth trend with the change in each month.
 */
@Composable
fun HomeChartsCard(
    slices: List<PieSlice>,
    income: Long,
    pieSubtitle: String,
    months: List<MonthPoint>,
) {
    var page by remember { mutableIntStateOf(0) }
    var dragTotal by remember { mutableFloatStateOf(0f) }
    val titles = listOf("Where your income went", "Income and expenses, 12 months", "Net worth, 12 months")

    AppCard {
        Column(
            modifier = Modifier.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragTotal = 0f },
                    onDragEnd = {
                        when {
                            dragTotal < -60f -> page = (page + 1).coerceAtMost(CHART_PAGES - 1)
                            dragTotal > 60f -> page = (page - 1).coerceAtLeast(0)
                        }
                    },
                    onDragCancel = { dragTotal = 0f },
                ) { _, amount -> dragTotal += amount }
            },
        ) {
            Text(titles[page], fontWeight = FontWeight.SemiBold)
            MutedText(
                when (page) {
                    0 -> pieSubtitle
                    1 -> "Last twelve months, ending this month. Swipe for the next chart."
                    else -> "Month-end net worth. Each cell shows the change from the month before."
                },
            )
            Spacer(Modifier.height(8.dp))
            when (page) {
                0 -> {
                    RotatingPie(slices, base = income)
                    if (income <= 0L) MutedText("Add income in this period to see the split.")
                }
                1 -> MonthlyBars(months)
                else -> NetWorthTrend(months)
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { page = (page - 1).coerceAtLeast(0) }, enabled = page > 0) { Text("‹ Back") }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(CHART_PAGES) { i ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape,
                                ),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                }
                TextButton(
                    onClick = { page = (page + 1).coerceAtMost(CHART_PAGES - 1) },
                    enabled = page < CHART_PAGES - 1,
                ) { Text("Next ›") }
            }
        }
    }
}

/** Income and expense bars for each month, with the amounts under each month. */
@Composable
fun MonthlyBars(months: List<MonthPoint>) {
    if (months.isEmpty()) return
    val largest = months.maxOf { maxOf(it.incomeMinor, it.expenseMinor) }.coerceAtLeast(1L)
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        months.forEach { m ->
            Column(modifier = Modifier.width(MonthColumnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.width(44.dp).height(150.dp)) {
                    val incomeHeight = size.height * (m.incomeMinor.toFloat() / largest)
                    val expenseHeight = size.height * (m.expenseMinor.toFloat() / largest)
                    drawRect(
                        color = IncomeGreen,
                        topLeft = Offset(size.width * 0.05f, size.height - incomeHeight),
                        size = Size(size.width * 0.40f, incomeHeight),
                    )
                    drawRect(
                        color = ExpenseRed,
                        topLeft = Offset(size.width * 0.55f, size.height - expenseHeight),
                        size = Size(size.width * 0.40f, expenseHeight),
                    )
                }
                Text(m.label, style = MaterialTheme.typography.labelSmall)
                Text(formatCompact(m.incomeMinor), color = IncomeGreen, fontSize = 9.sp)
                Text(formatCompact(m.expenseMinor), color = ExpenseRed, fontSize = 9.sp)
            }
        }
    }
}

/** Month-end net worth as a curve, with the month and the change under each point. */
@Composable
fun NetWorthTrend(months: List<MonthPoint>) {
    if (months.isEmpty()) return
    val lineColor = MaterialTheme.colorScheme.primary
    val low = months.minOf { it.netWorthMinor }.toFloat()
    val high = months.maxOf { it.netWorthMinor }.toFloat()
    val range = (high - low).takeIf { it > 0f } ?: 1f
    Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        Canvas(modifier = Modifier.width(MonthColumnWidth * months.size).height(140.dp)) {
            val path = Path()
            val stepX = MonthColumnWidth.toPx()
            months.forEachIndexed { i, m ->
                val x = stepX * i + stepX / 2f
                val y = size.height - 12.dp.toPx() - ((m.netWorthMinor - low) / range) * (size.height - 24.dp.toPx())
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx()))
            months.forEachIndexed { i, m ->
                val x = stepX * i + stepX / 2f
                val y = size.height - 12.dp.toPx() - ((m.netWorthMinor - low) / range) * (size.height - 24.dp.toPx())
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(x, y))
            }
        }
        Row {
            months.forEachIndexed { i, m ->
                val change = if (i == 0) null else m.netWorthMinor - months[i - 1].netWorthMinor
                Column(modifier = Modifier.width(MonthColumnWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(m.label, style = MaterialTheme.typography.labelSmall)
                    Text(formatCompact(m.netWorthMinor), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        change?.let { (if (it >= 0) "+" else "") + formatCompact(it) } ?: "–",
                        fontSize = 9.sp,
                        color = when {
                            change == null -> MaterialTheme.colorScheme.onSurfaceVariant
                            change >= 0 -> IncomeGreen
                            else -> ExpenseRed
                        },
                    )
                }
            }
        }
    }
}
