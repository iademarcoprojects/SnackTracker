package com.foodtracker.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** One row per day per category: day_counts(date 'YYYY-MM-DD', category, count). */
@Entity(tableName = "day_counts", primaryKeys = ["date", "category"])
data class DayCountEntity(
    val date: String,
    val category: String,
    val count: Int,
)

@Dao
abstract class DayCountDao {
    @Query("SELECT * FROM day_counts")
    abstract fun observeAll(): Flow<List<DayCountEntity>>

    @Query("SELECT count FROM day_counts WHERE date = :date AND category = :category")
    abstract suspend fun get(date: String, category: String): Int?

    @Upsert
    abstract suspend fun upsert(row: DayCountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(rows: List<DayCountEntity>)

    @Query("DELETE FROM day_counts")
    abstract suspend fun clear()

    @Query("SELECT COUNT(*) FROM day_counts WHERE count > 0")
    abstract suspend fun nonZeroRows(): Int

    /** Adds [delta] (never going below 0) and returns the (old, new) counts. */
    @Transaction
    open suspend fun change(date: String, category: String, delta: Int): Pair<Int, Int> {
        val old = get(date, category) ?: 0
        val new = (old + delta).coerceAtLeast(0)
        if (new != old) upsert(DayCountEntity(date, category, new))
        return old to new
    }

    @Transaction
    open suspend fun replaceAll(rows: List<DayCountEntity>) {
        clear()
        insertAll(rows)
    }
}

@Database(entities = [DayCountEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dayCounts(): DayCountDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "food_tracker.db").build()
    }
}
