package com.expensetracker.app

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthlyExpensesTest {
    @Test
    fun emptyMonthTotalsZero() {
        assertEquals(0L, monthlyTotalCents(emptyList(), YearMonth.of(2024, 2)))
    }

    @Test
    fun totalIncludesFirstAndLastDayOfLeapMonth() {
        val expenses = listOf(
            expense("2024-01-31", 900),
            expense("2024-02-01", 10),
            expense("2024-02-29", 20),
            expense("2024-03-01", 800),
        )

        assertEquals(30L, monthlyTotalCents(expenses, YearMonth.of(2024, 2)))
    }

    @Test
    fun identicalMonthsInDifferentYearsStaySeparate() {
        val expenses = listOf(expense("2024-12-31", 125), expense("2025-12-31", 450))

        assertEquals(125L, monthlyTotalCents(expenses, YearMonth.of(2024, 12)))
        assertEquals(450L, monthlyTotalCents(expenses, YearMonth.of(2025, 12)))
        assertEquals(0L, monthlyTotalCents(expenses, YearMonth.of(2025, 1)))
    }

    @Test
    fun movingAnExpenseAndDeletingOneChangesEachMonthTotal() {
        val original = expense("2025-01-31", 140)
        val deleted = expense("2025-01-20", 310)
        val existing = expense("2025-02-12", 55)
        val january = YearMonth.of(2025, 1)
        val february = YearMonth.of(2025, 2)

        assertEquals(450L, monthlyTotalCents(listOf(original, deleted), january))

        val updated = original.copy(
            amountCents = 175,
            epochDay = LocalDate.parse("2025-02-01").toEpochDay(),
        )
        val savedExpenses = listOf(updated, existing)
        assertEquals(0L, monthlyTotalCents(savedExpenses, january))
        assertEquals(230L, monthlyTotalCents(savedExpenses, february))
    }

    private fun expense(date: String, cents: Long) =
        Expense(description = "Sample", amountCents = cents, epochDay = LocalDate.parse(date).toEpochDay())
}
