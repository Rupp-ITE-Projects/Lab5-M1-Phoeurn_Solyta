package com.example.hooligan

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

// Part 5: Fixed exchange rate constant written once
const val USD_TO_KHR_RATE = 4000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseDashboard(
    expenses: List<Expense>,
    categories: List<String>,
    onExpenseClick: (Expense) -> Unit,
    onAddExpense: () -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    // Part 4 (D9): rememberSaveable keeps chosen category on phone rotation
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    // Part 4: Plain val for filtered list
    val filteredExpenses = if (selectedCategory == "All") {
        expenses
    } else {
        expenses.filter { it.category == selectedCategory }
    }

    // Part 5: Total in KHR (USD converts at 4,000 KHR per 1 USD)
    val totalKhr = filteredExpenses.sumOf { expense ->
        if (expense.currency == "USD") {
            expense.amount * USD_TO_KHR_RATE
        } else {
            expense.amount
        }
    }

    // Part 5: animateFloatAsState counts in ~half a second (500ms) and respects system accessibility
    val animatedTotalKhr by animateFloatAsState(
        targetValue = totalKhr.toFloat(),
        animationSpec = tween(durationMillis = 500),
        label = "TotalCounterAnimation"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.dashboard_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpense,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(id = R.string.action_add)
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(dimensionResource(id = R.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.spacing_medium))
        ) {
            // Animated total in KHR
            MonthlyTotalCard(totalKhr = animatedTotalKhr)

            // D9 Dashboard Category Filter: Chip row
            DashboardCategoryFilter(
                categories = categories,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it }
            )

            CategorySpending(expenses = filteredExpenses)

            Text(
                text = stringResource(id = R.string.recent_expenses_title),
                style = MaterialTheme.typography.titleLarge
            )

            if (filteredExpenses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(dimensionResource(id = R.dimen.spacing_extra_large)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(id = R.string.empty_expenses_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.spacing_small))
                ) {
                    items(
                        items = filteredExpenses,
                        key = { it.id }
                    ) { expense ->
                        ExpenseRow(
                            expense = expense,
                            onClick = { onExpenseClick(expense) },
                            onDelete = { onDeleteExpense(expense) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * D9 Dashboard Category Filter (Chip Row)
 */
@Composable
fun DashboardCategoryFilter(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.spacing_small))
    ) {
        FilterChip(
            selected = selectedCategory == "All",
            onClick = { onSelectCategory("All") },
            label = { Text(stringResource(id = R.string.filter_all)) }
        )
        categories.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
                label = { Text(category) }
            )
        }
    }
}

/**
 * Monthly Total Card displaying animated KHR total
 */
@Composable
fun MonthlyTotalCard(totalKhr: Float) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(dimensionResource(id = R.dimen.spacing_large))) {
            Text(
                text = stringResource(id = R.string.monthly_total_title),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.spacing_small)))

            // Format number cleanly with commas (e.g., 20,000 KHR)
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(totalKhr.toLong())
            Text(
                text = "$formatted KHR",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CategorySpending(expenses: List<Expense>) {
    val categoryTotals = expenses
        .groupBy { it.category }
        .mapValues { entry ->
            entry.value.sumOf { exp ->
                if (exp.currency == "USD") exp.amount * USD_TO_KHR_RATE else exp.amount
            }
        }

    val maxAmount = categoryTotals.values.maxOrNull() ?: 1.0

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(dimensionResource(id = R.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.spacing_small))
        ) {
            Text(
                text = stringResource(id = R.string.category_spending_title),
                style = MaterialTheme.typography.titleMedium
            )

            if (categoryTotals.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.empty_expenses_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            } else {
                categoryTotals.forEach { (category, amount) ->
                    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.spacing_extra_small))) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
                            Text(
                                text = "$formatted KHR",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dimensionResource(id = R.dimen.bar_height))
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((amount / maxAmount).toFloat().coerceIn(0f, 1f))
                                    .height(dimensionResource(id = R.dimen.bar_height))
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = MaterialTheme.shapes.small
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseRow(
    expense: Expense,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(id = R.dimen.spacing_medium)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.category,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = expense.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            val amountDisplay = if (expense.currency == "KHR") {
                "${NumberFormat.getNumberInstance(Locale.US).format(expense.amount.toLong())} KHR"
            } else {
                "${expense.currency} ${String.format(Locale.US, "%.2f", expense.amount)}"
            }

            Text(
                text = amountDisplay,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = dimensionResource(id = R.dimen.spacing_small))
            )

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(id = R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}