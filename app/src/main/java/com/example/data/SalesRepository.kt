package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class SalesRepository(private val salesDao: SalesDao) {

    val allSessions: Flow<List<CoachingSession>> = salesDao.getAllSessions()
    val allBattleCards: Flow<List<BattleCard>> = salesDao.getAllBattleCards()

    suspend fun insertSession(session: CoachingSession): Long = withContext(Dispatchers.IO) {
        salesDao.insertSession(session)
    }

    suspend fun deleteSession(id: Int) = withContext(Dispatchers.IO) {
        salesDao.deleteSessionById(id)
    }

    suspend fun syncSessionToCrm(id: Int) = withContext(Dispatchers.IO) {
        salesDao.markSyncedToCrm(id)
    }

    suspend fun insertBattleCard(card: BattleCard): Long = withContext(Dispatchers.IO) {
        salesDao.insertBattleCard(card)
    }

    suspend fun deleteBattleCard(id: Int) = withContext(Dispatchers.IO) {
        salesDao.deleteBattleCardById(id)
    }

    fun searchBattleCards(query: String): Flow<List<BattleCard>> {
        return salesDao.searchBattleCards("%$query%")
    }

    suspend fun checkAndPreseedBattleCards() = withContext(Dispatchers.IO) {
        val currentCards = allBattleCards.firstOrNull() ?: emptyList()
        if (currentCards.isEmpty()) {
            val preseeded = listOf(
                BattleCard(
                    title = "ROI & High SaaS Price",
                    triggerObjection = "Your software is too expensive for our current sales budget.",
                    category = "Price",
                    pitchResponse = "I hear you, budget is tight. Let's look at net business impact: Jeeva AI reduces onboarding time by 30% and boosts close rates by 18-22%. For typical seed teams, that's $40k+ in extra pipeline in month 1, making the seat cost carbon-copy self-funding.",
                    isCustom = false
                ),
                BattleCard(
                    title = "vs. Gong & Post-Call Audits",
                    triggerObjection = "We already use Gong/Outreach for recording reviews.",
                    category = "Competitor",
                    pitchResponse = "Gong is great for post-call autopsies and CRM summaries. But Jeeva AI is active live coaching. Gong tells you why you lost a lead yesterday; Jeeva whispers the winning playbook answer in your ear so you close the sale right now, live on the call.",
                    isCustom = false
                ),
                BattleCard(
                    title = "Timeline / Send me an Email",
                    triggerObjection = "Just send me an email. We will review this next quarter.",
                    category = "Timing",
                    pitchResponse = "I can definitely send an email summary! Normally 'look next quarter' implies there's another blocker. May I ask: with pipeline conversion rates dropping across the board, what's the cost of waiting another 90 days to level up your team's closing skills?",
                    isCustom = false
                ),
                BattleCard(
                    title = "VP / Authority Deflection",
                    triggerObjection = "I need to review this with my VP or economic decider.",
                    category = "Authority",
                    pitchResponse = "Totally fair. VPs care about two-way integrations and security assurances. Let's construct a 1-page business brief together this week detailing how we save AEs 4 hours of CRM manual entry. Then you look like an internal hero when presenting next Tuesday.",
                    isCustom = false
                ),
                BattleCard(
                    title = "CRM Auto-Sync Support",
                    triggerObjection = "How does this integrate? Our reps hate updating Salesforce/HubSpot.",
                    category = "Technical",
                    pitchResponse = "We have native bi-directional CRM syncing. Within 5 seconds of hanging up, conversational logs, follow-up calendar items, and sales notes are autocompiled by AI and synced into the CRM record. AE data entry errors go to zero.",
                    isCustom = false
                )
            )
            for (card in preseeded) {
                salesDao.insertBattleCard(card)
            }
        }
    }
}
