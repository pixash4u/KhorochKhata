package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
  @Query("SELECT * FROM wallets ORDER BY isArchived ASC, sortOrder ASC, id ASC")
  fun observeAllWallets(): Flow<List<WalletEntity>>

  @Query("SELECT * FROM wallets ORDER BY isArchived ASC, sortOrder ASC, id ASC")
  suspend fun getAllWalletsSnapshot(): List<WalletEntity>

  @Query("SELECT * FROM wallets WHERE id = :id LIMIT 1")
  suspend fun getWalletById(id: Long): WalletEntity?

  @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM wallets")
  suspend fun getMaxSortOrder(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertWallet(wallet: WalletEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllWallets(wallets: List<WalletEntity>)

  @Update
  suspend fun updateWallet(wallet: WalletEntity)

  @Query("UPDATE wallets SET sortOrder = :sortOrder WHERE id = :walletId")
  suspend fun updateSortOrder(walletId: Long, sortOrder: Int)

  @Query("UPDATE wallets SET isArchived = :archived WHERE id = :walletId")
  suspend fun setArchived(walletId: Long, archived: Boolean)

  @Query("DELETE FROM wallets WHERE id = :walletId")
  suspend fun deleteWalletById(walletId: Long)

  @Query("DELETE FROM wallets")
  suspend fun deleteAllWallets()
}
