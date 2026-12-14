package pl.moniapka.planer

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

/** Odhaczenie pozycji planu: klucz to dzień + id źródła + godzina startu (ISO, np. 2026-12-14|sprzatanie|960). */
@Entity(tableName = "completion")
data class CompletionEntity(@PrimaryKey val key: String)

@Dao
interface CompletionDao {
    @Query("SELECT `key` FROM completion")
    fun observeKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: CompletionEntity)

    @Query("DELETE FROM completion WHERE `key` = :key")
    suspend fun delete(key: String)
}

@Database(entities = [CompletionEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun completionDao(): CompletionDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "planer.db").build()
    }
}
