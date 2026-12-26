package com.pamage.gunpaperscissors.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.pamage.gunpaperscissors.R
import com.pamage.gunpaperscissors.BuildConfig
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.pamage.gunpaperscissors.FinalRankingScreen
import com.pamage.gunpaperscissors.FriendsStore
import com.pamage.gunpaperscissors.GameDebugScreen
import com.pamage.gunpaperscissors.data.FirestoreRepository
import com.pamage.gunpaperscissors.presentation.MainViewModel
import com.pamage.gunpaperscissors.ui.screens.GameScreen
import com.pamage.gunpaperscissors.ui.screens.JoinScreen
import com.pamage.gunpaperscissors.ui.screens.LobbyScreen
import com.pamage.gunpaperscissors.ui.screens.MainMenuScreen
import com.pamage.gunpaperscissors.ui.screens.NameScreen
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

@Composable
fun AppRoot(
    uiState: MainViewModel.UiState,
    playerWins: Map<String, Int>,
    onNameConfirm: (String, Int, Int, Int) -> Unit,
    onRetryDeviceAccountRecovery: () -> Unit,
    onLanguageSelected: (String) -> Unit,
    selectedLanguage: String,
    onCreateGame: () -> Unit,
    onJoinRequest: (String) -> Unit,
    onJoinInviteRequest: (gameId: String, inviteId: String) -> Unit,
    onStartGame: () -> Unit,
    onNavigateToJoin: () -> Unit,
    onNavigateToFriends: () -> Unit,
    onNavigateToMain: () -> Unit,
    onSubmitAction: (String, String?) -> Unit,
    onExitRequested: () -> Unit,
    onLeaveGame: () -> Unit,
    onFinishGame: () -> Unit,
    onReplayGame: () -> Unit,
    onGameDebugEvent: (String, String) -> Unit,
    // Called by GameScreen when it finished any pending animations (used to delay final ranking)
    onAnimationsCompleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var invitationCount by remember(uiState.playerId) { mutableStateOf(0) }
    var showDebugScreen by remember { mutableStateOf(false) }

    DisposableEffect(uiState.playerId) {
        val gameListeners = mutableMapOf<String, ListenerRegistration>()
        val inviteListener = uiState.playerId
            ?.takeIf { it.isNotBlank() }
            ?.let { playerId ->
                FriendsStore.listenToGameInvites(
                    playerId = playerId,
                    onUpdate = { invites ->
                        invitationCount = invites.size
                        val inviteIds = invites.mapTo(mutableSetOf()) { it.id }
                        gameListeners.keys
                            .filterNot { it in inviteIds }
                            .forEach { inviteId -> gameListeners.remove(inviteId)?.remove() }
                        invites.forEach { invite ->
                            if (invite.id !in gameListeners) {
                                gameListeners[invite.id] = FirestoreRepository.listenToInviteGame(
                                    idRaw = invite.gameId,
                                    onStatusChanged = { status ->
                                        if (
                                            status == FirestoreRepository.InviteGameStatus.MISSING ||
                                            status == FirestoreRepository.InviteGameStatus.FINISHED
                                        ) {
                                            scope.launch {
                                                try {
                                                    FriendsStore.deleteGameInvite(playerId, invite.id)
                                                } catch (_: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.could_not_remove_expired_invitation),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                    },
                                    onError = {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.could_not_verify_invitation),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                            }
                        }
                    },
                    onError = {
                        Toast.makeText(
                            context,
                            context.getString(R.string.could_not_load_invitations),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        onDispose {
            inviteListener?.remove()
            gameListeners.values.forEach(ListenerRegistration::remove)
        }
    }

    BackHandler(enabled = true) {
        if (BuildConfig.DEBUG_TOOLS && showDebugScreen) {
            showDebugScreen = false
        } else when (uiState.screen) {
            is MainViewModel.Screen.Name -> onExitRequested()
            is MainViewModel.Screen.DeviceAccountRecovery -> onExitRequested()
            is MainViewModel.Screen.DeviceAccountRecoveryError -> onExitRequested()
            is MainViewModel.Screen.MainMenu -> onExitRequested()
            is MainViewModel.Screen.Join -> onNavigateToMain()
            is MainViewModel.Screen.GameCreateLoading -> onNavigateToMain()
            is MainViewModel.Screen.GameJoinLoading -> onNavigateToMain()
            is MainViewModel.Screen.Lobby -> onLeaveGame()
            is MainViewModel.Screen.Game -> onNavigateToMain()
            is MainViewModel.Screen.FinalRanking -> onNavigateToMain()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (uiState.screen is MainViewModel.Screen.Game) {
                    Modifier
                } else {
                    Modifier.navigationBarsPadding()
                }
            )
    ) {
        if (BuildConfig.DEBUG_TOOLS && showDebugScreen) {
            GameDebugScreen(onBack = { showDebugScreen = false })
        } else when (uiState.screen) {
            is MainViewModel.Screen.DeviceAccountRecovery -> {
                LoadingScreen(text = stringResource(R.string.recovering_device_account))
            }
            is MainViewModel.Screen.DeviceAccountRecoveryError -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.device_account_recovery_failed),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = onRetryDeviceAccountRecovery,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
            is MainViewModel.Screen.Name -> {
                NameScreen(
                    initial = uiState.playerName ?: "",
                    initialBackgroundIndex = uiState.playerBackgroundIndex,
                    initialSkinIndex = uiState.playerSkinIndex,
                    initialClothesIndex = uiState.playerClothesIndex,
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    onConfirm = onNameConfirm
                )
            }
            is MainViewModel.Screen.MainMenu -> {
                MainMenuScreen(
                    onNewGame = onCreateGame,
                    onJoin = onNavigateToJoin,
                    onFriends = onNavigateToFriends,
                    invitationCount = invitationCount,
                    onDebug = if (BuildConfig.DEBUG_TOOLS) ({ showDebugScreen = true }) else null
                )
            }
            is MainViewModel.Screen.Join -> {
                JoinScreen(
                    playerId = uiState.playerId.orEmpty(),
                    onJoin = onJoinRequest,
                    onJoinInvite = onJoinInviteRequest
                )
            }
            is MainViewModel.Screen.GameCreateLoading -> {
                LoadingScreen(text = stringResource(R.string.creating_game))
            }
            is MainViewModel.Screen.GameJoinLoading -> {
                LoadingScreen(text = stringResource(R.string.joining_game))
            }
            is MainViewModel.Screen.Lobby -> {
                LobbyScreen(
                    gameId = uiState.currentGameId ?: "",
                    players = uiState.currentPlayers,
                    playerWins = playerWins,
                    onStart = onStartGame
                )
            }
            is MainViewModel.Screen.Game -> {
                GameScreen(
                    players = uiState.currentPlayers,
                    meId = uiState.playerId,
                    gameId = uiState.currentGameId.orEmpty(),
                    turn = uiState.turn,
                    choices = uiState.choices,
                    onSubmit = onSubmitAction,
                    isFinalTurn = uiState.pendingFinalRanking,
                    onDebugEvent = if (BuildConfig.DEBUG_TOOLS) {
                        { event -> onGameDebugEvent(uiState.currentGameId.orEmpty(), "Turn ${uiState.turn}: $event") }
                    } else null,
                    onAnimationsCompleted = onAnimationsCompleted
                )
            }
            is MainViewModel.Screen.FinalRanking -> {
                FinalRankingScreen(
                    ranking = uiState.finalRanking,
                    isReady = uiState.playerId in uiState.replayReadyPlayerIds,
                    readyCount = uiState.replayReadyPlayerIds.size,
                    replayWaiting = uiState.replayWaiting,
                    onReplay = onReplayGame,
                    onFinish = onFinishGame
                )
            }
        }
    }
}
