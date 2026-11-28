package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_history")
data class SaveHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val sha256Prefix: String,
    val fileSizeBytes: Long,
    val compressionType: String,
    val validationStatus: String,
    val playerCount: Int,
    val clubCount: Int,
    val staffCount: Int,
    val actionType: String, // IMPORTED, EXPORTED, BACKUP_RESTORED
    val timestampMillis: Long
)

@Entity(tableName = "edit_logs")
data class EditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saveFileName: String,
    val entityCategory: String,
    val entityName: String,
    val fieldLabel: String,
    val originalValue: String,
    val newValue: String,
    val binaryOffsetDesc: String,
    val timestampMillis: Long
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM save_history ORDER BY timestampMillis DESC LIMIT 30")
    fun observeSaveHistory(): Flow<List<SaveHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaveHistory(entry: SaveHistoryEntity)

    @Query("SELECT * FROM edit_logs ORDER BY timestampMillis DESC LIMIT 100")
    fun observeEditLogs(): Flow<List<EditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEditLog(log: EditLogEntity)

    @Query("DELETE FROM edit_logs")
    suspend fun clearEditLogs()
}

@Database(
    entities = [SaveHistoryEntity::class, EditLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
}
