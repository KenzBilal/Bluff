package com.example.bluff.domain.model

import java.time.LocalDate

/**
 * Domain model for a financial transaction.
 * amountMinor is always positive (paise for INR).
 * Type determines whether it's an expense or income.
 */
data class Transaction(
    val id: String,
    val userId: String,
    val amountMinor: Long,
    val currencyCode: String = "INR",
    val type: TransactionType,
    val categoryId: String? = null,
    val note: String? = null,
    val transactionDate: LocalDate,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Denormalized for display (populated by repository joins)
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val categoryIconType: String = "emoji",
    val categoryColor: String? = null
)
