package com.smartvisionai1.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.os.SystemClock
import android.widget.Toast

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog

import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// =====================================================================
// Thème
// =====================================================================
private val Accent = Color(0xFF00E5A0)
private val SkyBlue = Color(0xFF38BDF8)
private val Amber = Color(0xFFFBBF24)
private val PanelColor = Color(0xE60F172A)
private val ButtonOff = Color(0x8C000000)
private val TextDim = Color(0xFF94A3B8)

/** Couleur fixe par classe (même couleur pour la boîte et la pastille). */
fun classColor(classId: Int): Color =
    Color.hsv((classId * 47 % 360).toFloat(), 0.85f, 1f)

/** Résultat d'une analyse. frameWidth/Height = taille de l'image analysée (redressée). */
data class FrameResult(
    val detections: List<Detection> = emptyList(),
    val frameWidth: Int = 0,
    val frameHeight: Int = 0,
    val inferenceMs: Long = 0L,
    val fps: Int = 0
)

enum class AppScreen { HOME, LIVE, RESULT }

// =====================================================================
// Activité
// =====================================================================
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                SmartVisionApp()
            }
        }
    }
}

// =====================================================================
// Navigation + choix du mode
// =====================================================================
@Composable
fun SmartVisionApp() {

    val context = LocalContext.current

    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingPhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    // Le bouton retour du téléphone ramène à l'accueil
    BackHandler(enabled = screen != AppScreen.HOME) {
        screen = AppScreen.HOME
    }

    // ---- Mode 1 : galerie ----
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageUri = uri
            screen = AppScreen.RESULT
        }
    }

    // ---- Mode 2 : photo avec l'appareil ----
    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            imageUri = uri
            screen = AppScreen.RESULT
        }
    }

    val launchTakePicture: () -> Unit = {
        try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(dir, "photo_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            pendingPhotoUri = uri
            takePictureLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Impossible d'ouvrir l'appareil photo : ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchTakePicture()
        } else {
            Toast.makeText(
                context,
                "Autorisation de la caméra refusée",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    when (screen) {

        AppScreen.HOME -> HomeScreen(
            onGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onTakePhoto = {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (granted) launchTakePicture()
                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onLive = { screen = AppScreen.LIVE }
        )

        AppScreen.LIVE -> LiveCameraScreen(onBack = { screen = AppScreen.HOME })

        AppScreen.RESULT -> {
            val uri = imageUri
            if (uri != null) {
                ImageResultScreen(uri = uri, onBack = { screen = AppScreen.HOME })
            } else {
                HomeScreen({}, {}, {})
            }
        }
    }
}

// =====================================================================
// Écran d'accueil
// =====================================================================
@Composable
fun HomeScreen(
    onGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onLive: () -> Unit
) {
    var showAbout by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {

        HomeContent(onGallery, onTakePhoto, onLive)

        // Bouton "À propos" (en haut à droite)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { showAbout = true },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = "À propos",
                tint = Accent
            )
        }

        if (showAbout) {
            AboutDialog(onDismiss = { showAbout = false })
        }
    }
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF111B2E))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Accent, SkyBlue))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "BC",
                    color = Color(0xFF0B1220),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Boussandel Chouaib",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Créateur de l'application",
                color = Accent,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(20.dp))

            InfoRow(Icons.Filled.School, "Université", "Université de Jijel")
            InfoRow(Icons.Filled.Science, "Faculté", "Sciences et Technologie")
            InfoRow(Icons.Filled.Bolt, "Département", "Électronique")
            InfoRow(Icons.Filled.Memory, "Spécialité", "Systèmes embarqués")

            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.1f))
            )
            Spacer(Modifier.height(12.dp))

            Text("SmartVision AI  ·  version 1.0", color = TextDim, fontSize = 12.sp)
            Text("Modèle YOLO26n  ·  LiteRT", color = TextDim, fontSize = 12.sp)

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Accent)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 32.dp, vertical = 12.dp)
            ) {
                Text("Fermer", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Accent)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label, color = TextDim, fontSize = 11.sp)
            Text(
                value,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun HomeContent(
    onGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onLive: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1220), Color(0xFF16233B))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.CenterFocusStrong,
                contentDescription = null,
                tint = Accent,
                modifier = Modifier.size(54.dp)
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "SmartVision AI",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Détection d'objets par intelligence artificielle",
            color = TextDim,
            fontSize = 14.sp
        )

        Spacer(Modifier.height(40.dp))

        Text(
            "Choisissez un mode",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(14.dp))

        ModeCard(
            icon = Icons.Filled.PhotoLibrary,
            title = "Importer une image",
            subtitle = "Choisir une photo dans la galerie",
            tint = SkyBlue,
            onClick = onGallery
        )
        Spacer(Modifier.height(12.dp))
        ModeCard(
            icon = Icons.Filled.PhotoCamera,
            title = "Prendre une photo",
            subtitle = "Utiliser l'appareil photo puis analyser",
            tint = Amber,
            onClick = onTakePhoto
        )
        Spacer(Modifier.height(12.dp))
        ModeCard(
            icon = Icons.Filled.Videocam,
            title = "Caméra en direct",
            subtitle = "Détection en temps réel",
            tint = Accent,
            onClick = onLive
        )

        Spacer(Modifier.weight(1f))

        Text(
            "YOLO26n  ·  80 classes  ·  100 % hors ligne",
            color = TextDim,
            fontSize = 12.sp
        )
    }
}

