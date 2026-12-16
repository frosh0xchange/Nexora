package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlanTier(val rawValue: String, val label: String, val dailyAiQuota: Long) {
    FREE("FREE", "Free Foundation", 25L),
    NEXORA_PRO("NEXORA_PRO", "Nexora Pro (Preview)", 250L);

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.rawValue == raw || it.name == raw } ?: FREE
    }
}

enum class AiTone(val label: String) {
    Balanced("Balanced"),
    Executive("Executive"),
    Technical("Technical"),
    Creative("Creative");

    companion object {
        fun fromRaw(raw: String?): AiTone =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name == raw } ?: Balanced
    }
}

enum class AiMode(val label: String, val systemHint: String) {
    General("General", "You are NEXORA ONE, an elite AI productivity and intelligence assistant. Be concise, crisp, and actionable."),
    Strategy("Strategy", "You are NEXORA ONE Strategy Core. Provide structured frameworks, trade-offs, and prioritized execution steps."),
    Summarize("Summarize", "You are NEXORA ONE Distillation Engine. Extract key insights, decisions, and next actions cleanly."),
    Brainstorm("Brainstorm", "You are NEXORA ONE Ideation Lab. Offer bold, original, well-organized concepts with practical angles.");

    companion object {
        fun fromRaw(raw: String?): AiMode =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name == raw } ?: General
    }
}

enum class TaskPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskCategory(val label: String) {
    Work("Work"),
    Study("Study"),
    Personal("Personal"),
    Build("Build");

    companion object {
        fun fromRaw(raw: String?): TaskCategory =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: Work
    }
}

enum class TaskItemType(val label: String) {
    TASK("Task"),
    NOTE("Note"),
    GOAL("Goal");

    companion object {
        fun fromRaw(raw: String?): TaskItemType =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: TASK
    }
}

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    SAVINGS("Savings");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class TransactionCategory(val label: String) {
    Software("Software"),
    Workspace("Workspace"),
    Food("Food"),
    Transport("Transport"),
    Income("Income"),
    Savings("Savings"),
    Other("Other");

    companion object {
        val expenseBudgetCategories = listOf(Software, Workspace, Food, Transport, Other)

        fun fromRaw(raw: String?): TransactionCategory =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: Other
    }
}

enum class AssetType(val label: String) {
    Stock("Stock"),
    ETF("ETF"),
    Bond("Bond"),
    Cash("Cash"),
    Crypto("Crypto"),
    Other("Other");

    companion object {
        fun fromRaw(raw: String?): AssetType =
            entries.firstOrNull { it.name == raw || it.label.equals(raw, ignoreCase = true) } ?: ETF
    }
}

enum class DocumentWorkspace(val label: String) {
    GENERAL("General"),
    STUDY("Study"),
    CREATIVE("Creative"),
    CODE("Code");

