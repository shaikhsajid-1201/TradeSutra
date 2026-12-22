package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.TradeSutraRepository
import com.example.data.local.BookmarkEntity
import com.example.data.local.ChallengeEntity
import com.example.data.local.DailyNoteEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.StrategyEntity
import com.example.data.local.TradeEntity
import com.example.data.local.TradeSutraDatabase
import com.example.data.local.UserPreferences
import com.example.domain.AnalyticsEngine
import com.example.domain.AnalyticsSummary
import com.example.domain.DateUtils
import com.example.domain.ExportRange
import com.example.domain.ReportExportEngine
import com.example.domain.StreakBadgeEngine
import com.example.domain.StreakSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val trades: List<TradeEntity> = emptyList(),
    val strategies: List<StrategyEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val dailyNotes: Map<String, DailyNoteEntity> = emptyMap(),
    val challenges: List<ChallengeEntity> = emptyList(),
    val analytics: AnalyticsSummary = AnalyticsEngine.compute(emptyList(), 0.0),
    val streaks: StreakSummary = StreakBadgeEngine.computeStreaks(emptyList())
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val undoAction: (() -> Unit)? = null) : UiEvent
}

private data class RawCoreData(
    val trades: List<TradeEntity>,
    val strategies: List<StrategyEntity>,
    val bookmarks: List<BookmarkEntity>
)

private data class RawAuxData(
    val notes: List<DailyNoteEntity>,
    val challenges: List<ChallengeEntity>,
    val prefs: UserPreferences
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TradeSutraDatabase.getInstance(application)
    private val prefsManager = PreferencesManager(application)
    private val repository = TradeSutraRepository(db, prefsManager)

    private val _events = MutableSharedFlow<UiEvent>()
    val events = _events.asSharedFlow()

    private val coreFlow = combine(
        repository.trades,
        repository.strategies,
        repository.bookmarks
    ) { trades, strategies, bookmarks ->
        RawCoreData(trades, strategies, bookmarks)
    }

    private val auxFlow = combine(
        repository.dailyNotes,
        repository.challenges,
        repository.preferences
    ) { notes, challenges, prefs ->
        RawAuxData(notes, challenges, prefs)
    }

    val uiState: StateFlow<MainUiState> = combine(coreFlow, auxFlow) { core, aux ->
        val analytics = AnalyticsEngine.compute(core.trades, aux.prefs.startingCapitalInr)
        val streaks = StreakBadgeEngine.computeStreaks(core.trades)
        MainUiState(
            isLoading = false,
            preferences = aux.prefs,
            trades = core.trades,
            strategies = core.strategies,
            bookmarks = core.bookmarks,
            dailyNotes = aux.notes.associateBy { it.dateKey },
            challenges = aux.challenges,
            analytics = analytics,
            streaks = streaks
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    fun completeOnboarding(startingCapital: Double) {
        viewModelScope.launch { repository.completeOnboarding(startingCapital) }
    }

    fun showOnboardingAgain() {
        viewModelScope.launch { repository.resetOnboarding() }
    }

    fun updateAccountSettings(
        startingCapital: Double,
        dailyLossLimit: Double,
        maxTradesPerDay: Int,
        defaultBrokerage: Double
    ) {
        viewModelScope.launch {
            repository.updateAccountSettings(startingCapital, dailyLossLimit, maxTradesPerDay, defaultBrokerage)
            _events.emit(UiEvent.ShowMessage("Settings saved"))
        }
    }

    fun saveTrade(trade: TradeEntity) {
        viewModelScope.launch {
            repository.saveTrade(trade)
            _events.emit(UiEvent.ShowMessage(if (trade.id == 0L) "Trade logged" else "Trade updated"))
        }
    }

    fun deleteTrade(trade: TradeEntity) {
        viewModelScope.launch {
            repository.deleteTrade(trade)
            _events.emit(
                UiEvent.ShowMessage("Deleted ${trade.symbol}") {
                    viewModelScope.launch { repository.saveTrade(trade.copy(id = 0)) }
                }
            )
        }
    }

    fun saveStrategy(strategy: StrategyEntity) {
        viewModelScope.launch {
            repository.saveStrategy(strategy)
            _events.emit(UiEvent.ShowMessage("Strategy '${strategy.name}' saved"))
        }
    }

    fun deleteStrategy(strategy: StrategyEntity) {
        viewModelScope.launch {
            repository.deleteStrategy(strategy)
            _events.emit(
                UiEvent.ShowMessage("Deleted '${strategy.name}'") {
                    viewModelScope.launch { repository.saveStrategy(strategy.copy(id = 0)) }
                }
            )
        }
    }

    fun saveBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.saveBookmark(bookmark)
            _events.emit(UiEvent.ShowMessage("Link saved to Bookmarks"))
        }
    }

    fun toggleBookmarkPin(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.saveBookmark(bookmark.copy(isPinned = !bookmark.isPinned))
        }
    }

    fun deleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmark)
            _events.emit(
                UiEvent.ShowMessage("Removed link") {
                    viewModelScope.launch { repository.saveBookmark(bookmark.copy(id = 0)) }
                }
            )
        }
    }

    fun saveDailyNote(note: DailyNoteEntity) {
        viewModelScope.launch {
            repository.upsertDailyNote(note.copy(updatedAt = System.currentTimeMillis()))
            _events.emit(UiEvent.ShowMessage("Note saved for ${DateUtils.shortDate(note.dateKey)}"))
        }
    }

    fun saveChallenge(challenge: ChallengeEntity) {
        viewModelScope.launch {
            repository.saveChallenge(challenge)
            _events.emit(UiEvent.ShowMessage("Challenge saved"))
        }
    }

    fun incrementChallengeDay(challenge: ChallengeEntity) {
        viewModelScope.launch {
            val next = (challenge.completedDays + 1).coerceAtMost(challenge.targetDays)
            repository.saveChallenge(challenge.copy(completedDays = next))
        }
    }

    fun decrementChallengeDay(challenge: ChallengeEntity) {
        viewModelScope.launch {
            val next = (challenge.completedDays - 1).coerceAtLeast(0)
            repository.saveChallenge(challenge.copy(completedDays = next))
        }
    }

    fun deleteChallenge(challenge: ChallengeEntity) {
        viewModelScope.launch {
            repository.deleteChallenge(challenge)
            _events.emit(UiEvent.ShowMessage("Challenge removed"))
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllUserData()
            _events.emit(UiEvent.ShowMessage("All local data cleared"))
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message))
        }
    }

    fun shareExportReport(context: Context, isPdf: Boolean, range: ExportRange) {
        val state = uiState.value
        val ok = ReportExportEngine.exportAndShare(
            context = context,
            isPdf = isPdf,
            range = range,
            trades = state.trades,
            startingCapital = state.preferences.startingCapitalInr
        )
        viewModelScope.launch {
            if (!ok) _events.emit(UiEvent.ShowMessage("Could not generate export file"))
        }
    }
}
