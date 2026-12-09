package com.pamage.gunpaperscissors.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.pamage.gunpaperscissors.R
import android.widget.Toast
import com.pamage.gunpaperscissors.FriendsStore
import com.pamage.gunpaperscissors.GameInvite
import com.pamage.gunpaperscissors.data.FirestoreRepository
import com.pamage.gunpaperscissors.ui.LoadingScreen
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import com.pamage.gunpaperscissors.ui.theme.LocalDisplayFont
import com.pamage.gunpaperscissors.ui.theme.InvitationButton
import com.pamage.gunpaperscissors.ui.theme.MenuButton
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun JoinScreen(
    playerId: String,
    onJoin: (String) -> Unit,
    onJoinInvite: (gameId: String, inviteId: String) -> Unit
) {
    val context = LocalContext.current
    var id by remember { mutableStateOf("") }
    var invites by remember(playerId) { mutableStateOf(emptyList<GameInvite>()) }
    var expiredInviteIds by remember(playerId) { mutableStateOf(emptySet<String>()) }
    var isCheckingInvites by remember(playerId) { mutableStateOf(playerId.isNotBlank()) }
    var listenForInvites by remember(playerId) { mutableStateOf(playerId.isBlank()) }

    LaunchedEffect(playerId) {
        if (playerId.isNotBlank()) {
            try {
                val currentInvites = FriendsStore.fetchGameInvites(playerId)
                val validInvites = mutableListOf<GameInvite>()
                val expiredIds = mutableSetOf<String>()
                currentInvites.forEach { invite ->
                    when (FirestoreRepository.removeFinishedGameIfNeeded(invite.gameId)) {
                        FirestoreRepository.InviteGameStatus.MISSING,
                        FirestoreRepository.InviteGameStatus.FINISHED -> {
                            expiredIds += invite.id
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
                        FirestoreRepository.InviteGameStatus.AVAILABLE,
                        FirestoreRepository.InviteGameStatus.UNKNOWN -> validInvites += invite
                    }
                }
                expiredInviteIds = expiredIds
                invites = validInvites
            } catch (_: Exception) {
                Toast.makeText(context, context.getString(R.string.could_not_check_invitations), Toast.LENGTH_SHORT).show()
            } finally {
                isCheckingInvites = false
                listenForInvites = true
            }
        }
    }

    DisposableEffect(playerId, listenForInvites) {
        val listener = if (playerId.isBlank() || !listenForInvites) {
            null
        } else {
            FriendsStore.listenToGameInvites(
                playerId = playerId,
                onUpdate = { updated ->
                    val validInvites = updated.filterNot { it.id in expiredInviteIds }
                    invites = validInvites
                },
                onError = {
                    Toast.makeText(context, context.getString(R.string.could_not_load_invitations), Toast.LENGTH_SHORT).show()
                }
            )
        }
        onDispose { listener?.remove() }
    }

    if (isCheckingInvites) {
        LoadingScreen(text = stringResource(R.string.checking_invitations))
        return
    }

    Box(
        modifier = Modifier
            .background(BackgroundColor)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(70.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                stringResource(R.string.enter_game_id),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalDisplayFont.current,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(5.dp))
            OutlinedTextField(
                value = id,
                onValueChange = { if (it.length <= 6) id = it.uppercase() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrect = false
                ),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    fontFamily = LocalDisplayFont.current,
                    color = MaterialTheme.colorScheme.secondary
                )
            )
            MenuButton(
                stringResource(R.string.join),
                { if (id.isNotBlank()) onJoin(id.trim()) },
                id.length == 6
            )
            Text(
                text = stringResource(R.string.invitations),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                textAlign = TextAlign.Start,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalDisplayFont.current,
                color = MaterialTheme.colorScheme.secondary
            )
            if (invites.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_invitations_yet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    invites.forEach { invite ->
                        SwipeableInvitation(
                            invite = invite,
                            text = stringResource(R.string.invitation_from, invite.senderName),
                            onPress = { onJoinInvite(invite.gameId, invite.id) },
                            onDismiss = {
                                try {
                                    FriendsStore.deleteGameInvite(playerId, invite.id)
                                    invites = invites.filterNot { it.id == invite.id }
                                    true
                                } catch (cancellation: CancellationException) {
                                    throw cancellation
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.could_not_remove_invitation),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableInvitation(
    invite: GameInvite,
    text: String,
    onPress: () -> Unit,
    onDismiss: suspend () -> Boolean
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val animatedOffset = remember(invite.id) { Animatable(0f) }
    var offsetPx by remember(invite.id) { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clipToBounds()
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val draggableState = rememberDraggableState { delta ->
            offsetPx = (offsetPx + delta).coerceIn(0f, widthPx)
        }

        Image(
            painter = painterResource(R.drawable.bin),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .size(20.dp)
        )
        InvitationButton(
            modifier = Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        scope.launch { animatedOffset.stop() }
                    },
                    onDragStopped = {
                        val shouldDismiss = offsetPx >= widthPx * 0.4f
                        scope.launch {
                            animatedOffset.snapTo(offsetPx)
                            animatedOffset.animateTo(
                                targetValue = if (shouldDismiss) widthPx else 0f,
                                animationSpec = tween(180)
                            ) {
                                offsetPx = value
                            }
                            if (shouldDismiss && !onDismiss()) {
                                animatedOffset.animateTo(0f, tween(180)) {
                                    offsetPx = value
                                }
                            }
                        }
                    }
                ),
            text = text,
            onPress = onPress
        )
    }
}

@Preview(showBackground = true)
@Composable
fun JoinScreenPreview() {
    ShiFuMiPlusTheme(darkTheme = false, dynamicColor = false) {
        JoinScreen(
            playerId = "",
            onJoin = {},
            onJoinInvite = { _, _ -> }
        )
    }
}
