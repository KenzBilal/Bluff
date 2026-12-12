package com.example.bluff.ui.addtransaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.bluff.di.AppContainer
import com.example.bluff.domain.model.Category
import com.example.bluff.domain.model.Debt
import com.example.bluff.domain.model.DebtDirection
import com.example.bluff.domain.model.Transaction
import com.example.bluff.domain.model.TransactionType
import com.example.bluff.domain.usecase.category.GetCategoriesUseCase
import com.example.bluff.domain.usecase.category.QuickSuggestions
import com.example.bluff.domain.usecase.debt.AddDebtUseCase
import com.example.bluff.domain.usecase.transaction.AddTransactionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class EntryMode { EXPENSE, DEBT }

class AddTransactionViewModel(
    private val addTransactionUseCase: AddTransactionUseCase,
    private val getCategoriesUseCase: GetCategoriesUseCase,
    private val addDebtUseCase: AddDebtUseCase
) : ViewModel() {

    private val _amountText = MutableStateFlow("")
    val amountText: StateFlow<String> = _amountText.asStateFlow()

    private val _amount = MutableStateFlow(0L)
    val amount: StateFlow<Long> = _amount.asStateFlow()

    private val _mode = MutableStateFlow(EntryMode.EXPENSE)
    val mode: StateFlow<EntryMode> = _mode.asStateFlow()

    private val _note = MutableStateFlow("")
    val note: StateFlow<String> = _note.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _debtDirection = MutableStateFlow(DebtDirection.THEY_OWE)
    val debtDirection: StateFlow<DebtDirection> = _debtDirection.asStateFlow()

    private val _debtContactName = MutableStateFlow("")
    val debtContactName: StateFlow<String> = _debtContactName.asStateFlow()

    private val _debtContactPhone = MutableStateFlow("")
    val debtContactPhone: StateFlow<String> = _debtContactPhone.asStateFlow()

    val expenseCategories: StateFlow<List<Category>> = getCategoriesUseCase.getExpenseCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _saveResult = MutableStateFlow<SaveResult>(SaveResult.Idle)
    val saveResult: StateFlow<SaveResult> = _saveResult.asStateFlow()

    private val _categoryTree = MutableStateFlow<List<Category>>(emptyList())
    val categoryTree: StateFlow<List<Category>> = _categoryTree.asStateFlow()

    private val _quickSuggestions = MutableStateFlow<QuickSuggestions?>(null)
    val quickSuggestions: StateFlow<QuickSuggestions?> = _quickSuggestions.asStateFlow()

    private val _monthlySpend = MutableStateFlow<Map<String, Long>>(emptyMap())
    val monthlySpend: StateFlow<Map<String, Long>> = _monthlySpend.asStateFlow()

    init {
        refreshCategoriesAndSuggestions()
    }

    private fun refreshCategoriesAndSuggestions() {
        viewModelScope.launch {
            _categoryTree.value = getCategoriesUseCase.getCategoryTree()
            val suggestions = getCategoriesUseCase.getQuickSuggestions()
            _quickSuggestions.value = suggestions
            _monthlySpend.value = suggestions.monthlySpend
        }
    }

    fun setMode(newMode: EntryMode) {
        _mode.value = newMode
        _selectedCategoryId.value = null
    }

    fun setNote(newNote: String) { _note.value = newNote }
    fun setCategoryId(id: String) { _selectedCategoryId.value = id }

    fun reset() {
        resetForm()
        _saveResult.value = SaveResult.Idle
        refreshCategoriesAndSuggestions()
    }

    fun setDebtDirection(dir: DebtDirection) { _debtDirection.value = dir }
    fun setDebtContact(name: String, phone: String) {
        _debtContactName.value = name
        _debtContactPhone.value = phone
    }

    fun setAmountText(text: String) {
        val digits = text.filter { it.isDigit() }
        _amountText.value = digits
        _amount.value = digits.toLongOrNull()?.times(100L) ?: 0L
    }

    fun save() {
        val currentAmount = _amount.value
        if (currentAmount <= 0) {
            _saveResult.value = SaveResult.Error("Amount must be greater than zero")
            return
        }

        when (_mode.value) {
            EntryMode.DEBT -> saveDebt(currentAmount)
            EntryMode.EXPENSE -> saveExpense(currentAmount)
        }
    }

    private fun saveDebt(amount: Long) {
        val contactName = _debtContactName.value.trim()
        if (contactName.isBlank()) {
            _saveResult.value = SaveResult.Error("Select a contact")
            return
        }
        viewModelScope.launch {
            val debt = Debt(
                id = "",
                userId = "",
                amountMinor = amount,
                direction = _debtDirection.value,
                contactName = contactName,
                contactPhone = _debtContactPhone.value.ifBlank { null },
                note = _note.value.ifBlank { null }
            )
            addDebtUseCase(debt).fold(
                onSuccess = { _saveResult.value = SaveResult.Success; resetForm() },
                onFailure = { e -> _saveResult.value = SaveResult.Error(e.message ?: "Failed to save") }
            )
        }
    }

    private fun saveExpense(amount: Long) {
        val categoryId = _selectedCategoryId.value
        if (categoryId.isNullOrBlank()) {
            _saveResult.value = SaveResult.Error("Select a category")
            return
        }
        viewModelScope.launch {
            val transaction = Transaction(
                id = "",
                userId = "",
                amountMinor = amount,
                type = TransactionType.EXPENSE,
                categoryId = categoryId,
                note = _note.value.ifBlank { null },
                transactionDate = LocalDate.now()
            )
            addTransactionUseCase(transaction).fold(
                onSuccess = { _saveResult.value = SaveResult.Success; resetForm() },
                onFailure = { e -> _saveResult.value = SaveResult.Error(e.message ?: "Failed to save") }
            )
        }
    }

    fun resetForm() {
        _amountText.value = ""
        _amount.value = 0L
        _mode.value = EntryMode.EXPENSE
        _note.value = ""
        _selectedCategoryId.value = null
        _debtContactName.value = ""
        _debtContactPhone.value = ""
        _debtDirection.value = DebtDirection.THEY_OWE
    }

    fun consumeSaveResult() { _saveResult.value = SaveResult.Idle }

    sealed class SaveResult {
        data object Idle : SaveResult()
        data object Success : SaveResult()
        data class Error(val message: String) : SaveResult()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = AppContainer.instance
                AddTransactionViewModel(
                    container.addTransactionUseCase,
                    container.getCategoriesUseCase,
                    container.addDebtUseCase
                )
            }
        }
    }
}
