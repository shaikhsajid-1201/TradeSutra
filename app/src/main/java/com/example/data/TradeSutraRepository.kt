package com.example.data

import com.example.data.local.BookmarkEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.DailyNoteEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeSutraDatabase
import com.example.data.local.UserPreferences
import kotlinx.coroutines.flow.Flow

class TradeSutraRepository(
    private val db: TradeSutraDatabase,
    private val prefs: PreferencesManager
) {
    val trades: Flow<List<TradeEntity>> = db.tradeDao().observeAllTrades()
    val strategies: Flow<List<StrategyEntity>> = db.strategyDao().observeAllStrategies()
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAllBookmarks()
    val dailyNotes: Flow<List<DailyNoteEntity>> = db.dailyNoteDao().observeAllDailyNotes()
    val challenges: Flow<List<ChallengeEntity>> = db.challengeDao().observeAllChallenges()
    val preferences: Flow<UserPreferences> = prefs.preferencesFlow

    suspend fun saveTrade(trade: TradeEntity): Long = db.tradeDao().insert(trade)
    suspend fun deleteTrade(trade: TradeEntity) = db.tradeDao().delete(trade)

    suspend fun saveStrategy(strategy: StrategyEntity): Long = db.strategyDao().insert(strategy)
    suspend fun deleteStrategy(strategy: StrategyEntity) = db.strategyDao().delete(strategy)

    suspend fun saveBookmark(bookmark: BookmarkEntity): Long = db.bookmarkDao().insert(bookmark)
    suspend fun deleteBookmark(bookmark: BookmarkEntity) = db.bookmarkDao().delete(bookmark)

    suspend fun upsertDailyNote(note: DailyNoteEntity) = db.dailyNoteDao().upsert(note)

    suspend fun saveChallenge(challenge: ChallengeEntity): Long = db.challengeDao().insert(challenge)
    suspend fun deleteChallenge(challenge: ChallengeEntity) = db.challengeDao().delete(challenge)

    suspend fun completeOnboarding(startingCapital: Double) = prefs.completeOnboarding(startingCapital)
    suspend fun resetOnboarding() = prefs.resetOnboarding()

    suspend fun updateAccountSettings(
        startingCapital: Double,
        dailyLossLimit: Double,
        maxTradesPerDay: Int,
        defaultBrokerage: Double
    ) = prefs.updateAccountSettings(startingCapital, dailyLossLimit, maxTradesPerDay, defaultBrokerage)

    suspend fun clearAllUserData() {
        db.tradeDao().deleteAll()
        db.strategyDao().deleteAll()
        db.bookmarkDao().deleteAll()
        db.dailyNoteDao().deleteAll()
        db.challengeDao().deleteAll()
        prefs.resetFinancials()
    }
}
