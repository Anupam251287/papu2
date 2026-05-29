package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BattleCard
import com.example.data.CoachingSession
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

// Screen routes for Navigation
enum class SalesScreenRoute {
    CALL_SIM,
    ANALYTICS,
    PLAYBOOK,
    MONETIZATION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesCoachApp(viewModel: SalesViewModel = viewModel()) {
    var currentTab by remember { mutableStateOf(SalesScreenRoute.CALL_SIM) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Slate900,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = currentTab == SalesScreenRoute.CALL_SIM,
                    onClick = { currentTab = SalesScreenRoute.CALL_SIM },
                    icon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = "Live Co-Pilot") },
                    label = { Text("Call Sim", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberGreen,
                        selectedTextColor = CyberGreen,
                        indicatorColor = Slate800,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    )
                )
                NavigationBarItem(
                    selected = currentTab == SalesScreenRoute.ANALYTICS,
                    onClick = { currentTab = SalesScreenRoute.ANALYTICS },
                    icon = { Icon(Icons.Filled.History, contentDescription = "Session History") },
                    label = { Text("Coaching logs", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberGreen,
                        selectedTextColor = CyberGreen,
                        indicatorColor = Slate800,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    )
                )
                NavigationBarItem(
                    selected = currentTab == SalesScreenRoute.PLAYBOOK,
                    onClick = { currentTab = SalesScreenRoute.PLAYBOOK },
                    icon = { Icon(Icons.Filled.Book, contentDescription = "Playbook Guides") },
                    label = { Text("Playbook", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberGreen,
                        selectedTextColor = CyberGreen,
                        indicatorColor = Slate800,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    )
                )
                NavigationBarItem(
                    selected = currentTab == SalesScreenRoute.MONETIZATION,
                    onClick = { currentTab = SalesScreenRoute.MONETIZATION },
                    icon = { Icon(Icons.Filled.AttachMoney, contentDescription = "CRM ROI & SaaS pricing model") },
                    label = { Text("CRM & SaaS Pricing", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberGreen,
                        selectedTextColor = CyberGreen,
                        indicatorColor = Slate800,
                        unselectedIconColor = Slate400,
                        unselectedTextColor = Slate400
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Slate900)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                SalesScreenRoute.CALL_SIM -> LiveWhisperRoomScreen(viewModel)
                SalesScreenRoute.ANALYTICS -> SessionHistoryScreen(viewModel)
                SalesScreenRoute.PLAYBOOK -> BattleCardsScreen(viewModel)
                SalesScreenRoute.MONETIZATION -> PricingCalculatorScreen(viewModel)
            }
        }
    }
}

// ==========================================
// TAB 1: Real-time Live Call Simulation
// ==========================================

@Composable
fun LiveWhisperRoomScreen(viewModel: SalesViewModel) {
    val isCallActive by viewModel.isCallActive.collectAsState()
    val persona by viewModel.currentPersona.collectAsState()
    val logList by viewModel.conversationLogs.collectAsState()
    val whisperCard by viewModel.currentWhisper.collectAsState()
    val isProspectReplying by viewModel.isProspectReplying.collectAsState()
    val waveLevels by viewModel.voiceWaveLevels.collectAsState()
    val sessionTimerSecs by viewModel.callDurationSecs.collectAsState()

    var customInputText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    // Formatting call timer
    val minutes = sessionTimerSecs / 60
    val seconds = sessionTimerSecs % 60
    val timerString = String.format("%02d:%02d", minutes, seconds)

    val prospectPersonas = listOf(
        "Skeptical Tech Officer (CTO)" to "Demands enterprise grade webhooks, high speed syncing APIs, and challenges with security questions.",
        "Budget-Conscious CFO" to "Constantly raises price blockers. Claims current tools are 'good enough'. Demands concrete ROI.",
        "Disorganized Sales Director" to "Reps complain about manual entry friction on Outreach. Needs simplicity of Salesforce automation.",
        "Timid Account Executive" to "Worries that real-time whispers will distract conversations or feel robotic."
    )

    var showPersonaDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. CALL CONFIG & HEADER BOARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Jeeva Real-time Call Simulator",
                                color = CyberGreen,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isCallActive) "In Call with: ${persona.split(" (").firstOrNull()}" else "Idle-Sales Training Deck",
                                color = Slate100,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (isCallActive) {
                            Badge(
                                containerColor = CrimsonRed,
                                contentColor = Slate100,
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(timerString, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!isCallActive) {
                        Text(
                            text = "Practice handles against top market objections. Experience live speech rate, sentiment tracking, and strategic whispering powered by Gemini 3.5.",
                            color = Slate400,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showPersonaDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = "Call Logo", tint = Slate900)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Initiate Coached Call Simulation", color = Slate900, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Call established visual controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.endCallAndSaveSummary() },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.CallEnd, contentDescription = "End Call", tint = Slate100)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("End Call & Save Logs", color = Slate100, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { viewModel.cancelCall() },
                                border = BorderStroke(1.dp, Slate700),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Slate400),
                                modifier = Modifier.weight(0.8f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Cancel Session", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // --- 2. MULTI-AGENT STATE MONITOR PANEL (Active Call only) ---
        if (isCallActive) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "JEEVA LIVE INTELLIGENCE MULTI-AGENTS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CyberGreen,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Grid of AI agents tracking call
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Agent A: Emotion Analysis
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Slate900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.0f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Psychology, "Emotion", tint = ElectricBlue, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Sentiment Agent", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = whisperCard?.detectedEmotion ?: "Analyzing voice tone...",
                                        color = Slate100,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Agent B: Objection Catcher
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Slate900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.0f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.Warning,
                                            "Warning",
                                            tint = if (whisperCard != null && whisperCard!!.objectionDetected != "None") GoldenYellow else Slate400,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Objections Agent", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = whisperCard?.objectionDetected ?: "No objections active",
                                        color = if (whisperCard != null && whisperCard!!.objectionDetected != "None") GoldenYellow else Slate100,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Agent C: Speech Pace Meter
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Slate900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.0f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Timer, "Timer", tint = CyberGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pace Agent", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = whisperCard?.speakingPaceText ?: "Monitoring pace...",
                                        color = Slate100,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Agent D: Confidence Shield
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Slate900),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.0f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Shield, "Shield", tint = CyberGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Prospect confidence", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (whisperCard != null) "${whisperCard!!.confidenceScore}% index" else "Calibrating...",
                                        color = Slate100,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 3. DYNAMIC REAL-TIME WHISPER CARDS ---
        if (isCallActive && whisperCard != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, CyberGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(CyberGreen)
                                        .border(2.dp, Slate900, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Psychology,
                                        "Whisper",
                                        tint = Slate900,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "AI Whisper Coaching Script",
                                    color = CyberGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            if (whisperCard!!.objectionDetected != "None") {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(PastelRose)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Active Objection",
                                        color = CrimsonRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = whisperCard!!.whisperScript,
                            color = Slate100,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Preset Helper Rebuttals to click during testing
                        Text(
                            text = "QUICK-PRESET ANSWER SCRIPTS:",
                            color = Slate400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // We render dynamic clickable script suggestions to handle the particular objection
                        val scripts = when {
                            whisperCard!!.objectionDetected.lowercase().contains("price") || whisperCard!!.objectionDetected.lowercase().contains("budget") -> {
                                listOf(
                                    "I hear you, Price is a consideration. Let's look at the close rate ROI that self-funds this.",
                                    "Is budget a hard limit, or does it depend on meeting quota conversion benchmarks?"
                                )
                            }
                            whisperCard!!.objectionDetected.lowercase().contains("gong") || whisperCard!!.objectionDetected.lowercase().contains("competitor") -> {
                                listOf(
                                    "Gong reviews completed historical recordings; Jeeva is real-time whisper execution.",
                                    "How much potential revenue drops through the cracks before Gong's reviews ever happen?"
                                )
                            }
                            whisperCard!!.objectionDetected.lowercase().contains("crm") || whisperCard!!.objectionDetected.lowercase().contains("salesforce") -> {
                                listOf(
                                    "We offer native bi-directional webhook auto-syncing that updates fields in under 5 seconds.",
                                    "Our sync completely automates transcript digests, saving your reps 4 hours each week."
                                )
                            }
                            else -> {
                                listOf(
                                    "What are the biggest metrics your VP of Sales is challenging you to scale this quarter?",
                                    "Let's configure a custom 1-page pilot so your sales team experiences actual live wins."
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            scripts.forEach { scriptText ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Slate900)
                                        .clickable {
                                            customInputText = scriptText
                                            viewModel.handleUserPitch(scriptText)
                                            customInputText = ""
                                        }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.ArrowUpward,
                                        contentDescription = "Send",
                                        tint = CyberGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = scriptText,
                                        color = Slate100,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 4. REAL-TIME WAVEFORM & DIALOGUE LOG PANEL ---
        if (isCallActive) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "VOICE INTELLIGENCE AUDIO WAVEFORMSTREAM",
                            color = Slate400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Waveform Graphic Animate
                        Row(
                            modifier = Modifier
                                .height(50.dp)
                                .fillMaxWidth(0.85f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            waveLevels.forEach { amp ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(amp.coerceIn(0.08f, 1.0f))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    CyberGreen,
                                                    ElectricBlue
                                                )
                                            )
                                        )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isProspectReplying) "Alex (Prospect) is speaking..." else "Jeeva Mic Active. Speak or type your reply below.",
                            color = if (isProspectReplying) ElectricBlue else CyberGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                Text(
                    text = "CALL TRANSCRIPT LOG (LIVE):",
                    color = Slate400,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            // Render current dialogues
            items(logList.takeLast(12)) { log ->
                val isSystem = log.first == "System"
                val isBuyer = log.first == "Prospect"
                val isAE = log.first == "AE (You)"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = if (isAE) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isSystem -> Slate800.copy(alpha = 0.5f)
                                    isBuyer -> Slate800
                                    else -> CyberGreenVariant.copy(alpha = 0.4f)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    isSystem -> Slate700
                                    isBuyer -> ElectricBlue.copy(alpha = 0.4f)
                                    else -> CyberGreen.copy(alpha = 0.4f)
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = log.first,
                            color = when {
                                isSystem -> Slate400
                                isBuyer -> ElectricBlue
                                else -> CyberGreen
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = log.second,
                            color = Slate100,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // AE Response input field at bottom
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = customInputText,
                            onValueChange = { customInputText = it },
                            placeholder = { Text("Speak or type custom pitch script...", color = Slate400, fontSize = 13.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = 80.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Slate900,
                                unfocusedContainerColor = Slate900,
                                focusedTextColor = Slate100,
                                unfocusedTextColor = Slate100,
                                cursorColor = CyberGreen,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(8.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (customInputText.isNotBlank()) {
                                    viewModel.handleUserPitch(customInputText)
                                    customInputText = ""
                                    focusManager.clearFocus()
                                }
                            })
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isProspectReplying) Slate700 else CyberGreen)
                                .clickable(enabled = !isProspectReplying && customInputText.isNotBlank()) {
                                    viewModel.handleUserPitch(customInputText)
                                    customInputText = ""
                                    focusManager.clearFocus()
                                }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isProspectReplying) {
                                CircularProgressIndicator(color = Slate400, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Filled.ArrowUpward, "Send Text", tint = Slate900, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        } else {
            // General Sales guidelines & coaching advice
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, "Shield logo", tint = CyberGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Training Guidelines & Playbook Setup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Slate100
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "To test Jeeva Sales Copilot, select 'Initiate Coached Call Simulation' and choose a training persona like 'Skeptical CTO'. Once connected:",
                            color = Slate100,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "1. AI Agents will track your script in real-time.",
                            color = Slate400,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "2. Prompt Whisper cards will flash script options, countering price or product competitors.",
                            color = Slate400,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "3. You can click any quick-preset script badge to instantly output answers without manual typing, or type custom script pitches in the chat editor.",
                            color = Slate400,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "4. End and review metrics to sync results into CRM records.",
                            color = Slate400,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Persona Selection Dialog
    if (showPersonaDialog) {
        AlertDialog(
            onDismissRequest = { showPersonaDialog = false },
            title = {
                Text(
                    "Choose Prospect Personality",
                    color = Slate100,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            containerColor = Slate800,
            tonalElevation = 8.dp,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Each persona triggers distinctive objections (Price tags, Gong comparisons, CRM automation webhooks, early timing brush-offs) to stretch your sales reflexes.",
                        color = Slate400,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    prospectPersonas.forEach { (nameOfPers, desc) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Slate900),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.startNewCall(nameOfPers)
                                    showPersonaDialog = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    nameOfPers,
                                    color = CyberGreen,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    desc,
                                    color = Slate100,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPersonaDialog = false }) {
                    Text("Close", color = CyberGreen, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// ==========================================
// TAB 2: Analytics, Charts & Salesforce CRM Sync
// ==========================================

@Composable
fun SessionHistoryScreen(viewModel: SalesViewModel) {
    val historicSessions by viewModel.allSessions.collectAsState()
    val syncStates by viewModel.crmSyncStates.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. HISTORIC METRICS SUMMARY BOARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Jeeva Coach Performance Summary",
                        color = CyberGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Historical Session Logs & CRM Synchronization",
                        color = Slate100,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val totalCallsCount = historicSessions.size
                    val averageScore = if (historicSessions.isNotEmpty()) historicSessions.map { it.score }.average().toInt() else 0
                    val totalObjectionsCaught = if (historicSessions.isNotEmpty()) historicSessions.sumOf { it.objectionsDetected } else 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("TRAINED CALLS", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("$totalCallsCount sessions", color = Slate100, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text("AVG CO-PILOT SCORE", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("$averageScore / 100", color = CyberGreen, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                        Column {
                            Text("OBJECTIONS MET", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("$totalObjectionsCaught", color = GoldenYellow, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // --- EMPTY STATE REVIEWS ---
        if (historicSessions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.History,
                            "Empty Logs",
                            tint = Slate700,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Training Sessions Registered Yet",
                            color = Slate100,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Launch a call simulation in Tab 1, handle objections, and record performance diagnostics locally.",
                            color = Slate400,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "COMPLETED TRAINING CALLS HISTORY:",
                    color = Slate400,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // --- LIST OF DECK LOG CARDS ---
            items(historicSessions) { session ->
                val syncStatus = syncStates[session.id] ?: if (session.isSyncedCrm) "Synced" else "Idle"
                val df = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                val formattedDate = df.format(Date(session.sessionDate))

                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (session.score >= 80) CyberGreen else GoldenYellow)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        session.clientName,
                                        color = Slate100,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Text(
                                    text = formattedDate,
                                    color = Slate400,
                                    fontSize = 11.sp
                                )
                            }

                            // Performance Grade Circle Badge
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Slate900)
                                    .border(2.dp, CyberGreen, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "${session.score}",
                                        color = CyberGreen,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "Score",
                                        color = Slate400,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Divider(color = Slate700, modifier = Modifier.padding(vertical = 8.dp))

                        // Render Stats Details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Topic: ${session.productName}",
                                color = Slate400,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1.0f)
                            )
                            Text(
                                text = "Talk Ratio: AE ${session.sellerRatio.toInt()}% / Client ${session.buyerRatio.toInt()}%",
                                color = Slate400,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Objections Met: ${session.objectionsDetected}",
                                color = Slate400,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1.0f)
                            )
                            Text(
                                text = "Buyer Tone: ${session.sentiment}",
                                color = Slate400,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = session.feedback,
                            color = Slate100,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .background(Slate900, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Sync status with animation
                            when (syncStatus) {
                                "Syncing" -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            color = CyberGreen,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pushing logs to Salesforce CRM...", color = CyberGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                "Synced" -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            "Synced logo",
                                            tint = CyberGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Synced & Logged to CRM", color = CyberGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { viewModel.syncToCrm(session.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Slate900),
                                        border = BorderStroke(1.dp, CyberGreen),
                                        modifier = Modifier.height(34.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Autorenew,
                                            contentDescription = "Sync",
                                            tint = CyberGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Push to Salesforce CRM", color = CyberGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Delete button
                            IconButton(
                                onClick = { viewModel.deleteSession(session.id) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Filled.Delete, "Delete", tint = CrimsonRed.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// TAB 3: Battlefield guides & custom Battlecards (RAG Local Memory)
// ==========================================

@Composable
fun BattleCardsScreen(viewModel: SalesViewModel) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val playbooksList by viewModel.searchedBattleCards.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }

    // Forms fields for adding custom scripts
    var cardTitle by remember { mutableStateOf("") }
    var cardObjection by remember { mutableStateOf("") }
    var cardCategory by remember { mutableStateOf("Price") }
    var cardResponse by remember { mutableStateOf("") }

    val categories = listOf("Price", "Competitor", "Budget", "Technical", "Timing")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Header Playbook ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Sales Knowledge Base & RAG Memory",
                        color = CyberGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Corporate Objection Battle Cards",
                        color = Slate100,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Review ready-made tactics, rebuttals, or supply custom battle cards. The live Co-pilot query model references these scripts during zoom sales simulations.",
                        color = Slate400,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, "Add card Icon", tint = Slate900)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Custom Battle Card Tool", color = Slate900, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // --- SEARCH HEADER ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Search,
                        "Search Guide",
                        tint = Slate400,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    TextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        placeholder = { Text("Filter custom objections or keywords...", color = Slate400, fontSize = 14.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = Slate100,
                            unfocusedTextColor = Slate100,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }

        // --- BATTLE CARDS RENDER ---
        if (playbooksList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No match for current filters",
                        color = Slate400,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            items(playbooksList) { card ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Slate800),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (card.isCustom) ElectricBlue.copy(alpha = 0.5f) else Slate700
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        card.title,
                                        color = CyberGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (card.isCustom) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ElectricBlue.copy(alpha = 0.2f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("Custom", color = ElectricBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    text = "Category: ${card.category}",
                                    color = Slate400,
                                    fontSize = 11.sp
                                )
                            }

                            if (card.isCustom) {
                                IconButton(
                                    onClick = { viewModel.removeBattleCard(card.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.Close, "Delete card", tint = CrimsonRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Objection trigger keyword representation
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Slate900, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                "TRIGGER PITCH COMPLIANCE DETECTOR:",
                                color = GoldenYellow,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                "\"${card.triggerObjection}\"",
                                color = Slate100,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberGreenVariant.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .border(1.dp, CyberGreen.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                "JEEVA PITCH COACH REBUTTAL TRACK:",
                                color = CyberGreen,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                card.pitchResponse,
                                color = Slate100,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Create Battle Card Dialog
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = {
                Text(
                    "Insert Battlecard Key Rebuttal",
                    color = Slate100,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            containerColor = Slate800,
            tonalElevation = 8.dp,
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = cardTitle,
                        onValueChange = { cardTitle = it },
                        label = { Text("Card Name/Title") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate100,
                            unfocusedTextColor = Slate100,
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = Slate700
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = cardObjection,
                        onValueChange = { cardObjection = it },
                        label = { Text("If buyer objects with: (e.g., No budget)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate100,
                            unfocusedTextColor = Slate100,
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = Slate700
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category Selector Row
                    Text("Objection Category Type:", color = Slate400, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categories.take(3).forEach { cat ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (cardCategory == cat) CyberGreen else Slate900)
                                    .clickable { cardCategory = cat }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(cat, color = if (cardCategory == cat) Slate900 else Slate100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        categories.drop(3).forEach { cat ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (cardCategory == cat) CyberGreen else Slate900)
                                    .clickable { cardCategory = cat }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(cat, color = if (cardCategory == cat) Slate900 else Slate100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = cardResponse,
                        onValueChange = { cardResponse = it },
                        label = { Text("Jeeva AI Recommended Script Rebuttal") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Slate100,
                            unfocusedTextColor = Slate100,
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = Slate700
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cardTitle.isNotBlank() && cardObjection.isNotBlank() && cardResponse.isNotBlank()) {
                            viewModel.createCustomBattleCard(
                                title = cardTitle,
                                objectionText = cardObjection,
                                category = cardCategory,
                                responseScript = cardResponse
                            )
                            // reset
                            cardTitle = ""
                            cardObjection = ""
                            cardResponse = ""
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen)
                ) {
                    Text("Save Battlecard", color = Slate900, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = Slate400)
                }
            }
        )
    }
}

// ==========================================
// TAB 4: Enterprise Licensing Monetization & CRM justification calculator
// ==========================================

@Composable
fun PricingCalculatorScreen(viewModel: SalesViewModel) {
    val seatsCount by viewModel.teamSeatsCount.collectAsState()
    val isYearly by viewModel.billingYearly.collectAsState()

    val tierName = viewModel.getSaaSTierName()
    val seatRate = viewModel.computeSeatMonthlyRate()
    val totalMonthlyCost = viewModel.computeTotalCost()

    // ROI Computation
    // Assuming each sales rep closes an average of 4 deals a month worth $5000 each.
    // If Jeeva increases close rate by 20%, that's +0.8 deals per AE per month.
    // That equals 0.8 * $5000 = $4000 extra revenue per seat, per month!
    val estimatedMonthlyRevBonusPerSeat = 4000
    val totalRevenueImpact = seatsCount * estimatedMonthlyRevBonusPerSeat
    val returnOnInvestmentPercentage = if (totalMonthlyCost > 0) {
        ((totalRevenueImpact - totalMonthlyCost) * 100) / totalMonthlyCost
    } else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- Header pricing ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Jeeva Core SaaS Scale Index",
                        color = CyberGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "SaaS Licensing & ROI Calculator",
                        color = Slate100,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Demonstrate the commercial monetization model of Jeeva. Drag the slider to represent your sales team size and compare costs vs CRM pipeline growth ROI.",
                        color = Slate400,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // --- CALCULATION TOGGLES AND METERS ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Team seats selection slider
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Sales Team Licenses",
                            color = Slate100,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Slate900)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "$seatsCount AEs / Seats",
                                color = CyberGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = seatsCount.toFloat(),
                        onValueChange = { viewModel.setTeamSeats(it.toInt()) },
                        valueRange = 1f..150f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberGreen,
                            activeTrackColor = CyberGreen,
                            inactiveTrackColor = Slate700
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Billing cycle toggle
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                "Billing Commitment",
                                color = Slate100,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                "Save 20% on Annual billing plans",
                                color = Slate400,
                                fontSize = 11.sp
                            )
                        }

                        // Switch Custom Toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Slate900)
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (!isYearly) ElectricBlue else Color.Transparent)
                                    .clickable { viewModel.setBillingCycle(false) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Monthly", color = Slate100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isYearly) ElectricBlue else Color.Transparent)
                                    .clickable { viewModel.setBillingCycle(true) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Annual", color = Slate100, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // --- PLAN DETAILS OUTCOMES ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Plan Match Status: $tierName",
                        color = CyberGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("LICENSE RATE / SEAT", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("$$seatRate / month", color = Slate100, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("TOTAL LICENSING INVESTMENT", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("$$totalMonthlyCost / month", color = Slate100, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = Slate700)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Features of the package
                    Text("TIER ENCLOSURE FEATURES & PRIVILEGES:", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    val perks = when {
                        seatsCount <= 5 -> listOf(
                            "Full access to live Whisper Objection coaching",
                            "Memory lookup space for up to 20 custom battle cards",
                            "Standard CRM log push to Salesforce/HubSpot"
                        )
                        seatsCount <= 30 -> listOf(
                            "Full live audio analysis and sentiment detection",
                            "Uncapped RAG database & playbook search entries",
                            "Advanced CRM synchronization for team reviews"
                        )
                        else -> listOf(
                            "Ultra-low latency audio processing pipeline",
                            "Dynamic team compliance leaderboard analytics",
                            "Custom fine-tuned sales playbook models with dedicated support"
                        )
                    }

                    perks.forEach { perk ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, "Perk complete logo", tint = CyberGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(perk, color = Slate100, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // --- ROI PROJECTION BOARD ---
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Slate800),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CyberGreen),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "ESTIMATED CRM QUOTA PIPELINE IMPACT",
                        color = CyberGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Based on typical close-rate lifts, Jeeva AI is estimated to deliver ++$$totalRevenueImpact in added pipeline sales revenue per month across your team.",
                        color = Slate100,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ADDED REVENUE GAIN", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("+$${totalRevenueImpact} / mo", color = CyberGreen, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ROI RATIO", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("$returnOnInvestmentPercentage% positive", color = ElectricBlue, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
