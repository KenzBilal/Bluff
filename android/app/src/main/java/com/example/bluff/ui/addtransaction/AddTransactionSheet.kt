package com.example.bluff.ui.addtransaction

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.bluff.domain.model.DebtDirection
import com.example.bluff.theme.*
import com.example.bluff.ui.components.*
import com.example.bluff.ui.util.toDisplayAmount

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    onDismiss: () -> Unit,
    viewModel: AddTransactionViewModel = viewModel(factory = AddTransactionViewModel.Factory)
) {
    val amount by viewModel.amount.collectAsStateWithLifecycle()
    val amountText by viewModel.amountText.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val note by viewModel.note.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val saveResult by viewModel.saveResult.collectAsStateWithLifecycle()
    val categoryTree by viewModel.categoryTree.collectAsStateWithLifecycle()
    val quickSuggestions by viewModel.quickSuggestions.collectAsStateWithLifecycle()
    val monthlySpend by viewModel.monthlySpend.collectAsStateWithLifecycle()
    val debtDirection by viewModel.debtDirection.collectAsStateWithLifecycle()
    val debtContactName by viewModel.debtContactName.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var showDebtContactPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.reset()
    }

    LaunchedEffect(saveResult) {
        when (val result = saveResult) {
            is AddTransactionViewModel.SaveResult.Success -> {
                viewModel.consumeSaveResult()
                onDismiss()
            }
            is AddTransactionViewModel.SaveResult.Error -> {
                snackbarHostState.showSnackbar(result.message)
                viewModel.consumeSaveResult()
            }
            else -> {}
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Background,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .background(DividerColor, RoundedCornerShape(50.dp))
            )
        }
    ) {
        if (showDebtContactPicker) {
            ContactPickerContent(
                onContactSelected = { contact ->
                    viewModel.setDebtContact(contact.name, contact.phone)
                    showDebtContactPicker = false
                },
                onDismiss = { showDebtContactPicker = false }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp)
            ) {
                // ── Title ──────────────────────────────────────────────────────
                Text(
                    text = when (mode) {
                        EntryMode.EXPENSE -> "Add Expense"
                        EntryMode.DEBT -> "Record Debt"
                    },
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )

                // ── Amount ─────────────────────────────────────────────────────
                Spacer(modifier = Modifier.height(12.dp))
                BluffAmountInput(
                    amountText = amountText,
                    onAmountChange = viewModel::setAmountText
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ── Mode segmented control ─────────────────────────────────────
                BluffSegmentedControl(
                    options = listOf("Expense", "Debt"),
                    selectedIndex = when (mode) {
                        EntryMode.EXPENSE -> 0
                        EntryMode.DEBT -> 1
                    },
                    onSelect = { idx ->
                        viewModel.setMode(
                            when (idx) {
                                0 -> EntryMode.EXPENSE
                                else -> EntryMode.DEBT
                            }
                        )
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ── Mode content (animated) ────────────────────────────────────
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 3 })
                            .togetherWith(fadeOut() + slideOutVertically { -it / 3 })
                    },
                    label = "modeContent"
                ) { currentMode ->
                    Column {
                        when (currentMode) {
                            // ── EXPENSE ──────────────────────────────────────────
                            EntryMode.EXPENSE -> {
                                BluffSectionHeader(title = "Category")
                                CategoryTreePicker(
                                    categories = categoryTree,
                                    selectedCategoryId = selectedCategoryId,
                                    onCategorySelected = { viewModel.setCategoryId(it.id) },
                                    quickSuggestions = quickSuggestions,
                                    monthlySpend = monthlySpend,
                                    onQuickAmountSelected = { category, amt ->
                                        viewModel.setCategoryId(category.id)
                                        viewModel.setAmountText((amt / 100).toString())
                                    },
                                    modifier = Modifier.height(320.dp)
                                )
                            }

                            // ── DEBT ──────────────────────────────────────────────
                            EntryMode.DEBT -> {
                                BluffSectionHeader(title = "Direction")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BluffChip(
                                        text = "They Owe Me",
                                        selected = debtDirection == DebtDirection.THEY_OWE,
                                        onClick = { viewModel.setDebtDirection(DebtDirection.THEY_OWE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    BluffChip(
                                        text = "I Owe Them",
                                        selected = debtDirection == DebtDirection.I_OWE,
                                        onClick = { viewModel.setDebtDirection(DebtDirection.I_OWE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                BluffSectionHeader(title = "Person")
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = CardColor,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = if (debtContactName.isBlank()) "No contact selected" else debtContactName,
                                                color = if (debtContactName.isBlank()) TextSecondary else TextPrimary,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 15.sp
                                            )
                                        }
                                        TextButton(onClick = { showDebtContactPicker = true }) {
                                            Text(
                                                text = if (debtContactName.isBlank()) "Pick" else "Change",
                                                color = Primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Note ───────────────────────────────────────────────────────
                Spacer(modifier = Modifier.height(20.dp))
                BluffSectionHeader(title = "Note")
                BluffTextField(
                    value = note,
                    onValueChange = viewModel::setNote,
                    label = "Optional note",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                BluffButton(
                    text = when (mode) {
                        EntryMode.EXPENSE -> "Save Expense"
                        EntryMode.DEBT -> "Save Debt"
                    },
                    onClick = { showConfirmDialog = true }
                )
            }
        }

        SnackbarHost(hostState = snackbarHostState)
    }

    // ── Confirm dialog ─────────────────────────────────────────────────────
    if (showConfirmDialog) {
        val categoryName = categoryTree.flatMap { root ->
            listOf(root) + root.children.flatMap { l1 -> listOf(l1) + l1.children }
        }.find { it.id == selectedCategoryId }?.name ?: ""

        val summary = when (mode) {
            EntryMode.EXPENSE -> "₹${amount.toDisplayAmount().replace("₹", "")} on $categoryName"
            EntryMode.DEBT -> {
                val dir = if (debtDirection == DebtDirection.THEY_OWE) "owes you" else "you owe"
                "$debtContactName $dir ₹${amount.toDisplayAmount().replace("₹", "")}"
            }
        }

        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = CardColor,
            title = {
                Text(
                    when (mode) {
                        EntryMode.EXPENSE -> "Confirm Expense"
                        EntryMode.DEBT -> "Confirm Debt"
                    },
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = summary + if (note.isNotBlank()) "\nNote: $note" else "",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    viewModel.save()
                }) {
                    Text("Save", color = Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
