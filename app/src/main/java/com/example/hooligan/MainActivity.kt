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
import com.example.hooligan.ui.theme.HooliganTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val logTag = "Hooligan"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            HooliganTheme {
                val coroutineScope = rememberCoroutineScope()
                val snackbarHostState = remember { SnackbarHostState() }

                // State kept in the caller
                val expenses = remember {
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
                                    // Tap add button: Form opens empty (no longer adds sample expense)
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
                                        // Edit: keeps its id and replaces old values
                                        expenses[existingIndex] = savedExpense
                                    } else {
                                        // Add: new expense at top
                                        expenses.add(0, savedExpense)
                                    }

                                    // After save: Form closes, return to Dashboard
                                    // If came from Detail, pop both Form and Detail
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