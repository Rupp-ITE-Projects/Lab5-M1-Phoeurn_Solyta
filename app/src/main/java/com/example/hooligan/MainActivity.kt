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
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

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

                ExpenseDashboard(
                    expenses = expenses,
                    snackbarHostState = snackbarHostState,
                    onAddExpense = {
                        val newExpense = Expense(
                            id = UUID.randomUUID().toString(),
                            amount = ((Random.nextDouble(2.0, 25.0) * 100).toInt()) / 100.0,
                            currency = "USD",
                            category = availableCategories.random(),
                            date = LocalDate.now(),
                            remark = null
                        )
                        expenses.add(0, newExpense)
                        Log.d(logTag, "Expense added: ID=${newExpense.id}, Amount=${newExpense.amount}, Category=${newExpense.category}")
                    },
                    onDeleteExpense = { expenseToDelete ->
                        val index = expenses.indexOfFirst { it.id == expenseToDelete.id }
                        if (index != -1) {
                            expenses.removeAt(index)
                            Log.d(logTag, "Expense deleted: ID=${expenseToDelete.id}, Category=${expenseToDelete.category}")

                            coroutineScope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = getString(R.string.msg_expense_deleted),
                                    actionLabel = getString(R.string.action_undo),
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    val restoreIndex = index.coerceAtMost(expenses.size)
                                    expenses.add(restoreIndex, expenseToDelete)
                                    Log.d(logTag, "Expense restored (Undo): ID=${expenseToDelete.id}")
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}