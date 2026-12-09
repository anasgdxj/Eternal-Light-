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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Entity(
    tableName = "quran_tafsir_cache",
    primaryKeys = ["surahId", "ayahNumber"]
)
data class QuranTafsirCacheEntity(
    val surahId: Int,
    val ayahNumber: Int,
    val tafsirText: String,
    val footnotes: String,
    val sourceVersion: String,
    val cachedAtMillis: Long
)

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    fun observeEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    suspend fun getAllEntriesSnapshot(): List<JournalEntryEntity>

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

@Dao
interface QuranTafsirDao {
    @Query("SELECT * FROM quran_tafsir_cache WHERE surahId = :surahId ORDER BY ayahNumber ASC")
    suspend fun getSurahTafsir(surahId: Int): List<QuranTafsirCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun cacheSurahTafsir(items: List<QuranTafsirCacheEntity>)

    @Query("DELETE FROM quran_tafsir_cache WHERE surahId = :surahId")
    suspend fun deleteSurahTafsir(surahId: Int)
}

@Database(
    entities = [
        JournalEntryEntity::class,
        DailyWirdCompletionEntity::class,
        KnowledgeBookmarkEntity::class,
        QuranTafsirCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun wirdDao(): WirdDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun quranTafsirDao(): QuranTafsirDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quran_tafsir_cache` (
                        `surahId` INTEGER NOT NULL,
                        `ayahNumber` INTEGER NOT NULL,
                        `tafsirText` TEXT NOT NULL,
                        `footnotes` TEXT NOT NULL,
                        `sourceVersion` TEXT NOT NULL,
                        `cachedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`surahId`, `ayahNumber`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: NoorDatabase? = null

        fun getInstance(context: Context): NoorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NoorDatabase::class.java,
                    "noor_al_abad.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build().also { INSTANCE = it }
            }
        }
    }
}
