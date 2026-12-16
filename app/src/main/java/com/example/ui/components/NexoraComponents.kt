package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TransactionCategory
import com.example.ui.AiStreamState
import com.example.ui.theme.NexoraTheme
import java.util.Locale
import kotlin.math.abs

@Composable
fun NexoraCard(
    modifier: Modifier = Modifier,
    highlightAccent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = NexoraTheme.colors
    val borderColor = if (highlightAccent) {
        colors.electricBlue.copy(alpha = 0.45f)
    } else {
        colors.slateBorder
    }
    val containerColor = if (highlightAccent) colors.graphiteElevated else colors.graphite

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = if (colors.isDark) 4.dp else 1.dp,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = if (colors.isDark) 2.dp else 1.dp,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                content = content
            )
        }
    }
}

@Composable
fun NexoraMetricTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color = NexoraTheme.colors.electricBlue,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = NexoraTheme.colors
    NexoraCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = colors.silverMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.silver,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.silverMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ComingSoonModuleCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val colors = NexoraTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.abyss,
        border = BorderStroke(1.dp, colors.slateBorder.copy(alpha = 0.7f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.amber.copy(alpha = 0.12f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = colors.amber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.silver,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = CircleShape,
                        color = colors.amber.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.amber.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "COMING SOON",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.amber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.silverMuted
                )
            }
        }
    }
}

@Composable
fun AiOutputCard(
    state: AiStreamState,
    headerTitle: String = "Gemini Intelligence",
    modifier: Modifier = Modifier,
    trailingAction: (@Composable (String) -> Unit)? = null
) {
    if (state is AiStreamState.Idle) return
    val colors = NexoraTheme.colors

    NexoraCard(
        highlightAccent = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = colors.electricBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.electricBlue
                )
            }
            if (state is AiStreamState.Loading || state is AiStreamState.Streaming) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = colors.electricBlue,
                    strokeWidth = 2.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (state) {
            is AiStreamState.Loading -> {
                Text(
                    text = "Synthesizing response via Gemini...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.silverMuted
                )
            }
            is AiStreamState.Streaming -> {
                NexoraMarkdownText(markdown = state.text)
            }
            is AiStreamState.Success -> {
                NexoraMarkdownText(markdown = state.text)
                if (trailingAction != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    trailingAction(state.text)
                }
            }
            is AiStreamState.Error -> {
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.rose
                )
            }
            AiStreamState.Idle -> Unit
        }
    }
}

@Composable
fun UsageTelemetryBarChart(
    bars: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val colors = NexoraTheme.colors
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val count = bars.size.coerceAtLeast(1)
            val gap = 14.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(12.dp.toPx())
            val maxBarHeight = size.height - 8.dp.toPx()

            bars.forEachIndexed { idx, (_, value) ->
                val x = idx * (barWidth + gap)
                drawRoundRect(
                    color = colors.abyss,
                    topLeft = Offset(x, 4.dp.toPx()),
                    size = Size(barWidth, maxBarHeight),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                val h = if (value == 0) 6.dp.toPx() else maxBarHeight * ratio
                val top = size.height - 4.dp.toPx() - h
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(colors.electricBlue, colors.cobalt)
                    ),
                    topLeft = Offset(x, top),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bars.forEach { (label, count) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.silver
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.silverMuted
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseCategoryBreakdownChart(
    expenseByCategory: Map<TransactionCategory, Long>,
    modifier: Modifier = Modifier
) {
    val colors = NexoraTheme.colors
    val entries = expenseByCategory.entries
        .filter { it.value > 0L }
        .sortedByDescending { it.value }
    val total = entries.sumOf { it.value }.coerceAtLeast(1L)
    val palette = listOf(
        colors.electricBlue,
        colors.violet,
        colors.amber,
        colors.emerald,
        colors.rose
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (entries.isEmpty()) {
            Text(
                text = "Log expenses to visualize your category breakdown.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.silverMuted
            )
        } else {
            // Stacked proportional Canvas bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                var offsetX = 0f
                entries.forEachIndexed { idx, entry ->
                    val fraction = entry.value.toFloat() / total.toFloat()
                    val segWidth = (size.width * fraction).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = palette[idx % palette.size],
                        topLeft = Offset(offsetX, 0f),
                        size = Size(segWidth.coerceAtMost(size.width - offsetX), size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    offsetX += segWidth
                }
            }
            entries.forEachIndexed { idx, (cat, amountCents) ->
                val pct = (amountCents * 100.0 / total.toDouble())
                val barColor = palette[idx % palette.size]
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
                                .background(barColor, CircleShape)
                        )
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.silver
                        )
                    }
                    Text(
                        text = "${formatUsdCents(amountCents)} (${String.format(Locale.US, "%.0f%%", pct)})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.silverMuted
                    )
                }
            }
        }
    }
}

@Composable
fun CashflowRatioBar(
    incomeCents: Long,
    expenseCents: Long,
    modifier: Modifier = Modifier
) {
    val colors = NexoraTheme.colors
    val total = (incomeCents + expenseCents).coerceAtLeast(1L)
    val incomeRatio = incomeCents.toFloat() / total.toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .background(colors.abyss, RoundedCornerShape(99.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
            if (incomeCents > 0L) {
                drawRoundRect(
                    color = colors.emerald,
                    topLeft = Offset.Zero,
                    size = Size(size.width * incomeRatio, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
            if (expenseCents > 0L) {
                val startX = size.width * incomeRatio
                drawRoundRect(
                    color = colors.rose,
                    topLeft = Offset(startX, 0f),
                    size = Size(size.width - startX, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
    }
}

fun formatUsdCents(cents: Long, showPlusSign: Boolean = false): String {
    val dollars = abs(cents) / 100.0
    val formatted = String.format(Locale.US, "$%.2f", dollars)
    return when {
        cents < 0L -> "-$formatted"
        showPlusSign && cents > 0L -> "+$formatted"
        else -> formatted
    }
}

@Composable
fun nexoraFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = NexoraTheme.colors.blueContainer,
    selectedLabelColor = NexoraTheme.colors.electricBlue,
    containerColor = NexoraTheme.colors.graphite,
    labelColor = NexoraTheme.colors.silverMuted
)

@Composable
fun nexoraFilterChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = NexoraTheme.colors.slateBorder,
    selectedBorderColor = NexoraTheme.colors.electricBlue.copy(alpha = 0.55f)
)
