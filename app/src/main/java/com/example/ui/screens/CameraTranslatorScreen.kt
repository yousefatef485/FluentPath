package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.TranslationEngineManager
import com.example.data.room.FluentPathDatabase
import com.example.data.room.SpacedRepetitionEntity
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishText
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID
import java.util.concurrent.Executors

data class RecognizedOverlayBlock(
    val sourceEn: String,
    val translatedAr: String
)

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraTranslatorScreen(
    translationEngine: TranslationEngineManager,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit,
    onSavedToSrs: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val roomDb = remember { FluentPathDatabase.getInstance(context) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    var isFrozen by remember { mutableStateOf(false) }
    var blocks by remember { mutableStateOf<List<RecognizedOverlayBlock>>(emptyList()) }
    var lastFrameCheckMs by remember { mutableLongStateOf(0L) }
    var statusText by remember { mutableStateOf("وجّه الكاميرا نحو أي نص إنجليزي للترجمة الفورية") }

    val textRecognizer = remember { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { textRecognizer.close() }
            runCatching { executor.shutdown() }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isFrozen = true
            statusText = "جاري تحليل الصورة وترجمة النصوص..."
            scope.launch {
                val bmp: Bitmap? = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    }
                }.getOrNull()
                if (bmp != null) {
                    val result = runCatching {
                        textRecognizer.process(InputImage.fromBitmap(bmp, 0)).await()
                    }.getOrNull()
                    val lines = result?.textBlocks?.map { it.text.trim() }?.filter { it.length >= 2 }?.take(10).orEmpty()
                    if (lines.isEmpty()) {
                        statusText = "لم يُعثر على نص إنجليزي واضح في الصورة المختارة."
                    } else {
                        val translated = lines.map { en ->
                            RecognizedOverlayBlock(en, translationEngine.translateEnToAr(en, preferContextualAi = false))
                        }
                        blocks = translated
                        statusText = "تم التقاط وترجمة ${translated.size} مقطع"
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPerm) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("مترجم الكاميرا والصور الفوري", fontWeight = FontWeight.Bold)
                        Text("CameraX + ML Kit OCR Overlay", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("camera_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Camera Preview + Floating Live Translation Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.52f)
                    .background(Color.Black)
            ) {
                if (hasCameraPerm) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val providerFuture = ProcessCameraProvider.getInstance(ctx)
                            providerFuture.addListener({
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val analysis = ImageAnalysis.Builder()
                                    .setTargetResolution(Size(1280, 720))
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                analysis.setAnalyzer(executor) { imageProxy ->
                                    @OptIn(ExperimentalGetImage::class)
                                    val mediaImg = imageProxy.image
                                    val now = System.currentTimeMillis()
                                    if (!isFrozen && mediaImg != null && now - lastFrameCheckMs > 1200L) {
                                        lastFrameCheckMs = now
                                        val inputImg = InputImage.fromMediaImage(mediaImg, imageProxy.imageInfo.rotationDegrees)
                                        textRecognizer.process(inputImg)
                                            .addOnSuccessListener { visionText ->
                                                val rawLines = visionText.textBlocks
                                                    .map { it.text.replace('\n', ' ').trim() }
                                                    .filter { it.length >= 3 }
                                                    .distinct()
                                                    .take(6)
                                                if (rawLines.isNotEmpty()) {
                                                    scope.launch {
                                                        val translated = rawLines.map { en ->
                                                            RecognizedOverlayBlock(
                                                                sourceEn = en,
                                                                translatedAr = translationEngine.translateEnToAr(en, preferContextualAi = false)
                                                            )
                                                        }
                                                        blocks = translated
                                                        statusText = "تعرّف مباشر على ${translated.size} فقرة"
                                                    }
                                                }
                                            }
                                            .addOnCompleteListener { imageProxy.close() }
                                    } else {
                                        imageProxy.close()
                                    }
                                }

                                runCatching {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis
                                    )
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Floating live Arabic translation pill overlay at bottom of viewfinder
                    if (blocks.isNotEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    blocks.first().sourceEn,
                                    color = Color(0xFF38BDF8),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 2
                                )
                                Text(
                                    blocks.first().translatedAr,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("نحتاج إذن الكاميرا لترجمة اللافتات والكتب مباشرة", color = Color.White)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("منح إذن الكاميرا")
                        }
                    }
                }
            }

            // Action Controls: Freeze/Resume + Photo Picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { isFrozen = !isFrozen },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("camera_freeze_btn")
                ) {
                    Icon(if (isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isFrozen) "استئناف المسح" else "تثبيت اللقطة")
                }
                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("camera_gallery_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("صورة من المعرض")
                }
            }

            Text(
                statusText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp)
            )

            // Recognized Cards List
            LazyColumn(
                modifier = Modifier.weight(0.48f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(blocks) { item ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            EnglishText(item.sourceEn, fontWeight = FontWeight.SemiBold)
                            ArabicTextBlock(item.translatedAr, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { onSpeak(item.sourceEn) },
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("نطق", style = MaterialTheme.typography.labelSmall)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        scope.launch {
                                            roomDb.srsDao().upsertReview(
                                                SpacedRepetitionEntity(
                                                    wordId = "cam_${UUID.randomUUID().toString().take(8)}",
                                                    word = item.sourceEn.take(40),
                                                    phonetic = "",
                                                    arabicMeaning = item.translatedAr.take(120),
                                                    exampleEn = item.sourceEn,
                                                    domain = "Camera OCR"
                                                )
                                            )
                                            onSavedToSrs("تم الحفظ في المراجعة: ${item.sourceEn.take(28)}")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(42.dp)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("حفظ SM-2", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
