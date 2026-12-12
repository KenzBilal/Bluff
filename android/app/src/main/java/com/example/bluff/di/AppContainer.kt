package com.example.bluff.di

import android.content.Context
import com.example.bluff.data.local.BluffDatabase
import com.example.bluff.data.preferences.UserPreferencesManager
import com.example.bluff.data.repository.AppSettingsRepositoryImpl
import com.example.bluff.data.repository.CategoryRepositoryImpl
import com.example.bluff.data.repository.DebtRepositoryImpl
import com.example.bluff.data.repository.SplitBillRepositoryImpl
import com.example.bluff.data.repository.TransactionRepositoryImpl
import com.example.bluff.domain.usecase.analytics.GetAnalyticsUseCase
import com.example.bluff.domain.usecase.category.AddCategoryUseCase
import com.example.bluff.domain.usecase.category.DeleteCategoryUseCase
import com.example.bluff.domain.usecase.category.GetCategoriesUseCase
import com.example.bluff.domain.usecase.debt.AddDebtUseCase
import com.example.bluff.domain.usecase.debt.DeleteDebtUseCase
import com.example.bluff.domain.usecase.debt.GetDebtsUseCase
import com.example.bluff.domain.usecase.debt.MarkDebtPaidUseCase
import com.example.bluff.domain.usecase.settings.GetAppSettingsUseCase
import com.example.bluff.domain.usecase.settings.UpdateAppSettingsUseCase
import com.example.bluff.domain.usecase.split.MarkSplitParticipantPaidUseCase
import com.example.bluff.domain.usecase.transaction.AddTransactionUseCase
import com.example.bluff.domain.usecase.transaction.DeleteTransactionUseCase
import com.example.bluff.domain.usecase.transaction.GetTransactionsUseCase
import com.example.bluff.domain.usecase.transaction.UpdateTransactionUseCase

/**
 * Manual dependency injection container.
 * Initialized once in BluffApplication and accessed as a singleton.
 */
class AppContainer(context: Context) {

    // --- Infrastructure ---
    private val database = BluffDatabase.create(context)
    val userPreferencesManager = UserPreferencesManager(context)
    private fun getUserId() = userPreferencesManager.getUserIdBlocking()

    // --- Repositories ---
    val categoryRepository = CategoryRepositoryImpl(database) { getUserId() }
    val transactionRepository = TransactionRepositoryImpl(database) { getUserId() }
    val appSettingsRepository = AppSettingsRepositoryImpl(database) { getUserId() }
    val debtRepository = DebtRepositoryImpl(database) { getUserId() }
    val splitBillRepository = SplitBillRepositoryImpl(database)

    // --- Use Cases ---
    val getTransactionsUseCase = GetTransactionsUseCase(transactionRepository)
    val addTransactionUseCase = AddTransactionUseCase(transactionRepository)
    val updateTransactionUseCase = UpdateTransactionUseCase(transactionRepository)
    val deleteTransactionUseCase = DeleteTransactionUseCase(transactionRepository)

    val getCategoriesUseCase = GetCategoriesUseCase(categoryRepository)
    val addCategoryUseCase = AddCategoryUseCase(categoryRepository)
    val deleteCategoryUseCase = DeleteCategoryUseCase(categoryRepository)

    val getAnalyticsUseCase = GetAnalyticsUseCase(transactionRepository)

    val addDebtUseCase = AddDebtUseCase(debtRepository)
    val getDebtsUseCase = GetDebtsUseCase(debtRepository)
    val deleteDebtUseCase = DeleteDebtUseCase(debtRepository)
    val markDebtPaidUseCase = MarkDebtPaidUseCase(debtRepository)

    val getAppSettingsUseCase = GetAppSettingsUseCase(appSettingsRepository)
    val updateAppSettingsUseCase = UpdateAppSettingsUseCase(appSettingsRepository)

    val markSplitParticipantPaidUseCase = MarkSplitParticipantPaidUseCase(
        splitBillRepository,
        addTransactionUseCase,
        database,
        context
    )

    // --- Utility ---
    val db get() = database
    val appContext = context

    companion object {
        @Volatile
        private var _instance: AppContainer? = null

        val instance: AppContainer
            get() = _instance ?: error("AppContainer not initialized. Call init() first.")

        fun init(context: Context) {
            if (_instance == null) {
                synchronized(this) {
                    if (_instance == null) {
                        _instance = AppContainer(context.applicationContext)
                    }
                }
            }
        }
    }
}
