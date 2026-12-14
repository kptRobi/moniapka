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
        MedicationEntity::class, CompletionEntity::class, MetaEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun dao(): PlannerDao

    companion object {
        @Volatile private var instance: PlannerDatabase? = null

        fun get(context: Context): PlannerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, PlannerDatabase::class.java, "planer.db")
                .build().also { instance = it }
        }
    }
}
