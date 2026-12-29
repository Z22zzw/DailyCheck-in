package com.z22zzw.dailycheckin.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.z22zzw.dailycheckin.data.db.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

data class HabitProgress(
    @Embedded val habit: HabitEntity,
    val totalCount: Int,
    val checkedInToday: Boolean
)

@Dao
interface HabitDao {
    // Observe both tables, including habits that have no check-ins yet.
    @Query(
        """
        SELECT h.*, COUNT(r.id) AS totalCount,
               MAX(CASE WHEN r.date = :today THEN 1 ELSE 0 END) AS checkedInToday
        FROM habits AS h
        LEFT JOIN check_in_records AS r ON r.habit_id = h.id
        WHERE h.is_archived = 0
        GROUP BY h.id
        ORDER BY h.created_at, h.id
        """
    )
    fun observeProgress(today: String): Flow<List<HabitProgress>>

    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY created_at ASC")
    fun getActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE is_archived = 1 ORDER BY created_at ASC")
    fun getArchivedHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getById(id: Long): HabitEntity?

    @Insert
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Query("UPDATE habits SET is_archived = 1 WHERE id = :id")
    suspend fun archive(id: Long)
}
