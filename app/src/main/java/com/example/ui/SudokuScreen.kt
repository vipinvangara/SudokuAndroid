package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import com.example.data.*
import com.example.sudoku.SudokuEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Premium Frosted Glass Theme Color Tokens
val DarkVoid = Color(0xFF050508)
val DeepSanctum = Color(0x0CFFFFFF) // Translucent frost
val GlowIndigo = Color(0xFF6B4EEF)
val NeonViolet = Color(0xFF9F26FF)
val BrightAmber = Color(0xFFFFB700)
val ConflictRed = Color(0xFFFF2E63)
val CardBackground = Color(0x10FFFFFF) // Translucent glass backdrop
val LightCellBack = Color(0x0FFFFFFF)
val GrayText = Color(0xFF9EA3C0)
val GlassBorder = Color(0x1AFFFFFF)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuScreen(
    viewModel: SudokuViewModel,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600 || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    var showSettingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Background dark slate base
                drawRect(color = DarkVoid)

                // Left top cyber-glowing indigo nebula (60% width blur)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF312E81).copy(alpha = 0.22f), Color.Transparent),
                        radius = size.width * 0.75f,
                        center = Offset(-size.width * 0.1f, -size.height * 0.1f)
                    ),
                    radius = size.width * 0.75f
                )

                // Right middle violet cyber nebula (50% width blur)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF5B21B6).copy(alpha = 0.20f), Color.Transparent),
                        radius = size.width * 0.70f,
                        center = Offset(size.width * 1.1f, size.height * 0.22f)
                    ),
                    radius = size.width * 0.70f
                )

                // Center-bottom amber comet-dust nebula (40% width blur)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF78350F).copy(alpha = 0.11f), Color.Transparent),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.3f, size.height * 1.05f)
                    ),
                    radius = size.width * 0.65f
                )
            },
        topBar = {
            val currentScreen by viewModel.currentScreen.collectAsState()
            if (currentScreen == SudokuScreenType.ARENA) {
                val difficultyLevel by viewModel.difficulty.collectAsState()
                val timerSec by viewModel.timerSeconds.collectAsState()
                val isCompleted by viewModel.isCompleted.collectAsState()

                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Header Title inspired by Frosted Glass design HTML
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { viewModel.navigateTo(SudokuScreenType.HOME) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back to Portal",
                                tint = Color(0xFF818CF8),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "PORTAL",
                                color = Color(0xFF818CF8), // Indigo-400
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.5.sp,
                                fontFamily = FontFamily.SansSerif
                            )
                        }
                        Text(
                            text = "SUDOKU INFINITY",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            fontFamily = FontFamily.SansSerif
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Frosted Pill containing Difficulty and Time
                        Row(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "DIFFICULTY",
                                    color = Color(0xFF94A3B8), // slate-400
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = difficultyLevel.uppercase(),
                                    color = BrightAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(Color.White.copy(alpha = 0.15f))
                            )
                            Spacer(modifier = Modifier.width(12.dp))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "TIME",
                                    color = Color(0xFF94A3B8), // slate-400
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = formatTime(timerSec),
                                    color = Color.White,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Settings gear icon button
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier
                                .background(Color.White.copy(alpha = 0.05f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .size(36.dp)
                                .testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Open Settings Dialog",
                                tint = Color.White
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PORTAL OVERVIEW",
                            color = Color(0xFF818CF8), // Indigo-400
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.5.sp
                        )
                        Text(
                            text = "SUDOKU INFINITY",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    val currentUser by viewModel.currentUser.collectAsState()
                    Row(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .clickable { viewModel.navigateTo(SudokuScreenType.PROFILE) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentUser?.avatarEmoji ?: "👽",
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currentUser?.username ?: "WANDERER",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 100.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            color = Color.Transparent
        ) {
            val currentScreen by viewModel.currentScreen.collectAsState()
            val isCompleted by viewModel.isCompleted.collectAsState()

            Box(modifier = Modifier.fillMaxSize()) {
                when (currentScreen) {
                    SudokuScreenType.HOME -> HomeScreen(viewModel)
                    SudokuScreenType.LEADERBOARD -> LeaderboardScreen(viewModel)
                    SudokuScreenType.PROFILE -> ProfileScreen(viewModel)
                    SudokuScreenType.ARENA -> {
                        if (isWideScreen) {
                            // Tablet/Landscape - Horizontal double panel
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .fillMaxHeight()
                                        .padding(16.dp)
                                ) {
                                    LeftBoardPanel(viewModel)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(Color.White.copy(alpha = 0.02f))
                                        .border(
                                            width = 1.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.12f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = RoundedCornerShape(0.dp)
                                        )
                                ) {
                                    RightGameMasterSanctumPanel(viewModel)
                                }
                            }
                        } else {
                            // Compact Device - Swapped/Stacked UI with Tab toggle controls
                            var activeTab by remember { mutableIntStateOf(0) } // 0 = Arena, 1 = Game Master Sanctum chat

                            Column(modifier = Modifier.fillMaxSize()) {
                                TabRow(
                                    selectedTabIndex = activeTab,
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White,
                                    indicator = { tabPositions ->
                                        TabRowDefaults.SecondaryIndicator(
                                            Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                                            color = GlowIndigo
                                        )
                                    }
                                ) {
                                    Tab(
                                        selected = activeTab == 0,
                                        onClick = { activeTab = 0 },
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Grid4x4, contentDescription = "Play Arena Info")
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Play Arena", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    )
                                    Tab(
                                        selected = activeTab == 1,
                                        onClick = { activeTab = 1 },
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Face, contentDescription = "GM Sanctum Info")
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("GM Sanctum", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    if (activeTab == 0) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            LeftBoardPanel(viewModel)
                                            Spacer(modifier = Modifier.height(16.dp))
                                            // Quick Game master speak bar on compact play tab
                                            GameMasterTicker(viewModel, onGoToChat = { activeTab = 1 })
                                        }
                                    } else {
                                        RightGameMasterSanctumPanel(viewModel)
                                    }
                                }
                            }
                        }

                        // Overlay victory celebration if complete
                        if (isCompleted) {
                            val activeDiff by viewModel.difficulty.collectAsState()
                            val elapsedSec by viewModel.timerSeconds.collectAsState()
                            CelestialVictoryOverlay(
                                difficulty = activeDiff,
                                timerSeconds = elapsedSec,
                                onDismiss = {
                                    viewModel.navigateTo(SudokuScreenType.HOME)
                                },
                                onNavigateToLeaderboard = {
                                    viewModel.navigateTo(SudokuScreenType.LEADERBOARD)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        val userApiKey by viewModel.userGeminiApiKey.collectAsState()
        var tempApiKey by remember { mutableStateOf(userApiKey) }
        var isKeyVisible by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = BrightAmber
                    )
                    Text(
                        text = "COSMIC SETTINGS",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Unlock the true theatrical power of the Game Master. Enter your own Gemini API Key to enable dynamic, custom-tailored cosmic hints and voice guidance, stored securely on your device.",
                        color = Color(0xFFD1D5DB),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    OutlinedTextField(
                        value = tempApiKey,
                        onValueChange = { tempApiKey = it },
                        label = { Text("Gemini API Key", color = Color(0xFF9CA3AF)) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = GlowIndigo,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedLabelColor = GlowIndigo,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("settings_api_key_input"),
                        singleLine = true,
                        visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { isKeyVisible = !isKeyVisible }) {
                                Icon(
                                    imageVector = if (isKeyVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (isKeyVisible) "Hide Key" else "Show Key",
                                    tint = Color.White
                                )
                            }
                        }
                    )

                    if (userApiKey.isNotBlank()) {
                        Text(
                            text = "✔️ Cosmic Upgrade Active: Running theatrical Gemini engine.",
                            color = BrightAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Text(
                            text = "ℹ️ Running local engine with logical tracking explanations.",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.sp
                        )
                    }

                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.1f),
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    val showAllPossibleDraftsByPref by viewModel.showAllPossibleDrafts.collectAsState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleAllPossibleDrafts() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic Possible Drafts",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Suggest valid numbers for all empty cells automatically.",
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            )
                        }
                        Switch(
                            checked = showAllPossibleDraftsByPref,
                            onCheckedChange = { viewModel.toggleAllPossibleDrafts() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BrightAmber,
                                checkedTrackColor = GlowIndigo,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier.testTag("settings_all_drafts_switch")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveGeminiApiKey(tempApiKey.trim())
                        showSettingsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlowIndigo, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("settings_save_button")
                ) {
                    Text("Apply Alignment")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSettingsDialog = false }
                ) {
                    Text("Close", color = Color.White.copy(alpha = 0.6f))
                }
            },
            containerColor = Color(0xFF110E1B),
            shape = RoundedCornerShape(24.dp)
        )
    }
}

// --- SUB PANEL 1: Left Play Board Panel ---

@Composable
fun LeftBoardPanel(viewModel: SudokuViewModel) {
    val difficulty by viewModel.difficulty.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()

    var showDiffDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Difficulty and control operations bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(
                onClick = { showDiffDialog = true },
                colors = ButtonDefaults.textButtonColors(contentColor = BrightAmber),
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .testTag("difficulty_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = "Diff level icon", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Lvl: ${difficulty.uppercase()}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Pause/Play
                IconButton(
                    onClick = { viewModel.togglePausePlay() },
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.05f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pause Play Button",
                        tint = GlowIndigo
                    )
                }

                // Restart Board
                IconButton(
                    onClick = { viewModel.restartBoard() },
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.05f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .size(36.dp),
                    enabled = !isGenerating
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Restart board from genesis",
                        tint = Color.White
                    )
                }
            }
        }

        if (showDiffDialog) {
            AlertDialog(
                onDismissRequest = { showDiffDialog = false },
                title = { Text("Select Cosmic Dimension", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Easy", "Medium", "Hard", "Evil").forEach { diff ->
                            Button(
                                onClick = {
                                    viewModel.startNewGame(diff)
                                    showDiffDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (difficulty == diff) GlowIndigo else CardBackground,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (difficulty == diff) BrightAmber else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(diff, fontWeight = FontWeight.SemiBold)
                                    if (diff == "Evil") {
                                        Icon(Icons.Default.Whatshot, contentDescription = "Very Hot", tint = ConflictRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showDiffDialog = false }) {
                        Text("Mortal Return", color = BrightAmber)
                    }
                },
                containerColor = Color(0xFF0C0914),
                shape = RoundedCornerShape(16.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isGenerating) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = NeonViolet)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Weaving Cosmic Lines...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else if (isPaused) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Barrier Icon",
                        tint = BrightAmber,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Loom is frozen.",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    TextButton(onClick = { viewModel.togglePausePlay() }) {
                        Text("Resume Thread", color = NeonViolet, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                SudokuGridContainer(viewModel)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // In-game controls: Undo, Redo, pencil modes
        ActionControlsRow(viewModel)

        Spacer(modifier = Modifier.height(14.dp))

        // Custom Numeric Pad
        KeypadContainer(viewModel)
    }
}

// --- Sudoku Grid Rendering ---

@Composable
fun SudokuGridContainer(viewModel: SudokuViewModel) {
    val initialBoard by viewModel.initialBoard.collectAsState()
    val currentBoard by viewModel.currentBoard.collectAsState()
    val solvedBoard by viewModel.solvedBoard.collectAsState()
    val selectedCell by viewModel.selectedCell.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val showAllPossibleDrafts by viewModel.showAllPossibleDrafts.collectAsState()

    // Determine current conflicts
    val conflictCells = remember(currentBoard) {
        SudokuEngine.findConflictCells(currentBoard)
    }

    // Determine active matching digit
    val matchingDigit = remember(selectedCell, currentBoard) {
        selectedCell?.let { (r, c) -> currentBoard[r][c] } ?: 0
    }

    Column(modifier = Modifier.fillMaxSize()) {
        for (r in 0 until 9) {
            Row(modifier = Modifier.weight(1f)) {
                for (c in 0 until 9) {
                    val value = currentBoard[r][c]
                    val isInitial = initialBoard[r][c] != 0
                    val isSelected = selectedCell == Pair(r, c)
                    val isConflict = conflictCells.contains(Pair(r, c))
                    val isMatching = value != 0 && value == matchingDigit

                    // Highlight neighbors of row/col/box
                    val isRelated = selectedCell?.let { (sr, sc) ->
                        sr == r || sc == c || (sr / 3 == r / 3 && sc / 3 == c / 3)
                    } ?: false

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            // thick grids dividing the 3x3 subdivisions
                            .drawBehind {
                                val strokeWidth = 2.dp.toPx()
                                val gridColor = Color.White.copy(alpha = 0.25f)

                                if (c % 3 == 0 && c > 0) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, 0f),
                                        end = Offset(0f, size.height),
                                        strokeWidth = strokeWidth
                                    )
                                }
                                if (r % 3 == 0 && r > 0) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, 0f),
                                        end = Offset(size.width, 0f),
                                        strokeWidth = strokeWidth
                                    )
                                }
                            }
                            // Clickable cell
                            .clickable { viewModel.selectCell(r, c) }
                            .background(
                                when {
                                    isSelected -> BrightAmber.copy(alpha = 0.24f)
                                    isConflict -> ConflictRed.copy(alpha = 0.35f)
                                    isMatching -> Color(0xFF8B5CF6).copy(alpha = 0.25f) // Glowing violet shadow
                                    isRelated -> Color.White.copy(alpha = 0.04f)
                                    else -> if (isInitial) Color.White.copy(alpha = 0.06f) else Color.Transparent
                                }
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 0.4.dp,
                                color = if (isSelected) BrightAmber else Color.White.copy(alpha = 0.08f)
                            )
                            .testTag("cell_${r}_${c}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (value != 0) {
                            Text(
                                text = value.toString(),
                                fontSize = 21.sp,
                                fontWeight = if (isInitial) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    isConflict -> ConflictRed
                                    isInitial -> Color.White
                                    else -> NeonViolet
                                },
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            // Render draft notes inside cell
                            val cellNotes = if (showAllPossibleDrafts) {
                                (1..9).filter { num ->
                                    !SudokuEngine.checkConflict(currentBoard, r, c, num, ignoreSelf = true)
                                }.toSet()
                            } else {
                                notes[Pair(r, c)] ?: emptySet()
                            }
                            if (cellNotes.isNotEmpty()) {
                                CellNotesGrid(cellNotes)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CellNotesGrid(cellNotes: Set<Int>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(1.dp),
        verticalArrangement = Arrangement.SpaceAround
    ) {
        for (row in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                for (col in 0 until 3) {
                    val digit = row * 3 + col + 1
                    if (cellNotes.contains(digit)) {
                        Text(
                            text = digit.toString(),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrightAmber,
                            lineHeight = 9.sp
                        )
                    } else {
                        Spacer(modifier = Modifier.size(9.dp))
                    }
                }
            }
        }
    }
}

// --- SUB PANEL: Controls ---

@Composable
fun ActionControlsRow(viewModel: SudokuViewModel) {
    val isPencilMode by viewModel.isPencilMode.collectAsState()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Undo
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = { viewModel.undo() },
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Default.Undo, contentDescription = "Undo Move")
            }
            Text("Undo", fontSize = 11.sp, color = GrayText, modifier = Modifier.padding(top = 2.dp))
        }

        // Redo
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = { viewModel.redo() },
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
            ) {
                Icon(Icons.Default.Redo, contentDescription = "Redo Move")
            }
            Text("Redo", fontSize = 11.sp, color = GrayText, modifier = Modifier.padding(top = 2.dp))
        }

        // Pencil Drafting Toggle
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = { viewModel.togglePencilMode() },
                modifier = Modifier
                    .background(if (isPencilMode) GlowIndigo else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .border(
                        1.dp,
                        if (isPencilMode) BrightAmber else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(14.dp)
                    ),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (isPencilMode) BrightAmber else Color.White
                )
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Draft Notebook Mode")
            }
            Text(
                text = if (isPencilMode) "Draft: ON" else "Draft: OFF",
                fontSize = 11.sp,
                color = if (isPencilMode) BrightAmber else GrayText,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Toggle All Possible Drafts (Magic Auto-Drafts)
        val showAllPossibleDrafts by viewModel.showAllPossibleDrafts.collectAsState()
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = { viewModel.toggleAllPossibleDrafts() },
                modifier = Modifier
                    .background(if (showAllPossibleDrafts) GlowIndigo else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .border(
                        1.dp,
                        if (showAllPossibleDrafts) BrightAmber else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(14.dp)
                    )
                    .testTag("all_drafts_toggle_button"),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (showAllPossibleDrafts) BrightAmber else Color.White
                )
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Toggle All Possible Drafts")
            }
            Text(
                text = if (showAllPossibleDrafts) "Auto: ON" else "Auto: OFF",
                fontSize = 11.sp,
                color = if (showAllPossibleDrafts) BrightAmber else GrayText,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Clear cell
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(
                onClick = { viewModel.clearCell() },
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)),
                colors = IconButtonDefaults.iconButtonColors(contentColor = ConflictRed)
            ) {
                Icon(Icons.Default.Backspace, contentDescription = "Clear Current Cell")
            }
            Text("Clear", fontSize = 11.sp, color = GrayText, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

// --- Keypad for Entries ---

@Composable
fun KeypadContainer(viewModel: SudokuViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Numbers 1 to 9
        for (i in 1..9) {
            Button(
                onClick = { viewModel.inputNumber(i) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.05f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.8f) // aspect-[4/5]
                    .border(1.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .testTag("num_$i"),
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = i.toString(),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

// --- SUB PANEL 2: Right Game Master's Sanctum ---

@Composable
fun RightGameMasterSanctumPanel(viewModel: SudokuViewModel) {
    val messages by viewModel.chatHistory.collectAsState()
    val chatInput by viewModel.chatInput.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    // Auto-scroll to bottom of chat upon list change
    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size + (if (isThinking) 1 else 0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Game Master Avatar view header
        GameMasterAvatarBlock(isThinking = isThinking)

        Divider(
            color = GlowIndigo.copy(alpha = 0.3f),
            thickness = 1.dp,
            modifier = Modifier.padding(vertical = 10.dp)
        )

        // Chat Log List area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "The Sanctum scroll lies dormant. Greet the master!",
                        color = GrayText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        ChatBubbleItem(msg)
                    }

                    if (isThinking) {
                        item {
                            ThinkingBubble()
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactivity bar: AI Hint asking + Send Chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.askGameMasterForHint() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepSanctum,
                    contentColor = BrightAmber
                ),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, BrightAmber, RoundedCornerShape(12.dp))
                    .testTag("hint_button"),
                shape = RoundedCornerShape(12.dp),
                enabled = !isThinking
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Seek Wisdom Hint")
                Spacer(modifier = Modifier.width(6.dp))
                Text("Get GM Hint", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            Button(
                onClick = { viewModel.clearChatHistory() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = GrayText
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .border(0.5.dp, GrayText.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Scrolls", modifier = Modifier.size(16.dp))
            }
        }

        // Custom Chat Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = chatInput,
                onValueChange = { viewModel.updateChatInput(it) },
                placeholder = { Text("Consult with Puzzlesmith Master...", color = GrayText) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    viewModel.sendPlayerChatMessage()
                    focusManager.clearFocus()
                })
            )

            IconButton(
                onClick = {
                    viewModel.sendPlayerChatMessage()
                    focusManager.clearFocus()
                },
                modifier = Modifier
                    .padding(end = 4.dp)
                    .testTag("chat_send_button"),
                enabled = chatInput.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Chat",
                    tint = if (chatInput.isNotBlank()) BrightAmber else GrayText
                )
            }
        }
    }
}

// Procedural Cosmic Game Master Avatar Block Draw
@Composable
fun GameMasterAvatarBlock(isThinking: Boolean) {
    // Elegant pulsing animation to denote intelligence
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_pulse"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
            .border(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.02f)
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Glowing Canvas cosmic layout
        Box(
            modifier = Modifier
                .size(60.dp)
                .shadow(elevation = 12.dp, shape = CircleShape)
                .background(DarkVoid, CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("avatar_canvas")
            ) {
                val scale = if (isThinking) pulseScale else 1.0f
                val centerOffset = Offset(size.width / 2f, size.height / 2f)

                // 1. Radial atmospheric space background
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet, GlowIndigo, Color.Transparent),
                        center = centerOffset,
                        radius = size.width / 1.5f
                    ),
                    radius = (size.width / 2) * scale
                )

                // 2. High contrast cosmic grid lines
                drawCircle(
                    color = BrightAmber,
                    radius = (size.width / 2.8f) * scale,
                    style = Stroke(width = 1.dp.toPx())
                )

                // 3. Central cosmic nodes
                drawCircle(
                    color = BrightAmber,
                    radius = 4.dp.toPx(),
                    center = centerOffset
                )

                // 4. Interlocking lines representing aligning stars
                val angleRad = Math.toRadians(45.0)
                val lineLength = (size.width / 2.4f) * scale
                val dx = (lineLength * Math.cos(angleRad)).toFloat()
                val dy = (lineLength * Math.sin(angleRad)).toFloat()

                drawLine(
                    color = NeonViolet,
                    start = Offset(centerOffset.x - dx, centerOffset.y - dy),
                    end = Offset(centerOffset.x + dx, centerOffset.y + dy),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = GlowIndigo,
                    start = Offset(centerOffset.x + dx, centerOffset.y - dy),
                    end = Offset(centerOffset.x - dx, centerOffset.y + dy),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column {
            Text(
                text = "Sudoku Game Master",
                color = BrightAmber,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(if (isThinking) NeonViolet else GlowIndigo, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isThinking) "Casting numeric hexes..." else "Guarding the Loom",
                    color = GrayText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// --- Chat item UI Bubbles ---

@Composable
fun ChatBubbleItem(msg: ChatMessageEntity) {
    val isGameMaster = msg.sender == "gamemaster"
    val isHint = msg.isHint

    val bubbleBg = when {
        isHint -> Brush.horizontalGradient(
            listOf(
                Color(0x2E8B5CF6), // Transparent deep purple
                Color(0x1A8B5CF6)
            )
        )
        isGameMaster -> Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.03f)
            )
        )
        else -> Brush.horizontalGradient(
            listOf(
                Color(0xFF4F46E5).copy(alpha = 0.85f), // indigo-600
                Color(0xFF7C3AED).copy(alpha = 0.85f)  // violet-600
            )
        )
    }

    val bubbleBorderColor = when {
        isHint -> BrightAmber.copy(alpha = 0.4f)
        isGameMaster -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.15f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = if (isGameMaster) Arrangement.Start else Arrangement.End
    ) {
        if (isGameMaster) {
            // Mini GM icon badge
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(0.5.dp, BrightAmber, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("Ω", color = BrightAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(bubbleBg, RoundedCornerShape(16.dp))
                .border(
                    width = 1.dp,
                    color = bubbleBorderColor,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column {
                if (isHint) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "Hint logo",
                            tint = BrightAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "MASTER HINT",
                            color = BrightAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }
                }
                Text(
                    text = msg.content,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    lineHeight = 18.2.sp
                )
            }
        }

        if (!isGameMaster) {
            Spacer(modifier = Modifier.width(6.dp))
            // Player Avatar Badge
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(GlowIndigo),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Person,
                    contentDescription = "Player Badge",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun ThinkingBubble() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.05f))
                .border(0.5.dp, NeonViolet, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("Ω", color = NeonViolet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .widthIn(max = 120.dp)
                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val dots = remember { mutableStateOf(".") }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(400)
                        dots.value = when (dots.value) {
                            "." -> ".."
                            ".." -> "..."
                            else -> "."
                        }
                    }
                }
                Text(
                    text = "Reflecting${dots.value}",
                    color = GrayText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun GameMasterTicker(viewModel: SudokuViewModel, onGoToChat: () -> Unit) {
    val messages by viewModel.chatHistory.collectAsState()
    val lastGMMsg = messages.lastOrNull { it.sender == "gamemaster" }

    if (lastGMMsg != null) {
        Card(
            onClick = onGoToChat,
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(GlowIndigo, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Ω", color = BrightAmber, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Game Master Says:", color = BrightAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = lastGMMsg.content,
                        color = Color.White,
                        fontSize = 12.sp,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Icon(
                    Icons.Default.ArrowForwardIos,
                    contentDescription = "Expand Chat Feed",
                    tint = GrayText,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

// Helpers
fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

@Composable
fun HomeScreen(viewModel: SudokuViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val hasResume by viewModel.hasResumeableGame.collectAsState()
    val difficultyLevel by viewModel.difficulty.collectAsState()
    val timerSec by viewModel.timerSeconds.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Card / Hero profile
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(GlowIndigo.copy(alpha = 0.2f), CircleShape)
                        .border(1.5.dp, BrightAmber, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(currentUser?.avatarEmoji ?: "🛸", fontSize = 28.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WELCOME BACK,",
                        color = Color(0xFF818CF8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = currentUser?.username ?: "Celestial Traveler",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = currentUser?.celestialTitle ?: "Stellar Initiate • Rank V",
                        color = GrayText,
                        fontSize = 11.sp
                    )
                }
                
                IconButton(
                    onClick = { viewModel.navigateTo(SudokuScreenType.PROFILE) },
                    modifier = Modifier.background(Color.White.copy(alpha = 0.05f), CircleShape)
                ) {
                    Icon(Icons.Default.Person, contentDescription = "Manage Profile", tint = Color.White)
                }
            }
        }

        // Resume Active Adventure Card (if exists)
        if (hasResume) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        shadowElevation = 8.dp.toPx()
                    }
                    .background(
                        brush = Brush.horizontalGradient(listOf(GlowIndigo.copy(alpha = 0.35f), NeonViolet.copy(alpha = 0.2f))),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .border(1.5.dp, BrightAmber, RoundedCornerShape(20.dp))
                    .clickable { viewModel.navigateTo(SudokuScreenType.ARENA) }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(BrightAmber, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ONGOING TRIAL LIVE",
                                color = BrightAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp
                            )
                        }
                        Text(
                            text = "Resume Cosmic Expedition",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${difficultyLevel.uppercase()} • Elapsed: ${formatTime(timerSec)}",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    
                    Box(
                        modifier = Modifier
                            .background(BrightAmber, RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume Expedition Now",
                            tint = DarkVoid,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Gemini API Key Configuration Card
        val userApiKey by viewModel.userGeminiApiKey.collectAsState()
        var tempApiKey by remember(userApiKey) { mutableStateOf(userApiKey) }
        var isKeyVisible by remember { mutableStateOf(false) }
        var isExpanded by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .clickable { isExpanded = !isExpanded }
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(GlowIndigo.copy(alpha = 0.15f), CircleShape)
                            .border(1.5.dp, BrightAmber, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VpnKey,
                            contentDescription = "API Key Status",
                            tint = BrightAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GEMINI NEURAL CORE",
                            color = Color(0xFF818CF8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Text(
                            text = "Cosmic AI Configuration",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                if (userApiKey.isNotBlank()) Color(0xFF34D399).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (userApiKey.isNotBlank()) Color(0xFF34D399).copy(alpha = 0.4f) else Color.White.copy(alpha = 0.15f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (userApiKey.isNotBlank()) "HYPERDRIVE ACTIVE" else "LOCAL COGNITION",
                            color = if (userApiKey.isNotBlank()) Color(0xFF34D399) else Color(0xFF94A3B8),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse AI Configuration" else "Expand AI Configuration",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (isExpanded) {
                    Text(
                        text = "A valid Gemini API Key unlocks fully personalized theatrical narrations of your grid coordinates, dynamic voice hints, and solver explanations from the Celestial Game Master.",
                        color = GrayText,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    OutlinedTextField(
                        value = tempApiKey,
                        onValueChange = { tempApiKey = it },
                        label = { Text("Enter Gemini API Key", color = Color(0xFF9CA3AF), fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = BrightAmber,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedLabelColor = BrightAmber,
                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_api_key_input")
                            .clickable(enabled = false) {}, // Absorbs click to prevent toggle on content tap
                        singleLine = true,
                        visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { isKeyVisible = !isKeyVisible }) {
                                Icon(
                                    imageVector = if (isKeyVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (isKeyVisible) "Hide Key" else "Show Key",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = false) {}, // Absorbs click to prevent toggle on content tap
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (tempApiKey != userApiKey) {
                            TextButton(
                                onClick = { tempApiKey = userApiKey },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                            ) {
                                Text("Reset", fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { 
                                    viewModel.saveGeminiApiKey(tempApiKey.trim()) 
                                    isExpanded = false // Collapse card on success apply to preserve space
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GlowIndigo, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("home_api_key_apply_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = "Apply Key", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Apply Key", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (tempApiKey.isNotBlank()) {
                            Text(
                                text = "✔️ API Key Linked & Synced",
                                color = Color(0xFF34D399),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = "ℹ️ Running Local Tracking Solves",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Section Title: Select Difficulty
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LAUNCH NEW GRID EXPEDITION",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )
        }

        // 4 Difficulty Level Selection Grid
        val difficulties = listOf(
            Triple("Easy", "🛸 Aspiring Stargazer Nursery", "1 to 9 guidance systems preloaded. Gentle layout."),
            Triple("Medium", "🪐 Galactic Alignment Loop", "Standard orbital logic. Beautiful ratios and paths."),
            Triple("Hard", "🌀 Quantum Blackhole Nexus", "Severe gravitational cell-tensions. Strong logic needed."),
            Triple("Evil", "🌌 Abyssal Eclipse Zone", "Demonic void grids. Perfect mathematical intuition required.")
        )

        difficulties.forEach { (diff, subtitle, desc) ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(16.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .clickable { viewModel.startNewGame(diff) }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = diff.uppercase(),
                            color = when (diff.lowercase()) {
                                "easy" -> Color(0xFF34D399) // Emerald-400
                                "medium" -> BrightAmber
                                "hard" -> Color(0xFFFB7185) // Rose-400
                                "evil" -> NeonViolet
                                else -> Color.White
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = subtitle,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = desc,
                            color = GrayText,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                    }
                    
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = "Start $diff Game",
                        tint = Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Secondary Screen Portals
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { viewModel.navigateTo(SudokuScreenType.LEADERBOARD) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.07f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Default.Star, contentDescription = "Star", tint = BrightAmber, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Leaderboard", color = Color.White, fontSize = 12.sp)
            }

            Button(
                onClick = { viewModel.navigateTo(SudokuScreenType.PROFILE) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.07f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            ) {
                Icon(Icons.Default.Person, contentDescription = "Person", tint = Color(0xFF818CF8), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Signatures", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun LeaderboardScreen(viewModel: SudokuViewModel) {
    val dbScores by viewModel.dbScores.collectAsState()
    val combinedLeaderboard = remember(dbScores) {
        val rivals = viewModel.rivalScores
        (dbScores + rivals).sortedByDescending { it.score }
    }
    
    var activeFilter by remember { mutableStateOf("All") } // "All", "Easy", "Medium", "Hard", "Evil"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Portal Return header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { viewModel.navigateTo(SudokuScreenType.HOME) }
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Return to Portal", tint = Color(0xFF818CF8), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Back to Portal", color = Color(0xFF818CF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        Text(
            text = "🏆 ANCIENT ROSTER OF CHAMPIONS",
            color = BrightAmber,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )

        // Filter tabs scrollable row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf("All", "Easy", "Medium", "Hard", "Evil")
            filters.forEach { filter ->
                val isSelected = activeFilter == filter
                Box(
                    modifier = Modifier
                        .background(
                            color = if (isSelected) GlowIndigo else Color.White.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            if (isSelected) BrightAmber else GlassBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { activeFilter = filter }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = filter.uppercase(),
                        color = if (isSelected) Color.White else Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Scores List
        val filteredList = remember(combinedLeaderboard, activeFilter) {
            if (activeFilter == "All") combinedLeaderboard
            else combinedLeaderboard.filter { it.difficulty.equals(activeFilter, ignoreCase = true) }
        }

        if (filteredList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Inbox, contentDescription = "No scores yet", tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No local stellar alignments recorded in this category yet.", color = Color.Gray, fontSize = 12.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(filteredList) { index, item ->
                    val rank = index + 1
                    val rankIndicator = when (rank) {
                        1 -> "🥇"
                        2 -> "🥈"
                        3 -> "🥉"
                        else -> "#$rank"
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                            .border(1.dp, if (rank <= 3) BrightAmber.copy(alpha = 0.4f) else GlassBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = rankIndicator,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (rank <= 3) BrightAmber else Color.Gray,
                                modifier = Modifier.width(32.dp)
                            )

                            // Avatar Emoji
                            val isRival = viewModel.rivalScores.any { it.username == item.username }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(if (isRival) Color.Red.copy(alpha = 0.1f) else GlowIndigo.copy(alpha = 0.1f), CircleShape)
                                    .border(1.dp, if (isRival) Color.Red.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isRival) "👾" else "🛸", fontSize = 16.sp)
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.username,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.difficulty.uppercase(),
                                    color = when (item.difficulty.lowercase()) {
                                        "easy" -> Color(0xFF34D399)
                                        "medium" -> BrightAmber
                                        "hard" -> Color(0xFFFB7185)
                                        "evil" -> NeonViolet
                                        else -> Color.White
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.score} PTS",
                                    color = BrightAmber,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = formatTime(item.durationSeconds),
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(viewModel: SudokuViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val registeredUsers by viewModel.registeredUsers.collectAsState()
    
    var showRegisterState by remember { mutableStateOf(false) }
    var inputUsername by remember { mutableStateOf("") }
    
    val avatarOptions = listOf("🛸", "☄️", "🪐", "🌟", "🌌", "👽", "🚀", "🧙", "🦅")
    var selectedAvatar by remember { mutableStateOf("🛸") }
    
    val titleOptions = listOf("Stellar Initiate", "Cosmic Wanderer", "Nebula Archmage", "Quasar Observer", "Dimensional Solver")
    var selectedTitle by remember { mutableStateOf("Stellar Initiate") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { viewModel.navigateTo(SudokuScreenType.HOME) }
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Return to Portal", tint = Color(0xFF818CF8), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Back to Portal", color = Color(0xFF818CF8), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        Text(
            text = "💫 CELESTIAL QUANTUM DATABASE",
            color = BrightAmber,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )

        if (currentUser == null && !showRegisterState) {
            // Unlogged state dashboard
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(20.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLANETARY PATHWAY OFFLINE",
                        color = Color(0xFFFB7185),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Establish a signature configuration to save and rank your mathematical alignments globally in the sanctum.",
                        color = Color.LightGray,
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Button(
                        onClick = { showRegisterState = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GlowIndigo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Establish Celestial Callsign Signature", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (showRegisterState) {
            // Registration Form Custom styling
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(20.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "ESTABLISH NOETIC COEFFICIENT",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )

                OutlinedTextField(
                    value = inputUsername,
                    onValueChange = { inputUsername = it },
                    label = { Text("Celestial Callsign (Username)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = BrightAmber,
                        unfocusedLabelColor = Color.Gray,
                        focusedBorderColor = BrightAmber,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("signature_callsign_input")
                )

                // Avatar category
                Text("Select Cosmological Icon:", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    avatarOptions.forEach { emo ->
                        val isSel = selectedAvatar == emo
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(if (isSel) GlowIndigo else Color.Transparent, CircleShape)
                                .border(1.dp, if (isSel) BrightAmber else Color.White.copy(alpha = 0.1f), CircleShape)
                                .clickable { selectedAvatar = emo },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emo, fontSize = 18.sp)
                        }
                    }
                }

                // Title Select Category
                Text("Select Stellar Rank Badge:", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    titleOptions.forEach { title ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTitle = title }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = selectedTitle == title,
                                onClick = { selectedTitle = title },
                                colors = RadioButtonDefaults.colors(selectedColor = BrightAmber, unselectedColor = Color.Gray)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(title, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showRegisterState = false },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            if (inputUsername.isNotBlank()) {
                                viewModel.registerAndLogin(inputUsername, selectedAvatar, selectedTitle)
                                showRegisterState = false
                                inputUsername = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlowIndigo),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Authorize Node")
                    }
                }
            }
        } else {
            // Already logged in - dashboard
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(20.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(GlowIndigo.copy(alpha = 0.2f), CircleShape)
                            .border(2.dp, BrightAmber, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(currentUser?.avatarEmoji ?: "🛸", fontSize = 36.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(currentUser?.username ?: "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(currentUser?.celestialTitle ?: "", color = BrightAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showRegisterState = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GlowIndigo),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("New Profile")
                        }
                        Button(
                            onClick = { viewModel.logout() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f)),
                            border = BorderStroke(1.dp, Color.Red),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("Disrupt Link", color = Color.White)
                        }
                    }
                }
            }
        }

        // Section: Switch active signature nodes locally
        if (registeredUsers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "REGISTERED CELESTIAL SIGNATURES LOCAL",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            registeredUsers.forEach { user ->
                val isActive = currentUser?.username == user.username
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isActive) GlowIndigo.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.03f),
                            RoundedCornerShape(14.dp)
                        )
                        .border(
                            1.dp,
                            if (isActive) BrightAmber else GlassBorder,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { viewModel.loginAs(user) }
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(user.avatarEmoji, fontSize = 20.sp)
                            Column {
                                Text(user.username, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(user.celestialTitle, color = Color.Gray, fontSize = 11.sp)
                            }
                        }
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .background(BrightAmber, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                textActiveBadge()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun textActiveBadge() {
    Text("ACTIVE", color = DarkVoid, fontSize = 8.sp, fontWeight = FontWeight.Black)
}

@Composable
fun CelestialVictoryOverlay(
    difficulty: String,
    timerSeconds: Int,
    onDismiss: () -> Unit,
    onNavigateToLeaderboard: () -> Unit
) {
    var floatOffset by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while(true) {
            delay(16)
            floatOffset += 1.5f
            if (floatOffset > 1000f) floatOffset = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable { /* Block taps */ },
        contentAlignment = Alignment.Center
    ) {
        // Animated nebular backdrop
        Box(
            modifier = Modifier
                .size(380.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(GlowIndigo.copy(alpha = 0.4f), Color.Transparent),
                            radius = size.width / 2
                        )
                    )
                }
        )

        // Falling ambient stars using simple canvas drawing triggered by the floatOffset clock
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rand = java.util.Random(42)
            for (i in 0 until 60) {
                val x = rand.nextFloat() * size.width
                val y = ((rand.nextFloat() * size.height) + floatOffset * (0.5f + rand.nextFloat())) % size.height
                val starSize = 2.dp.toPx() + rand.nextFloat() * 4.dp.toPx()
                val alpha = 0.3f + rand.nextFloat() * 0.7f
                val color = if (i % 2 == 0) BrightAmber else NeonViolet
                drawCircle(color = color.copy(alpha = alpha), radius = starSize, center = Offset(x, y))
            }
        }

        Column(
            modifier = Modifier
                .padding(24.dp)
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
                .border(2.dp, Brush.radialGradient(listOf(BrightAmber, Color.Transparent)), RoundedCornerShape(24.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "✦ VICTORY ACHIEVED ✦",
                color = BrightAmber,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp,
                modifier = Modifier.testTag("victory_title")
            )
            
            Spacer(modifier = Modifier.height(18.dp))
            
            Text(
                text = "🌌 CELESTIAL CONVERGENCE UNIFIED 🌌",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Stats panel inside frosted pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Difficulty:", color = GrayText, fontSize = 13.sp)
                    Text(difficulty.uppercase(), color = BrightAmber, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Solving Time:", color = GrayText, fontSize = 13.sp)
                    Text(formatTime(timerSeconds), color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Cosmos Rating:", color = GrayText, fontSize = 13.sp)
                    val base = when (difficulty.lowercase()) {
                        "easy" -> 1000
                        "medium" -> 2000
                        "hard" -> 3500
                        "evil" -> 5000
                        else -> 1000
                    }
                    val scoreVal = maxOf(250, base - timerSeconds)
                    Text("$scoreVal points", color = Color(0xFF818CF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onNavigateToLeaderboard,
                colors = ButtonDefaults.buttonColors(containerColor = GlowIndigo),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Star, contentDescription = "View Leaderboards")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compare on Leaderboard", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Return to Portal", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
