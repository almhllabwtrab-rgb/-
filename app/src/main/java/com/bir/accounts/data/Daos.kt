package com.bir.accounts.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import net.sqlcipher.database.SupportFactory

data class FarmerBalance(val id: Long, val name: String, val phone: String, val remaining: Long)

data class IrrRow(
    val id: Long, val farmerId: Long, val farmerName: String, val type: Int, val date: Long,
    val minutes: Long, val ajalCount: Int, val total: Long, val paid: Long
)

@Dao
interface FarmerDao {
    @Insert suspend fun insert(f: Farmer): Long
    @Update suspend fun update(f: Farmer)
    @Delete suspend fun delete(f: Farmer)

    @Query("SELECT * FROM farmers WHERE id = :id")
    suspend fun get(id: Long): Farmer?

    @Query(
        """SELECT f.id AS id, f.name AS name, f.phone AS phone,
        f.openingBalance
          + COALESCE((SELECT SUM(total - paid) FROM irrigations WHERE farmerId = f.id), 0)
          - COALESCE((SELECT SUM(amount) FROM payments WHERE farmerId = f.id), 0) AS remaining
        FROM farmers f ORDER BY f.name"""
    )
    fun observeBalances(): Flow<List<FarmerBalance>>
}

@Dao
interface IrrigationDao {
    @Insert suspend fun insert(i: Irrigation): Long
    @Query("DELETE FROM irrigations WHERE id = :id") suspend fun deleteById(id: Long)

    @Query("SELECT * FROM irrigations WHERE farmerId = :farmerId ORDER BY date DESC")
    fun observeFor(farmerId: Long): Flow<List<Irrigation>>

    @Query("SELECT * FROM irrigations WHERE farmerId = :farmerId ORDER BY date")
    suspend fun listFor(farmerId: Long): List<Irrigation>

    @Query(
        """SELECT i.id AS id, i.farmerId AS farmerId, f.name AS farmerName, i.type AS type, i.date AS date,
        i.minutes AS minutes, i.ajalCount AS ajalCount, i.total AS total, i.paid AS paid
        FROM irrigations i JOIN farmers f ON f.id = i.farmerId
        WHERE i.type = :type ORDER BY i.date DESC LIMIT 200"""
    )
    fun observeRows(type: Int): Flow<List<IrrRow>>

    @Query("SELECT COALESCE(SUM(minutes),0) FROM irrigations WHERE type = 0 AND date BETWEEN :f AND :t")
    suspend fun minutesBetween(f: Long, t: Long): Long

    @Query("SELECT COALESCE(SUM(total),0) FROM irrigations WHERE type = :type AND date BETWEEN :f AND :t")
    suspend fun valueBetween(type: Int, f: Long, t: Long): Long

    @Query("SELECT COALESCE(SUM(ajalCount),0) FROM irrigations WHERE type = 1 AND date BETWEEN :f AND :t")
    suspend fun ajalBetween(f: Long, t: Long): Long

    @Query("SELECT COALESCE(SUM(paid),0) FROM irrigations WHERE date BETWEEN :f AND :t")
    suspend fun paidBetween(f: Long, t: Long): Long
}

@Dao
interface PaymentDao {
    @Insert suspend fun insert(p: Payment): Long
    @Query("DELETE FROM payments WHERE id = :id") suspend fun deleteById(id: Long)

    @Query("SELECT * FROM payments WHERE farmerId = :farmerId ORDER BY date DESC")
    fun observeFor(farmerId: Long): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE farmerId = :farmerId ORDER BY date")
    suspend fun listFor(farmerId: Long): List<Payment>

    @Query("SELECT COALESCE(SUM(amount),0) FROM payments WHERE date BETWEEN :f AND :t")
    suspend fun sumBetween(f: Long, t: Long): Long
}

@Dao
interface WageDao {
    @Insert suspend fun insert(w: Wage): Long
    @Update suspend fun update(w: Wage)
    @Delete suspend fun delete(w: Wage)

    @Query("SELECT * FROM wages ORDER BY date DESC")
    fun observeAll(): Flow<List<Wage>>

    @Query("SELECT COALESCE(SUM(amount),0) FROM wages WHERE date BETWEEN :f AND :t")
    suspend fun amountBetween(f: Long, t: Long): Long

    @Query("SELECT COALESCE(SUM(received),0) FROM wages WHERE date BETWEEN :f AND :t")
    suspend fun receivedBetween(f: Long, t: Long): Long
}

@Database(
    entities = [Farmer::class, Irrigation::class, Payment::class, Wage::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun farmerDao(): FarmerDao
    abstract fun irrigationDao(): IrrigationDao
    abstract fun paymentDao(): PaymentDao
    abstract fun wageDao(): WageDao

    companion object {
        /** قاعدة بيانات مشفرة بـ SQLCipher، والعبارة السرية مخزنة في EncryptedSharedPreferences. */
        fun create(ctx: Context, passphrase: ByteArray): AppDatabase =
            Room.databaseBuilder(ctx, AppDatabase::class.java, "wells.db")
                .openHelperFactory(SupportFactory(passphrase))
                .build()
    }
}
