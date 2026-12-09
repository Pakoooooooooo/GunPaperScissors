package com.pamage.gunpaperscissors

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

object GameDebugLogStore {
    private const val TAG = "GameDebugLogStore"
    private const val LOG_DIRECTORY = "game_debug_logs"
    private const val PREFERENCES = "game_debug_logs"
    private val lock = Any()
    private val writeExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "game-debug-log").apply { isDaemon = true }
    }
    private var appContext: Context? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    fun initialize(context: Context) {
        appContext = context.applicationContext
        logsDirectory().mkdirs()
    }

    fun startGame(gameId: String, players: String) {
        try {
            writeExecutor.execute {
                try {
                    synchronized(lock) {
                        val context = requireContext()
                        val timestamp = System.currentTimeMillis()
                        val safeGameId = gameId.filter { it.isLetterOrDigit() }.ifBlank { "unknown" }
                        val file = File(logsDirectory(), "game_${safeGameId}_$timestamp.txt")
                        file.writeText(
                            "Game debug log\nGame ID: $gameId\nStarted: ${dateFormat.format(Date(timestamp))}\nPlayers: $players\n\n"
                        )
                        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                            .edit()
                            .putString(activeLogKey(gameId), file.name)
                            .apply()
                        pruneOldLogs()
                    }
                } catch (error: Exception) {
                    Log.e(TAG, "Could not start debug log for game $gameId", error)
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Could not queue debug log for game $gameId", error)
        }
    }

    fun append(gameId: String, event: String) {
        if (gameId.isBlank()) return
        try {
            writeExecutor.execute {
                try {
                    synchronized(lock) {
                        val context = requireContext()
                        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                        val fileName = preferences.getString(activeLogKey(gameId), null)
                        val file = fileName?.let { File(logsDirectory(), it) }
                            ?.takeIf { it.parentFile == logsDirectory() && it.exists() }
                            ?: run {
                                val timestamp = System.currentTimeMillis()
                                val safeGameId = gameId.filter { it.isLetterOrDigit() }.ifBlank { "unknown" }
                                File(logsDirectory(), "game_${safeGameId}_$timestamp.txt").also {
                                    it.writeText(
                                        "Game debug log\nGame ID: $gameId\nStarted: ${dateFormat.format(Date(timestamp))}\n\n"
                                    )
                                    preferences.edit().putString(activeLogKey(gameId), it.name).apply()
                                }
                            }
                        file.appendText("[${dateFormat.format(Date())}] $event\n")
                    }
                } catch (error: Exception) {
                    Log.e(TAG, "Could not append debug log for game $gameId", error)
                }
            }
        } catch (error: Exception) {
            Log.e(TAG, "Could not queue debug log for game $gameId", error)
        }
    }

    fun listLogs(): List<GameDebugLog> {
        flushPendingWrites()
        return synchronized(lock) {
            logsDirectory().listFiles()
                .orEmpty()
                .filter { it.isFile && it.extension == "txt" }
                .map { file ->
                    val gameId = file.useLines { lines ->
                        lines.drop(1).firstOrNull()?.removePrefix("Game ID: ").orEmpty()
                    }
                    GameDebugLog(file.name, gameId, file.lastModified())
                }
                .sortedByDescending { it.lastModified }
        }
    }

    fun read(log: GameDebugLog): String {
        flushPendingWrites()
        return synchronized(lock) {
            logFile(log.fileName).readText()
        }
    }

    fun file(log: GameDebugLog): File = synchronized(lock) {
        logFile(log.fileName)
    }

    private fun pruneOldLogs() {
        logsDirectory().listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension == "txt" }
            .sortedByDescending { it.lastModified() }
            .drop(25)
            .forEach { oldLog ->
                if (!oldLog.delete()) Log.w(TAG, "Could not delete old debug log ${oldLog.name}")
            }
    }

    private fun flushPendingWrites() {
        try {
            writeExecutor.submit {}.get()
        } catch (error: Exception) {
            Log.e(TAG, "Could not flush pending game logs", error)
        }
    }

    private fun activeLogKey(gameId: String) = "active_${gameId.filter { it.isLetterOrDigit() }}"

    private fun logFile(fileName: String): File {
        require(fileName.matches(Regex("""game_[A-Za-z0-9]+_\d+\.txt"""))) {
            "Invalid game log file name"
        }
        return File(logsDirectory(), fileName)
    }

    private fun logsDirectory(): File = File(requireContext().filesDir, LOG_DIRECTORY)

    private fun requireContext(): Context =
        checkNotNull(appContext) { "Game debug log store is not initialized" }
}
