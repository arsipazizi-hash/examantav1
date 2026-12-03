package com.digistudio.exammanta.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val nis: String,
    val name: String,
    val gradeLevel: String,
    val className: String,
    val gender: String = "Laki-laki",
    val seatNumber: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cheat_logs")
data class CheatLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val nis: String,
    val studentName: String,
    val className: String,
    val roomInfo: String = "",
    val violationType: String,
    val severity: String,
    val details: String,
    val examMode: String,
    val synced: Boolean = false,
)
