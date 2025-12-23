package com.example.financeapp

data class Transaction(
    val amount: Int,
    val isIncome: Boolean,
    val category: String,
    val timestamp: Long = System.currentTimeMillis()
)

