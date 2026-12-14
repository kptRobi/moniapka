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
        MedicationEntity::class, CompletionEntity::class, MetaEntity::class, ProposalEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun dao(): PlannerDao

    companion object {
        @Volatile private var instance: PlannerDatabase? = null

        fun get(context: Context): PlannerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, PlannerDatabase::class.java, "planer.db")
                .fallbackToDestructiveMigrationFrom(1).build().also { instance = it }
        }
    }
}
