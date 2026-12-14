package com.pamage.gunpaperscissors.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.pamage.gunpaperscissors.R
import kotlinx.coroutines.delay

@Composable
fun PlayerPP(
    modifier: Modifier,
    action: String = "",
    blocked: Boolean = false,
    damageFlashTrigger: Int = 0,
    backgroundIndex: Int = 0,
    skinIndex: Int = 0,
    clothesIndex: Int = 0
    ){
    var isHit by remember { mutableStateOf(false) }
    LaunchedEffect(damageFlashTrigger) {
        if (damageFlashTrigger > 0) {
            repeat(6) { blink ->
                isHit = blink % 2 == 0
                delay(
                    750L * (blink + 1) / 6 -
                        750L * blink / 6
                )
            }
            isHit = false
        }
    }

    Box(modifier = modifier.aspectRatio(1f)) {
        Image(
            painter = painterResource(
                id = if (isHit) R.drawable.bg_hit else when (backgroundIndex) {
                    1 -> R.drawable.bg_1
                    2 -> R.drawable.bg_2
                    3 -> R.drawable.bg_3
                    4 -> R.drawable.bg_4
                    5 -> R.drawable.bg_5
                    6 -> R.drawable.bg_6
                    else -> R.drawable.bg_0
                }
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(
                id = when (skinIndex) {
                    1 -> R.drawable.skin_1
                    2 -> R.drawable.skin_2
                    3 -> R.drawable.skin_3
                    4 -> R.drawable.skin_4
                    5 -> R.drawable.skin_5
                    6 -> R.drawable.skin_6
                    else -> R.drawable.skin_0
                }
            ),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = R.drawable.mouth_glasses),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(
                id = when (clothesIndex) {
                    1 -> R.drawable.clothes_1
                    2 -> R.drawable.clothes_2
                    3 -> R.drawable.clothes_3
                    4 -> R.drawable.clothes_4
                    5 -> R.drawable.clothes_5
                    6 -> R.drawable.clothes_6
                    else -> R.drawable.clothes_0
                }
            ),
            contentDescription = null,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize()
        )
        when (action) {
            "" -> Unit
            "Shoot" ->
                Image(
                    painter = painterResource(id = R.drawable.shoot),
                    contentDescription = null,
                    modifier = Modifier.align(alignment = Alignment.Center)
                )
            "DoubleShoot" ->
                Image(
                    painter = painterResource(id = R.drawable.doubleshoot),
                    contentDescription = null,
                    modifier = Modifier.align(alignment = Alignment.Center)
                )
            else -> Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Image(
                    painter = painterResource(id = when(action) {
                        "Reload" -> R.drawable.reload
                        "Protect" -> R.drawable.shield
                        "SuperProtect" -> R.drawable.supershield
                        "Bomb" -> R.drawable.bombe
                        "BrokenShield" -> R.drawable.brokenshield
                        else -> R.drawable.stop
                    }),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.4f)
                )
            }
        }

        if (blocked) {
            Image(
                painter = painterResource(id = R.drawable.stop),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .align(alignment = Alignment.Center)
            )
        }
    }
}

@Preview
@Composable
fun PlayerPPPreview(){
    PlayerPP(Modifier)
}

@Preview
@Composable
fun PlayerPPPreviewShot(){
    PlayerPP(Modifier, "Shoot")
}

@Preview
@Composable
fun PlayerPPPreviewBlocked(){
    PlayerPP(Modifier, "Block")
}

@Preview
@Composable
fun PlayerPPPreviewDoubleShot(){
    PlayerPP(Modifier, "DoubleShoot")
}

@Preview
@Composable
fun PlayerPPPreviewReload(){
    PlayerPP(Modifier, "Reload")
}

@Preview
@Composable
fun PlayerPPPreviewProtect(){
    PlayerPP(Modifier, "Protect")
}

@Preview
@Composable
fun PlayerPPPreviewBombe(){
    PlayerPP(Modifier, "Bomb")
}

@Preview
@Composable
fun PlayerPPPreviewSuperProtect(){
    PlayerPP(Modifier, "SuperProtect")
}