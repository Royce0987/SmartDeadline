package com.kurosaki.smartdeadline.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeadlineDao {
    @Query("SELECT * FROM deadlines ORDER BY isCompleted ASC, createdAt DESC")
    fun getAllDeadlines(): Flow<List<Deadline>>

    @Query("SELECT * FROM deadlines WHERE isCompleted = 0")
    suspend fun getPendingDeadlinesList(): List<Deadline>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(deadline: Deadline)

    @Update
    suspend fun update(deadline: Deadline)

    @Delete
    suspend fun delete(deadline: Deadline)
}
