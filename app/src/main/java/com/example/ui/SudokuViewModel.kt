package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import com.example.gemini.GeminiService
import com.example.gemini.pairSenderText
import com.example.sudoku.SudokuEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SudokuScreenType {
    HOME,
    ARENA,
    LEADERBOARD,
    PROFILE
}

class SudokuViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val sessionDao = db.gameSessionDao()
    private val chatDao = db.chatMessageDao()
    private val userDao = db.userDao()
    private val scoreRecordDao = db.scoreRecordDao()

    // --- Navigation & Core Views ---
    private val _currentScreen = MutableStateFlow(SudokuScreenType.HOME)
    val currentScreen: StateFlow<SudokuScreenType> = _currentScreen.asStateFlow()

    private val _hasResumeableGame = MutableStateFlow(false)
    val hasResumeableGame: StateFlow<Boolean> = _hasResumeableGame.asStateFlow()

    fun navigateTo(screen: SudokuScreenType) {
        _currentScreen.value = screen
        if (screen == SudokuScreenType.ARENA) {
            _isPaused.value = false
            startTimer()
        } else {
            stopTimer()
        }
    }

    // --- User & Multi-Device Profiles ---
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    val registeredUsers: StateFlow<List<UserEntity>> = userDao.getAllUsersFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val dbScores: StateFlow<List<ScoreRecordEntity>> = scoreRecordDao.getAllScoresFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val rivalScores = listOf(
        ScoreRecordEntity(username = "Zon'Al the Merciless", difficulty = "Evil", durationSeconds = 540, score = 4850, completedAt = 1781643400000L),
        ScoreRecordEntity(username = "Cosmic Oracle [AI]", difficulty = "Evil", durationSeconds = 620, score = 4400, completedAt = 1781643500000L),
        ScoreRecordEntity(username = "Nebula Archmage", difficulty = "Hard", durationSeconds = 310, score = 3390, completedAt = 1781643600000L),
        ScoreRecordEntity(username = "Quant-V Master", difficulty = "Hard", durationSeconds = 450, score = 3010, completedAt = 1781643700000L),
        ScoreRecordEntity(username = "Stellar Novice", difficulty = "Easy", durationSeconds = 120, score = 910, completedAt = 1781643800000L)
    )

    fun registerAndLogin(username: String, emoji: String, title: String) {
        viewModelScope.launch {
            val user = UserEntity(username = username, avatarEmoji = emoji, celestialTitle = title)
            userDao.insertUser(user)
            sharedPrefs.edit().putString("logged_in_user", username).apply()
            _currentUser.value = user
        }
    }

    fun loginAs(user: UserEntity) {
        sharedPrefs.edit().putString("logged_in_user", user.username).apply()
        _currentUser.value = user
    }

    fun logout() {
        sharedPrefs.edit().remove("logged_in_user").apply()
        _currentUser.value = null
    }

    fun refreshResumeableStatus() {
        viewModelScope.launch {
            val activeSession = sessionDao.getActiveGameSession()
            _hasResumeableGame.value = activeSession != null && !activeSession.isCompleted
        }
    }

    // --- Core UI & Board States ---
    private val _difficulty = MutableStateFlow("Medium")
    val difficulty: StateFlow<String> = _difficulty.asStateFlow()

    private val _initialBoard = MutableStateFlow(List(9) { List(9) { 0 } })
    val initialBoard: StateFlow<List<List<Int>>> = _initialBoard.asStateFlow()

    private val _currentBoard = MutableStateFlow(List(9) { List(9) { 0 } })
    val currentBoard: StateFlow<List<List<Int>>> = _currentBoard.asStateFlow()

    private val _solvedBoard = MutableStateFlow(List(9) { List(9) { 0 } })
    val solvedBoard: StateFlow<List<List<Int>>> = _solvedBoard.asStateFlow()

    private val _notes = MutableStateFlow<Map<Pair<Int, Int>, Set<Int>>>(emptyMap())
    val notes: StateFlow<Map<Pair<Int, Int>, Set<Int>>> = _notes.asStateFlow()

    private val _selectedCell = MutableStateFlow<Pair<Int, Int>?>(null)
    val selectedCell: StateFlow<Pair<Int, Int>?> = _selectedCell.asStateFlow()

    // --- Game status flags ---
    private val _isCompleted = MutableStateFlow(false)
    val isCompleted: StateFlow<Boolean> = _isCompleted.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isPencilMode = MutableStateFlow(false)
    val isPencilMode: StateFlow<Boolean> = _isPencilMode.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    // --- Undo/Redo Stacks ---
    private val undoStack = mutableListOf<BoardStateSnapshot>()
    private val redoStack = mutableListOf<BoardStateSnapshot>()

    // Snapshots structure for undo/redo
    data class BoardStateSnapshot(
        val board: List<List<Int>>,
        val notes: Map<Pair<Int, Int>, Set<Int>>
    )

    // --- Timer States ---
    private val _timerSeconds = MutableStateFlow(0)
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()
    private var timerJob: Job? = null

    // --- Chat logs ---
    val chatHistory: StateFlow<List<ChatMessageEntity>> = chatDao.getChatHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _chatInput = MutableStateFlow("")
    val chatInput: StateFlow<String> = _chatInput.asStateFlow()

    private val sharedPrefs = application.getSharedPreferences("sudoku_prefs", Application.MODE_PRIVATE)

    private val _userGeminiApiKey = MutableStateFlow(sharedPrefs.getString("gemini_api_key", "") ?: "")
    val userGeminiApiKey: StateFlow<String> = _userGeminiApiKey.asStateFlow()

    fun saveGeminiApiKey(key: String) {
        sharedPrefs.edit().putString("gemini_api_key", key).apply()
        _userGeminiApiKey.value = key
    }

    private val _showAllPossibleDrafts = MutableStateFlow(sharedPrefs.getBoolean("show_all_possible_drafts", false))
    val showAllPossibleDrafts: StateFlow<Boolean> = _showAllPossibleDrafts.asStateFlow()

    fun toggleAllPossibleDrafts() {
        val newValue = !_showAllPossibleDrafts.value
        sharedPrefs.edit().putBoolean("show_all_possible_drafts", newValue).apply()
        _showAllPossibleDrafts.value = newValue
    }

    init {
        // Hydrate from database or check for active saved game
        viewModelScope.launch {
            // Check username login from preference
            val username = sharedPrefs.getString("logged_in_user", "")
            if (!username.isNullOrBlank()) {
                val dbUser = userDao.getUserByUsername(username)
                if (dbUser != null) {
                    _currentUser.value = dbUser
                } else {
                    _currentUser.value = UserEntity(username, "🛸", "Stellar Initiate")
                }
            }

            val activeSession = sessionDao.getActiveGameSession()
            if (activeSession != null && !activeSession.isCompleted) {
                // Preload previous ongoing game
                _difficulty.value = activeSession.difficulty
                _initialBoard.value = BoardConverter.fromStringTo2DList(activeSession.initialBoard)
                _currentBoard.value = BoardConverter.fromStringTo2DList(activeSession.currentBoard)
                _solvedBoard.value = BoardConverter.fromStringTo2DList(activeSession.solvedBoard)
                _notes.value = BoardConverter.fromStringToNotesMap(activeSession.notesBoard)
                _timerSeconds.value = activeSession.durationSeconds
                _isPaused.value = activeSession.isPaused
                _isCompleted.value = false
                _hasResumeableGame.value = true
            } else {
                _hasResumeableGame.value = false
            }
        }
    }

    // --- Core Actions ---

    fun selectCell(row: Int, col: Int) {
        _selectedCell.value = Pair(row, col)
    }

    fun selectDifficulty(diff: String) {
        _difficulty.value = diff
    }

    fun togglePencilMode() {
        _isPencilMode.value = !_isPencilMode.value
    }

    fun togglePausePlay() {
        _isPaused.value = !_isPaused.value
        if (_isPaused.value) {
            stopTimer()
            addGameMasterSystemMessage("The cosmic loom is paused. Time stands still in my arena.")
        } else {
            startTimer()
            addGameMasterSystemMessage("The numbers flow once more!")
        }
        saveGameProgress()
    }

    fun updateChatInput(text: String) {
        _chatInput.value = text
    }

    // --- Number Entry & Validation ---

    fun inputNumber(num: Int) {
        val cell = _selectedCell.value ?: return
        val r = cell.first
        val c = cell.second

        // Prevent modifying system clues
        if (_initialBoard.value[r][c] != 0) return

        // Push snapshot to undo stack prior to modification
        saveToUndoStack()
        redoStack.clear()

        if (_isPencilMode.value) {
            // Edit drafting penciled numbers
            if (num == 0) {
                val currentSet = _notes.value[cell] ?: emptySet()
                if (currentSet.isNotEmpty()) {
                    val updatedNotes = _notes.value.toMutableMap()
                    updatedNotes.remove(cell)
                    _notes.value = updatedNotes
                }
            } else {
                val updatedNotes = _notes.value.toMutableMap()
                val currentSet = updatedNotes[cell]?.toMutableSet() ?: mutableSetOf()
                if (currentSet.contains(num)) {
                    currentSet.remove(num)
                } else {
                    currentSet.add(num)
                }
                if (currentSet.isEmpty()) {
                    updatedNotes.remove(cell)
                } else {
                    updatedNotes[cell] = currentSet
                }
                _notes.value = updatedNotes
            }
            // Clear current major cell value if pencil is active
            val updatedBoard = _currentBoard.value.map { it.toMutableList() }
            updatedBoard[r][c] = 0
            _currentBoard.value = updatedBoard
        } else {
            // Edit regular cell value
            val updatedBoard = _currentBoard.value.map { it.toMutableList() }
            val oldValue = updatedBoard[r][c]

            if (oldValue == num) {
                // Toggle off
                updatedBoard[r][c] = 0
            } else {
                updatedBoard[r][c] = num
            }
            _currentBoard.value = updatedBoard

            // Auto wipe notes of that cell on set
            val updatedNotes = _notes.value.toMutableMap()
            updatedNotes.remove(cell)
            _notes.value = updatedNotes

            // Play state-based commentary check
            checkProgressImpact(r, c, num, oldValue)
        }

        checkCompletion()
        saveGameProgress()
    }

    fun clearCell() {
        val cell = _selectedCell.value ?: return
        val r = cell.first
        val c = cell.second

        if (_initialBoard.value[r][c] != 0) return

        saveToUndoStack()
        redoStack.clear()

        val updatedBoard = _currentBoard.value.map { it.toMutableList() }
        updatedBoard[r][c] = 0
        _currentBoard.value = updatedBoard

        val updatedNotes = _notes.value.toMutableMap()
        updatedNotes.remove(cell)
        _notes.value = updatedNotes

        saveGameProgress()
    }

    // --- Undo, Redo, Restart, New Game ---

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val currentSnapshot = BoardStateSnapshot(_currentBoard.value, _notes.value)
            redoStack.add(currentSnapshot)

            val previous = undoStack.removeAt(undoStack.size - 1)
            _currentBoard.value = previous.board
            _notes.value = previous.notes

            saveGameProgress()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val currentSnapshot = BoardStateSnapshot(_currentBoard.value, _notes.value)
            undoStack.add(currentSnapshot)

            val next = redoStack.removeAt(redoStack.size - 1)
            _currentBoard.value = next.board
            _notes.value = next.notes

            saveGameProgress()
        }
    }

    fun restartBoard() {
        saveToUndoStack()
        _currentBoard.value = _initialBoard.value.map { it.toList() }
        _notes.value = emptyMap()
        _isCompleted.value = false
        _timerSeconds.value = 0
        redoStack.clear()
        addGameMasterSystemMessage("The slate is wiped clean. Let the stellar arrays realign!")
        saveGameProgress()
    }

    fun startNewGame(diff: String = _difficulty.value) {
        viewModelScope.launch {
            _isGenerating.value = true
            _isPaused.value = false
            _isCompleted.value = false
            _selectedCell.value = null
            _timerSeconds.value = 0
            undoStack.clear()
            redoStack.clear()
            _notes.value = emptyMap()

            // Dynamic redirect to game play screen
            _currentScreen.value = SudokuScreenType.ARENA

            // Try local generation (instantly is extremely reliable)
            val puzzle = withContext(Dispatchers.Default) {
                SudokuEngine.generateLocalPuzzle(diff)
            }

            _difficulty.value = diff
            _initialBoard.value = puzzle.initialBoard
            _currentBoard.value = puzzle.initialBoard.map { it.toList() }
            _solvedBoard.value = puzzle.solvedBoard
            _isGenerating.value = false

            startTimer()

            // introduce the board theatrically
            val difficultyFlairs = when (diff.lowercase()) {
                "easy" -> "a gentle stellar nursery of numbers"
                "medium" -> "a balanced galactic convergence"
                "hard" -> "a twisted labyrinth of solar lines"
                "evil" -> "an abyssal eclipse that devours the untrained mind"
                else -> "a mystical pattern"
            }
            sendGameMasterTheatricalSpeech("Welcome back, mortal! I have woven $difficultyFlairs for your trial. Align the 1 to 9 constellations and prove your dominance inside my sanctum!")

            saveGameProgress()
        }
    }

    // --- AI Chat and Hint Flows ---

    fun sendPlayerChatMessage() {
        val text = _chatInput.value.trim()
        if (text.isEmpty()) return

        _chatInput.value = ""

        viewModelScope.launch {
            // Append player message
            val playerMessage = ChatMessageEntity(
                sender = "player",
                content = text,
                timestamp = System.currentTimeMillis()
            )
            chatDao.insertMessage(playerMessage)

            // Trigger typing/thinking indicator
            _isThinking.value = true

            // Gather context
            val dbHistory = chatHistory.value
            val recentTurns = dbHistory.takeLast(10).map {
                pairSenderText(sender = it.sender, text = it.content)
            }

            val response = GeminiService.getGameMasterResponse(recentTurns, customApiKey = _userGeminiApiKey.value)
            _isThinking.value = false

            val gmMessage = ChatMessageEntity(
                sender = "gamemaster",
                content = response,
                timestamp = System.currentTimeMillis()
            )
            chatDao.insertMessage(gmMessage)
        }
    }

    fun askGameMasterForHint() {
        viewModelScope.launch {
            _isThinking.value = true

            val keyToUse = if (_userGeminiApiKey.value.isNotBlank()) _userGeminiApiKey.value else BuildConfig.GEMINI_API_KEY
            val isGeminiEnabled = keyToUse.isNotBlank() && keyToUse != "MY_GEMINI_API_KEY"

            val hintText = if (isGeminiEnabled) {
                GeminiService.getGameMasterHint(
                    difficulty = _difficulty.value,
                    initialBoard = _initialBoard.value,
                    currentBoard = _currentBoard.value,
                    solvedBoard = _solvedBoard.value,
                    customApiKey = _userGeminiApiKey.value
                )
            } else {
                // Run local solver logic: single candidate or elimination logic
                val localResult = SudokuEngine.getLocalHint(_currentBoard.value, _solvedBoard.value)
                localResult?.explanation ?: "I gaze upon the celestial alignments, but the path is already perfectly locked or complete!"
            }

            _isThinking.value = false

            val message = ChatMessageEntity(
                sender = "gamemaster",
                content = hintText,
                timestamp = System.currentTimeMillis(),
                isHint = true
            )
            chatDao.insertMessage(message)
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            chatDao.clearHistory()
            addGameMasterSystemMessage("The cosmic scrolls of conversation have been returned to the nether!")
        }
    }

    // --- Commentary Rules on Moves ---

    private fun checkProgressImpact(row: Int, col: Int, enteredValue: Int, previousValue: Int) {
        if (enteredValue == 0) return

        // 1. Error check (highlight incorrect placements warning)
        val correctValue = _solvedBoard.value[row][col]
        if (enteredValue != correctValue) {
            viewModelScope.launch {
                val errorPhrases = listOf(
                    "Beware! A temporal rift opens. That placement clashes with the grand cosmic code!",
                    "Wait! Cell ($row, $col) vibrates with a strange conflict. Are you certain of $enteredValue?",
                    "A delicate alignment has cracked. Seek harmony elsewhere on the board...",
                    "Celestial friction! That number causes a collision of numeric gravity!"
                )
                sendGameMasterTheatricalSpeech(errorPhrases.random())
            }
            return
        }

        // 2. Completion of Box, Row, or Column check
        viewModelScope.launch {
            val board = _currentBoard.value
            val solved = _solvedBoard.value

            // Row completion
            val isRowCompleted = (0 until 9).all { board[row][it] == solved[row][it] }
            val wasRowJustCompleted = isRowCompleted && (0 until 9).any { it != col && board[row][it] != 0 } && previousValue == 0

            // Column completion
            val isColCompleted = (0 until 9).all { board[it][col] == solved[it][col] }
            val wasColJustCompleted = isColCompleted && (0 until 9).any { it != row && board[it][col] != 0 } && previousValue == 0

            // Box completion
            val br = (row / 3) * 3
            val bc = (col / 3) * 3
            var boxComplete = true
            for (r in br until br + 3) {
                for (c in bc until bc + 3) {
                    if (board[r][c] != solved[r][c]) {
                        boxComplete = false
                    }
                }
            }

            if (wasRowJustCompleted) {
                sendGameMasterTheatricalSpeech("A perfect alignment! Row ${row + 1} is fully unified in the stars!")
            } else if (wasColJustCompleted) {
                sendGameMasterTheatricalSpeech("Incandescent logic! Column ${col + 1} has snapped into complete position!")
            } else if (boxComplete) {
                sendGameMasterTheatricalSpeech("Incredible! The 3x3 nexus at sector (${(row/3)+1}, ${(col/3)+1}) shines brilliantly with numeric cohesion!")
            }
        }
    }

    // --- Help utilities ---

    private fun saveToUndoStack() {
        // Deep copy 2D board
        val boardCopy = _currentBoard.value.map { it.toList() }
        undoStack.add(BoardStateSnapshot(boardCopy, _notes.value))
        // Cap stack size at 50 to optimize RAM footprint
        if (undoStack.size > 50) {
            undoStack.removeAt(0)
        }
    }

    private fun checkCompletion() {
        val board = _currentBoard.value
        val solved = _solvedBoard.value
        val matchesAll = (0 until 9).all { r ->
            (0 until 9).all { c ->
                board[r][c] == solved[r][c]
            }
        }
        if (matchesAll) {
            _isCompleted.value = true
            stopTimer()
            
            val baseScore = when (_difficulty.value.lowercase()) {
                "easy" -> 1000
                "medium" -> 2000
                "hard" -> 3500
                "evil" -> 5000
                else -> 1000
            }
            val finalCalculatedScore = maxOf(250, baseScore - _timerSeconds.value)
            
            viewModelScope.launch {
                val pName = _currentUser.value?.username ?: "Cosmic Wanderer"
                val record = ScoreRecordEntity(
                    username = pName,
                    difficulty = _difficulty.value,
                    durationSeconds = _timerSeconds.value,
                    score = finalCalculatedScore,
                    completedAt = System.currentTimeMillis()
                )
                scoreRecordDao.insertScoreRecord(record)
                _hasResumeableGame.value = false
                
                sendGameMasterTheatricalSpeech("SPECTACULAR! You have pieced together the stellar fragments of the ${_difficulty.value} cosmic grid! My Sanctum bows to your immense mathematical force. You earned $finalCalculatedScore points. You are a true Game Master!")
                saveGameProgress()
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (!_isPaused.value && !_isCompleted.value) {
                    _timerSeconds.value += 1
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
    }

    private fun addGameMasterSystemMessage(text: String) {
        viewModelScope.launch {
            chatDao.insertMessage(
                ChatMessageEntity(
                    sender = "gamemaster",
                    content = text,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun sendGameMasterTheatricalSpeech(text: String) {
        chatDao.insertMessage(
            ChatMessageEntity(
                sender = "gamemaster",
                content = text,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    private fun saveGameProgress() {
        viewModelScope.launch(Dispatchers.IO) {
            val session = GameSessionEntity(
                id = 1, // Keep active session fixed at ID 1 for easy retrieval
                difficulty = _difficulty.value,
                initialBoard = BoardConverter.from2DListToString(_initialBoard.value),
                currentBoard = BoardConverter.from2DListToString(_currentBoard.value),
                solvedBoard = BoardConverter.from2DListToString(_solvedBoard.value),
                notesBoard = BoardConverter.fromNotesMapToString(_notes.value),
                durationSeconds = _timerSeconds.value,
                startedAt = System.currentTimeMillis(),
                lastPlayedAt = System.currentTimeMillis(),
                isCompleted = _isCompleted.value,
                isPaused = _isPaused.value,
                score = 1000 // default mock score base
            )
            sessionDao.insertGameSession(session)
            refreshResumeableStatus()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
