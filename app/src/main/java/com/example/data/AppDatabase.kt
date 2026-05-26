package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface AnimalScanDao {
    @Query("SELECT * FROM animal_scans ORDER BY timestamp DESC")
    fun getAllScans(): Flow<List<AnimalScan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(scan: AnimalScan)

    @Delete
    suspend fun deleteScan(scan: AnimalScan)

    @Query("DELETE FROM animal_scans WHERE id = :id")
    suspend fun deleteScanById(id: Int)
}

@Database(entities = [AnimalScan::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun animalScanDao(): AnimalScanDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "animal_classifier_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
