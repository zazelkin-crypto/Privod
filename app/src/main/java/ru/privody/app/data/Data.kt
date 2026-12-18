package ru.privody.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

enum class Status(val label: String) {
    RECEIVED("Получен"),
    IN_PROGRESS("В работе"),
    DONE("Исполнен"),
    FAILED("Не исполнен");

    val isOpen: Boolean get() = this == RECEIVED || this == IN_PROGRESS

    companion object {
        fun from(name: String): Status = entries.firstOrNull { it.name == name } ?: RECEIVED
    }
}

@Entity(tableName = "privody")
data class Privod(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fio: String,
    val court: String = "",
    val caseNumber: String = "",
    val address: String = "",
    val receivedDate: Long,
    val hearingDate: Long? = null,
    val status: String = Status.RECEIVED.name,
    val note: String = ""
)

@Dao
interface PrivodDao {
    @Query("SELECT * FROM privody ORDER BY receivedDate DESC, id DESC")
    fun observeAll(): Flow<List<Privod>>

    @Query("SELECT * FROM privody ORDER BY receivedDate DESC, id DESC")
    suspend fun getAll(): List<Privod>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(p: Privod): Long

    @Delete
    suspend fun delete(p: Privod)
}

@Database(entities = [Privod::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): PrivodDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "privody.db"
                ).build().also { instance = it }
            }
    }
}
