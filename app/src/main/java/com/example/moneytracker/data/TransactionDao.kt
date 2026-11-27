package com.example.moneytracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY id DESC")
    fun getAll(): Flow<List<Transaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(transaction: Transaction): Long

    @Delete
    fun delete(transaction: Transaction): Int

    @Query("SELECT * FROM transactions WHERE synced = 0")
    fun getUnsynced(): List<Transaction>

    @Update
    fun update(transaction: Transaction): Int
}