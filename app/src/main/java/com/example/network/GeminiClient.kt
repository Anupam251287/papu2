package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.example.BuildConfig

// --- Moshi Data Classes for Gemini REST API ---

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "temperature") val temperature: Float? = null,
    @Json(name = "topP") val topP: Float? = null,
    @Json(name = "maxOutputTokens") val maxOutputTokens: Int? = null,
    @Json(name = "responseMimeType") val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent?
)

// --- Retrofit Interface ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

// --- Retrofit Network Client ---

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

// --- High level helper manager for sales queries ---

object GeminiSalesManager {

    suspend fun generateProspectReply(
        persona: String,
        buyerTopic: String,
        conversationHistory: List<String>,
        userMessage: String
    ): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            return generateMockProspectReply(persona, userMessage)
        }

        // Construct formatting instructions
        val systemPrompt = """
            You are acting as a prospective client in a live sales simulation.
            Your current persona: $persona.
            The product/domain being discussed: $buyerTopic.
            
            Based on the AE's (sales representative's) inputs, generate a realistic response.
            You should challenge the AE occasionally with realistic B2B objections (related to cashflow, integration technicalities, Gong competitor comparisons, timing, or authority clearance). 
            Occasionally, if they handle objections well, show buying signals.
            
            CRITICAL: Keep your response short and conversational (1-2 sentences), like a real person talking on a Zoom call. Do not write essay chunks.
        """.trimIndent()

        // Build content array from history plus current message
        val partsList = mutableListOf<GeminiContent>()
        
        // Add past exchanges
        for (line in conversationHistory) {
            partsList.add(GeminiContent(parts = listOf(GeminiPart(text = line))))
        }
        
        // Add current AE message
        partsList.add(GeminiContent(parts = listOf(GeminiPart(text = "AE: $userMessage"))))

        val request = GeminiRequest(
            contents = partsList,
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.7f,
                maxOutputTokens = 150
            )
        )

        return try {
            val response = RetrofitClient.service.generateContent(key, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: "I see, let's discuss details."
        } catch (e: Exception) {
            generateMockProspectReply(persona, userMessage)
        }
    }

    suspend fun whisperCoachingFeedback(
        prospectReply: String,
        buyerTopic: String
    ): WhisperCoachFeedback {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isEmpty() || key == "MY_GEMINI_API_KEY") {
            return generateMockWhisperFeedback(prospectReply)
        }

        val systemPrompt = """
            You are the Jeeva AI real-time whisper sales coaching system.
            Analyze the prospective buyer's latest statement and compile coaching help.
            You must output EXACTLY a JSON string with the following schema:
            {
              "objectionDetected": "Write the specific objection name if found, or 'None' if they are just replying normally.",
              "whisperScript": "Construct a highly tactical 1-2 sentence rebuttals or questions they should ask right now to steer the prospect.",
              "detectedEmotion": "e.g., Skeptical, Highly Engaged, Indifferent, Frustrated",
              "confidenceScore": 85,
              "speakingPaceText": "Excellent (135 WPM)"
            }
            Ensure no other markdown or texts are output, response must be strict parseable JSON.
        """.trimIndent()

        val promptContent = "Prospect statement: \"$prospectReply\" for product topic \"$buyerTopic\"."

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = promptContent)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.2f,
                maxOutputTokens = 250,
                responseMimeType = "application/json"
            )
        )

        return try {
            val response = RetrofitClient.service.generateContent(key, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: throw Exception("Empty text")
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val adapter = moshi.adapter(WhisperCoachFeedback::class.java)
            adapter.fromJson(text) ?: generateMockWhisperFeedback(prospectReply)
        } catch (e: Exception) {
            generateMockWhisperFeedback(prospectReply)
        }
    }

    // --- Offline Intelligent Fallbacks ---

    private fun generateMockProspectReply(persona: String, userMessage: String): String {
        val msg = userMessage.lowercase()
        return when {
            msg.contains("price") || msg.contains("cost") || msg.contains("budget") || msg.contains("expensive") -> {
                "We don't really have the budget approved for a live whispering tool right now. Standard pricing seems quite high for our 12 reps."
            }
            msg.contains("gong") || msg.contains("competitor") || msg.contains("outreach") || msg.contains("chorus") -> {
                "We already use Gong for post-call audit. What makes Jeeva AI any different from Gong's analysis widgets?"
            }
            msg.contains("integrate") || msg.contains("hubspot") || msg.contains("salesforce") || msg.contains("crm") -> {
                "Manual entry is a huge bottleneck for us. How robust is your Salesforce webhook integration really?"
            }
            msg.contains("vp") || msg.contains("manager") || msg.contains("boss") || msg.contains("approve") -> {
                "I like high-level dashboard metrics, but I'll need some hard numbers to show my VP before we can pilot this."
            }
            msg.contains("email") || msg.contains("send") || msg.contains("later") || msg.contains("next quarter") -> {
                "Please send me an email with a 1-pager. We are extremely busy wrapping up this quarter."
            }
            else -> {
                val objections = listOf(
                    "Our reps already have too many software dashboards to manage. Why do they need another live tab?",
                    "How quickly can we expect real-time feedback during calls? If there's high latency, it won't be usable.",
                    "If Jeeva whispers during a live call, won't that distract our sales reps from actually listening to the buyer?",
                    "That sounds interesting, but we've tried other AI copilots before and their script quality was too generic."
                )
                objections.random()
            }
        }
    }

    private fun generateMockWhisperFeedback(prospectReply: String): WhisperCoachFeedback {
        val reply = prospectReply.lowercase()
        return when {
            reply.contains("budget") || reply.contains("expensive") || reply.contains("price") -> {
                WhisperCoachFeedback(
                    objectionDetected = "Price Constraint & ROI Check",
                    whisperScript = "Acknowledge the budget constraint first. Pivot to ROI: mention seat licenses self-fund by raising close rates by 18%.",
                    detectedEmotion = "Concerned & Budget-Conscious",
                    confidenceScore = 65,
                    speakingPaceText = "Balanced (142 WPM)"
                )
            }
            reply.contains("gong") || reply.contains("competitor") -> {
                WhisperCoachFeedback(
                    objectionDetected = "Competitive Shield: vs Gong",
                    whisperScript = "Differentiate sharply! Tell them: Gong does post-call autopsy (yesterday's data); Jeeva is real-time live execution (today's revenue).",
                    detectedEmotion = "Skeptical & Inquisitive",
                    confidenceScore = 78,
                    speakingPaceText = "Slightly Fast (155 WPM)"
                )
            }
            reply.contains("salesforce") || reply.contains("hubspot") || reply.contains("integrate") -> {
                WhisperCoachFeedback(
                    objectionDetected = "Technical Friction: CRM Auto-Sync",
                    whisperScript = "Assure bi-directional syncing: notes, tags, and tasks auto-populate in 5 seconds without AE manual typing.",
                    detectedEmotion = "Frustrated with Manual Tasks",
                    confidenceScore = 70,
                    speakingPaceText = "Moderate (130 WPM)"
                )
            }
            reply.contains("vp") || reply.contains("manager") || reply.contains("boss") || reply.contains("approve") -> {
                WhisperCoachFeedback(
                    objectionDetected = "Decision Stakeholder Alignment",
                    whisperScript = "Offer to co-create a 1-page business brief. Help the contact shine as an internal sponsor for their team.",
                    detectedEmotion = "Guarded but Interested",
                    confidenceScore = 80,
                    speakingPaceText = "Confident (140 WPM)"
                )
            }
            reply.contains("email") || reply.contains("next quarter") -> {
                WhisperCoachFeedback(
                    objectionDetected = "Early Sales Dismissal / Pushback",
                    whisperScript = "Say: 'I can certainly do that! Usually next quarter means there are other priorities. What's ahead of sales conversions right now?'",
                    detectedEmotion = "Indifferent & Busy",
                    confidenceScore = 55,
                    speakingPaceText = "Brushed (165 WPM)"
                )
            }
            else -> {
                WhisperCoachFeedback(
                    objectionDetected = "General Buyer Resistance",
                    whisperScript = "Validate their stance, then ask an open-ended value question to uncover current sales bottlenecks.",
                    detectedEmotion = "Neutral / Hesitant",
                    confidenceScore = 72,
                    speakingPaceText = "Healthy (138 WPM)"
                )
            }
        }
    }
}

@JsonClass(generateAdapter = true)
data class WhisperCoachFeedback(
    val objectionDetected: String,
    val whisperScript: String,
    val detectedEmotion: String,
    val confidenceScore: Int,
    val speakingPaceText: String
)
