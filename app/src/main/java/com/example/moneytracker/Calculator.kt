package com.example.moneytracker

object Calculator {
    fun totalIncome(list: List<Transaction>) =
        list.filter { it.type == "INCOME" }.sumOf { it.amount }

    fun totalExpense(list: List<Transaction>) =
        list.filter { it.type == "EXPENSE" }.sumOf { it.amount }

    fun balance(list: List<Transaction>) =
        totalIncome(list) - totalExpense(list)

    fun unsynced(list: List<Transaction>) =
        list.filter { !it.isSynced }
}