    companion object {
        fun fromRaw(raw: String?): DocumentWorkspace =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class DocumentSourceType(val label: String) {
    NOTE("NOTE"),
    TXT("TXT"),
    MD("MD"),
    PDF("PDF"),
    AI("AI");

    companion object {
        fun fromRaw(raw: String?): DocumentSourceType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val roleTitle: String = "",
    val defaultAiTone: String = AiTone.Balanced.label,
    val compactMode: Boolean = false,
    val aiQueriesCount: Long = 0L,
    val savingsGoalCents: Long = 0L,
    val darkModeEnabled: Boolean = true,
    val speechRate: Double = 1.0,
    val autoSpeakAi: Boolean = false,
    val planTier: String = PlanTier.FREE.rawValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = TaskCategory.Work.name,
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val itemType: String = TaskItemType.TASK.name,
    val dueDateLabel: String = "",
    val reminderText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = TransactionCategory.Other.name,
    val txType: String = TransactionType.EXPENSE.name,
    val amountCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = TransactionCategory.Other.name,
    val limitCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvestmentHolding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val name: String = "",
    val assetType: String = AssetType.ETF.name,
    val quantityText: String = "1",
    val costBasisCents: Long = 0L,
    val currentValueCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val workspace: String = DocumentWorkspace.GENERAL.name,
    val tag: String = "",
    val folder: String = "General",
    val sourceType: String = DocumentSourceType.NOTE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = AiMode.General.label,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val mode: String = AiMode.General.label,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val module: String = "Assistant",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NexoraNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "System",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class StudyFlashcard(
    val question: String,
    val answer: String
)

data class StudyQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class StudyGuideResult(
    val topicTitle: String,
    val executiveSummary: String,
    val keyTakeaways: List<String>,
    val flashcards: List<StudyFlashcard>,
    val quizQuestions: List<StudyQuizQuestion> = emptyList()
)

data class FinanceSummary(
    val incomeCents: Long,
    val expenseCents: Long,
    val dedicatedSavingsCents: Long,
    val netSavingsCents: Long,
    val availableCashflowCents: Long,
    val savingsRatePercent: Double,
    val savingsGoalCents: Long,
    val goalProgress: Float,
    val expenseByCategory: Map<TransactionCategory, Long>
)

data class CategoryBudgetProgress(
    val category: TransactionCategory,
    val budgetId: String,
    val limitCents: Long,
    val spentCents: Long,
    val progress: Float,
    val isOverBudget: Boolean
)

data class InvestmentSummary(
    val totalCostBasisCents: Long,
    val totalCurrentValueCents: Long,
    val unrealizedGainCents: Long,
    val returnPercent: Double
)

fun calculateFinanceSummary(
    transactions: List<FinanceTransaction>,
    savingsGoalCents: Long = 0L
): FinanceSummary {
    val incomeCents = transactions
        .filter { it.txType == TransactionType.INCOME.name }
        .sumOf { it.amountCents }
    val expenseCents = transactions
        .filter { it.txType == TransactionType.EXPENSE.name }
        .sumOf { it.amountCents }
    val dedicatedSavingsCents = transactions
        .filter { it.txType == TransactionType.SAVINGS.name }
        .sumOf { it.amountCents }

    val netSavingsCents = incomeCents - expenseCents
    val availableCashflowCents = incomeCents - expenseCents - dedicatedSavingsCents

    val savingsRatePercent = if (incomeCents > 0L) {
        ((netSavingsCents.toDouble() / incomeCents.toDouble()) * 100.0).coerceIn(-999.0, 100.0)
    } else {
        0.0
    }

    val effectiveSavedForGoal = maxOf(dedicatedSavingsCents, netSavingsCents.coerceAtLeast(0L))
    val goalProgress = if (savingsGoalCents > 0L) {
        (effectiveSavedForGoal.toFloat() / savingsGoalCents.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val expenseByCategory = transactions
        .filter { it.txType == TransactionType.EXPENSE.name }
        .groupBy { TransactionCategory.fromRaw(it.category) }
        .mapValues { (_, list) -> list.sumOf { it.amountCents } }

    return FinanceSummary(
        incomeCents = incomeCents,
        expenseCents = expenseCents,
        dedicatedSavingsCents = dedicatedSavingsCents,
        netSavingsCents = netSavingsCents,
        availableCashflowCents = availableCashflowCents,
        savingsRatePercent = savingsRatePercent,
        savingsGoalCents = savingsGoalCents.coerceAtLeast(0L),
        goalProgress = goalProgress,
        expenseByCategory = expenseByCategory
    )
}

fun calculateBudgetProgress(
    budgets: List<FinanceBudget>,
    expenseByCategory: Map<TransactionCategory, Long>
): List<CategoryBudgetProgress> = budgets.mapNotNull { b ->
    if (b.limitCents <= 0L) return@mapNotNull null
    val cat = TransactionCategory.fromRaw(b.category)
    val spent = expenseByCategory[cat] ?: 0L
    val ratio = (spent.toFloat() / b.limitCents.toFloat()).coerceIn(0f, 1f)
    CategoryBudgetProgress(
        category = cat,
        budgetId = b.id,
        limitCents = b.limitCents,
        spentCents = spent,
        progress = ratio,
        isOverBudget = spent > b.limitCents
    )
}

fun calculateInvestmentSummary(holdings: List<InvestmentHolding>): InvestmentSummary {
    val cost = holdings.sumOf { it.costBasisCents.coerceAtLeast(0L) }
    val current = holdings.sumOf { it.currentValueCents.coerceAtLeast(0L) }
    val gain = current - cost
    val pct = if (cost > 0L) (gain.toDouble() / cost.toDouble()) * 100.0 else 0.0
    return InvestmentSummary(
        totalCostBasisCents = cost,
        totalCurrentValueCents = current,
        unrealizedGainCents = gain,
        returnPercent = pct
    )
}
