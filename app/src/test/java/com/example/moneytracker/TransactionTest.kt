package com.example.moneytracker
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionTest {

    @Test fun incomeTransaction_isCreatedCorrectly() {
        val t = Transaction(amount = 10000.0, type = "INCOME", category = "Salary", date = 1L)
        assertEquals(10000.0, t.amount, 0.001)
        assertEquals("INCOME", t.type)
        assertEquals("Salary", t.category)
    }

    @Test fun expenseTransaction_isCreatedCorrectly() {
        val t = Transaction(amount = 2500.0, type = "EXPENSE", category = "Food", date = 2L)
        assertEquals(2500.0, t.amount, 0.001)
        assertEquals("EXPENSE", t.type)
        assertEquals("Food", t.category)
    }
}55