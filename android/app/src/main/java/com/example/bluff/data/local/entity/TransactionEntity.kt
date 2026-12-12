package com.example.bluff.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.bluff.domain.model.Transaction
import com.example.bluff.domain.model.TransactionType
import java.time.LocalDate

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val amount: Long,               // Room column, maps to amountMinor in domain
    val currencyCode: String = "INR",
    val type: String,               // stored as String via TypeConverter
    val categoryId: String? = null,
    val note: String? = null,
    val transactionDate: String,    // stored as "yyyy-MM-dd" via TypeConverter
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel() = Transaction(
        id = id,
        userId = userId,
        amountMinor = amount,
        currencyCode = currencyCode,
        type = TransactionType.valueOf(type),
        categoryId = categoryId,
        note = note,
        transactionDate = LocalDate.parse(transactionDate),
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromModel(model: Transaction) = TransactionEntity(
            id = model.id,
            userId = model.userId,
            amount = model.amountMinor,
            currencyCode = model.currencyCode,
            type = model.type.name,
            categoryId = model.categoryId,
            note = model.note,
            transactionDate = model.transactionDate.toString(),
            createdAt = model.createdAt,
            updatedAt = model.updatedAt
        )
    }
}