@Composable
fun ModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(Modifier.width(16.dp))

        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = TextDim, fontSize = 13.sp)
        }

        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextDim
        )
    }
}

// =====================================================================
// Mode 3 : caméra en direct
// =====================================================================
@Composable
fun LiveCameraScreen(onBack: () -> Unit) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (!hasCameraPermission) {
        PermissionScreen(
            onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onBack = onBack
        )
        return
    }

    var status by remember { mutableStateOf("Chargement du modèle...") }
    var result by remember { mutableStateOf(FrameResult()) }
    var camera by remember { mutableStateOf<Camera?>(null) }

    var torchOn by remember { mutableStateOf(false) }
    var detectionOn by remember { mutableStateOf(true) }
    var showLabels by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var threshold by remember { mutableFloatStateOf(0.35f) }

    val thresholdRef = remember { AtomicReference(0.35f) }
    val detectionOnRef = remember { AtomicBoolean(true) }

    val previewViewState = remember { mutableStateOf<PreviewView?>(null) }

    LaunchedEffect(torchOn, camera) {
        camera?.let {
            if (it.cameraInfo.hasFlashUnit()) it.cameraControl.enableTorch(torchOn)
        }
    }

    LaunchedEffect(detectionOn) {
        detectionOnRef.set(detectionOn)
        if (!detectionOn) result = FrameResult()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {

        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    previewViewState.value = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        DetectionOverlay(result, showLabels, fit = false, modifier = Modifier.fillMaxSize())

        TopBar(
            title = "Caméra en direct",
            subtitle = if (detectionOn) "Détection en temps réel" else "Détection en pause",
            modifier = Modifier.align(Alignment.TopCenter),
            onBack = onBack
        ) {
            Pill(
                if (detectionOn) "${result.fps} FPS" else "PAUSE",
                if (detectionOn) Accent else Amber
            )
            Spacer(Modifier.width(6.dp))
            Pill("${result.inferenceMs} ms", Color.White)
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ControlButton(
                icon = if (torchOn) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                description = "Flash",
                active = torchOn
            ) { torchOn = !torchOn }

            ControlButton(
                icon = if (detectionOn) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                description = "Pause",
                active = !detectionOn
            ) { detectionOn = !detectionOn }

            ControlButton(
                icon = if (showLabels) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                description = "Étiquettes",
                active = !showLabels
            ) { showLabels = !showLabels }

            ControlButton(
                icon = Icons.Filled.Tune,
                description = "Réglages",
                active = showSettings
            ) { showSettings = !showSettings }
        }

        BottomPanel(
            detections = result.detections,
            status = status,
            emptyHint = if (detectionOn) "Pointez la caméra vers un objet"
            else "Appuyez sur ▶ pour reprendre la détection",
            showSettings = showSettings,
            threshold = threshold,
            onThresholdChange = {
                threshold = it
                thresholdRef.set(it)
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    DisposableEffect(lifecycleOwner, previewViewState.value) {

        val previewView = previewViewState.value

        if (previewView == null) {
            onDispose { }
        } else {

            val executor = Executors.newSingleThreadExecutor()
            val mainHandler = Handler(Looper.getMainLooper())
            val disposed = AtomicBoolean(false)
            val detectorRef = AtomicReference<YoloDetector?>(null)
            var cameraProvider: ProcessCameraProvider? = null

            fun postStatus(msg: String) {
                mainHandler.post { if (!disposed.get()) status = msg }
            }

            executor.execute {
                try {
                    detectorRef.set(YoloDetector(context.applicationContext))
                    postStatus("Modèle YOLO26n prêt")
                } catch (e: Throwable) {
                    postStatus("Erreur modèle : ${e.message}")
                }
            }

            val providerFuture = ProcessCameraProvider.getInstance(context)

            providerFuture.addListener({

                if (disposed.get()) return@addListener

                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()

                    var lastFrameTime = 0L

                    imageAnalysis.setAnalyzer(executor) { imageProxy ->
                        try {
                            val detector = detectorRef.get()

                            if (detector != null && detectionOnRef.get() && !disposed.get()) {

                                val start = SystemClock.elapsedRealtime()
                                val rotation = imageProxy.imageInfo.rotationDegrees
                                val bitmap = imageProxy.toBitmap()

                                val raw = try {
                                    detector.detect(bitmap, rotation)
                                } finally {
                                    bitmap.recycle()
                                }

                                val detections =
                                    YoloPostProcessor.process(raw, thresholdRef.get())

                                val end = SystemClock.elapsedRealtime()
                                val swapped = rotation % 180 != 0
                                val fw = if (swapped) imageProxy.height else imageProxy.width
                                val fh = if (swapped) imageProxy.width else imageProxy.height

                                val fps = if (lastFrameTime > 0L && end > lastFrameTime) {
                                    (1000L / (end - lastFrameTime)).toInt()
                                } else 0
                                lastFrameTime = end

                                val frameResult = FrameResult(
                                    detections = detections,
                                    frameWidth = fw,
                                    frameHeight = fh,
                                    inferenceMs = end - start,
                                    fps = fps
                                )

                                mainHandler.post {
                                    if (!disposed.get() && detectionOnRef.get()) {
                                        result = frameResult
                                    }
                                }
                            }
                        } catch (e: Throwable) {
                            postStatus("Erreur analyse : ${e.message}")
                        } finally {
                            imageProxy.close()
                        }
                    }

                    provider.unbindAll()
                    camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )

                } catch (e: Exception) {
                    postStatus("Erreur caméra : ${e.message}")
                }

            }, ContextCompat.getMainExecutor(context))

            onDispose {
                disposed.set(true)
                camera = null
                cameraProvider?.unbindAll()
                executor.execute { detectorRef.getAndSet(null)?.close() }
                executor.shutdown()
            }
        }
    }
}

// =====================================================================
// Modes 1 et 2 : analyse d'une image (galerie ou photo)
// =====================================================================
private class AnalysisOutput(
    val bitmap: Bitmap,
    val raw: FloatArray,
    val ms: Long
)

@Composable
fun ImageResultScreen(uri: Uri, onBack: () -> Unit) {

    val context = LocalContext.current

    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var rawOutput by remember(uri) { mutableStateOf<FloatArray?>(null) }
    var inferenceMs by remember(uri) { mutableLongStateOf(0L) }
    var loading by remember(uri) { mutableStateOf(true) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    var threshold by remember { mutableFloatStateOf(0.35f) }
    var showLabels by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    // Chargement + inférence (hors du thread principal)
    LaunchedEffect(uri) {
        loading = true
        error = null
        try {
            val output = withContext(Dispatchers.Default) {
                val bmp = loadBitmap(context, uri)
                val detector = YoloDetector(context.applicationContext)
                try {
                    val t0 = SystemClock.elapsedRealtime()
                    val raw = detector.detect(bmp, 0)
                    AnalysisOutput(bmp, raw, SystemClock.elapsedRealtime() - t0)
                } finally {
                    detector.close()
                }
            }
            bitmap = output.bitmap
            rawOutput = output.raw
            inferenceMs = output.ms
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            error = e.message ?: "Erreur inconnue"
        }
        loading = false
    }

    val bmp = bitmap
    val raw = rawOutput

    // Le curseur de seuil ne relance que le post-traitement (instantané)
    val detections = remember(raw, threshold) {
        if (raw != null) YoloPostProcessor.process(raw, threshold) else emptyList()
    }

    val frameResult = remember(detections, bmp) {
        FrameResult(
            detections = detections,
            frameWidth = bmp?.width ?: 0,
            frameHeight = bmp?.height ?: 0
        )
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B1220))) {

        // Image + rectangles (mêmes dimensions pour que les boîtes collent à l'image)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 64.dp, bottom = 200.dp)
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                DetectionOverlay(
                    frameResult,
                    showLabels,
                    fit = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (loading) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = Accent)
                Spacer(Modifier.height(12.dp))
                Text("Analyse en cours...", color = Color.White, fontSize = 14.sp)
            }
        }

        error?.let {
            Text(
                "Erreur : $it",
                color = Color(0xFFF87171),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
            )
        }

        TopBar(
            title = "Résultat",
            subtitle = "Analyse d'image",
            modifier = Modifier.align(Alignment.TopCenter),
            onBack = onBack
        ) {
            if (!loading && error == null) {
                Pill("$inferenceMs ms", Color.White)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ControlButton(
                icon = if (showLabels) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                description = "Étiquettes",
                active = !showLabels
            ) { showLabels = !showLabels }

            ControlButton(
                icon = Icons.Filled.Tune,
                description = "Réglages",
                active = showSettings
            ) { showSettings = !showSettings }

            // Enregistrer et partager l'image annotée
            if (bmp != null && !loading) {

                ControlButton(
                    icon = Icons.Filled.Save,
                    description = "Enregistrer",
                    active = false
                ) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        Toast.makeText(
                            context,
                            "Enregistrement indisponible sur Android 9 ou moins. Utilisez Partager.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else if (!busy) {
                        busy = true
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) {
                                runCatching { ImageExport.saveToGallery(context, bmp, detections) }
                            }
                            busy = false
                            Toast.makeText(
                                context,
                                if (outcome.isSuccess) "Image enregistrée dans Pictures/SmartVisionAI"
                                else "Échec de l'enregistrement : ${outcome.exceptionOrNull()?.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                ControlButton(
                    icon = Icons.Filled.Share,
                    description = "Partager",
                    active = false
                ) {
                    if (!busy) {
                        busy = true
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) {
                                runCatching { ImageExport.createShareUri(context, bmp, detections) }
                            }
                            busy = false
                            outcome.onSuccess { ImageExport.share(context, it) }
                            outcome.onFailure {
                                Toast.makeText(
                                    context,
                                    "Échec du partage : ${it.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
            }
        }

        BottomPanel(
            detections = detections,
            status = if (bmp != null) "${bmp.width} × ${bmp.height} px  ·  $inferenceMs ms"
            else "Préparation de l'image...",
            emptyHint = if (loading) "Analyse en cours..."
            else "Aucun objet détecté. Essayez de baisser le seuil de confiance.",
            showSettings = showSettings,
            threshold = threshold,
            onThresholdChange = { threshold = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Charge une image depuis la galerie ou l'appareil photo.
 * - réduit les très grandes images (évite le manque de mémoire)
 * - corrige l'orientation EXIF (photos tournées)
 */
private fun loadBitmap(context: Context, uri: Uri, maxSide: Int = 2048): Bitmap {

    val resolver = context.contentResolver

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Image illisible" }

    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2

    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    } ?: error("Impossible de lire l'image")

    val orientation = try {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (e: Exception) {
        ExifInterface.ORIENTATION_NORMAL
    }

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(-90f)
            matrix.postScale(-1f, 1f)
        }
        else -> return decoded
    }

    return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}

// =====================================================================
// Composants partagés
// =====================================================================
@Composable
fun PermissionScreen(onRequest: () -> Unit, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
    ) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(ButtonOff)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Retour",
                tint = Color.White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.CenterFocusStrong,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "SmartVision AI",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "L'application a besoin de la caméra pour détecter les objets en temps réel.",
                color = TextDim,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Accent)
                    .clickable(onClick = onRequest)
                    .padding(horizontal = 28.dp, vertical = 14.dp)
            ) {
                Text("Autoriser la caméra", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TopBar(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ButtonOff)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour",
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(12.dp))
        }

        Column {
            Text(
                title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(subtitle, color = TextDim, fontSize = 11.sp)
        }

        Spacer(Modifier.weight(1f))

        trailing()
    }
}

@Composable
fun Pill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ButtonOff)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ControlButton(
    icon: ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) Accent else ButtonOff)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (active) Color.Black else Color.White
        )
    }
}

