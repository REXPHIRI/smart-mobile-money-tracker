package com.example.moneytracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneytracker.data.AppDatabase
import com.example.moneytracker.data.SyncRepository
import com.example.moneytracker.data.SyncResult
import com.example.moneytracker.data.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TransactionViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).transactionDao()
    private val syncRepo = SyncRepository(dao, application)

    val transactions: StateFlow<List<Transaction>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isSyncing = MutableStateFlow(false)
    val syncMessage = MutableStateFlow<String?>(null)

    fun add(transaction: Transaction) {
        viewModelScope.launch(Dispatchers.IO) { dao.insert(transaction) }
    }

    fun delete(transaction: Transaction) {
        viewModelScope.launch(Dispatchers.IO) { dao.delete(transaction) }
    }

    fun sync() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncMessage.value = when (val result = syncRepo.sync()) {
                is SyncResult.Success -> "${result.count} transaction(s) synced to the cloud"
                SyncResult.NothingToSync -> "Everything is already synced"
                SyncResult.NoInternet -> "No internet connection. Try again when you are online."
                is SyncResult.Failed -> "Sync failed: ${result.reason}"
            }
            isSyncing.value = false
        }
    }

    fun clearSyncMessage() {
        syncMessage.value = null
    }
}