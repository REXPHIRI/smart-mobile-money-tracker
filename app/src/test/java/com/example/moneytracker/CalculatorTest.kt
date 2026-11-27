package com.example.moneytracker

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorTest {

    private val list = listOf(
        Transaction(amount = 10000.0, type = "INCOME", category = "Salary", date = 1L),
        Transaction(amount = 2500.0, type = "EXPENSE", category = "Food", date = 2L),
        Transaction(amount = 1000.0, type = "EXPENSE", category = "Airtime", date = 3L)
    )

    @Test fun totalIncome_isCorrect() =
        assertEquals(10000.0, Calculator.totalIncome(list), 0.001)

    @Test fun totalExpense_isCorrect() =
        assertEquals(3500.0, Calculator.totalExpense(list), 0.001)

    @Test fun balance_isIncomeMinusExpense() =
        assertEquals(6500.0, Calculator.balance(list), 0.001)

    @Test fun emptyList_balanceIsZero() =
        assertEquals(0.0, Calculator.balance(emptyList()), 0.001)

    @Test fun newTransactions_areUnsynced() =
        assertEquals(3, Calculator.unsynced(list).size)
}