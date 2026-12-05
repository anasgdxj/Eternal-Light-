package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val moodKey: String,
    val hijriDate: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_wird_completions", primaryKeys = ["dateKey", "habitId"])
data class DailyWirdCompletionEntity(
    val dateKey: String,
    val habitId: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "knowledge_bookmarks")
data class KnowledgeBookmarkEntity(
    @PrimaryKey val entryId: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    fun observeEntries(): Flow<List<JournalEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WirdDao {
    @Query("SELECT habitId FROM daily_wird_completions WHERE dateKey = :dateKey")
    fun observeCompletedHabitIds(dateKey: String): Flow<List<String>>

    @Query("SELECT COUNT(DISTINCT dateKey) FROM daily_wird_completions")
    fun observeActiveDaysCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markCompleted(item: DailyWirdCompletionEntity)

    @Query("DELETE FROM daily_wird_completions WHERE dateKey = :dateKey AND habitId = :habitId")
    suspend fun unmarkCompleted(dateKey: String, habitId: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT entryId FROM knowledge_bookmarks")
    fun observeBookmarkedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: KnowledgeBookmarkEntity)

    @Query("DELETE FROM knowledge_bookmarks WHERE entryId = :entryId")
    suspend fun removeBookmark(entryId: String)
}

@Database(
    entities = [
        JournalEntryEntity::class,
        DailyWirdCompletionEntity::class,
        KnowledgeBookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun wirdDao(): WirdDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        @Volatile
        private var INSTANCE: NoorDatabase? = null

        fun getInstance(context: Context): NoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_al_abad.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
