package com.digistudio.exammanta.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [StudentEntity::class, CheatLogEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class ExamDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun cheatLogDao(): CheatLogDao

    companion object {
        @Volatile
        private var INSTANCE: ExamDatabase? = null

        fun getInstance(context: Context): ExamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExamDatabase::class.java,
                    "examguard_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun defaultSeedStudents(): List<StudentEntity> = listOf(
            StudentEntity(
                nis = "240101",
                name = "Ahmad Fauzi Pratama",
                gradeLevel = "X",
                className = "X-A",
                gender = "Laki-laki",
                seatNumber = "R.01 / Absen 01",
            ),
            StudentEntity(
                nis = "240102",
                name = "Siti Nur Aisyah",
                gradeLevel = "X",
                className = "X-B",
                gender = "Perempuan",
                seatNumber = "R.01 / Absen 14",
            ),
            StudentEntity(
                nis = "230201",
                name = "Muhammad Rizky Ramadhan",
                gradeLevel = "XI",
                className = "XI IPA 1",
                gender = "Laki-laki",
                seatNumber = "R.04 / Absen 07",
            ),
            StudentEntity(
                nis = "230202",
                name = "Nadia Putri Khairunnisa",
                gradeLevel = "XI",
                className = "XI IPS 2",
                gender = "Perempuan",
                seatNumber = "R.05 / Absen 19",
            ),
            StudentEntity(
                nis = "220301",
                name = "Bagus Setiawan Wijaya",
                gradeLevel = "XII",
                className = "XII IPA 1",
                gender = "Laki-laki",
                seatNumber = "R.08 / Absen 03",
            ),
            StudentEntity(
                nis = "220302",
                name = "Zahra Amalia Fitriani",
                gradeLevel = "XII",
                className = "XII Keagamaan",
                gender = "Perempuan",
                seatNumber = "R.09 / Absen 11",
            ),
        )
    }
}
