package pl.moniapka.planer.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Dao
interface PlannerDao {
    @Query("SELECT * FROM fixed_event") fun fixedEvents(): Flow<List<FixedEventEntity>>
    @Query("SELECT * FROM weekly_event") fun weeklyEvents(): Flow<List<WeeklyEventEntity>>
    @Query("SELECT * FROM weekly_event") suspend fun weeklyOnce(): List<WeeklyEventEntity>
    @Query("DELETE FROM weekly_event WHERE id = :id") suspend fun deleteWeekly(id: String)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: WeeklyEventEntity)
    @Query("SELECT * FROM fixed_event") suspend fun fixedEventsOnce(): List<FixedEventEntity>
    @Query("SELECT * FROM goal") suspend fun goalsOnce(): List<GoalEntity>
    @Query("SELECT * FROM proposal ORDER BY createdAt") fun proposals(): Flow<List<ProposalEntity>>
    @Query("SELECT * FROM proposal WHERE id = :id") suspend fun proposal(id: String): ProposalEntity?
    @Query("DELETE FROM proposal WHERE id = :id") suspend fun deleteProposal(id: String)
    @Query("DELETE FROM fixed_event WHERE id = :id") suspend fun deleteFixedEvent(id: String)
    @Query("DELETE FROM goal WHERE id = :id") suspend fun deleteGoal(id: String)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: ProposalEntity)
    @Query("SELECT * FROM goal") fun goals(): Flow<List<GoalEntity>>
    @Query("SELECT * FROM chore") fun chores(): Flow<List<ChoreEntity>>
    @Query("SELECT * FROM medication ORDER BY time") fun medications(): Flow<List<MedicationEntity>>
    @Query("SELECT * FROM medication") suspend fun medicationsOnce(): List<MedicationEntity>
    @Query("SELECT * FROM medication WHERE id = :id") suspend fun medication(id: String): MedicationEntity?
    @Query("SELECT `key` FROM completion WHERE date = :date") fun completions(date: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: FixedEventEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: GoalEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: ChoreEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: MedicationEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: CompletionEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: MetaEntity)

    @Delete suspend fun delete(e: MedicationEntity)
    @Delete suspend fun delete(e: CompletionEntity)
    @Query("SELECT value FROM meta WHERE name = :name") suspend fun meta(name: String): String?
}

@Database(
    entities = [
        FixedEventEntity::class, GoalEntity::class, ChoreEntity::class,
        MedicationEntity::class, CompletionEntity::class, MetaEntity::class, ProposalEntity::class, WeeklyEventEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun dao(): PlannerDao

    companion object {
        /** Migracje zachowują dane użytkownika; nigdy nie używamy migracji destrukcyjnej. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `proposal` (`id` TEXT NOT NULL, `source` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `payload` TEXT NOT NULL, PRIMARY KEY(`id`))")
            }
        }
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `weekly_event` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `day` INTEGER NOT NULL, `start` INTEGER NOT NULL, `end` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            }
        }
        val MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        @Volatile private var instance: PlannerDatabase? = null

        fun get(context: Context): PlannerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, PlannerDatabase::class.java, "planer.db")
                .addMigrations(*MIGRATIONS).build().also { instance = it }
        }
    }
}
