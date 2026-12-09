package com.pamage.gunpaperscissors

import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun GameDebugScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedLog by remember { mutableStateOf<GameDebugLog?>(null) }
    val logs = remember { GameDebugLogStore.listLogs() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = {
                if (selectedLog == null) onBack() else selectedLog = null
            }) {
                Text(stringResource(R.string.back), color = Color.White)
            }
            Text(
                text = stringResource(if (selectedLog == null) R.string.debug_games else R.string.debug_game_log),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        if (selectedLog == null) {
            if (logs.isEmpty()) {
                Text(stringResource(R.string.no_debug_games), color = Color.White)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(logs, key = { it.fileName }) { log ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedLog = log }
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.debug_game_card, log.gameId),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    DateFormat.getDateTimeInstance().format(Date(log.lastModified)),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val logText = remember(selectedLog) { GameDebugLogStore.read(selectedLog!!) }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(logText, style = MaterialTheme.typography.bodySmall, color = Color.White)
            }
            Button(
                onClick = {
                    val file = GameDebugLogStore.file(selectedLog!!)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Game debug log: ${selectedLog!!.gameId}")
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, context.getString(R.string.share_debug_log))
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.share_debug_log), color = Color.White)
            }
        }
    }
}
