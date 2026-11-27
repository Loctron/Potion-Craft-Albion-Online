package com.example.potioncalc.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/** price хранится в целых сотых серебра (Long), Double для денег не используется. */
@Entity(tableName = "user_price")
data class UserPriceEntity(
    @PrimaryKey @ColumnInfo(name = "item_id") val itemId: String,
    val price: Long,
)

@Dao
interface UserPriceDao {
    @Query("SELECT * FROM user_price")
    fun observeAll(): Flow<List<UserPriceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserPriceEntity)

    @Query("DELETE FROM user_price WHERE item_id = :itemId")
    suspend fun delete(itemId: String)

    @Query("DELETE FROM user_price")
    suspend fun deleteAll()
}

/** Кэш рыночных цен (целые серебра; даты — миллисекунды UTC). */
@Entity(tableName = "market_price", primaryKeys = ["item_id", "city"])
data class MarketPriceEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    val city: String,
    @ColumnInfo(name = "sell_min") val sellMin: Long,
    @ColumnInfo(name = "sell_min_at") val sellMinAt: Long?,
    @ColumnInfo(name = "buy_max") val buyMax: Long,
    @ColumnInfo(name = "buy_max_at") val buyMaxAt: Long?,
)

@Dao
abstract class MarketPriceDao {
    @Query("SELECT * FROM market_price")
    abstract fun observeAll(): Flow<List<MarketPriceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(rows: List<MarketPriceEntity>)

    @Query("DELETE FROM market_price")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(rows: List<MarketPriceEntity>) {
        deleteAll()
        insertAll(rows)
    }
}

/** Итоги истории продаж: средняя цена сделок и среднее число продаж в день (за неделю). */
@Entity(tableName = "market_history", primaryKeys = ["item_id", "city"])
data class MarketHistoryEntity(
    @ColumnInfo(name = "item_id") val itemId: String,
    val city: String,
    @ColumnInfo(name = "avg_price") val avgPrice: Long,
    @ColumnInfo(name = "daily_sales") val dailySales: Double,
    @ColumnInfo(name = "updated_at") val updatedAt: Long?,
)

@Dao
abstract class MarketHistoryDao {
    @Query("SELECT * FROM market_history")
    abstract fun observeAll(): Flow<List<MarketHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(rows: List<MarketHistoryEntity>)

    @Query("DELETE FROM market_history")
    abstract suspend fun deleteAll()

    @Transaction
    open suspend fun replaceAll(rows: List<MarketHistoryEntity>) {
        deleteAll()
        insertAll(rows)
    }
}

@Database(
    entities = [UserPriceEntity::class, MarketPriceEntity::class, MarketHistoryEntity::class],
    version = 3, exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userPriceDao(): UserPriceDao
    abstract fun marketPriceDao(): MarketPriceDao
    abstract fun marketHistoryDao(): MarketHistoryDao
}

/** Версия 1 → 2: добавляется таблица рынка, цены пользователя сохраняются. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `market_price` (`item_id` TEXT NOT NULL, `city` TEXT NOT NULL, " +
                "`sell_min` INTEGER NOT NULL, `sell_min_at` INTEGER, `buy_max` INTEGER NOT NULL, " +
                "`buy_max_at` INTEGER, PRIMARY KEY(`item_id`, `city`))"
        )
    }
}

/** Версия 2 → 3: добавляется таблица истории продаж; цены пользователя и кэш рынка сохраняются. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `market_history` (`item_id` TEXT NOT NULL, `city` TEXT NOT NULL, " +
                "`avg_price` INTEGER NOT NULL, `daily_sales` REAL NOT NULL, `updated_at` INTEGER, " +
                "PRIMARY KEY(`item_id`, `city`))"
        )
    }
}
