package eu.monniot.sudoku.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import eu.monniot.sudoku.game.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

/** A JSON value kept in one file under the app's private storage. */
private class JsonFile<T>(private val dir: File, private val name: String, private val serializer: KSerializer<T>) {
    private val file = AtomicFile(File(dir, name))

    /**
     * The stored value, or null if there is none. A file that can't be read is moved
     * aside rather than left to be overwritten by the next write, so that its data
     * isn't lost.
     */
    suspend fun read(): T? = withContext(Dispatchers.IO) {
        if (!file.baseFile.exists()) return@withContext null
        try {
            json.decodeFromString(serializer, file.readFully().decodeToString())
        } catch (e: Exception) {
            val aside = File(dir, "$name.unreadable-${System.currentTimeMillis()}")
            val moved = file.baseFile.renameTo(aside)
            Log.e("Sudoku", "Could not read $name; " + if (moved) "moved it to ${aside.name}" else "could not move it aside", e)
            null
        }
    }

    /** Stores [value], or deletes the file for null. A failed write is logged and the old file kept. */
    suspend fun write(value: T?): Unit = withContext(Dispatchers.IO) {
        try {
            if (value == null) {
                file.delete()
                return@withContext
            }
            val out = file.startWrite()
            try {
                out.write(json.encodeToString(serializer, value).encodeToByteArray())
                file.finishWrite(out)
            } catch (e: Exception) {
                file.failWrite(out)
                throw e
            }
        } catch (e: Exception) {
            Log.e("Sudoku", "Could not write $name", e)
        }
    }
}

/** The game in progress, if any. */
class SavedGameStore(context: Context) {
    private val file = JsonFile(context.filesDir, "current_game.json", Game.serializer())
    suspend fun load(): Game? = file.read()
    suspend fun save(game: Game?) = file.write(game)
}

/** Every finished game, oldest first. */
class HistoryStore(context: Context) {
    private val file = JsonFile(context.filesDir, "history.json", ListSerializer(GameRecord.serializer()))
    suspend fun load(): List<GameRecord> = file.read() ?: emptyList()
    suspend fun save(records: List<GameRecord>) = file.write(records)
}
