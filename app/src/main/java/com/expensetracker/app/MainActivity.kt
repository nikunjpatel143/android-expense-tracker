package com.expensetracker.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModel = ViewModelProvider(this)[ExpenseViewModel::class.java]
        setContent {
            val colors = if (isSystemInDarkTheme()) {
                darkColorScheme(primary = Color(0xFF93D6B5))
            } else {
                lightColorScheme(
                    primary = Color(0xFF215C45),
                    primaryContainer = Color(0xFFC9F1DA),
                    onPrimaryContainer = Color(0xFF102D20),
                )
            }
            MaterialTheme(colorScheme = colors) {
                ExpenseScreen(viewModel)
            }
        }
    }
}

@Composable
private fun ExpenseScreen(viewModel: ExpenseViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = YearMonth.parse(monthKey)
    val expenses = state.expenses.orEmpty()
    val visible = expensesForMonth(expenses, month)

    Scaffold(floatingActionButton = {
        if (state.expenses != null && !state.loadError) {
            ExtendedFloatingActionButton(onClick = { viewModel.openEditor(month) }) {
                Text("Add expense")
            }
        }
    }) { insets ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(insets),
            contentPadding = PaddingValues(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("Expense Tracker", style = MaterialTheme.typography.headlineMedium)
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())))
                        Text("Monthly total (CAD)", style = MaterialTheme.typography.labelLarge)
                        Text(
                            if (state.expenses == null || state.loadError) "—"
                            else formatMoney(monthlyTotalCents(expenses, month)),
                            style = MaterialTheme.typography.displaySmall,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                enabled = month > YearMonth.of(1, 1),
                                onClick = { monthKey = month.minusMonths(1).toString() },
                            ) { Text("Previous") }
                            TextButton(
                                enabled = month < YearMonth.of(9999, 12),
                                onClick = { monthKey = month.plusMonths(1).toString() },
                            ) { Text("Next") }
                        }
                    }
                }
            }
            when {
                state.loadError -> item {
                    Text("Couldn't load expenses.", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::loadExpenses) { Text("Retry") }
                }
                state.expenses == null -> item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                visible.isEmpty() -> item { Text("No expenses this month.") }
                else -> items(visible, key = { it.id }) { expense ->
                    ExpenseCard(
                        expense,
                        onEdit = { viewModel.openEditor(month, expense) },
                        onDelete = { viewModel.confirmDelete(expense) },
                    )
                }
            }
        }
    }

    state.draft?.let { draft ->
        ExpenseEditor(draft, state, viewModel)
    }
    state.pendingDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text("Delete expense?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(expense.description)
                    state.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = viewModel::delete, enabled = !state.busy) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog, enabled = !state.busy) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ExpenseCard(expense: Expense, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(expense.description, style = MaterialTheme.typography.titleMedium)
            Text(formatMoney(expense.amountCents), style = MaterialTheme.typography.titleLarge)
            Text(
                LocalDate.ofEpochDay(expense.epochDay)
                    .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onEdit) { Text("Edit") }
                TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun ExpenseEditor(draft: ExpenseDraft, state: ExpenseScreenState, viewModel: ExpenseViewModel) {
    AlertDialog(
        onDismissRequest = viewModel::dismissDialog,
        title = { Text(if (draft.id == 0L) "Add expense" else "Edit expense") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { viewModel.changeDraft(draft.copy(description = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    enabled = !state.busy,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.amount,
                    onValueChange = { viewModel.changeDraft(draft.copy(amount = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Amount (CAD)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    enabled = !state.busy,
                    singleLine = true,
                )
                OutlinedTextField(
                    value = draft.date,
                    onValueChange = { viewModel.changeDraft(draft.copy(date = it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Date (YYYY-MM-DD)") },
                    enabled = !state.busy,
                    singleLine = true,
                )
                state.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(onClick = viewModel::save, enabled = !state.busy) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = viewModel::dismissDialog, enabled = !state.busy) { Text("Cancel") }
        },
    )
}

private fun formatMoney(cents: Long): String =
    NumberFormat.getCurrencyInstance(Locale.CANADA).format(BigDecimal.valueOf(cents, 2))
