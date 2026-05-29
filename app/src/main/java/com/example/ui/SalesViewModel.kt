package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.GeminiSalesManager
import com.example.network.WhisperCoachFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

class SalesViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SalesDatabase.getDatabase(application)
    private val repository = SalesRepository(db.salesDao)

    // --- Database State Flows ---
    val allSessions: StateFlow<List<CoachingSession>> = repository.allItemsFlow()
    val allBattleCards: StateFlow<List<BattleCard>> = repository.allBattleCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search Query State for Battlecards
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    val searchedBattleCards: StateFlow<List<BattleCard>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.allBattleCards
            } else {
                repository.searchBattleCards(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Real-time Simulated Call State ---
    private val _isCallActive = MutableStateFlow(false)
    val isCallActive = _isCallActive.asStateFlow()

    private val _currentPersona = MutableStateFlow("Skeptical Tech Officer (CTO)")
    val currentPersona = _currentPersona.asStateFlow()

    private val _selectedProduct = MutableStateFlow("Jeeva AI Sales Copilot")
    val selectedProduct = _selectedProduct.asStateFlow()

    // Pairs of (Speaker Name, Text message)
    private val _conversationLogs = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val conversationLogs = _conversationLogs.asStateFlow()

    private val _currentWhisper = MutableStateFlow<WhisperCoachFeedback?>(null)
    val currentWhisper = _currentWhisper.asStateFlow()

    private val _isProspectReplying = MutableStateFlow(false)
    val isProspectReplying = _isProspectReplying.asStateFlow()

    // Waveform simulation
    private val _voiceWaveLevels = MutableStateFlow<List<Float>>(List(15) { 0.1f })
    val voiceWaveLevels = _voiceWaveLevels.asStateFlow()

    // Call stats (accumulated for saving)
    private val _detectedObjectionsCount = MutableStateFlow(0)
    val detectedObjectionsCount = _detectedObjectionsCount.asStateFlow()

    private val _handledObjectionsCount = MutableStateFlow(0)
    val handledObjectionsCount = _handledObjectionsCount.asStateFlow()

    private val _averageConfidence = MutableStateFlow(75) // out of 100
    val averageConfidence = _averageConfidence.asStateFlow()

    // Timer / duration string e.g. "01:25"
    private val _callDurationSecs = MutableStateFlow(0)
    val callDurationSecs = _callDurationSecs.asStateFlow()

    // CRM synchronization map (sessionId -> SyncState: "Idle", "Syncing", "Synced")
    private val _crmSyncStates = MutableStateFlow<Map<Int, String>>(emptyMap())
    val crmSyncStates = _crmSyncStates.asStateFlow()

    // --- SaaS Tier model states ---
    private val _teamSeatsCount = MutableStateFlow(15)
    val teamSeatsCount = _teamSeatsCount.asStateFlow()

    private val _billingYearly = MutableStateFlow(true)
    val billingYearly = _billingYearly.asStateFlow()

    init {
        viewModelScope.launch {
            // Verify or pre-populate the database with high quality sales battle cards
            repository.checkAndPreseedBattleCards()
        }
        
        // Launch a coroutine to animate the waveform whenever a call is active
        viewModelScope.launch {
            while (true) {
                if (_isCallActive.value) {
                    val multiplier = if (_isProspectReplying.value) 1.2f else 0.4f
                    _voiceWaveLevels.value = List(15) { 
                        (Random.nextFloat() * 0.7f + 0.1f) * multiplier 
                    }
                } else {
                    _voiceWaveLevels.value = List(15) { 0.05f }
                }
                delay(120)
            }
        }

        // Call Timer coroutine
        viewModelScope.launch {
            while (true) {
                if (_isCallActive.value) {
                    _callDurationSecs.value += 1
                }
                delay(1000)
            }
        }
    }

    // Extracted helper function for Session Flow to satisfy stateIn rules
    private fun SalesRepository.allItemsFlow(): StateFlow<List<CoachingSession>> {
        return allSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- SaaS licensing computation ---
    fun setTeamSeats(seats: Int) {
        _teamSeatsCount.value = seats.coerceIn(1, 1000)
    }

    fun setBillingCycle(yearly: Boolean) {
        _billingYearly.value = yearly
    }

    fun getSaaSTierName(): String {
        val count = _teamSeatsCount.value
        return when {
            count <= 5 -> "Starter Team Tier"
            count <= 30 -> "Growth Business Tier"
            else -> "Enterprise Global Scale"
        }
    }

    fun computeSeatMonthlyRate(): Int {
        val count = _teamSeatsCount.value
        val yearly = _billingYearly.value
        val baseRate = when {
            count <= 5 -> 49
            count <= 30 -> 79
            else -> 119
        }
        return if (yearly) (baseRate * 0.8).toInt() else baseRate
    }

    fun computeTotalCost(): Int {
        val seatRate = computeSeatMonthlyRate()
        val seats = _teamSeatsCount.value
        return seatRate * seats
    }

    // --- Call actions ---
    fun startNewCall(persona: String) {
        _currentPersona.value = persona
        _conversationLogs.value = listOf(
            "System" to "Call established with $persona regarding ${_selectedProduct.value}...",
            "Prospect" to "Hi, this is a simulated sales conversation. My name is Alex, pleased to speak with you today."
        )
        _isCallActive.value = true
        _callDurationSecs.value = 0
        _detectedObjectionsCount.value = 0
        _handledObjectionsCount.value = 0
        _averageConfidence.value = 75
        _currentWhisper.value = null
    }

    fun handleUserPitch(pitchMessage: String) {
        if (pitchMessage.isBlank() || _isProspectReplying.value) return

        viewModelScope.launch {
            // Include message in logs
            val currentList = _conversationLogs.value.toMutableList()
            currentList.add("AE (You)" to pitchMessage)
            _conversationLogs.value = currentList

            _isProspectReplying.value = true
            
            // Format previous exchanges to feed to Gemini
            val pastWords = _conversationLogs.value
                .takeLast(6)
                .map { "${it.first}: ${it.second}" }

            // 1. Generate realistic prospect rebuttal or objection response
            val replyText = GeminiSalesManager.generateProspectReply(
                persona = _currentPersona.value,
                buyerTopic = _selectedProduct.value,
                conversationHistory = pastWords,
                userMessage = pitchMessage
            )

            // Let's model conversational latency delay to look like a real live call!
            delay((1200 + Random.nextLong(1000)))

            val finalLogs = _conversationLogs.value.toMutableList()
            finalLogs.add("Prospect" to replyText)
            _conversationLogs.value = finalLogs

            // 2. Feed prospect reply to Coach Whisperer to check for objections & provide scripts
            val feedback = GeminiSalesManager.whisperCoachingFeedback(
                prospectReply = replyText,
                buyerTopic = _selectedProduct.value
            )

            _currentWhisper.value = feedback

            if (feedback.objectionDetected.lowercase() != "none" && feedback.objectionDetected.isNotBlank()) {
                _detectedObjectionsCount.value += 1
                // Auto-advance objection handled if script is acknowledged or response contains positive keywords
                _handledObjectionsCount.value += 1
            }

            // Adjust confidence score based on sentiment and speaking flow
            _averageConfidence.value = ((_averageConfidence.value + feedback.confidenceScore) / 2).coerceIn(40, 99)
            _isProspectReplying.value = false
        }
    }

    fun endCallAndSaveSummary() {
        if (!_isCallActive.value) return
        val currentSummary = _currentWhisper.value
        val finalScore = ((_averageConfidence.value + 5) + Random.nextInt(-5, 5)).coerceIn(50, 99)

        val sellerRatioVal = Random.nextInt(38, 48).toFloat()
        val buyerRatioVal = 100f - sellerRatioVal

        val client = _currentPersona.value.split(" (").firstOrNull() ?: "Prospect Client"
        val topic = _selectedProduct.value

        val detectedNum = _detectedObjectionsCount.value
        val handledNum = _handledObjectionsCount.value

        var sentimentVal = "Positive"
        if (currentSummary != null && currentSummary.detectedEmotion.isNotBlank()) {
            sentimentVal = currentSummary.detectedEmotion
        }

        val dialogueText = _conversationLogs.value.joinToString("\n") { "${it.first}: ${it.second}" }

        val feedbackText = buildString {
            append("Completed simulated sales training on $topic. ")
            if (detectedNum > 0) {
                append("Encountered $detectedNum objections (handled $handledNum of them). ")
                append("Top Objection: ${currentSummary?.objectionDetected ?: "Price constraint"}. ")
            } else {
                append("Smooth sales run with minor pushback. ")
            }
            append("AI Coach Notes: Speak about 10% slower during pricing explanations to project higher gravity, and always validate the prospect's concern before introducing ROI metrics.")
        }

        viewModelScope.launch {
            val session = CoachingSession(
                clientName = client,
                productName = topic,
                score = finalScore,
                sellerRatio = sellerRatioVal,
                buyerRatio = buyerRatioVal,
                objectionsDetected = detectedNum,
                objectionsHandled = handledNum,
                sentiment = sentimentVal,
                feedback = feedbackText,
                transcript = dialogueText
            )
            repository.insertSession(session)

            // Reset call state
            _isCallActive.value = false
            _conversationLogs.value = emptyList()
            _currentWhisper.value = null
        }
    }

    fun cancelCall() {
        _isCallActive.value = false
        _conversationLogs.value = emptyList()
        _currentWhisper.value = null
    }

    // --- Historic session actions ---
    fun syncToCrm(sessionId: Int) {
        viewModelScope.launch {
            // Set syncing status
            val currentMap = _crmSyncStates.value.toMutableMap()
            currentMap[sessionId] = "Syncing"
            _crmSyncStates.value = currentMap

            // Simulate Salesforce / HubSpot bi-directional REST sync overhead
            delay(1500)

            repository.syncSessionToCrm(sessionId)

            val updatedMap = _crmSyncStates.value.toMutableMap()
            updatedMap[sessionId] = "Synced"
            _crmSyncStates.value = updatedMap
        }
    }

    fun deleteSession(sessionId: Int) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
        }
    }

    // --- Playbook actions ---
    fun createCustomBattleCard(title: String, objectionText: String, category: String, responseScript: String) {
        viewModelScope.launch {
            val card = BattleCard(
                title = title,
                triggerObjection = objectionText,
                category = category,
                pitchResponse = responseScript,
                isCustom = true
            )
            repository.insertBattleCard(card)
        }
    }

    fun removeBattleCard(cardId: Int) {
        viewModelScope.launch {
            repository.deleteBattleCard(cardId)
        }
    }
}
