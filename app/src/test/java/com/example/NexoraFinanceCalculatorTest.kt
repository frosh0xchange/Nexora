package com.example

import com.example.data.model.AiMode
import com.example.data.model.AiTone
import com.example.data.model.AssetType
import com.example.data.model.DocumentSourceType
import com.example.data.model.DocumentWorkspace
import com.example.data.model.FinanceBudget
import com.example.data.model.FinanceTransaction
import com.example.data.model.InvestmentHolding
import com.example.data.model.PlanTier
import com.example.data.model.TaskCategory
import com.example.data.model.TaskItemType
import com.example.data.model.TaskPriority
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.calculateBudgetProgress
import com.example.data.model.calculateFinanceSummary
import com.example.data.model.calculateInvestmentSummary
import com.example.ui.components.formatUsdCents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NexoraFinanceCalculatorTest {

    @Test
    fun `calculateFinanceSummary computes income expenses savings rate and goal progress`() {
        val txs = listOf(
            FinanceTransaction(
                id = "t1",
                title = "Consulting Retainer",
                category = TransactionCategory.Income.name,
                txType = TransactionType.INCOME.name,
                amountCents = 500_000L // $5,000.00
            ),
            FinanceTransaction(
                id = "t2",
                title = "Cloud Hosting",
                category = TransactionCategory.Software.name,
                txType = TransactionType.EXPENSE.name,
                amountCents = 150_000L // $1,500.00
            ),
            FinanceTransaction(
                id = "t3",
                title = "Team Lunch",
                category = TransactionCategory.Food.name,
                txType = TransactionType.EXPENSE.name,
                amountCents = 50_000L // $500.00
            ),
            FinanceTransaction(
                id = "t4",
                title = "Treasury Reserve",
                category = TransactionCategory.Savings.name,
                txType = TransactionType.SAVINGS.name,
                amountCents = 100_000L // $1,000.00
            )
        )

        val summary = calculateFinanceSummary(txs, savingsGoalCents = 400_000L)

        assertEquals(500_000L, summary.incomeCents)
        assertEquals(200_000L, summary.expenseCents)
        assertEquals(100_000L, summary.dedicatedSavingsCents)
        assertEquals(300_000L, summary.netSavingsCents)
        assertEquals(200_000L, summary.availableCashflowCents)
        assertEquals(60.0, summary.savingsRatePercent, 0.01)
        assertEquals(0.75f, summary.goalProgress, 0.001f)
        assertEquals(150_000L, summary.expenseByCategory[TransactionCategory.Software])
        assertEquals(50_000L, summary.expenseByCategory[TransactionCategory.Food])
    }

    @Test
    fun `calculateFinanceSummary handles deficit and zero income safely`() {
        val deficitOnly = listOf(
            FinanceTransaction(
                id = "d1",
                title = "Hardware",
                category = TransactionCategory.Workspace.name,
                txType = TransactionType.EXPENSE.name,
                amountCents = 120_000L
            )
        )
        val noIncomeSummary = calculateFinanceSummary(deficitOnly, savingsGoalCents = 100_000L)
        assertEquals(-120_000L, noIncomeSummary.netSavingsCents)
        assertEquals(0.0, noIncomeSummary.savingsRatePercent, 0.01)
        assertEquals(0f, noIncomeSummary.goalProgress, 0.001f)

        val overshootGoal = listOf(
            FinanceTransaction(
                id = "i1",
                title = "Salary",
                category = TransactionCategory.Income.name,
                txType = TransactionType.INCOME.name,
                amountCents = 200_000L
            ),
            FinanceTransaction(
                id = "s1",
                title = "Emergency Fund",
                category = TransactionCategory.Savings.name,
                txType = TransactionType.SAVINGS.name,
                amountCents = 150_000L
            )
        )
        val cappedSummary = calculateFinanceSummary(overshootGoal, savingsGoalCents = 100_000L)
        assertEquals(1.0f, cappedSummary.goalProgress, 0.001f)
        assertTrue(cappedSummary.savingsRatePercent <= 100.0)
    }

    @Test
    fun `formatUsdCents formats positive negative and zero values cleanly`() {
        assertEquals("$0.00", formatUsdCents(0L))
        assertEquals("$0.00", formatUsdCents(0L, showPlusSign = true))
        assertEquals("$120.50", formatUsdCents(12_050L))
        assertEquals("+$120.50", formatUsdCents(12_050L, showPlusSign = true))
        assertEquals("-$45.00", formatUsdCents(-4_500L))
        assertEquals("-$45.00", formatUsdCents(-4_500L, showPlusSign = true))
    }

    @Test
    fun `enum fromRaw helpers parse values and fall back gracefully`() {
        assertEquals(AiTone.Executive, AiTone.fromRaw("Executive"))
        assertEquals(AiTone.Balanced, AiTone.fromRaw("unknown"))
        assertEquals(AiMode.Strategy, AiMode.fromRaw("strategy"))
        assertEquals(TaskPriority.HIGH, TaskPriority.fromRaw("HIGH"))
        assertEquals(TaskCategory.Build, TaskCategory.fromRaw("build"))
        assertEquals(TransactionType.SAVINGS, TransactionType.fromRaw("SAVINGS"))
        assertEquals(TransactionCategory.Savings, TransactionCategory.fromRaw("savings"))
        assertEquals(DocumentWorkspace.CODE, DocumentWorkspace.fromRaw("CODE"))
        assertEquals(PlanTier.NEXORA_PRO, PlanTier.fromRaw("NEXORA_PRO"))
        assertEquals(PlanTier.FREE, PlanTier.fromRaw("unknown"))
        assertEquals(TaskItemType.GOAL, TaskItemType.fromRaw("goal"))
        assertEquals(AssetType.ETF, AssetType.fromRaw("etf"))
        assertEquals(DocumentSourceType.PDF, DocumentSourceType.fromRaw("PDF"))
    }

    @Test
    fun `calculateBudgetProgress detects over-budget spending and caps ratio`() {
        val expenseByCategory = mapOf(
            TransactionCategory.Software to 12_000L,
            TransactionCategory.Food to 25_000L
        )
        val budgets = listOf(
            FinanceBudget(id = "b1", category = TransactionCategory.Software.name, limitCents = 20_000L),
            FinanceBudget(id = "b2", category = TransactionCategory.Food.name, limitCents = 20_000L)
        )

        val progress = calculateBudgetProgress(budgets, expenseByCategory)
        assertEquals(2, progress.size)

        val sw = progress.first { it.category == TransactionCategory.Software }
        assertEquals(12_000L, sw.spentCents)
        assertEquals(0.6f, sw.progress, 0.001f)
        assertEquals(false, sw.isOverBudget)

        val food = progress.first { it.category == TransactionCategory.Food }
        assertEquals(25_000L, food.spentCents)
        assertEquals(1.0f, food.progress, 0.001f)
        assertEquals(true, food.isOverBudget)
    }

    @Test
    fun `calculateInvestmentSummary computes totals gain and handles zero cost basis`() {
        val holdings = listOf(
            InvestmentHolding(id = "h1", symbol = "NVDA", costBasisCents = 100_000L, currentValueCents = 140_000L),
            InvestmentHolding(id = "h2", symbol = "VOO", costBasisCents = 200_000L, currentValueCents = 190_000L)
        )
        val summary = calculateInvestmentSummary(holdings)
        assertEquals(300_000L, summary.totalCostBasisCents)
        assertEquals(330_000L, summary.totalCurrentValueCents)
        assertEquals(30_000L, summary.unrealizedGainCents)
        assertEquals(10.0, summary.returnPercent, 0.01)

        val zeroCostSummary = calculateInvestmentSummary(
            listOf(InvestmentHolding(id = "h3", symbol = "CASH", costBasisCents = 0L, currentValueCents = 50_000L))
        )
        assertEquals(0.0, zeroCostSummary.returnPercent, 0.01)
    }
}

