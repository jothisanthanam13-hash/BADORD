package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CustomWorkoutEntity
import com.example.data.model.DiaryEntryEntity
import com.example.data.model.MistakeEntryEntity
import com.example.data.model.WorkoutLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MistakeDao {
    @Query("SELECT * FROM mistake_entries ORDER BY isPinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<MistakeEntryEntity>>

    @Query("SELECT * FROM mistake_entries ORDER BY isPinned DESC, createdAt DESC")
    suspend fun getAllSnapshot(): List<MistakeEntryEntity>

    @Query("SELECT * FROM mistake_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MistakeEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MistakeEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<MistakeEntryEntity>)

    @Update
    suspend fun update(entry: MistakeEntryEntity)

    @Query("UPDATE mistake_entries SET isPinned = 0 WHERE isPinned = 1")
    suspend fun unpinAll()

    @Query("DELETE FROM mistake_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM mistake_entries WHERE isDemo = 1")
    suspend fun deleteDemoEntries()

    @Query("DELETE FROM mistake_entries")
    suspend fun deleteAll()
}

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAll(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries ORDER BY dateIso DESC, updatedAt DESC")
    suspend fun getAllSnapshot(): List<DiaryEntryEntity>

    @Query("SELECT * FROM diary_entries WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): DiaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DiaryEntryEntity>)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM diary_entries WHERE isDemo = 1")
    suspend fun deleteDemoEntries()

    @Query("DELETE FROM diary_entries")
    suspend fun deleteAll()
}

@Dao
interface CustomWorkoutDao {
    @Query("SELECT * FROM custom_workouts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomWorkoutEntity>>

    @Query("SELECT * FROM custom_workouts ORDER BY updatedAt DESC")
    suspend fun getAllSnapshot(): List<CustomWorkoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(workout: CustomWorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(workouts: List<CustomWorkoutEntity>)

    @Query("DELETE FROM custom_workouts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM custom_workouts")
    suspend fun deleteAll()
}

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_logs ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs ORDER BY completedAt DESC")
    suspend fun getAllSnapshot(): List<WorkoutLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: WorkoutLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<WorkoutLogEntity>)

    @Query("DELETE FROM workout_logs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM workout_logs")
    suspend fun deleteAll()
}

@Database(
    entities = [
        MistakeEntryEntity::class,
        DiaryEntryEntity::class,
        CustomWorkoutEntity::class,
        WorkoutLogEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class BadordDatabase : RoomDatabase() {
    abstract fun mistakeDao(): MistakeDao
    abstract fun diaryDao(): DiaryDao
    abstract fun customWorkoutDao(): CustomWorkoutDao
    abstract fun workoutLogDao(): WorkoutLogDao

    companion object {
        @Volatile
        private var INSTANCE: BadordDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mistake_entries ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `diary_entries` (
                        `id` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `sessionType` TEXT NOT NULL,
                        `workedWell` TEXT NOT NULL,
                        `tomorrowTakeaway` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `isDemo` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_workouts` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `focusTag` TEXT NOT NULL,
                        `exercisesJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workout_logs` (
                        `id` TEXT NOT NULL,
                        `routineId` TEXT NOT NULL,
                        `routineName` TEXT NOT NULL,
                        `focusTag` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `effortRating` INTEGER NOT NULL,
                        `completedSets` INTEGER NOT NULL,
                        `totalSets` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mistake_entries ADD COLUMN shuttleLandingZone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE mistake_entries ADD COLUMN landingMode TEXT NOT NULL DEFAULT 'my-side'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mistake_entries ADD COLUMN playerStandingZone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE mistake_entries ADD COLUMN playerStandingX REAL NOT NULL DEFAULT -1.0")
                db.execSQL("ALTER TABLE mistake_entries ADD COLUMN playerStandingY REAL NOT NULL DEFAULT -1.0")
            }
        }

        fun getInstance(context: Context): BadordDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BadordDatabase::class.java,
                    "badord_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
