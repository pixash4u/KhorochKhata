package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopCreditDao {
  @Query("SELECT * FROM shops ORDER BY isArchived ASC, createdAt DESC, id DESC")
  fun observeAllShops(): Flow<List<ShopEntity>>

  @Query("SELECT * FROM shops ORDER BY isArchived ASC, createdAt DESC, id DESC")
  suspend fun getAllShopsSnapshot(): List<ShopEntity>

  @Query("SELECT * FROM shops WHERE id = :shopId LIMIT 1")
  suspend fun getShopById(shopId: Long): ShopEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShop(shop: ShopEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShops(shops: List<ShopEntity>)

  @Update
  suspend fun updateShop(shop: ShopEntity)

  @Query("UPDATE shops SET isArchived = :archived WHERE id = :shopId")
  suspend fun setShopArchived(shopId: Long, archived: Boolean)

  @Query("UPDATE shops SET photosJson = :photosJson WHERE id = :shopId")
  suspend fun updateShopPhotos(shopId: Long, photosJson: String)

  @Query("UPDATE shops SET snoozedUntilDateIso = :snoozeUntil WHERE id = :shopId")
  suspend fun updateShopSnooze(shopId: Long, snoozeUntil: String?)

  @Query("UPDATE shops SET lastRemindedKey = :key WHERE id = :shopId")
  suspend fun updateShopLastRemindedKey(shopId: Long, key: String?)

  @Query("DELETE FROM shops WHERE id = :shopId")
  suspend fun deleteShopById(shopId: Long)

  @Query("DELETE FROM shops")
  suspend fun deleteAllShops()

  @Query("SELECT * FROM credit_purchases ORDER BY dateIso DESC, createdAt DESC, id DESC")
  fun observeAllCreditPurchases(): Flow<List<CreditPurchaseEntity>>

  @Query("SELECT * FROM credit_purchases ORDER BY dateIso DESC, createdAt DESC, id DESC")
  suspend fun getAllCreditPurchasesSnapshot(): List<CreditPurchaseEntity>

  @Query("SELECT * FROM credit_purchases WHERE shopId = :shopId ORDER BY dateIso DESC, createdAt DESC, id DESC")
  suspend fun getCreditPurchasesForShopSnapshot(shopId: Long): List<CreditPurchaseEntity>

  @Query("SELECT * FROM credit_purchases WHERE expenseId = :expenseId LIMIT 1")
  suspend fun getCreditPurchaseByExpenseId(expenseId: Long): CreditPurchaseEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCreditPurchase(purchase: CreditPurchaseEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCreditPurchases(purchases: List<CreditPurchaseEntity>)

  @Update
  suspend fun updateCreditPurchase(purchase: CreditPurchaseEntity)

  @Query("DELETE FROM credit_purchases WHERE expenseId = :expenseId")
  suspend fun deleteCreditPurchaseByExpenseId(expenseId: Long)

  @Query("DELETE FROM credit_purchases WHERE shopId = :shopId")
  suspend fun deleteCreditPurchasesByShopId(shopId: Long)

  @Query("DELETE FROM credit_purchases")
  suspend fun deleteAllCreditPurchases()

  @Query("SELECT * FROM credit_purchase_items ORDER BY purchaseId ASC, id ASC")
  fun observeAllCreditPurchaseItems(): Flow<List<CreditPurchaseItemEntity>>

  @Query("SELECT * FROM credit_purchase_items ORDER BY purchaseId ASC, id ASC")
  suspend fun getAllCreditPurchaseItemsSnapshot(): List<CreditPurchaseItemEntity>

  @Query("SELECT * FROM credit_purchase_items WHERE purchaseId = :purchaseId ORDER BY id ASC")
  suspend fun getItemsForPurchaseSnapshot(purchaseId: Long): List<CreditPurchaseItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCreditPurchaseItems(items: List<CreditPurchaseItemEntity>)

  @Query("DELETE FROM credit_purchase_items WHERE purchaseId = :purchaseId")
  suspend fun deleteItemsByPurchaseId(purchaseId: Long)

  @Query(
    "DELETE FROM credit_purchase_items WHERE purchaseId IN (SELECT id FROM credit_purchases WHERE shopId = :shopId)"
  )
  suspend fun deleteItemsByShopId(shopId: Long)

  @Query("DELETE FROM credit_purchase_items")
  suspend fun deleteAllCreditPurchaseItems()

  @Query("SELECT * FROM shop_payments ORDER BY dateIso DESC, createdAt DESC, id DESC")
  fun observeAllShopPayments(): Flow<List<ShopPaymentEntity>>

  @Query("SELECT * FROM shop_payments ORDER BY dateIso DESC, createdAt DESC, id DESC")
  suspend fun getAllShopPaymentsSnapshot(): List<ShopPaymentEntity>

  @Query("SELECT * FROM shop_payments WHERE shopId = :shopId ORDER BY dateIso DESC, createdAt DESC, id DESC")
  suspend fun getPaymentsForShopSnapshot(shopId: Long): List<ShopPaymentEntity>

  @Query("SELECT * FROM shop_payments WHERE id = :paymentId LIMIT 1")
  suspend fun getShopPaymentById(paymentId: Long): ShopPaymentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShopPayment(payment: ShopPaymentEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertShopPayments(payments: List<ShopPaymentEntity>)

  @Update
  suspend fun updateShopPayment(payment: ShopPaymentEntity)

  @Query("DELETE FROM shop_payments WHERE id = :paymentId")
  suspend fun deleteShopPaymentById(paymentId: Long)

  @Query("DELETE FROM shop_payments WHERE shopId = :shopId")
  suspend fun deleteShopPaymentsByShopId(shopId: Long)

  @Query("DELETE FROM shop_payments")
  suspend fun deleteAllShopPayments()
}
