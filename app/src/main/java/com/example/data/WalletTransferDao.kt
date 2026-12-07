package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletTransferDao {
  @Query("SELECT * FROM wallet_transfers ORDER BY dateIso DESC, createdAt DESC")
  fun observeAllTransfers(): Flow<List<WalletTransferEntity>>

  @Query("SELECT * FROM wallet_transfers ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllTransfersSnapshot(): List<WalletTransferEntity>

  @Query("SELECT * FROM wallet_transfers WHERE id = :id LIMIT 1")
  suspend fun getTransferById(id: Long): WalletTransferEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransfer(transfer: WalletTransferEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllTransfers(transfers: List<WalletTransferEntity>)

  @Update
  suspend fun updateTransfer(transfer: WalletTransferEntity)

  @Query("DELETE FROM wallet_transfers WHERE id = :id")
  suspend fun deleteTransferById(id: Long)

  @Query("DELETE FROM wallet_transfers")
  suspend fun deleteAllTransfers()
}
