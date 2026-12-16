package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetType
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvestmentHolding
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.calculateBudgetProgress
import com.example.data.model.calculateFinanceSummary
import com.example.data.model.calculateInvestmentSummary
import com.example.ui.AiStreamState
import com.example.ui.components.AiOutputCard
import com.example.ui.components.CashflowRatioBar
import com.example.ui.components.ExpenseCategoryBreakdownChart
import com.example.ui.components.NexoraCard
import com.example.ui.components.formatUsdCents
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme
import java.util.Locale
import kotlin.math.roundToLong

private enum class LedgerFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSES("Expenses"),
    SAVINGS("Savings")
}

@Composable
fun FinanceTrackerScreen(
    transactionsState: UiState<List<FinanceTransaction>>,
    savingsGoalCents: Long,
    helperInsightState: AiStreamState,
    onAddTransaction: (title: String, category: TransactionCategory, txType: TransactionType, amountCents: Long) -> Unit,
    onUpdateTransaction: (txId: String, title: String, category: TransactionCategory, txType: TransactionType, amountCents: Long) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onUpdateSavingsGoal: (Long) -> Unit,
    onAnalyzeBudget: (List<FinanceTransaction>) -> Unit,
    onDismissInsight: () -> Unit,
    budgetsState: UiState<List<FinanceBudget>> = UiState.Success(emptyList()),
    investmentsState: UiState<List<InvestmentHolding>> = UiState.Success(emptyList()),
    onUpsertBudget: (TransactionCategory, Long) -> Unit = { _, _ -> },
    onDeleteBudget: (String) -> Unit = {},
    onAddInvestment: (symbol: String, name: String, assetType: AssetType, quantityText: String, costBasisCents: Long, currentValueCents: Long) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateInvestment: (holdingId: String, symbol: String, name: String, assetType: AssetType, quantityText: String, costBasisCents: Long, currentValueCents: Long) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteInvestment: (String) -> Unit = {}
) {
    val colors = NexoraTheme.colors
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showTxDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingHolding by remember { mutableStateOf<InvestmentHolding?>(null) }
    var showHoldingDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(LedgerFilter.ALL) }

    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val budgets = (budgetsState as? UiState.Success)?.data.orEmpty()
    val holdings = (investmentsState as? UiState.Success)?.data.orEmpty()

    val summary = remember(transactions, savingsGoalCents) {
        calculateFinanceSummary(transactions, savingsGoalCents)
    }
    val budgetProgressList = remember(summary, budgets) {
        calculateBudgetProgress(budgets, summary.expenseByCategory)
    }
    val investmentSummary = remember(holdings) {
        calculateInvestmentSummary(holdings)
    }

    val filteredTransactions = remember(transactions, selectedFilter) {
        when (selectedFilter) {
            LedgerFilter.ALL -> transactions
            LedgerFilter.INCOME -> transactions.filter { it.txType == TransactionType.INCOME.name }
            LedgerFilter.EXPENSES -> transactions.filter { it.txType == TransactionType.EXPENSE.name }
            LedgerFilter.SAVINGS -> transactions.filter { it.txType == TransactionType.SAVINGS.name }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("finance_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            NexoraCard(
                highlightAccent = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PERSONAL CASHFLOW & SAVINGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.electricBlue
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (summary.savingsRatePercent >= 0.0) {
                            colors.emerald.copy(alpha = 0.14f)
                        } else {
                            colors.rose.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = String.format(Locale.US, "SAVINGS RATE %.1f%%", summary.savingsRatePercent),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (summary.savingsRatePercent >= 0.0) colors.emerald else colors.rose,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatUsdCents(summary.netSavingsCents),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (summary.netSavingsCents >= 0L) colors.silver else colors.rose,
                    modifier = Modifier.testTag("finance_net_savings_text")
                )
                Text(
                    text = "Net savings • Liquid cashflow: ${formatUsdCents(summary.availableCashflowCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.silverMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                CashflowRatioBar(incomeCents = summary.incomeCents, expenseCents = summary.expenseCents)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("INCOME", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                        Text(
                            text = formatUsdCents(summary.incomeCents, showPlusSign = true),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.emerald,
                            modifier = Modifier.testTag("finance_income_text")
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("SAVED", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                        Text(
                            text = formatUsdCents(summary.dedicatedSavingsCents),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.electricBlue,
                            modifier = Modifier.testTag("finance_dedicated_savings_text")
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("EXPENSES", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                        Text(
                            text = formatUsdCents(-summary.expenseCents),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.rose,
                            modifier = Modifier.testTag("finance_expenses_text")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            editingTx = null
                            showTxDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.electricBlue,
                            contentColor = colors.onAccent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_transaction_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Entry")
                    }
                    OutlinedButton(
                        onClick = { onAnalyzeBudget(transactions) },
                        border = BorderStroke(1.dp, colors.electricBlue.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("analyze_budget_button")
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Insight", color = colors.electricBlue)
                    }
                }
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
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
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = colors.violet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "MONTHLY SAVINGS TARGET",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.silver
                        )
                    }
                    TextButton(
                        onClick = { showGoalDialog = true },
                        modifier = Modifier.testTag("set_savings_goal_button")
                    ) {
                        Text(
                            text = if (summary.savingsGoalCents > 0L) "Edit Goal" else "Set Goal",
                            color = colors.electricBlue
                        )
                    }
                }
                if (summary.savingsGoalCents > 0L) {
                    val effectiveSaved = maxOf(
                        summary.dedicatedSavingsCents,
                        summary.netSavingsCents.coerceAtLeast(0L)
                    )
                    val pct = (summary.goalProgress * 100f).toInt()
                    Text(
                        text = "${formatUsdCents(effectiveSaved)} of ${formatUsdCents(summary.savingsGoalCents)} ($pct%)",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.silver
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { summary.goalProgress },
                        color = if (summary.goalProgress >= 1f) colors.emerald else colors.electricBlue,
                        trackColor = colors.abyss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                } else {
                    Text(
                        text = "Set a monthly savings goal to track surplus progress automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.silverMuted
                    )
                }
            }
        }

        // Category Expense Chart & Monthly Report
        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .testTag("finance_category_chart_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.PieChart, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "EXPENSE ANALYTICS & MONTHLY REPORT",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.electricBlue
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ExpenseCategoryBreakdownChart(expenseByCategory = summary.expenseByCategory)
                if (transactions.isNotEmpty()) {
                    val topCategory = summary.expenseByCategory.maxByOrNull { it.value }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.abyss,
                        border = BorderStroke(1.dp, colors.slateBorder)
                    ) {
                        Text(
                            text = if (topCategory != null) {
                                "Monthly Report: ${transactions.size} ledger entries • Top spend in ${topCategory.key.label} (${formatUsdCents(topCategory.value)})."
                            } else {
                                "Monthly Report: ${transactions.size} entries logged with zero recorded expenses."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.silverMuted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        )
                    }
                }
            }
        }

        // Monthly Category Budgets
        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .testTag("finance_budgets_card")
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
                        Icon(Icons.Outlined.TrackChanges, contentDescription = null, tint = colors.emerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = "MONTHLY CATEGORY BUDGETS",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.silver
                        )
                    }
                    TextButton(
                        onClick = { showBudgetDialog = true },
                        modifier = Modifier.testTag("add_budget_button")
                    ) {
                        Text("Set Budget", color = colors.electricBlue)
                    }
                }
                if (budgetProgressList.isEmpty()) {
                    Text(
                        text = "Define spending caps per category (e.g. Software, Dining, Workspace) to monitor monthly adherence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.silverMuted
                    )
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        budgetProgressList.forEach { bp ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bp.category.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.silver
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${formatUsdCents(bp.spentCents)} / ${formatUsdCents(bp.limitCents)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (bp.isOverBudget) colors.rose else colors.silverMuted
                                        )
                                        IconButton(onClick = { onDeleteBudget(bp.budgetId) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove budget", tint = colors.rose, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { bp.progress },
                                    color = if (bp.isOverBudget) colors.rose else colors.emerald,
                                    trackColor = colors.abyss,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Manual Investment Portfolio Tracker
        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .testTag("finance_investments_card")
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
                        Icon(Icons.Outlined.ShowChart, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = "INVESTMENT PORTFOLIO (MANUAL)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.electricBlue
                        )
                    }
                    TextButton(
                        onClick = {
                            editingHolding = null
                            showHoldingDialog = true
                        },
                        modifier = Modifier.testTag("add_investment_button")
                    ) {
                        Text("Add Holding", color = colors.electricBlue)
                    }
                }
                Text(
                    text = "Manual portfolio ledger — update current values manually (live market feeds not connected).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.silverMuted
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("TOTAL VALUE", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                        Text(
                            text = formatUsdCents(investmentSummary.totalCurrentValueCents),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.silver
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("UNREALIZED P&L", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                        val gainColor = if (investmentSummary.unrealizedGainCents >= 0L) colors.emerald else colors.rose
                        Text(
                            text = "${formatUsdCents(investmentSummary.unrealizedGainCents, showPlusSign = true)} (${String.format(Locale.US, "%.1f%%", investmentSummary.returnPercent)})",
                            style = MaterialTheme.typography.titleMedium,
                            color = gainColor
                        )
                    }
                }

                if (holdings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        holdings.forEach { holding ->
                            val gain = holding.currentValueCents - holding.costBasisCents
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.abyss,
                                border = BorderStroke(1.dp, colors.slateBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${holding.symbol} • ${holding.name}", style = MaterialTheme.typography.titleSmall, color = colors.silver)
                                        Text("${holding.assetType} • Qty ${holding.quantityText}", style = MaterialTheme.typography.bodySmall, color = colors.silverMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(formatUsdCents(holding.currentValueCents), style = MaterialTheme.typography.titleSmall, color = colors.silver)
                                            Text(
                                                text = formatUsdCents(gain, showPlusSign = true),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (gain >= 0L) colors.emerald else colors.rose
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingHolding = holding
                                            showHoldingDialog = true
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit holding", tint = colors.silverMuted, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onDeleteInvestment(holding.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete holding", tint = colors.rose, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Ledger Filter Chips
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LedgerFilter.entries) { filter ->
                    val active = selectedFilter == filter
                    val count = when (filter) {
                        LedgerFilter.ALL -> transactions.size
                        LedgerFilter.INCOME -> transactions.count { it.txType == TransactionType.INCOME.name }
                        LedgerFilter.EXPENSES -> transactions.count { it.txType == TransactionType.EXPENSE.name }
                        LedgerFilter.SAVINGS -> transactions.count { it.txType == TransactionType.SAVINGS.name }
                    }
                    FilterChip(
                        selected = active,
                        onClick = { selectedFilter = filter },
                        label = { Text("${filter.label} ($count)") },
                        colors = nexoraFilterChipColors(),
                        border = nexoraFilterChipBorder(active),
                        modifier = Modifier.testTag("finance_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (helperInsightState !is AiStreamState.Idle) {
            item {
                AiOutputCard(
                    state = helperInsightState,
                    headerTitle = "AI Cashflow Insight",
                    modifier = Modifier.widthIn(max = 860.dp),
                    trailingAction = {
                        TextButton(onClick = onDismissInsight) {
                            Text("Dismiss", color = colors.electricBlue)
                        }
                    }
                )
            }
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(color = colors.electricBlue) }
            }
            is UiState.Error -> {
                item {
                    NexoraCard(modifier = Modifier.widthIn(max = 860.dp)) {
                        Text(transactionsState.message, color = colors.rose)
                    }
                }
            }
            is UiState.Success -> {
                if (filteredTransactions.isEmpty()) {
                    item {
                        NexoraCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = colors.electricBlue,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (transactions.isEmpty()) "Ledger is empty" else "No matching entries",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.silver
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Log personal income, expenses, or savings transfers to track net cashflow and unlock Gemini spending insights.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.silverMuted
                            )
                        }
                    }
                } else {
                    items(filteredTransactions, key = { it.id.ifBlank { it.hashCode().toString() } }) { tx ->
                        val type = TransactionType.fromRaw(tx.txType)
                        val amountColor = when (type) {
                            TransactionType.INCOME -> colors.emerald
                            TransactionType.SAVINGS -> colors.electricBlue
                            TransactionType.EXPENSE -> colors.rose
                        }
                        val signedCents = when (type) {
                            TransactionType.INCOME -> tx.amountCents
                            TransactionType.SAVINGS -> tx.amountCents
                            TransactionType.EXPENSE -> -tx.amountCents
                        }
                        NexoraCard(
                            onClick = {
                                editingTx = tx
                                showTxDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 860.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.silver
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = colors.blueContainer
                                        ) {
                                            Text(
                                                text = tx.category.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.electricBlue,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = amountColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = type.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = amountColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatUsdCents(
                                            cents = signedCents,
                                            showPlusSign = type != TransactionType.SAVINGS
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = amountColor
                                    )
                                    IconButton(onClick = {
                                        editingTx = tx
                                        showTxDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit entry",
                                            tint = colors.silverMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete entry",
                                            tint = colors.rose,
                                            modifier = Modifier.size(20.dp)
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

    if (showTxDialog) {
        TransactionEditorDialog(
            initialTx = editingTx,
            onDismiss = { showTxDialog = false },
            onSave = { title, category, txType, cents ->
                val existing = editingTx
                if (existing == null) {
                    onAddTransaction(title, category, txType, cents)
                } else {
                    onUpdateTransaction(existing.id, title, category, txType, cents)
                }
                showTxDialog = false
            }
        )
    }

    if (showGoalDialog) {
        SavingsGoalDialog(
            currentGoalCents = savingsGoalCents,
            onDismiss = { showGoalDialog = false },
            onSave = { cents ->
                onUpdateSavingsGoal(cents)
                showGoalDialog = false
            }
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            onDismiss = { showBudgetDialog = false },
            onSave = { category, limitCents ->
                onUpsertBudget(category, limitCents)
                showBudgetDialog = false
            }
        )
    }

    if (showHoldingDialog) {
        InvestmentEditorDialog(
            initial = editingHolding,
            onDismiss = { showHoldingDialog = false },
            onSave = { symbol, name, type, qty, cost, value ->
                val existing = editingHolding
                if (existing == null) {
                    onAddInvestment(symbol, name, type, qty, cost, value)
                } else {
                    onUpdateInvestment(existing.id, symbol, name, type, qty, cost, value)
                }
                showHoldingDialog = false
            }
        )
    }
}

@Composable
private fun BudgetEditorDialog(
    onDismiss: () -> Unit,
    onSave: (TransactionCategory, Long) -> Unit
) {
    val colors = NexoraTheme.colors
    val expenseCategories = remember {
        TransactionCategory.entries.filter { it != TransactionCategory.Income && it != TransactionCategory.Savings }
    }
    var category by remember { mutableStateOf(expenseCategories.first()) }
    var limitText by remember { mutableStateOf("") }
    val parsedCents = remember(limitText) {
        val v = limitText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
        if (v > 0.0) (v * 100.0).roundToLong() else 0L
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text("Set Category Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(expenseCategories) { cat ->
                        val active = category == cat
                        FilterChip(
                            selected = active,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { raw -> limitText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("Monthly Cap (USD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, parsedCents) },
                enabled = parsedCents in 1L..1_000_000_000L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save Budget")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.silverMuted)
            }
        }
    )
}

@Composable
private fun InvestmentEditorDialog(
    initial: InvestmentHolding?,
    onDismiss: () -> Unit,
    onSave: (String, String, AssetType, String, Long, Long) -> Unit
) {
    val colors = NexoraTheme.colors
    var symbol by remember(initial) { mutableStateOf(initial?.symbol ?: "") }
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var assetType by remember(initial) { mutableStateOf(AssetType.fromRaw(initial?.assetType)) }
    var quantityText by remember(initial) { mutableStateOf(initial?.quantityText ?: "1") }
    var costText by remember(initial) {
        mutableStateOf(if (initial != null && initial.costBasisCents > 0L) String.format(Locale.US, "%.2f", initial.costBasisCents / 100.0) else "")
    }
    var valueText by remember(initial) {
        mutableStateOf(if (initial != null && initial.currentValueCents > 0L) String.format(Locale.US, "%.2f", initial.currentValueCents / 100.0) else "")
    }

    val costCents = remember(costText) { ((costText.replace(',', '.').toDoubleOrNull() ?: -1.0) * 100.0).roundToLong() }
    val valueCents = remember(valueText) { ((valueText.replace(',', '.').toDoubleOrNull() ?: -1.0) * 100.0).roundToLong() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text(if (initial == null) "Add Portfolio Holding" else "Edit Holding") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AssetType.entries) { t ->
                        val active = assetType == t
                        FilterChip(
                            selected = active,
                            onClick = { assetType = t },
                            label = { Text(t.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { symbol = it.uppercase().take(12) },
                    label = { Text("Ticker / Symbol") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Asset Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Quantity") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { raw -> costText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text("Cost Basis ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.electricBlue,
                            unfocusedBorderColor = colors.slateBorder,
                            focusedTextColor = colors.silver,
                            unfocusedTextColor = colors.silver
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { raw -> valueText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text("Current Value ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.electricBlue,
                            unfocusedBorderColor = colors.slateBorder,
                            focusedTextColor = colors.silver,
                            unfocusedTextColor = colors.silver
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(symbol, name, assetType, quantityText, costCents, valueCents) },
                enabled = symbol.isNotBlank() && costCents >= 0L && valueCents >= 0L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.silverMuted)
            }
        }
    )
}

@Composable
private fun TransactionEditorDialog(
    initialTx: FinanceTransaction?,
    onDismiss: () -> Unit,
    onSave: (title: String, category: TransactionCategory, txType: TransactionType, amountCents: Long) -> Unit
) {
    val colors = NexoraTheme.colors
    var title by remember(initialTx) { mutableStateOf(initialTx?.title ?: "") }
    var amountText by remember(initialTx) {
        mutableStateOf(
            if (initialTx != null && initialTx.amountCents > 0L) {
                String.format(Locale.US, "%.2f", initialTx.amountCents / 100.0)
            } else {
                ""
            }
        )
    }
    var txType by remember(initialTx) {
        mutableStateOf(TransactionType.fromRaw(initialTx?.txType))
    }
    var category by remember(initialTx) {
        mutableStateOf(
            if (initialTx != null) TransactionCategory.fromRaw(initialTx.category) else TransactionCategory.Software
        )
    }

    val parsedCents = remember(amountText) {
        val value = amountText.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
        if (value > 0.0) (value * 100.0).roundToLong() else 0L
    }
    val amountInvalid = amountText.isNotBlank() && (parsedCents <= 0L || parsedCents > 1_000_000_000L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text(if (initialTx == null) "Log Ledger Entry" else "Edit Ledger Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TransactionType.entries) { t ->
                        val active = txType == t
                        FilterChip(
                            selected = active,
                            onClick = {
                                txType = t
                                if (t == TransactionType.INCOME) category = TransactionCategory.Income
                                if (t == TransactionType.SAVINGS) category = TransactionCategory.Savings
                            },
                            label = { Text(t.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Description") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val sanitized = raw.filter { it.isDigit() || it == '.' || it == ',' }
                        amountText = sanitized
                    },
                    label = { Text("Amount (USD)") },
                    isError = amountInvalid,
                    supportingText = if (amountInvalid) {
                        { Text("Enter a positive amount up to $10,000,000", color = colors.rose) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TransactionCategory.entries) { c ->
                        val active = category == c
                        FilterChip(
                            selected = active,
                            onClick = { category = c },
                            label = { Text(c.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, category, txType, parsedCents) },
                enabled = title.isNotBlank() && parsedCents in 1L..1_000_000_000L,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.silverMuted)
            }
        }
    )
}

@Composable
private fun SavingsGoalDialog(
    currentGoalCents: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val colors = NexoraTheme.colors
    var amountText by remember(currentGoalCents) {
        mutableStateOf(
            if (currentGoalCents > 0L) String.format(Locale.US, "%.2f", currentGoalCents / 100.0) else ""
        )
    }
    val parsedCents = remember(amountText) {
        if (amountText.isBlank()) {
            0L
        } else {
            val value = amountText.trim().replace(',', '.').toDoubleOrNull() ?: -1.0
            if (value >= 0.0) (value * 100.0).roundToLong() else -1L
        }
    }
    val isValid = parsedCents in 0L..1_000_000_000L

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.graphite,
        titleContentColor = colors.silver,
        textContentColor = colors.silver,
        title = { Text("Monthly Savings Target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Set your target savings amount in USD (or leave 0 to clear).",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.silverMuted
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                    },
                    label = { Text("Target (USD)") },
                    isError = !isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsedCents.coerceAtLeast(0L)) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                )
            ) {
                Text("Save Target")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.silverMuted)
            }
        }
    )
}
