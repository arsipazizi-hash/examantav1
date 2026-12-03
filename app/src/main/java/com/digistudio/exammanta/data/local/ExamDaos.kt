package com.digistudio.exammanta.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY gradeLevel ASC, className ASC, name ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE nis = :nis LIMIT 1")
    suspend fun findByNis(nis: String): StudentEntity?

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countStudents(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(students: List<StudentEntity>)

    @Query("DELETE FROM students WHERE nis = :nis")
    suspend fun deleteByNis(nis: String)

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}

@Dao
interface CheatLogDao {
    @Query("SELECT * FROM cheat_logs ORDER BY timestamp DESC")
    fun observeAllLogs(): Flow<List<CheatLogEntity>>

    @Query("SELECT * FROM cheat_logs WHERE synced = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedLogs(): List<CheatLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: CheatLogEntity): Long

    @Query("UPDATE cheat_logs SET synced = 1 WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<Long>)

    @Query("DELETE FROM cheat_logs")
    suspend fun clearAllLogs()
}
