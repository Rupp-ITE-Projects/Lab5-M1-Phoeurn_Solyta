package com.example.hooligan

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

class ExpenseFormState(
    val initialExpense: Expense? = null
) {
    var amount by mutableStateOf(
        initialExpense?.let {
            if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
        } ?: ""
    )
    var currency by mutableStateOf(initialExpense?.currency ?: "KHR")
    var category by mutableStateOf(initialExpense?.category ?: "")
    var date by mutableStateOf(initialExpense?.date ?: LocalDate.now())
    var remark by mutableStateOf(initialExpense?.remark ?: "")

    var amountTouched by mutableStateOf(false)
    var categoryTouched by mutableStateOf(false)
    var remarkTouched by mutableStateOf(false)

    val parsedAmount: Double?
        get() = amount.toDoubleOrNull()

    val isAmountValid: Boolean
        get() = parsedAmount != null && parsedAmount!! > 0.0

    val isCategoryValid: Boolean
        get() = category.isNotBlank()

    val isRemarkValid: Boolean
        get() = remark.length <= 60

    val isFormValid: Boolean
        get() = isAmountValid && isCategoryValid && isRemarkValid

    val showAmountError: Boolean
        get() = amountTouched && !isAmountValid

    val showCategoryError: Boolean
        get() = categoryTouched && !isCategoryValid

    val showRemarkError: Boolean
        get() = remarkTouched && !isRemarkValid

    val hasChanges: Boolean
        get() {
            val initialAmountStr = initialExpense?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            } ?: ""
            val initialCurrency = initialExpense?.currency ?: "KHR"
            val initialCategory = initialExpense?.category ?: ""
            val initialDate = initialExpense?.date ?: LocalDate.now()
            val initialRemark = initialExpense?.remark ?: ""

            return amount != initialAmountStr ||
                    currency != initialCurrency ||
                    category != initialCategory ||
                    date != initialDate ||
                    remark != initialRemark
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormScreen(
    expenseId: String?,
    expenses: List<Expense>,
    categories: List<String>,
    onBack: () -> Unit,
    onSave: (Expense) -> Unit
) {
    val existingExpense = if (expenseId != null) expenses.find { it.id == expenseId } else null
    val focusManager = LocalFocusManager.current

    if (expenseId != null && existingExpense == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(id = R.string.edit_expense_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(id = R.string.action_back)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.expense_not_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(onClick = onBack) {
                        Text(stringResource(id = R.string.action_back))
                    }
                }
            }
        }
        return
    }

    val formState = remember(expenseId) { ExpenseFormState(existingExpense) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val handleBackAttempt = {
        if (formState.hasChanges) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = true) {
        handleBackAttempt()
    }

    val context = LocalContext.current
    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                formState.date = LocalDate.of(year, month + 1, dayOfMonth)
            },
            formState.date.year,
            formState.date.monthValue - 1,
            formState.date.dayOfMonth
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (existingExpense != null) R.string.edit_expense_title else R.string.add_expense_title
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBackAttempt) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .imePadding() // Automatically scrolls above keyboard
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Amount & Currency Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = formState.amount,
                    onValueChange = {
                        formState.amount = it
                        formState.amountTouched = true
                    },
                    label = { Text(stringResource(id = R.string.field_amount)) },
                    isError = formState.showAmountError,
                    shape = RoundedCornerShape(14.dp),
                    supportingText = {
                        AnimatedVisibility(
                            visible = formState.showAmountError,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Text(
                                text = stringResource(id = R.string.error_amount_more_than_zero),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    val currencies = listOf("KHR", "USD")
                    currencies.forEachIndexed { index, curr ->
                        SegmentedButton(
                            selected = formState.currency == curr,
                            onClick = { formState.currency = curr },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = currencies.size)
                        ) {
                            Text(curr, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // D7 Category Picker: Chip Row
            Column {
                Text(
                    text = stringResource(id = R.string.field_category),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = formState.category == cat,
                            onClick = {
                                formState.category = cat
                                formState.categoryTouched = true
                            },
                            label = { Text(cat) },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                AnimatedVisibility(
                    visible = formState.showCategoryError,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Text(
                        text = stringResource(id = R.string.error_choose_category),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                    )
                }
            }

            // Date Picker Field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { datePickerDialog.show() }
            ) {
                OutlinedTextField(
                    value = formState.date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    onValueChange = {},
                    label = { Text(stringResource(id = R.string.field_date)) },
                    readOnly = true,
                    enabled = false,
                    shape = RoundedCornerShape(14.dp),
                    trailingIcon = {
                        IconButton(onClick = { datePickerDialog.show() }) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = stringResource(id = R.string.field_date),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Remark Field (Supports English & Khmer text cleanly)
            OutlinedTextField(
                value = formState.remark,
                onValueChange = {
                    formState.remark = it
                    formState.remarkTouched = true
                },
                label = { Text(stringResource(id = R.string.field_remark)) },
                isError = formState.showRemarkError,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                supportingText = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedVisibility(
                            visible = formState.showRemarkError,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Text(
                                text = stringResource(id = R.string.error_remark_max_chars),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Text(
                            text = "${formState.remark.length}/60",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (formState.remark.length > 60) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                        )
                    }
                },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // D8 Save Action: Bottom Button
            Button(
                onClick = {
                    val finalExpense = Expense(
                        id = existingExpense?.id ?: UUID.randomUUID().toString(),
                        amount = formState.parsedAmount ?: 0.0,
                        currency = formState.currency,
                        category = formState.category,
                        date = formState.date,
                        remark = formState.remark.ifBlank { null }
                    )
                    onSave(finalExpense)
                },
                enabled = formState.isFormValid,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.action_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(id = R.string.dialog_discard_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text(text = stringResource(id = R.string.dialog_discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(
                        text = stringResource(id = R.string.action_discard),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(text = stringResource(id = R.string.action_keep_editing))
                }
            }
        )
    }
}