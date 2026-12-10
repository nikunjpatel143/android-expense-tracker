package com.expensetracker.app

import java.time.YearMonth

internal fun expensesForMonth(expenses: List<Expense>, month: YearMonth): List<Expense> {
    val firstDay = month.atDay(1).toEpochDay()
    val lastDay = month.atEndOfMonth().toEpochDay()
    return expenses.filter { it.epochDay in firstDay..lastDay }
}

internal fun monthlyTotalCents(expenses: List<Expense>, month: YearMonth): Long =
    expensesForMonth(expenses, month).sumOf { it.amountCents }
