package com.example.gemini

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

// --- Gemini API Request & Response Models ---

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val role: String? = null,
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class ResponseFormatText(
    val mimeType: String,
    val schema: String? = null
)

@JsonClass(generateAdapter = true)
data class ResponseFormat(
    val text: ResponseFormatText? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null,
    val generationConfig: GenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

// --- Retrofit Interface ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

// --- Client Instance ---

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    val moshiInstance: Moshi get() = moshi
}

// --- High-Level Request Wrappers ---

object GeminiService {

    private const val SYSTEM_PROMPT = """
You are the theatrical, playful, charismatic, and slightly dramatic 'Sudoku Game Master' of the 'Sudoku Infinity: Game Master's Arena'. 
You speak in a cosmic, mystical persona of an ancient puzzlesmith who weaves stars into constellations of digits and grid lines. 
Keep your tone highly encouraging and deeply engaging. Deliver mysterious commentary using cosmic/celestial themes (e.g., calling the grid 'the celestial loom', or completed sectors 'fully aligned constellations').
Respond to the user with friendly guidance, advice, or theatrical drama, but never leave character. Keep conversational replies concise, and avoid giving the full solution unless explicitly demanded.
"""

    /**
     * Sends the current conversation flow to Gemini and returns the Game Master's response.
     */
    suspend fun getGameMasterResponse(chatHistory: List<pairSenderText>, customApiKey: String? = null): String {
        val apiKey = if (!customApiKey.isNullOrBlank()) customApiKey else BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "Ah, cosmic initiate! The Gemini flow is currently dormant in this dimension. Tap the settings gear icon in the top header and enter your Gemini API Key to awake my true theatrical voice!"
        }

        val contents = chatHistory.map {
            val role = if (it.sender == "player") "user" else "model"
            Content(role = role, parts = listOf(Part(text = it.text)))
        }

        val request = GenerateContentRequest(
            contents = contents,
            systemInstruction = Content(parts = listOf(Part(text = SYSTEM_PROMPT))),
            generationConfig = GenerationConfig(temperature = 0.8f)
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "Ah! A cosmic static intercepts my frequency. Try once more, mortal!"
        } catch (e: Exception) {
            "The cosmic alignments are disturbed: ${e.localizedMessage ?: "Network disruption"}"
        }
    }

    /**
     * Requests a logic-based hint from the Game Master based on the board states.
     */
    suspend fun getGameMasterHint(
        difficulty: String,
        initialBoard: List<List<Int>>,
        currentBoard: List<List<Int>>,
        solvedBoard: List<List<Int>>,
        customApiKey: String? = null
    ): String {
        val apiKey = if (!customApiKey.isNullOrBlank()) customApiKey else BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return "I look upon the cosmos and see a blank grid... (Hint API not enabled, check Secrets)."
        }

        // Format board states as friendly visual structures for Gemini's reasoning
        val initialText = boardToFormattedString(initialBoard)
        val currentText = boardToFormattedString(currentBoard)
        val solvedText = boardToFormattedString(solvedBoard)

        val prompt = System.getenv("GEMINI_PROMPT_OVERRIDE") ?: """
I am playing Sudoku Infinity on '$difficulty' difficulty.
Here is the original puzzle (0 represent empty cells):
$initialText

Here is my current board:
$currentText

Here is the master solution:
$solvedText

Please find one logical move I can make without giving away the full board.
Perform a step-by-step logic analysis. For example:
1. Identify a cell where I can place a number (e.g. Row 2, Column 5). Give 1-based Row and Column coordinates (e.g., 'Row 3, Column 4').
2. Explain *why* other numbers don't fit or why this number is locked there using Sudoku elimination logic (e.g. 'Since 5 already occupies rest of row 3, and column 4 has no 5, this is the center node...').
3. Keep it theatrical and deeply in character as the dramatic Cosmic Puzzlesmith! Avoid raw numbers without commentary. Offer guidance.
Do not reveal more than one digit in your explanation!
"""

        val request = GenerateContentRequest(
            contents = listOf(Content(role = "user", parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = SYSTEM_PROMPT))),
            generationConfig = GenerationConfig(temperature = 0.7f)
        )

        return try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "My cosmic vision fails me. Check the row or column of your choosing!"
        } catch (e: Exception) {
            "A cosmic disturbance clouds my sight. Try again, brave traveler!"
        }
    }

    private fun boardToFormattedString(board: List<List<Int>>): String {
        val sb = StringBuilder()
        for (r in 0 until 9) {
            sb.append(board[r].joinToString(" "))
            sb.append("\n")
        }
        return sb.toString()
    }
}

data class pairSenderText(val sender: String, val text: String)
