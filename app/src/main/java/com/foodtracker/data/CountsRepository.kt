package com.foodtracker.data

import com.foodtracker.core.Category
import com.foodtracker.core.Counts
import com.foodtracker.core.dateFromKey
import com.foodtracker.core.toKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** A change that was just made, kept so it can be undone. */
data class CountChange(val date: LocalDate, val category: Category, val old: Int, val new: Int)

class CountsRepository(private val dao: DayCountDao) {

    /** All logged days. Days that are missing are zero days. */
    val allCounts: Flow<Map<LocalDate, Counts>> = dao.observeAll().map { rows ->
        val out = HashMap<LocalDate, Counts>()
        for (row in rows) {
            val category = Category.fromKey(row.category) ?: continue
            val date = runCatching { dateFromKey(row.date) }.getOrNull() ?: continue
            val c = out[date] ?: Counts.ZERO
            out[date] = when (category) {
                Category.SNACKS -> c.copy(snacks = row.count)
                Category.EATING_OUT -> c.copy(eatingOut = row.count)
            }
        }
        out
    }

    suspend fun change(date: LocalDate, category: Category, delta: Int): CountChange {
        val (old, new) = dao.change(date.toKey(), category.key, delta)
        return CountChange(date, category, old, new)
    }

    suspend fun set(date: LocalDate, category: Category, count: Int) {
        dao.upsert(DayCountEntity(date.toKey(), category.key, count.coerceAtLeast(0)))
    }

    suspend fun isEmpty(): Boolean = dao.nonZeroRows() == 0

    suspend fun replaceAll(data: Map<LocalDate, Counts>) {
        val rows = data.flatMap { (date, c) ->
            listOf(
                DayCountEntity(date.toKey(), Category.SNACKS.key, c.snacks),
                DayCountEntity(date.toKey(), Category.EATING_OUT.key, c.eatingOut),
            )
        }.filter { it.count > 0 }
        dao.replaceAll(rows)
    }

    suspend fun clear() = dao.clear()
}
