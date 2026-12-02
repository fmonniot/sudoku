package eu.monniot.sudoku

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.monniot.sudoku.data.GameRecord
import eu.monniot.sudoku.data.HistoryStore
import eu.monniot.sudoku.data.SavedGameStore
import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.data.SettingsRepository
import eu.monniot.sudoku.data.Stats
import eu.monniot.sudoku.data.ThemeMode
import eu.monniot.sudoku.data.Toggle
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Generator
import eu.monniot.sudoku.game.Game
import eu.monniot.sudoku.game.GameStatus
import eu.monniot.sudoku.ui.game.GameActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class SudokuViewModel(app: Application) : AndroidViewModel(app), GameActions {
    private val settingsRepo = SettingsRepository(app)
    private val savedGame = SavedGameStore(app)
    private val history = HistoryStore(app)

    /** Null until the stored values are read; screens wait for it. */
    val settings: StateFlow<Settings?> = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _game = MutableStateFlow<Game?>(null)

    /** The current game: in progress, or just finished (solved or lost). */
    val game: StateFlow<Game?> = _game.asStateFlow()

    private val _records = MutableStateFlow<List<GameRecord>>(emptyList())
    val stats: StateFlow<Stats> = _records.map { Stats(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Stats(emptyList()))

    private val _loaded = MutableStateFlow(false)

    /** True once the saved game and the history have been read. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _generating = MutableStateFlow<Difficulty?>(null)

    /** Difficulty of the puzzle being generated, if any. */
    val generating: StateFlow<Difficulty?> = _generating.asStateFlow()

    private val _dailyGenerating = MutableStateFlow(false)

    /** Whether the puzzle being generated is today's daily challenge. */
    val dailyGenerating: StateFlow<Boolean> = _dailyGenerating.asStateFlow()

    private val _today = MutableStateFlow(LocalDate.now())

    /** The current date, updated when it changes (checked every second). */
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _readyToOpen = MutableStateFlow<String?>(null)

    /**
     * Set once a game asked for with [newGame] or [playDaily] is ready: the route of
     * the screen that asked. The UI opens the game if it is still on that screen,
     * then calls [readyHandled].
     */
    val readyToOpen: StateFlow<String?> = _readyToOpen.asStateFlow()

    /** Whether the game screen is on screen with the app in the foreground. */
    private var clockRunning = false

    /** Time up to which the game's clock has been counted. */
    private var countedUntil = SystemClock.elapsedRealtime()

    init {
        viewModelScope.launch {
            _records.value = history.load()
            _game.value = savedGame.load()?.takeIf { it.status == GameStatus.Playing }
            _loaded.value = true
            persistGameChanges()
        }
        viewModelScope.launch { runClock() }
    }

    @OptIn(FlowPreview::class)
    private suspend fun persistGameChanges() {
        // The clock changes the game every second; only moves are worth a write here.
        // The time is saved with them, and when the app goes to the background.
        _game.drop(1)
            .distinctUntilChangedBy { it?.copy(elapsedMs = 0) }
            .debounce(400)
            .collect { save(_game.value) }
    }

    private suspend fun save(game: Game?) {
        savedGame.save(game?.takeIf { it.status == GameStatus.Playing })
    }

    private suspend fun runClock() {
        while (true) {
            delay(1000)
            countTime()
            _today.value = LocalDate.now()
        }
    }

    /**
     * Adds the time since the last count to the game, if its clock is running.
     * Called before anything that starts or stops the clock, so that only time
     * spent playing is counted.
     */
    private fun countTime() {
        val now = SystemClock.elapsedRealtime()
        if (clockRunning) _game.update { it?.tick(now - countedUntil) }
        countedUntil = now
    }

    private fun today(): LocalDate = LocalDate.now().also { _today.value = it }

    // --- Navigation-level actions ---

    /** Starts generating a new game, asked for from the screen at route [from]. */
    fun newGame(difficulty: Difficulty, from: String) {
        if (_generating.value != null) return
        _generating.value = difficulty
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) { Generator.generate(difficulty) }
            start(Game.new(puzzle, difficulty), from)
            _generating.value = null
        }
    }

    /** Resumes today's daily challenge if it is the current game, otherwise starts it. */
    fun playDaily(from: String) {
        val date = today()
        val current = _game.value
        if (current != null && current.daily == date.toString() && current.status == GameStatus.Playing) {
            resume()
            _readyToOpen.value = from
            return
        }
        if (_generating.value != null) return
        val difficulty = Difficulty.forDaily(date)
        _generating.value = difficulty
        _dailyGenerating.value = true
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) { Generator.daily(date) }
            start(Game.new(puzzle, difficulty, daily = date.toString()), from)
            _generating.value = null
            _dailyGenerating.value = false
        }
    }

    private fun start(game: Game, from: String) {
        countTime()
        _game.value = game
        _readyToOpen.value = from
    }

    fun readyHandled() {
        _readyToOpen.value = null
    }

    fun resume() {
        countTime()
        _game.update { it?.setPaused(false) }
    }

    /** Called by the game screen as it becomes visible or hidden. */
    fun setClockRunning(running: Boolean) {
        countTime()
        clockRunning = running
    }

    /** The app went to the background: hide the board and save now. */
    fun onAppStopped() {
        countTime()
        clockRunning = false
        _game.update { it?.setPaused(true) }
        viewModelScope.launch { save(_game.value) }
    }

    // --- Game actions ---

    private fun play(transform: (Game) -> Game) {
        countTime()
        val before = _game.value ?: return
        val after = transform(before)
        if (after === before) return
        _game.value = after
        if (before.status == GameStatus.Playing && after.status != GameStatus.Playing) finish(after)
    }

    private fun finish(game: Game) {
        val record = GameRecord(
            id = game.id,
            difficulty = game.difficulty,
            // A daily counts for its own day, even when finished after midnight.
            date = game.daily ?: today().toString(),
            timeMs = game.elapsedMs,
            mistakes = game.mistakes,
            hints = game.hintsUsed,
            solved = game.status == GameStatus.Solved,
            daily = game.daily != null,
        )
        _records.update { it + record }
        viewModelScope.launch { history.save(_records.value) }
    }

    override fun select(cell: Int) = play { it.select(cell) }
    override fun input(digit: Int) = play { it.input(digit, settings.value ?: Settings()) }
    override fun erase() = play { it.erase() }
    override fun undo() = play { it.undo() }
    override fun hint() = play { if (settings.value?.hints == false) it else it.hint() }
    override fun toggleNotesMode() = play { it.toggleNotesMode() }
    override fun setPaused(paused: Boolean) = play { it.setPaused(paused) }

    // --- Settings ---

    fun setToggle(toggle: Toggle, value: Boolean) {
        viewModelScope.launch { settingsRepo.set(toggle, value) }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setTheme(mode) }
    }
}
