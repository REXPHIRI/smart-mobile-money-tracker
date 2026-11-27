package com.example.moneytracker.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed class SyncResult {
    data class Success(val count: Int) : SyncResult()
    object NothingToSync : SyncResult()
    object NoInternet : SyncResult()
    data class Failed(val reason: String) : SyncResult()
}

class SyncRepository(
    private val dao: TransactionDao,
    private val context: Context
) {
    private val firestore = FirebaseFirestore.getInstance()

    suspend fun sync(): SyncResult = withContext(Dispatchers.IO) { doSync() }

    private suspend fun doSync(): SyncResult {
        // Each user's data is saved under their own account
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return SyncResult.Failed("Please log in again to sync")

        val pending = dao.getUnsynced()
        if (pending.isEmpty()) return SyncResult.NothingToSync
        if (!isOnline()) return SyncResult.NoInternet

        return try {
            // Firestore allows 500 writes per batch; stay below that.
            pending.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { t ->
                    val doc = firestore.collection("users").document(uid)
                        .collection("transactions").document(t.id.toString())
                    batch.set(
                        doc,
                        mapOf(
                            "id" to t.id,
                            "amount" to t.amount,
                            "isIncome" to t.isIncome,
                            "category" to t.category,
                            "date" to t.date
                        )
                    )
                }
                // If the connection drops mid-way this fails instead of waiting forever.
                withTimeout(20_000) { batch.commit().awaitResult() }
            }
            pending.forEach { dao.update(it.copy(synced = true)) }
            SyncResult.Success(pending.size)
        } catch (e: Exception) {
            SyncResult.Failed(e.message ?: "Unknown error")
        }
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}