package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "coaching_sessions")
data class CoachingSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "session_date") val sessionDate: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "client_name") val clientName: String,
    @ColumnInfo(name = "product_name") val productName: String,
    @ColumnInfo(name = "score") val score: Int,
    @ColumnInfo(name = "seller_ratio") val sellerRatio: Float,
    @ColumnInfo(name = "buyer_ratio") val buyerRatio: Float,
    @ColumnInfo(name = "objections_detected") val objectionsDetected: Int,
    @ColumnInfo(name = "objections_handled") val objectionsHandled: Int,
    @ColumnInfo(name = "sentiment") val sentiment: String,
    @ColumnInfo(name = "feedback") val feedback: String,
    @ColumnInfo(name = "transcript") val transcript: String,
    @ColumnInfo(name = "is_synced_crm") val isSyncedCrm: Boolean = false
)

@Entity(tableName = "battle_cards")
data class BattleCard(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "trigger_objection") val triggerObjection: String,
    @ColumnInfo(name = "category") val category: String, // "Price", "Competitor", "Budget", "Technical", "Timing"
    @ColumnInfo(name = "pitch_response") val pitchResponse: String,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean = false
)

// --- DAO (Data Access Object) ---

@Dao
interface SalesDao {
    // Session Queries
    @Query("SELECT * FROM coaching_sessions ORDER BY session_date DESC")
    fun getAllSessions(): Flow<List<CoachingSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: CoachingSession): Long

    @Query("DELETE FROM coaching_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Int)

    @Query("UPDATE coaching_sessions SET is_synced_crm = 1 WHERE id = :id")
    suspend fun markSyncedToCrm(id: Int)

    // Battle Card Queries
    @Query("SELECT * FROM battle_cards ORDER BY category ASC, title ASC")
    fun getAllBattleCards(): Flow<List<BattleCard>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBattleCard(card: BattleCard): Long

    @Query("DELETE FROM battle_cards WHERE id = :id")
    suspend fun deleteBattleCardById(id: Int)

    @Query("SELECT * FROM battle_cards WHERE title LIKE :query OR trigger_objection LIKE :query OR pitch_response LIKE :query")
    fun searchBattleCards(query: String): Flow<List<BattleCard>>
}

// --- App Database Holder ---

@Database(entities = [CoachingSession::class, BattleCard::class], version = 1, exportSchema = false)
abstract class SalesDatabase : RoomDatabase() {
    abstract val salesDao: SalesDao

    companion object {
        @Volatile
        private var INSTANCE: SalesDatabase? = null

        fun getDatabase(context: Context): SalesDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SalesDatabase::class.java,
                    "jeeva_sales_coaching_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
