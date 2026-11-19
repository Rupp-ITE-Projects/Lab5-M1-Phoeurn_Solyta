package com.example.hooligan

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.example.hooligan.ui.theme.HooliganTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/**
 * Custom Saver to keep expenses alive across screen rotations.
 */
private fun expenseToString(expense: Expense): String {
    val remarkEncoded = expense.remark?.replace("|", "\\pipe") ?: ""
    return "${expense.id}|${expense.amount}|${expense.currency}|${expense.category}|${expense.date}|$remarkEncoded"
}

private fun stringToExpense(str: String): Expense {
    val parts = str.split("|")
    val id = parts.getOrNull(0) ?: UUID.randomUUID().toString()
    val amount = parts.getOrNull(1)?.toDoubleOrNull() ?: 0.0
    val currency = parts.getOrNull(2) ?: "KHR"
    val category = parts.getOrNull(3) ?: "Food"
    val date = parts.getOrNull(4)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: LocalDate.now()
    val rawRemark = parts.getOrNull(5)
    val remark = if (rawRemark.isNullOrEmpty()) null else rawRemark.replace("\\pipe", "|")
    return Expense(id, amount, currency, category, date, remark)
}

val ExpenseListSaver = listSaver<SnapshotStateList<Expense>, String>(
    save = { list -> list.map { expenseToString(it) } },
    restore = { restoredList -> restoredList.map { stringToExpense(it) }.toMutableStateList() }
)

class MainActivity : ComponentActivity() {
    private val logTag = "Hooligan"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            HooliganTheme {
                val coroutineScope = rememberCoroutineScope()
                val snackbarHostState = remember { SnackbarHostState() }

                // State kept across rotation with rememberSaveable
                val expenses = rememberSaveable(saver = ExpenseListSaver) {
                    mutableStateListOf<Expense>().apply {
                        addAll(createSampleExpenses())
                    }
                }

                val availableCategories = listOf(
                    getString(R.string.cat_food),
                    getString(R.string.cat_shopping),
                    getString(R.string.cat_drinks),
                    getString(R.string.cat_transport)
                )

                // Part 1: Navigation 3 BackStack
                val backStack = rememberNavBackStack(NavKey.Dashboard)

                NavDisplay(
                    backStack = backStack,
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    }
                ) { navKey ->
                    when (navKey) {
                        is NavKey.Dashboard -> {
                            ExpenseDashboard(
                                expenses = expenses,
                                categories = availableCategories,
                                onExpenseClick = { clickedExpense ->
                                    backStack.add(NavKey.Detail(clickedExpense.id))
                                },
                                onAddExpense = {
                                    // Form opens empty
                                    backStack.add(NavKey.Form(null))
                                },
                                onDeleteExpense = { expenseToDelete ->
                                    val index =
                                        expenses.indexOfFirst { it.id == expenseToDelete.id }
                                    if (index != -1) {
                                        expenses.removeAt(index)
                                        Log.d(logTag, "Expense deleted: ID=${expenseToDelete.id}")

                                        coroutineScope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = getString(R.string.msg_expense_deleted),
                                                actionLabel = getString(R.string.action_undo),
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                val restoreIndex = index.coerceAtMost(expenses.size)
                                                expenses.add(restoreIndex, expenseToDelete)
                                                Log.d(
                                                    logTag,
                                                    "Expense restored (Undo): ID=${expenseToDelete.id}"
                                                )
                                            }
                                        }
                                    }
                                },
                                snackbarHostState = snackbarHostState
                            )
                        }

                        is NavKey.Detail -> {
                            ExpenseDetailScreen(
                                expenseId = navKey.expenseId,
                                expenses = expenses,
                                onBack = {
                                    backStack.removeLastOrNull()
                                },
                                onEdit = { expenseToEdit ->
                                    backStack.add(NavKey.Form(expenseToEdit.id))
                                },
                                onDelete = { expenseToDelete ->
                                    val index =
                                        expenses.indexOfFirst { it.id == expenseToDelete.id }
                                    if (index != -1) {
                                        expenses.removeAt(index)
                                    }
                                    // Pop detail screen back to Dashboard so back never shows this expense again
                                    backStack.removeLastOrNull()

                                    coroutineScope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = getString(R.string.msg_expense_deleted),
                                            actionLabel = getString(R.string.action_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            val restoreIndex = index.coerceAtMost(expenses.size)
                                            expenses.add(restoreIndex, expenseToDelete)
                                        }
                                    }
                                }
                            )
                        }

                        is NavKey.Form -> {
                            ExpenseFormScreen(
                                expenseId = navKey.expenseId,
                                expenses = expenses,
                                categories = availableCategories,
                                onBack = {
                                    backStack.removeLastOrNull()
                                },
                                onSave = { savedExpense ->
                                    val existingIndex =
                                        expenses.indexOfFirst { it.id == savedExpense.id }
                                    if (existingIndex != -1) {
                                        expenses[existingIndex] = savedExpense
                                    } else {
                                        expenses.add(0, savedExpense)
                                    }

                                    // After save: Form closes, return to Dashboard
                                    while (backStack.size > 1 && (backStack.last() is NavKey.Form || backStack.last() is NavKey.Detail)) {
                                        backStack.removeLastOrNull()
                                    }

                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            message = getString(R.string.msg_expense_saved),
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}