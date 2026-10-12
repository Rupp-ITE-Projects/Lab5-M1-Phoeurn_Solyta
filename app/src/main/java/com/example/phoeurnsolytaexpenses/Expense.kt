package com.example.phoeurnsolytaexpenses

data class Expense(
    val id: Int,
    val amount: Double,
    val currency: String,
    val category: String,
    val date: String,
    val remark: String?
)
