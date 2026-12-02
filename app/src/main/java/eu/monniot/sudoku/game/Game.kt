package eu.monniot.sudoku.game

import eu.monniot.sudoku.data.Settings
import eu.monniot.sudoku.engine.Difficulty
import eu.monniot.sudoku.engine.Grid
import eu.monniot.sudoku.engine.Puzzle
import kotlinx.serialization.Serializable

const val MAX_HINTS = 3
const val MAX_MISTAKES = 3
private const val MAX_HISTORY = 300

@Serializable
enum class GameStatus { Playing, Solved, Lost }

/** Board contents that undo restores. [notes] holds one bitmask per cell (bit d = digit d). */
@Serializable
data class Snapshot(val values: List<Int>, val notes: List<Int>)

@Serializable
data class Game(
    val id: Long,
    val difficulty: Difficulty,
    /** ISO date of the daily challenge, null for a regular game. */
    val daily: String? = null,
    val puzzle: Puzzle,
    /** Current value of every cell, givens included; 0 = empty. */
    val values: List<Int> = puzzle.givens,
    val notes: List<Int> = List(81) { 0 },
    val selected: Int? = null,
    val notesMode: Boolean = false,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val elapsedMs: Long = 0,
    val paused: Boolean = false,
    val status: GameStatus = GameStatus.Playing,
    val history: List<Snapshot> = emptyList(),
) {
    val hintsLeft: Int get() = MAX_HINTS - hintsUsed
    val isOver: Boolean get() = status != GameStatus.Playing
    val canUndo: Boolean get() = history.isNotEmpty() && !paused && !isOver

    /** Whether an entry in the selected cell would be taken (it may still change nothing). */
    val canEditSelected: Boolean get() = editable(selected)

    fun isGiven(i: Int) = puzzle.givens[i] != 0
    fun isWrong(i: Int) = values[i] != 0 && values[i] != puzzle.solution[i]
    fun hasNote(i: Int, d: Int) = notes[i] and (1 shl d) != 0
    fun notesOf(i: Int): List<Int> = (1..9).filter { hasNote(i, it) }

    /** Cells currently holding a value, givens included. */
    val filled: Int get() = values.count { it != 0 }

    /**
     * How many more of each digit (index 1..9) the board needs. Only correct
     * entries count when mistakes are shown, otherwise the count would reveal
     * which entries are wrong.
     */
    fun digitsLeft(showMistakes: Boolean): IntArray {
        val left = IntArray(10) { 9 }
        left[0] = 0
        for (i in 0 until 81) {
            val v = values[i]
            if (v != 0 && (!showMistakes || v == puzzle.solution[i])) left[v]--
        }
        return left
    }

    private fun snapshot() = Snapshot(values, notes)
    private fun pushHistory() = (history + snapshot()).takeLast(MAX_HISTORY)
    private fun editable(i: Int?) = i != null && !isGiven(i) && !paused && !isOver

    fun select(i: Int): Game = if (paused || isOver) this else copy(selected = i)

    fun toggleNotesMode(): Game = copy(notesMode = !notesMode)

    /** Enters [d] in the selected cell, or toggles it as a note in notes mode. */
    fun input(d: Int, settings: Settings): Game {
        val i = selected
        if (!editable(i)) return this
        i!!
        if (notesMode) {
            if (values[i] != 0) return this
            val notes = notes.toMutableList().also { it[i] = it[i] xor (1 shl d) }
            return copy(notes = notes, history = pushHistory())
        }
        if (values[i] == d) return this
        val correct = d == puzzle.solution[i]
        val values = values.toMutableList().also { it[i] = d }
        val notes = notes.toMutableList().also { it[i] = 0 }
        // With mistakes hidden, clearing notes only on correct entries would give the answer away.
        if (settings.autoRemoveNotes && (correct || !settings.showMistakes)) {
            clearNote(notes, i, d)
        }
        val mistake = !correct && settings.showMistakes
        val mistakes = if (mistake) mistakes + 1 else mistakes
        // Only a new mistake can end the game: with the limit switched on mid-game,
        // mistakes made while it was off don't make the next entry lose.
        val lost = mistake && settings.mistakeLimitActive && mistakes >= MAX_MISTAKES
        return copy(
            values = values,
            notes = notes,
            mistakes = mistakes,
            history = pushHistory(),
        ).withStatus(lost)
    }

    fun erase(): Game {
        val i = selected
        if (!editable(i)) return this
        i!!
        if (values[i] == 0 && notes[i] == 0) return this
        return copy(
            values = values.toMutableList().also { it[i] = 0 },
            notes = notes.toMutableList().also { it[i] = 0 },
            history = pushHistory(),
        )
    }

    fun undo(): Game {
        if (!canUndo) return this
        val last = history.last()
        return copy(values = last.values, notes = last.notes, history = history.dropLast(1))
    }

    /**
     * Fills the selected cell with its solution. When the selection is not a cell
     * that needs help, picks the first empty or wrong cell instead and selects it.
     */
    fun hint(): Game {
        if (hintsLeft <= 0 || paused || isOver) return this
        val target = selected?.takeIf { !isGiven(it) && values[it] != puzzle.solution[it] }
            ?: (0 until 81).firstOrNull { values[it] != puzzle.solution[it] }
            ?: return this
        val d = puzzle.solution[target]
        val values = values.toMutableList().also { it[target] = d }
        val notes = notes.toMutableList().also { it[target] = 0 }
        clearNote(notes, target, d)
        return copy(
            values = values,
            notes = notes,
            selected = target,
            hintsUsed = hintsUsed + 1,
            history = pushHistory(),
        ).withStatus(lost = false)
    }

    fun setPaused(paused: Boolean): Game = if (isOver) this else copy(paused = paused)

    fun tick(deltaMs: Long): Game =
        if (paused || isOver) this else copy(elapsedMs = elapsedMs + deltaMs)

    private fun withStatus(lost: Boolean): Game = when {
        values == puzzle.solution -> copy(status = GameStatus.Solved, selected = null, history = emptyList())
        lost -> copy(status = GameStatus.Lost)
        else -> this
    }

    private fun clearNote(notes: MutableList<Int>, i: Int, d: Int) {
        val mask = (1 shl d).inv()
        for (j in Grid.peers[i]) notes[j] = notes[j] and mask
    }

    companion object {
        fun new(puzzle: Puzzle, difficulty: Difficulty, daily: String? = null, now: Long = System.currentTimeMillis()) =
            Game(id = now, difficulty = difficulty, daily = daily, puzzle = puzzle)
    }
}
