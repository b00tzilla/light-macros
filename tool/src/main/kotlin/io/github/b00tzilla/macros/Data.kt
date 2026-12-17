package io.github.b00tzilla.macros

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Calories and the three macros, in kcal and grams. */
data class Macros(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
) {
    operator fun plus(other: Macros) = Macros(
        kcal + other.kcal,
        protein + other.protein,
        carbs + other.carbs,
        fat + other.fat,
    )

    operator fun times(factor: Double) = Macros(
        kcal * factor,
        protein * factor,
        carbs * factor,
        fat * factor,
    )
}

/** One logged food. Totals are stored, already multiplied by the amount eaten. */
@Entity(tableName = "food_entries", indices = [Index("day"), Index("synced_at")])
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Local date the food was eaten, ISO yyyy-MM-dd. */
    val day: String,
    val name: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val barcode: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    /** When this entry was handed to Apple Health, or null if it has not been yet. */
    @ColumnInfo(name = "synced_at") val syncedAt: Long? = null,
) {
    val macros: Macros get() = Macros(kcal, protein, carbs, fat)
}

/** The latest version of a food the user has logged before, for quick re-logging. */
data class RecentFood(
    val name: String,
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val barcode: String?,
)

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entries WHERE day = :day ORDER BY created_at")
    fun entriesForDay(day: String): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entries WHERE id = :id")
    suspend fun get(id: Long): FoodEntry?

    @Insert
    suspend fun insert(entry: FoodEntry): Long

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM food_entries WHERE synced_at IS NULL ORDER BY day, created_at")
    suspend fun unsynced(): List<FoodEntry>

    @Query("UPDATE food_entries SET synced_at = :now WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<Long>, now: Long)

    @Query(
        "SELECT name, kcal, protein, carbs, fat, barcode FROM food_entries " +
            "WHERE id IN (SELECT MAX(id) FROM food_entries GROUP BY name COLLATE NOCASE) " +
            "ORDER BY id DESC LIMIT :limit"
    )
    suspend fun recentFoods(limit: Int): List<RecentFood>
}

@Database(entities = [FoodEntry::class], version = 1, exportSchema = false)
abstract class MacrosDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
}

class FoodRepository private constructor(database: MacrosDatabase) {
    private val dao = database.foodDao()

    fun entriesForDay(day: String): Flow<List<FoodEntry>> = dao.entriesForDay(day)

    suspend fun get(id: Long): FoodEntry? = dao.get(id)

    suspend fun log(name: String, macros: Macros, barcode: String?, day: String = today()): Long =
        dao.insert(
            FoodEntry(
                day = day,
                name = name.trim().ifEmpty { "Food" },
                kcal = macros.kcal,
                protein = macros.protein,
                carbs = macros.carbs,
                fat = macros.fat,
                barcode = barcode,
            )
        )

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun unsynced(): List<FoodEntry> = dao.unsynced()

    suspend fun markSynced(ids: List<Long>) = dao.markSynced(ids, System.currentTimeMillis())

    suspend fun recentFoods(limit: Int = 30): List<RecentFood> = dao.recentFoods(limit)

    companion object {
        const val DATABASE_NAME = "macros.db"

        @Volatile
        private var instance: FoodRepository? = null

        fun getInstance(databaseProvider: () -> MacrosDatabase): FoodRepository =
            instance ?: synchronized(this) {
                instance ?: FoodRepository(databaseProvider()).also { instance = it }
            }
    }
}

fun today(): String = LocalDate.now().toString()

/** Daily targets, kept in the tool's DataStore. */
class TargetsStore(private val dataStore: DataStore<Preferences>) {
    val targets: Flow<Macros> = dataStore.data.map { prefs ->
        Macros(
            kcal = prefs[KCAL] ?: DEFAULT.kcal,
            protein = prefs[PROTEIN] ?: DEFAULT.protein,
            carbs = prefs[CARBS] ?: DEFAULT.carbs,
            fat = prefs[FAT] ?: DEFAULT.fat,
        )
    }

    suspend fun save(targets: Macros) {
        dataStore.edit { prefs ->
            prefs[KCAL] = targets.kcal
            prefs[PROTEIN] = targets.protein
            prefs[CARBS] = targets.carbs
            prefs[FAT] = targets.fat
        }
    }

    companion object {
        val DEFAULT = Macros(kcal = 2000.0, protein = 150.0, carbs = 200.0, fat = 65.0)
        private val KCAL = doublePreferencesKey("target_kcal")
        private val PROTEIN = doublePreferencesKey("target_protein")
        private val CARBS = doublePreferencesKey("target_carbs")
        private val FAT = doublePreferencesKey("target_fat")
    }
}
