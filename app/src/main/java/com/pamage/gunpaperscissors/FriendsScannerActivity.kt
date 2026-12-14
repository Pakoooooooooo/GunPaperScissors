package com.pamage.gunpaperscissors

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import com.pamage.gunpaperscissors.ui.PlayerPP
import com.pamage.gunpaperscissors.ui.theme.DarkGrey
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import com.google.mlkit.vision.barcode.BarcodeScannerOptions

class FriendsScannerActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    private val requestedPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            finish()
        } else {
            cameraPreviewView?.let(::startCamera)
        }
    }

    private var cameraPreviewView: PreviewView? = null
    private var scannedProfile by mutableStateOf<FriendProfile?>(null)
    private var isManualLookupInProgress by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ShiFuMiPlusTheme {
                FriendsScannerScreen(
                    scannedProfile = scannedProfile,
                    isManualLookupInProgress = isManualLookupInProgress,
                    onPreviewReady = { previewView ->
                        cameraPreviewView = previewView
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            startCamera(previewView)
                        }
                    },
                    onManualLookup = { rawId ->
                        scannedProfile = null
                        isManualLookupInProgress = true
                        lifecycleScope.launch {
                            try {
                                val profile = FriendsStore.findUserProfile(rawId.trim())
                                if (profile == null) {
                                    Toast.makeText(
                                        this@FriendsScannerActivity,
                                        R.string.friend_not_found,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    scannedProfile = profile
                                }
                            } catch (_: Exception) {
                                Toast.makeText(
                                    this@FriendsScannerActivity,
                                    R.string.friend_lookup_failed,
                                    Toast.LENGTH_SHORT
                                ).show()
                            } finally {
                                isManualLookupInProgress = false
                            }
                        }
                    },
                    onAccept = {
                        val profile = scannedProfile ?: return@FriendsScannerScreen
                        val meId = intent.getStringExtra("player_id")
                            ?: return@FriendsScannerScreen
                        val meName = intent.getStringExtra("player_name")
                            ?: return@FriendsScannerScreen
                        val meBackgroundIndex = intent.getIntExtra("player_background_index", 0)
                        val meSkinIndex = intent.getIntExtra("player_skin_index", 0)
                        val meClothesIndex = intent.getIntExtra("player_clothes_index", 0)
                        lifecycleScope.launch {
                            val verifiedProfile = try {
                                FriendsStore.findUserProfile(profile.id) ?: profile
                            } catch (_: Exception) {
                                profile
                            }
                            FriendsStore.addMutualFriend(
                                this@FriendsScannerActivity,
                                FriendProfile(
                                    meId,
                                    meName,
                                    meBackgroundIndex,
                                    meSkinIndex,
                                    meClothesIndex
                                ),
                                verifiedProfile
                            )
                            finish()
                        }
                    },
                    onCancel = { finish() }
                )
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestedPermission.launch(Manifest.permission.CAMERA)
        }
    }

    // gris = 255 - rouge, appliqué aux 3 canaux
    private val redInvertFilter = ColorMatrixColorFilter(
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                -1f, 0f, 0f, 0f, 255f,
                -1f, 0f, 0f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )

    private val invertPaint = Paint().apply { colorFilter = redInvertFilter }

    private fun redOnBlackToBlackOnWhite(source: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        Canvas(result).drawBitmap(source, 0f, 0f, invertPaint)
        return result
    }

    private fun startCamera(previewView: PreviewView) {
        cameraPreviewView = previewView
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            previewView.implementationMode = PreviewView.ImplementationMode.PERFORMANCE

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888) // on a besoin des canaux RGB
                .build()

            val executor = Executors.newSingleThreadExecutor()
            val scanner = BarcodeScanning.getClient(
                BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .build()
            )

            analysis.setAnalyzer(executor) { imageProxy ->
                try {
                    val prepared = redOnBlackToBlackOnWhite(imageProxy.toBitmap())
                    val image = InputImage.fromBitmap(prepared, imageProxy.imageInfo.rotationDegrees)

                    scanner.process(image)
                        .addOnSuccessListener { barcodes ->
                            val code = barcodes.firstNotNullOfOrNull { it.rawValue }.orEmpty()
                            if (code.isNotBlank()) {
                                FriendProfile.decode(code)?.let { scannedProfile = it }
                            }
                        }
                        .addOnCompleteListener { imageProxy.close() }
                } catch (e: Exception) {
                    imageProxy.close()
                }
            }

            val preview = androidx.camera.core.Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(this))
    }
}

@Composable
fun FriendsScannerScreen(
    scannedProfile: FriendProfile?,
    onPreviewReady: (PreviewView) -> Unit,
    onManualLookup: (String) -> Unit,
    onAccept: () -> Unit,
    onCancel: () -> Unit,
    isManualLookupInProgress: Boolean = false
) {
    var manualId by remember { mutableStateOf("") }
    val isManualIdValid = run {
        val raw = manualId.trim()
        raw.length == 8 && raw.all { it.isLetterOrDigit() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
    ) {
        AndroidView(
            factory = { context ->
                PreviewView(context).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    onPreviewReady(this)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 24.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.scan_a_qr_code),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            OutlinedTextField(
                value = manualId,
                onValueChange = {
                    if (it.length <= 8) manualId = it.uppercase()
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                placeholder = { Text(stringResource(R.string.friend_id_placeholder)) },
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    if (isManualIdValid) {
                        onManualLookup(manualId)
                    }
                },
                enabled = isManualIdValid && !isManualLookupInProgress,
                colors = ButtonDefaults.buttonColors(containerColor = DarkGrey),
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Text(
                    text = stringResource(R.string.ok),
                    color = if (isManualIdValid) MaterialTheme.colorScheme.secondary else BackgroundColor
                )
            }
        }

        if (scannedProfile != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(
                        MaterialTheme.colorScheme.tertiary,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ){
                        PlayerPP(
                            Modifier.size(40.dp),
                            backgroundIndex = scannedProfile.backgroundIndex,
                            skinIndex = scannedProfile.skinIndex,
                            clothesIndex = scannedProfile.clothesIndex
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = scannedProfile.name,
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.game_id_label, scannedProfile.id),
                        color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onAccept,
                            colors = ButtonDefaults.buttonColors(containerColor = DarkGrey),
                        ) {
                            Text(
                                text = stringResource(R.string.confirm),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Button(
                            onClick = onCancel,
                            colors = ButtonDefaults.buttonColors(containerColor = DarkGrey),
                        ) {
                            Text(
                                text = stringResource(R.string.cancel),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun FriendsScannerScreenPreview() {
    ShiFuMiPlusTheme {
        FriendsScannerScreen(
            FriendProfile(
                "IDIDIDID",
                "Name"
            ),
            {},
            {},
            {},
            {}
        )
    }
}