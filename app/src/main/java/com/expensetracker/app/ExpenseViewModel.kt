package com.expensetracker.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

internal data class ExpenseDraft(
    val id: Long,
    val description: String,
    val amount: String,
    val date: String,
)

internal data class ExpenseScreenState(
    val expenses: List<Expense>? = null,
    val loadError: Boolean = false,
    val draft: ExpenseDraft? = null,
    val pendingDelete: Expense? = null,
    val busy: Boolean = false,
    val actionError: String? = null,
)

internal class ExpenseViewModel(
    application: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(
        application, ExpenseDatabase::class.java, "expenses.db",
    ).build()
    private val dao = database.expenses()
    private val mutableState = MutableStateFlow(ExpenseScreenState())
    val state = mutableState.asStateFlow()
    val selectedMonth = savedState.getStateFlow("selectedMonth", YearMonth.now().toString())

    init {
        loadExpenses()
    }

    fun loadExpenses() {
        mutableState.value = mutableState.value.copy(loadError = false)
        viewModelScope.launch {
            dao.observeAll()
                .catch { mutableState.value = mutableState.value.copy(loadError = true) }
                .collect { mutableState.value = mutableState.value.copy(expenses = it) }
        }
    }

    fun selectMonth(month: YearMonth) {
        savedState["selectedMonth"] = month.toString()
    }

    fun openEditor(month: YearMonth, expense: Expense? = null) {
        val today = LocalDate.now()
        val draft = if (expense == null) {
            val defaultDate = if (YearMonth.from(today) == month) today else month.atDay(1)
            ExpenseDraft(0, "", "", defaultDate.toString())
        } else {
            ExpenseDraft(
                expense.id,
                expense.description,
                BigDecimal.valueOf(expense.amountCents, 2).toPlainString(),
                LocalDate.ofEpochDay(expense.epochDay).toString(),
            )
        }
        mutableState.value = mutableState.value.copy(draft = draft, actionError = null)
    }

    fun changeDraft(draft: ExpenseDraft) {
        mutableState.value = mutableState.value.copy(draft = draft, actionError = null)
    }

    fun confirmDelete(expense: Expense) {
        mutableState.value = mutableState.value.copy(pendingDelete = expense, actionError = null)
    }

    fun dismissDialog() {
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(draft = null, pendingDelete = null, actionError = null)
    }

    fun save() {
        val draft = mutableState.value.draft ?: return
        val description = draft.description.trim()
        val amount = draft.amount.trim().replace(',', '.')
        val cents = if (amount.matches(Regex("[0-9]{1,9}(\\.[0-9]{1,2})?"))) {
            amount.toBigDecimal().movePointRight(2).longValueExact()
        } else {
            0
        }
        val date = try {
            LocalDate.parse(draft.date.trim()).takeIf { it.year in 1..9999 }
        } catch (_: java.time.format.DateTimeParseException) {
            null
        }
        val error = when {
            description.isEmpty() -> "Enter a description."
            cents <= 0 -> "Enter a positive CAD amount with up to two decimal places and nine whole digits."
            date == null -> "Enter a valid date in YYYY-MM-DD format."
            else -> null
        }
        if (error != null || date == null) {
            mutableState.value = mutableState.value.copy(actionError = error)
            return
        }
        val expense = Expense(description, cents, date.toEpochDay(), draft.id)
        writeExpense("Couldn't save the expense. Try again.") {
            if (expense.id == 0L) dao.insert(expense) else dao.update(expense)
            selectMonth(YearMonth.from(date))
        }
    }

    fun delete() {
        val expense = mutableState.value.pendingDelete ?: return
        writeExpense("Couldn't delete the expense. Try again.") {
            dao.delete(expense)
        }
    }

    private fun writeExpense(error: String, write: suspend () -> Unit) {
        if (mutableState.value.busy) return
        mutableState.value = mutableState.value.copy(busy = true, actionError = null)
        viewModelScope.launch {
            try {
                write()
                mutableState.value = mutableState.value.copy(busy = false)
                dismissDialog()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, actionError = error)
            }
        }
    }
}
