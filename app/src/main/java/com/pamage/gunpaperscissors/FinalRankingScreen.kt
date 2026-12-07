package com.pamage.gunpaperscissors

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import com.pamage.gunpaperscissors.ui.theme.LocalDisplayFont
import com.pamage.gunpaperscissors.ui.theme.MenuButton
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import com.pamage.gunpaperscissors.R

@Composable
fun FinalRankingScreen(ranking: List<String>, onReplay: () -> Unit, onFinish: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .background(BackgroundColor)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    stringResource(R.string.final_ranking),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalDisplayFont.current,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                ranking.forEach { label ->
                    Text(
                        buildAnnotatedString {
                            withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(label)
                            }
                        },
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MenuButton(stringResource(R.string.play_again), onReplay)
                    Spacer(modifier = Modifier.height(12.dp))
                    MenuButton(stringResource(R.string.finish), onFinish)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun FinalRankingScreenPreview() {
    ShiFuMiPlusTheme {
        FinalRankingScreen(ranking = listOf("Alice", "Bob", "Charlie"), onReplay = {}, onFinish = {})
    }
}