@Composable
fun BottomPanel(
    detections: List<Detection>,
    status: String,
    emptyHint: String,
    showSettings: Boolean,
    threshold: Float,
    onThresholdChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Regroupe les détections par classe : (classId, label, nombre)
    val groups = remember(detections) {
        detections
            .groupBy { it.classId }
            .map { (id, list) -> Triple(id, list.first().label, list.size) }
            .sortedByDescending { it.third }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(PanelColor)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${detections.size}",
                color = Accent,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    if (detections.size > 1) "objets détectés" else "objet détecté",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(status, color = TextDim, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (groups.isEmpty()) {
            Text(emptyHint, color = TextDim, fontSize = 13.sp)
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groups) { (id, label, count) ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(classColor(id))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (count > 1) "$label  ×$count" else label,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (showSettings) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Seuil de confiance", color = Color.White, fontSize = 13.sp)
                Text(
                    "${(threshold * 100).roundToInt()}%",
                    color = Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = threshold,
                onValueChange = onThresholdChange,
                valueRange = 0.2f..0.9f,
                colors = SliderDefaults.colors(
                    thumbColor = Accent,
                    activeTrackColor = Accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
        }
    }
}

/**
 * @param fit true  = image entière visible (galerie / photo)  -> ContentScale.Fit
 *            false = image qui remplit l'écran (caméra)          -> FILL_CENTER
 */
@Composable
fun DetectionOverlay(
    result: FrameResult,
    showLabels: Boolean,
    fit: Boolean,
    modifier: Modifier = Modifier
) {

    val textPaint = remember {
        Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 38f
            isAntiAlias = true
            typeface = Typeface.DEFAULT_BOLD
        }
    }

    Canvas(modifier = modifier) {

        if (result.frameWidth <= 0 || result.frameHeight <= 0) return@Canvas

        val fw = result.frameWidth.toFloat()
        val fh = result.frameHeight.toFloat()

        val scale = if (fit) min(size.width / fw, size.height / fh)
        else max(size.width / fw, size.height / fh)

        val offsetX = (size.width - fw * scale) / 2f
        val offsetY = (size.height - fh * scale) / 2f

        for (d in result.detections) {

            val color = classColor(d.classId)

            val left = d.x1 * fw * scale + offsetX
            val top = d.y1 * fh * scale + offsetY
            val right = d.x2 * fw * scale + offsetX
            val bottom = d.y2 * fh * scale + offsetY

            val boxSize = Size(right - left, bottom - top)

            drawRoundRect(
                color = color.copy(alpha = 0.12f),
                topLeft = Offset(left, top),
                size = boxSize,
                cornerRadius = CornerRadius(16f, 16f)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = boxSize,
                cornerRadius = CornerRadius(16f, 16f),
                style = Stroke(width = 5f)
            )

            if (showLabels) {
                val text = "${d.label} ${(d.confidence * 100).roundToInt()}%"
                val textWidth = textPaint.measureText(text)
                val textHeight = textPaint.textSize
                val labelTop = max(0f, top - textHeight - 14f)

                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, labelTop),
                    size = Size(textWidth + 20f, textHeight + 14f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                drawContext.canvas.nativeCanvas.drawText(
                    text,
                    left + 10f,
                    labelTop + textHeight,
                    textPaint
                )
            }
        }
    }
}