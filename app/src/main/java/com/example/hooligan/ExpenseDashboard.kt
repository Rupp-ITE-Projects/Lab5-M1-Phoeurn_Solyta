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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    var selectedCategory by rememberSaveable { mutableStateOf("All") }

    val filteredExpenses = if (selectedCategory == "All") {
        expenses
    } else {
        expenses.filter { it.category == selectedCategory }
    }

    val totalKhr = filteredExpenses.sumOf { expense ->
        if (expense.currency == "USD") {
            expense.amount * USD_TO_KHR_RATE
        } else {
            expense.amount
        }
    }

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = dimensionResource(id = R.dimen.spacing_medium)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.spacing_medium))
        ) {
            item {
                Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.spacing_extra_small)))
                MonthlyTotalCard(totalKhr = animatedTotalKhr)
            }

            item {
                DashboardCategoryFilter(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it }
                )
            }

            item {
                CategorySpending(expenses = filteredExpenses)
            }

            item {
                Text(
                    text = stringResource(id = R.string.recent_expenses_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (filteredExpenses.isEmpty()) {
                item {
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
                }
            } else {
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

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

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

@Composable
fun MonthlyTotalCard(totalKhr: Float) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(dimensionResource(id = R.dimen.spacing_large))) {
            Text(
                text = stringResource(id = R.string.monthly_total_title),
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(dimensionResource(id = R.dimen.spacing_small)))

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

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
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
    val displayName = if (!expense.remark.isNullOrBlank()) expense.remark else expense.category

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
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
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (!expense.remark.isNullOrBlank()) {
                        "${expense.category} • ${expense.date.format(DateTimeFormatter.ISO_LOCAL_DATE)}"
                    } else {
                        expense.date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                    },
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