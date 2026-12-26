package com.pamage.gunpaperscissors

import android.content.Intent
import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import android.util.Log
import androidx.compose.ui.graphics.toArgb
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import com.pamage.gunpaperscissors.data.FirestoreRepository
import com.pamage.gunpaperscissors.presentation.MainViewModel
import com.pamage.gunpaperscissors.ui.AppRoot
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import com.pamage.gunpaperscissors.domain.normalizedClothesIndex
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

@Suppress("DEPRECATION")
class AppActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_GAME_ID = "open_game_id"
        private const val TAG = "AppActivity"
    }

    private val viewModel: MainViewModel by viewModels()
    private var isGameScreenVisible = false
    private var isReplayFlowActive = false
    private var lastTrackedGameKey: String? = null
    private lateinit var interstitialAdController: InterstitialAdController

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        interstitialAdController = InterstitialAdController(this)
        if (BuildConfig.DEBUG_TOOLS) GameDebugLogStore.initialize(applicationContext)
        enableEdgeToEdge()

        setTheme(R.style.Theme_ShiFuMiPlus)

        // Make navigation bar match app background color while keeping navigation controls visible
        window.navigationBarColor = BackgroundColor.toArgb()

        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val savedName = prefs.getString("player_name", null)
        val storedBackgroundIndex = prefs.getInt("player_background_index", -1)
        val savedBackgroundIndex = storedBackgroundIndex
            .takeIf { it in 0..6 }
            ?: (0..6).random().also {
                if (!savedName.isNullOrBlank()) {
                    prefs.edit { putInt("player_background_index", it) }
                }
            }
        val savedSkinIndex = prefs.getInt("player_skin_index", -1)
            .takeIf { it in 0..6 }
            ?: (0..6).random().also {
                if (!savedName.isNullOrBlank()) {
                    prefs.edit { putInt("player_skin_index", it) }
                }
            }
        val savedClothesIndex = normalizedClothesIndex(
            savedBackgroundIndex,
            prefs.getInt("player_clothes_index", 0)
        )
        var savedId = prefs.getString("player_id", null)
        if (!savedName.isNullOrBlank()) {
            if (savedId.isNullOrBlank()) {
                savedId = java.util.UUID.randomUUID().toString().replace("-", "").uppercase().take(8)
                prefs.edit { putString("player_id", savedId) }
            }
            viewModel.setPlayer(
                savedName,
                savedId,
                savedBackgroundIndex,
                savedSkinIndex,
                savedClothesIndex
            )
            viewModel.navigateTo(MainViewModel.Screen.MainMenu)
            publishFriendProfile(
                savedId,
                savedName,
                savedBackgroundIndex,
                savedSkinIndex,
                savedClothesIndex
            )
        } else {
            viewModel.navigateTo(MainViewModel.Screen.DeviceAccountRecovery)
            recoverDeviceAccount(prefs)
        }
        openGameFromIntent(intent)

        setContent {
            ShiFuMiPlusTheme {
                val state by viewModel.uiState.collectAsState()
                SideEffect {
                    isGameScreenVisible = state.screen is MainViewModel.Screen.Game
                    setGameNavigationBarHidden(isGameScreenVisible)
                    val gameId = state.currentGameId
                    if (state.started && gameId != null && state.gameSession > 0) {
                        val gameKey = "$gameId-${state.gameSession}"
                        if (lastTrackedGameKey != gameKey) {
                            lastTrackedGameKey = gameKey
                            interstitialAdController.recordGameStarted(gameKey)
                        }
                    }
                }
                val playerWins = state.currentPlayers.associate { player ->
                    player.id to prefs.getInt(playerWinKey(player.id), 0)
                }
                val currentBackgroundIndex = state.playerBackgroundIndex ?: savedBackgroundIndex
                val currentSkinIndex = state.playerSkinIndex ?: savedSkinIndex
                val currentClothesIndex = state.playerClothesIndex ?: savedClothesIndex

                AppRoot(
                    uiState = state,
                    playerWins = playerWins,
                    selectedLanguage = AppLanguage.selectedLanguage(this@AppActivity),
                    onNameConfirm = { name, backgroundIndex, skinIndex, clothesIndex ->
                        val id = prefs.getString("player_id", null) ?: java.util.UUID.randomUUID().toString().replace("-", "").uppercase().take(8)
                        prefs.edit {
                            putString("player_name", name)
                            putString("player_id", id)
                            putInt("player_background_index", backgroundIndex)
                            putInt("player_skin_index", skinIndex)
                            putInt("player_clothes_index", clothesIndex)
                        }
                        viewModel.setPlayer(name, id, backgroundIndex, skinIndex, clothesIndex)
                        viewModel.navigateTo(MainViewModel.Screen.MainMenu)
                        publishFriendProfile(
                            id,
                            name,
                            backgroundIndex,
                            skinIndex,
                            clothesIndex
                        )
                    },
                    onRetryDeviceAccountRecovery = {
                        recoverDeviceAccount(prefs)
                    },
                    onLanguageSelected = { languageTag ->
                        prefs.edit { putString(AppLanguage.PREFERENCE_KEY, languageTag) }
                        recreate()
                    },
                    onCreateGame = { viewModel.createGame() },
                    onJoinRequest = {
                        id -> viewModel.joinGame(
                            id,
                            currentBackgroundIndex,
                            currentSkinIndex,
                            currentClothesIndex
                        )
                    },
                    onJoinInviteRequest = { gameId, inviteId ->
                        val playerId = prefs.getString("player_id", null).orEmpty()
                        viewModel.joinGame(
                            gameId,
                            currentBackgroundIndex,
                            currentSkinIndex,
                            currentClothesIndex
                        ) { joined ->
                            if (!joined) {
                                lifecycleScope.launch {
                                    try {
                                        when (FirestoreRepository.gameExists(gameId)) {
                                            false -> {
                                                FriendsStore.deleteGameInvite(playerId, inviteId)
                                                Toast.makeText(
                                                    this@AppActivity,
                                                    getString(R.string.invited_game_missing),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            null -> Toast.makeText(
                                                this@AppActivity,
                                                getString(R.string.could_not_verify_invitation),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            true -> Unit
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(
                                            this@AppActivity,
                                            getString(R.string.could_not_verify_invitation),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        }
                    },
                    onStartGame = { viewModel.startGame() },
                    onNavigateToJoin = { viewModel.navigateTo(MainViewModel.Screen.Join) },
                    onNavigateToFriends = {
                        val intent = Intent(this@AppActivity, FriendsActivity::class.java)
                        intent.putExtra("player_id", prefs.getString("player_id", null))
                        intent.putExtra("player_name", prefs.getString("player_name", null))
                        intent.putExtra("player_background_index", currentBackgroundIndex)
                        intent.putExtra("player_skin_index", currentSkinIndex)
                        intent.putExtra("player_clothes_index", currentClothesIndex)
                        startActivity(intent)
                    },
                    onNavigateToMain = { viewModel.navigateTo(MainViewModel.Screen.MainMenu) },
                    onSubmitAction = { action, target -> viewModel.submitAction(action, target) },
                    onExitRequested = { finish() },
                    onLeaveGame = { viewModel.leaveGame() },
                    onFinishGame = {
                        val winners = resolveWinners(state.currentPlayers)
                        winners.forEach { id ->
                            val key = playerWinKey(id)
                            val total = prefs.getInt(key, 0) + 1
                            prefs.edit { putInt(key, total) }
                        }
                        viewModel.finishGame { markedFinished ->
                            if (!markedFinished) {
                                Toast.makeText(
                                    this@AppActivity,
                                    getString(R.string.could_not_mark_finished),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    onReplayGame = {
                        if (!isReplayFlowActive) {
                            isReplayFlowActive = true
                            interstitialAdController.showIfEligible(
                                activity = this@AppActivity,
                                gamesStarted = state.gamesStartedThisSession
                            ) {
                                viewModel.markReplayReady { accepted ->
                                    isReplayFlowActive = false
                                    if (!accepted) {
                                        Toast.makeText(
                                            this@AppActivity,
                                            getString(R.string.could_not_mark_ready),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    },
                    onGameDebugEvent = viewModel::logDebugEvent,
                    onAnimationsCompleted = { viewModel.notifyAnimationsCompleted() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openGameFromIntent(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            setGameNavigationBarHidden(isGameScreenVisible)
        }
    }

    private fun setGameNavigationBarHidden(hidden: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    private fun openGameFromIntent(intent: Intent?) {
        val gameId = intent?.getStringExtra(EXTRA_OPEN_GAME_ID)
        if (!gameId.isNullOrBlank()) {
            viewModel.openCreatedGame(gameId)
        }
    }

    private fun playerWinKey(id: String): String = "player_win_count_${id}"

    private fun publishFriendProfile(
        playerId: String,
        playerName: String,
        backgroundIndex: Int,
        skinIndex: Int,
        clothesIndex: Int
    ) {
        lifecycleScope.launch {
            try {
                FriendsStore.registerUserProfile(
                    FriendProfile(
                        playerId,
                        playerName,
                        backgroundIndex,
                        skinIndex,
                        clothesIndex
                    ),
                    getDeviceInstanceId()
                )
            } catch (_: Exception) {
                Toast.makeText(
                    this@AppActivity,
                    R.string.friend_profile_publish_failed,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun getDeviceInstanceId(): String =
        Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
            ?.takeIf { it.isNotBlank() }
            ?: error("Android ID is unavailable")

    private fun recoverDeviceAccount(prefs: android.content.SharedPreferences) {
        lifecycleScope.launch {
            try {
                val profile = FriendsStore.findDeviceProfile(getDeviceInstanceId())
                if (profile == null) {
                    viewModel.navigateTo(MainViewModel.Screen.Name)
                    return@launch
                }

                prefs.edit {
                    putString("player_name", profile.name)
                    putString("player_id", profile.id)
                    putInt("player_background_index", profile.backgroundIndex)
                    putInt("player_skin_index", profile.skinIndex)
                    putInt("player_clothes_index", profile.clothesIndex)
                }
                viewModel.setPlayer(
                    profile.name,
                    profile.id,
                    profile.backgroundIndex,
                    profile.skinIndex,
                    profile.clothesIndex
                )
                viewModel.navigateTo(MainViewModel.Screen.MainMenu)
                publishFriendProfile(
                    profile.id,
                    profile.name,
                    profile.backgroundIndex,
                    profile.skinIndex,
                    profile.clothesIndex
                )
            } catch (error: Exception) {
                Log.e(TAG, "Failed to recover device account", error)
                viewModel.navigateTo(MainViewModel.Screen.DeviceAccountRecoveryError)
            }
        }
    }

    private fun resolveWinners(players: List<com.pamage.gunpaperscissors.domain.PlayerState>): List<String> {
        val alive = players.filter { it.lives > 0 }
        if (alive.size == 1) return listOf(alive.first().id)
        if (alive.isNotEmpty()) return alive.map { it.id }

        val maxTurn = players.filter { it.lives <= 0 }.maxOfOrNull { it.eliminatedAtTurn ?: 0L } ?: 0L
        return players.filter { it.lives <= 0 && (it.eliminatedAtTurn ?: 0L) == maxTurn }.map { it.id }
    }
}
