package com.pamage.gunpaperscissors.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pamage.gunpaperscissors.R
import androidx.compose.ui.Modifier
import com.pamage.gunpaperscissors.FinalRankingScreen
import com.pamage.gunpaperscissors.presentation.MainViewModel
import com.pamage.gunpaperscissors.ui.screens.GameScreen
import com.pamage.gunpaperscissors.ui.screens.JoinScreen
import com.pamage.gunpaperscissors.ui.screens.LobbyScreen
import com.pamage.gunpaperscissors.ui.screens.MainMenuScreen
import com.pamage.gunpaperscissors.ui.screens.NameScreen

@Composable
fun AppRoot(
    uiState: MainViewModel.UiState,
    playerWins: Map<String, Int>,
    onNameConfirm: (String) -> Unit,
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
    // Called by GameScreen when it finished any pending animations (used to delay final ranking)
    onAnimationsCompleted: () -> Unit
) {
    BackHandler(enabled = true) {
        when (uiState.screen) {
            is MainViewModel.Screen.Name -> onExitRequested()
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
        when (uiState.screen) {
            is MainViewModel.Screen.Name -> {
                NameScreen(
                    initial = uiState.playerName ?: "",
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    onConfirm = onNameConfirm
                )
            }
            is MainViewModel.Screen.MainMenu -> {
                MainMenuScreen(onNewGame = onCreateGame, onJoin = onNavigateToJoin, onFriends = onNavigateToFriends)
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
                    choices = uiState.choices,
                    onSubmit = onSubmitAction,
                    onAnimationsCompleted = onAnimationsCompleted
                )
            }
            is MainViewModel.Screen.FinalRanking -> {
                FinalRankingScreen(
                    ranking = uiState.finalRanking,
                    onReplay = onReplayGame,
                    onFinish = onFinishGame
                )
            }
        }
    }
}
