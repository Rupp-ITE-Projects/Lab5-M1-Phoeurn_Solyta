package com.example.hooligan

import java.time.LocalDate
import java.util.UUID

fun createSampleExpenses(): List<Expense> = listOf(
    Expense(UUID.randomUUID().toString(), 3.50, "USD", "Food", LocalDate.now(), "Lunch"),
    Expense(UUID.randomUUID().toString(), 10.00, "USD", "Shopping", LocalDate.now().minusDays(2), "T-shirt"),
    Expense(UUID.randomUUID().toString(), 1.50, "USD", "Drinks", LocalDate.now().minusDays(2), null),
    Expense(UUID.randomUUID().toString(), 4.00, "USD", "Transport", LocalDate.now().minusDays(3), "Taxi"),
    Expense(UUID.randomUUID().toString(), 8.00, "USD", "Food", LocalDate.now().minusDays(4), "Groceries"),
    Expense(UUID.randomUUID().toString(), 6.00, "USD", "Shopping", LocalDate.now().minusDays(5), null)
)