package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    val avatarEmoji: String,
    val celestialTitle: String,
    val registeredAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "score_records")
data class ScoreRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val difficulty: String,
    val durationSeconds: Int,
    val score: Int,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_sessions")
data class GameSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val difficulty: String,
    val initialBoard: String,  // 81 chars, e.g. "00302..."
    val currentBoard: String,  // 81 chars
    val solvedBoard: String,   // 81 chars
    val notesBoard: String,    // Notes lists separated by semicolon, length 81 fragments
    val durationSeconds: Int,
    val startedAt: Long,
    val lastPlayedAt: Long,
    val isCompleted: Boolean,
    val isPaused: Boolean,
    val score: Int
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "player", "gamemaster", or "gamemaster_thinking"
    val content: String,
    val timestamp: Long,
    val isHint: Boolean = false
)

// --- Room DAOs ---

@Dao
interface GameSessionDao {
    @Query("SELECT * FROM game_sessions ORDER BY lastPlayedAt DESC LIMIT 1")
    suspend fun getActiveGameSession(): GameSessionEntity?

    @Query("SELECT * FROM game_sessions ORDER BY lastPlayedAt DESC")
    fun getAllGameSessions(): Flow<List<GameSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameSession(session: GameSessionEntity): Long

    @Update
    suspend fun updateGameSession(session: GameSessionEntity)

    @Query("DELETE FROM game_sessions WHERE id = :id")
    suspend fun deleteGameSessionById(id: Int)

    @Query("DELETE FROM game_sessions")
    suspend fun clearAllSessions()
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getChatHistory(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearHistory()
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY registeredAt DESC")
    fun getAllUsersFlow(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Query("DELETE FROM users")
    suspend fun clearAllUsers()
}

@Dao
interface ScoreRecordDao {
    @Query("SELECT * FROM score_records ORDER BY score DESC, durationSeconds ASC")
    fun getAllScoresFlow(): Flow<List<ScoreRecordEntity>>

    @Query("SELECT * FROM score_records WHERE username = :username ORDER BY score DESC, durationSeconds ASC")
    fun getUserScoresFlow(username: String): Flow<List<ScoreRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScoreRecord(record: ScoreRecordEntity)

    @Query("DELETE FROM score_records")
    suspend fun clearAllScoreRecords()
}

// --- App Database ---

@Database(entities = [GameSessionEntity::class, ChatMessageEntity::class, UserEntity::class, ScoreRecordEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameSessionDao(): GameSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun userDao(): UserDao
    abstract fun scoreRecordDao(): ScoreRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sudoku_infinity_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// --- converters mapping between 2D board and 81-character Strings ---

object BoardConverter {
    fun from2DListToString(board: List<List<Int>>): String {
        val sb = StringBuilder()
        for (r in 0 until 9) {
            for (c in 0 until 9) {
                sb.append(board[r][c])
            }
        }
        return sb.toString()
    }

    fun fromStringTo2DList(str: String): List<List<Int>> {
        val board = MutableList(9) { MutableList(9) { 0 } }
        val safeStr = str.padEnd(81, '0')
        for (i in 0 until 81) {
            val r = i / 9
            val c = i % 9
            board[r][c] = safeStr[i].digitToIntOrNull() ?: 0
        }
        return board
    }

    // Pair<Int, Int> key to Set<Int> values notes converter
    fun fromNotesMapToString(notes: Map<Pair<Int, Int>, Set<Int>>): String {
        val sb = StringBuilder()
        for (i in 0 until 81) {
            val r = i / 9
            val c = i % 9
            val cellNotes = notes[Pair(r, c)] ?: emptySet()
            sb.append(cellNotes.sorted().joinToString(","))
            if (i < 80) sb.append(";")
        }
        return sb.toString()
    }

    fun fromStringToNotesMap(str: String): Map<Pair<Int, Int>, Set<Int>> {
        val notes = mutableMapOf<Pair<Int, Int>, Set<Int>>()
        if (str.isEmpty()) return notes
        val parts = str.split(";")
        for (i in 0 until minOf(81, parts.size)) {
            val r = i / 9
            val c = i % 9
            val part = parts[i]
            if (part.isNotEmpty()) {
                val cellNotes = part.split(",")
                    .mapNotNull { it.toIntOrNull() }
                    .toSet()
                if (cellNotes.isNotEmpty()) {
                    notes[Pair(r, c)] = cellNotes
                }
            }
        }
        return notes
    }
}
