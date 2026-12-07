package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {
  @Query("SELECT * FROM debts ORDER BY isSettled ASC, dateIso DESC, createdAt DESC")
  fun observeAllDebts(): Flow<List<DebtEntity>>

  @Query("SELECT * FROM debts ORDER BY isSettled ASC, dateIso DESC, createdAt DESC")
  suspend fun getAllDebtsSnapshot(): List<DebtEntity>

  @Query("SELECT * FROM debts WHERE id = :id LIMIT 1")
  suspend fun getDebtById(id: Long): DebtEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDebt(debt: DebtEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllDebts(debts: List<DebtEntity>)

  @Update
  suspend fun updateDebt(debt: DebtEntity)

  @Query("DELETE FROM debts WHERE id = :debtId")
  suspend fun deleteDebtById(debtId: Long)

  @Query("DELETE FROM debts")
  suspend fun deleteAllDebts()

  @Query("SELECT * FROM debt_payments ORDER BY dateIso DESC, createdAt DESC")
  fun observeAllPayments(): Flow<List<DebtPaymentEntity>>

  @Query("SELECT * FROM debt_payments ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getAllPaymentsSnapshot(): List<DebtPaymentEntity>

  @Query("SELECT * FROM debt_payments WHERE debtId = :debtId ORDER BY dateIso DESC, createdAt DESC")
  suspend fun getPaymentsForDebtSnapshot(debtId: Long): List<DebtPaymentEntity>

  @Query("SELECT * FROM debt_payments WHERE id = :id LIMIT 1")
  suspend fun getPaymentById(id: Long): DebtPaymentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPayment(payment: DebtPaymentEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAllPayments(payments: List<DebtPaymentEntity>)

  @Update
  suspend fun updatePayment(payment: DebtPaymentEntity)

  @Query("DELETE FROM debt_payments WHERE id = :paymentId")
  suspend fun deletePaymentById(paymentId: Long)

  @Query("DELETE FROM debt_payments WHERE debtId = :debtId")
  suspend fun deletePaymentsForDebt(debtId: Long)

  @Query("DELETE FROM debt_payments")
  suspend fun deleteAllPayments()
}
