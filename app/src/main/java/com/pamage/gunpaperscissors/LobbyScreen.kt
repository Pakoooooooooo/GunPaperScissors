package com.pamage.gunpaperscissors.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pamage.gunpaperscissors.domain.PlayerState
import androidx.compose.ui.tooling.preview.Preview
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.pamage.gunpaperscissors.R
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import com.pamage.gunpaperscissors.ui.theme.DarkGrey
import com.pamage.gunpaperscissors.ui.theme.MenuButton
import com.pamage.gunpaperscissors.ui.PlayerPP
import com.pamage.gunpaperscissors.ui.theme.LocalDisplayFont

@Composable
fun LobbyScreen(
    gameId: String,
    players: List<PlayerState>,
    playerWins: Map<String, Int>,
    onStart: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(BackgroundColor)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()) {
            Spacer(modifier = Modifier.height(90.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.game_id),
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = gameId.uppercase(),
                        fontSize = 45.sp,
                        fontFamily = LocalDisplayFont.current,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(60.dp))
                Text(
                    text = stringResource(R.string.players),
                    modifier = Modifier.padding(top = 8.dp),
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalDisplayFont.current,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    items(players) { p ->
                        val wins = playerWins[p.id] ?: 0
                        val winsLabel = pluralStringResource(R.plurals.wins_count, wins, wins)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(DarkGrey)
                                .padding(8.dp)
                        ) {
                            Row (
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically) {
                                PlayerPP(
                                    Modifier.fillMaxHeight(),
                                    backgroundIndex = p.backgroundIndex,
                                    skinIndex = p.skinIndex,
                                    clothesIndex = p.clothesIndex
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    p.name,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    winsLabel,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
            MenuButton(stringResource(R.string.start), onStart, players.size > 1)
            //MenuButton("Retour", onBack)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LobbyScreenPreview() {
    ShiFuMiPlusTheme(darkTheme = false, dynamicColor = false) {
        val players = listOf(
            PlayerState(id = "p1", name = "Pako", lives = 3, bullets = 2, protectedLastTurn = false, usedDoubleShoot = false, usedSuperProtection = false, usedBomb = false, usedBlock = false),
            PlayerState(id = "p2", name = "Alice", lives = 2, bullets = 1, protectedLastTurn = true, usedDoubleShoot = false, usedSuperProtection = false, usedBomb = false, usedBlock = false)
        )
        Box(modifier = Modifier
            .fillMaxSize()) {
            LobbyScreen(
                gameId = "AR67QX",
                players = players,
                playerWins = mapOf("p1" to 2, "p2" to 1),
                onStart = {}
            )
        }
    }
}
