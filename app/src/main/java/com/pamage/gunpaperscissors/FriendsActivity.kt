package com.pamage.gunpaperscissors

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.pamage.gunpaperscissors.ui.PlayerPP
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import com.pamage.gunpaperscissors.ui.theme.ActionRed
import com.pamage.gunpaperscissors.ui.theme.LocalDisplayFont
import com.pamage.gunpaperscissors.ui.theme.DarkGrey
import com.pamage.gunpaperscissors.ui.theme.MenuButton
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import com.pamage.gunpaperscissors.data.FirestoreRepository
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

class FriendsActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val playerId = intent.getStringExtra("player_id") ?: ""
        val playerName = intent.getStringExtra("player_name") ?: ""
        val playerBackgroundIndex = intent.getIntExtra("player_background_index", 0)
        val playerSkinIndex = intent.getIntExtra("player_skin_index", 0)
        val playerClothesIndex = intent.getIntExtra("player_clothes_index", 0)

        setContent {
            ShiFuMiPlusTheme {
                FriendsScreen(
                    playerId = playerId,
                    playerName = playerName,
                    playerBackgroundIndex = playerBackgroundIndex,
                    playerSkinIndex = playerSkinIndex,
                    playerClothesIndex = playerClothesIndex,
                    onOpenScanner = {
                        startActivity(
                            Intent(this, FriendsScannerActivity::class.java).apply {
                                putExtra("player_id", playerId)
                                putExtra("player_name", playerName)
                                putExtra("player_background_index", playerBackgroundIndex)
                                putExtra("player_skin_index", playerSkinIndex)
                                putExtra("player_clothes_index", playerClothesIndex)
                            }
                        )
                    },
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun FriendsScreen(
    playerId: String,
    playerName: String,
    playerBackgroundIndex: Int = 0,
    playerSkinIndex: Int = 0,
    playerClothesIndex: Int = 0,
    onOpenScanner: () -> Unit,
    onBack: () -> Unit,
    previewFriends: List<FriendProfile>? = null,
    previewEditMode: Boolean = false,
    previewSelectedFriendIds: Set<String> = emptySet()
) {
    val foreground = MaterialTheme.colorScheme.secondary.toArgb()
    val background = BackgroundColor.toArgb()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var friends by remember(playerId, previewFriends) {
        mutableStateOf(previewFriends ?: emptyList())
    }
    var editMode by remember(playerId, previewEditMode) {
        mutableStateOf(previewEditMode)
    }
    var selectedFriendIds by remember(playerId, previewSelectedFriendIds) {
        mutableStateOf(previewSelectedFriendIds)
    }
    var isCreatingGame by remember { mutableStateOf(false) }
    var showFriendLimitDialog by remember { mutableStateOf(false) }
    val qrBitmap = remember(
        playerId,
        playerName,
        playerBackgroundIndex,
        playerSkinIndex,
        playerClothesIndex
    ) { generateQrBitmap(
FriendsStore.encodeCurrentUser(
    playerId,
    playerName,
    playerBackgroundIndex,
    playerSkinIndex,
    playerClothesIndex
),
foreground,
background
    ) }

    LaunchedEffect(playerId, previewFriends) {
        if (previewFriends == null) {
            friends = FriendsStore.fetchFriends(context, playerId)
        }
    }

    DisposableEffect(lifecycleOwner, playerId, previewFriends) {
        if (previewFriends != null) {
            onDispose { }
        } else {
val listener = FriendsStore.listenToFriends(context, playerId) { updated ->
    friends = updated
}
val observer = LifecycleEventObserver { _, event ->
    if (event == Lifecycle.Event.ON_RESUME) {
        lifecycleOwner.lifecycleScope.launch {
            friends = FriendsStore.fetchFriends(context, playerId)
        }
    }
}
lifecycleOwner.lifecycle.addObserver(observer)
onDispose {
    listener.remove()
    lifecycleOwner.lifecycle.removeObserver(observer)
}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {

            Spacer(modifier = Modifier.height(64.dp))
            qrBitmap?.let { bitmap ->
                Image(
                    bitmap = bitmap,
                    contentDescription = stringResource(R.string.friend_qr_code),
                    modifier = Modifier
                        .width(220.dp)
                        .height(220.dp)
                        .border(
                            BorderStroke(15.dp, MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .background(
                            MaterialTheme.colorScheme.background,
                            RoundedCornerShape(16.dp)
                        )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = playerId,
                    color = MaterialTheme.colorScheme.secondary,
                    fontFamily = LocalDisplayFont.current,
                    fontSize = 20.sp,
                )
                Image(
                    painter = painterResource(id = R.drawable.copy),
                    contentDescription = stringResource(R.string.copy_friend_code),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("friend_id", playerId)
                            clipboard.setPrimaryClip(clip)
                        }
                        .padding(8.dp)
                )
            }

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (editMode) {
                    IconButton(
                        onClick = {
                            val idsToRemove = selectedFriendIds.toList()
                            if (idsToRemove.isNotEmpty()) {
                                scope.launch {
                                    idsToRemove.forEach { friendId ->
                                        FriendsStore.removeMutualFriend(context, playerId, friendId)
                                    }
                                    friends = FriendsStore.fetchFriends(context, playerId)
                                    selectedFriendIds = emptySet()
                                    editMode = false
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.bin),
                            contentDescription = stringResource(R.string.delete),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            editMode = false
                            selectedFriendIds = emptySet()
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.check),
                            contentDescription = stringResource(R.string.confirm),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.friends),
                    fontSize = 28.sp,
                    fontFamily = LocalDisplayFont.current,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
                if (!editMode) {
                    IconButton(
                        onClick = {
                            if (
                                BuildConfig.FRIEND_LIMIT_ENABLED &&
                                friends.size >= 3
                            ) {
                                showFriendLimitDialog = true
                            } else {
                                onOpenScanner()
                            }
                        },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.plus),
                            contentDescription = stringResource(R.string.add_friend),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (showFriendLimitDialog) {
                AlertDialog(
                    onDismissRequest = { showFriendLimitDialog = false },
                    text = {
                        Text(
                            stringResource(R.string.friend_limit_message),
                            color = ActionRed
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { showFriendLimitDialog = false },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BackgroundColor
                            )
                        ) {
                            Text(stringResource(R.string.ok), color = ActionRed)
                        }
                    },
                    containerColor = DarkGrey,
                    textContentColor = ActionRed
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (friends.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_friends_yet),
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    friends.forEach { friend ->
                        val isSelected = friend.id in selectedFriendIds
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(DarkGrey)
                                .border(
                                    width = if (editMode && isSelected) 2.dp else 0.dp,
                                    color = if (editMode && isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                    shape = RoundedCornerShape(15.dp)
                                )
                                .combinedClickable(
                                    onLongClick = {
                                        editMode = true
                                        selectedFriendIds = if (friend.id in selectedFriendIds) selectedFriendIds - friend.id else selectedFriendIds + friend.id
                                    },
                                    onClick = {
                                        if (editMode) {
                                            selectedFriendIds = if (friend.id in selectedFriendIds) selectedFriendIds - friend.id else selectedFriendIds + friend.id
                                        }
                                    }
                                )
                                .padding(8.dp)
                        ) {
                            Row (
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically) {
                                PlayerPP(
                                    Modifier.fillMaxHeight(),
                                    backgroundIndex = friend.backgroundIndex,
                                    skinIndex = friend.skinIndex,
                                    clothesIndex = friend.clothesIndex
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    friend.name,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    friend.id,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }

                }
            }

            if (editMode) {
                MenuButton(
                    text = stringResource(R.string.new_game),
                    enabled = !isCreatingGame,
                    onPress = {
                        if (isCreatingGame) return@MenuButton
                        isCreatingGame = true
                        val invitedIds = selectedFriendIds.toList()
                        scope.launch {
                            try {
                                val gameId = FirestoreRepository.createGame(
                                    playerId,
                                    playerName,
                                    playerBackgroundIndex,
                                    playerSkinIndex,
                                    playerClothesIndex
                                )
                                if (gameId.isBlank()) {
                                    Toast.makeText(context, context.getString(R.string.could_not_create_game), Toast.LENGTH_SHORT).show()
                                    return@launch
                                }

                                try {
                                    FriendsStore.createGameInvites(
                                        senderId = playerId,
                                        senderName = playerName,
                                        invitedIds = invitedIds,
                                        gameId = gameId
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.could_not_send_all_invitations),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                                val intent = Intent(context, AppActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    putExtra(AppActivity.EXTRA_OPEN_GAME_ID, gameId)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, context.getString(R.string.could_not_create_game), Toast.LENGTH_SHORT).show()
                            } finally {
                                isCreatingGame = false
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun generateQrBitmap(
    payload: String,
    foregroundColor: Int,
    backgroundColor: Int
): ImageBitmap? {
    return try {
        val width = 512
        val height = 512
        val bitMatrix: BitMatrix = MultiFormatWriter().encode(
            payload,
            BarcodeFormat.QR_CODE,
            width,
            height
        )
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                pixels[y * width + x] = if (bitMatrix[x, y]) foregroundColor else backgroundColor
            }
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

@Preview(name = "Friends - normal")
@Composable
fun FriendsScreenPreview() {
    ShiFuMiPlusTheme {
        FriendsScreen(
            playerId = "IDIDIDID",
            playerName = "Name",
            onOpenScanner = {},
            onBack = {},
            previewFriends = emptyList(),
        )
    }
}

@Preview(name = "Friends - edit mode")
@Composable
fun FriendsEditModePreview() {
    val previewFriends = listOf(
        FriendProfile("A1B2C3D4", "Alice"),
        FriendProfile("E5F6G7H8", "Bob")
    )
    ShiFuMiPlusTheme {
        FriendsScreen(
            playerId = "IDIDIDID",
            playerName = "Name",
            onOpenScanner = {},
            onBack = {},
            previewFriends = previewFriends,
            previewEditMode = true,
            previewSelectedFriendIds = setOf(previewFriends.first().id)
        )
    }
}