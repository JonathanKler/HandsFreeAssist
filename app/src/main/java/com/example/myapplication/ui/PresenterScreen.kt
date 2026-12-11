package com.example.myapplication.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings as SystemSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConnectedTv
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.myapplication.data.Slide
import com.example.myapplication.display.ProjectorDisplayManager
import com.example.myapplication.speech.MicrophoneManager
import com.example.myapplication.speech.SpeechListenerManager

/**
 * Animated Live Audio Meter Composable.
 */
@Composable
fun LiveAudioMeter(
    audioLevel: Float,
    isListening: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    activeColor: Color = Color(0xFF4CAF50),
    inactiveColor: Color = Color.Gray
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "eq")

        repeat(barCount) { index ->
            val scaleAnimation by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 220 + index * 70),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$index"
            )

            val effectiveLevel = if (isListening) {
                val variableOffset = (index % 3 + 1) * 0.18f
                ((audioLevel + variableOffset) * scaleAnimation).coerceIn(0.25f, 1.0f)
            } else {
                0.2f
            }

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp * effectiveLevel)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isListening) activeColor else inactiveColor)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresenterScreen(
    viewModel: PresenterViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var speechManager by remember { mutableStateOf<SpeechListenerManager?>(null) }
    var micManager by remember { mutableStateOf<MicrophoneManager?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
        if (isGranted) {
            speechManager?.startListening()
        }
    }

    DisposableEffect(context) {
        val micMgr = MicrophoneManager(context)
        micManager = micMgr
        viewModel.updateAvailableMics(micMgr.getAvailableMicrophones())

        val manager = SpeechListenerManager(
            context = context,
            onSpeechResult = { text -> viewModel.onSpokenTextReceived(text) },
            onPartialResult = { text -> viewModel.onSpokenTextReceived(text) },
            onRmsChanged = { rmsDb -> viewModel.onAudioRmsChanged(rmsDb) },
            onError = { error -> viewModel.setSpeechError(error) },
            onListeningStateChanged = { listening -> viewModel.setListeningState(listening) }
        )
        speechManager = manager

        onDispose {
            manager.destroy()
        }
    }

    DisposableEffect(context) {
        val projectorManager = ProjectorDisplayManager(
            context = context,
            uiStateFlow = viewModel.uiState,
            onProjectorStateChanged = { connected -> viewModel.setProjectorConnected(connected) }
        )
        projectorManager.start()

        onDispose {
            projectorManager.stop()
        }
    }

    LaunchedEffect(uiState.speechError) {
        uiState.speechError?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearSpeechError()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Slideshow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Column {
                            Text(
                                text = "AutoClick Presenter",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            if (uiState.isProjectorConnected) {
                                Text(
                                    text = "📺 Projector Active",
                                    fontSize = 11.sp,
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            try {
                                val intent = Intent(SystemSettings.ACTION_CAST_SETTINGS)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                try {
                                    val intent = Intent(SystemSettings.ACTION_DISPLAY_SETTINGS)
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    viewModel.setSpeechError("Open Cast / Wireless Display in system settings.")
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (uiState.isProjectorConnected) Icons.Default.ConnectedTv else Icons.Default.Cast,
                            contentDescription = "Cast to Projector",
                            tint = if (uiState.isProjectorConnected) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val isListening = uiState.isListening
                    val micBgColor by animateColorAsState(
                        if (isListening) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                        label = "micBg"
                    )

                    IconButton(
                        onClick = {
                            if (!hasMicPermission) {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                if (isListening) {
                                    speechManager?.stopListening()
                                } else {
                                    speechManager?.startListening()
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(CircleShape)
                            .background(micBgColor)
                    ) {
                        if (isListening) {
                            LiveAudioMeter(
                                audioLevel = uiState.audioRmsLevel,
                                isListening = true,
                                barCount = 4,
                                activeColor = Color(0xFF4CAF50)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MicOff,
                                contentDescription = "Toggle Speech Listener",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = uiState.viewMode.ordinal
            ) {
                Tab(
                    selected = uiState.viewMode == ViewMode.SPEAKER_CONSOLE,
                    onClick = { viewModel.setViewMode(ViewMode.SPEAKER_CONSOLE) },
                    text = { Text("Console", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    icon = { Icon(Icons.Default.RecordVoiceOver, contentDescription = null) }
                )
                Tab(
                    selected = uiState.viewMode == ViewMode.TELEPROMPTER,
                    onClick = { viewModel.setViewMode(ViewMode.TELEPROMPTER) },
                    text = { Text("Teleprompter", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    icon = { Icon(Icons.Default.Description, contentDescription = null) }
                )
                Tab(
                    selected = uiState.viewMode == ViewMode.AUDIENCE_LIVE,
                    onClick = { viewModel.setViewMode(ViewMode.AUDIENCE_LIVE) },
                    text = { Text("Audience", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    icon = { Icon(Icons.Default.Tv, contentDescription = null) }
                )
                Tab(
                    selected = uiState.viewMode == ViewMode.SETUP,
                    onClick = { viewModel.setViewMode(ViewMode.SETUP) },
                    text = { Text("Deck & Setup", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) }
                )
                Tab(
                    selected = uiState.viewMode == ViewMode.SETTINGS,
                    onClick = {
                        micManager?.let { viewModel.updateAvailableMics(it.getAvailableMicrophones()) }
                        viewModel.setViewMode(ViewMode.SETTINGS)
                    },
                    text = { Text("Settings", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) }
                )
            }

            when (uiState.viewMode) {
                ViewMode.SPEAKER_CONSOLE -> SpeakerBackendContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onNext = { viewModel.nextSlide() },
                    onPrevious = { viewModel.previousSlide() },
                    onToggleListening = {
                        if (!hasMicPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (uiState.isListening) speechManager?.stopListening()
                            else speechManager?.startListening()
                        }
                    }
                )

                ViewMode.TELEPROMPTER -> TeleprompterTabContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    onToggleListening = {
                        if (!hasMicPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            if (uiState.isListening) speechManager?.stopListening()
                            else speechManager?.startListening()
                        }
                    }
                )

                ViewMode.AUDIENCE_LIVE -> AudienceLiveContent(
                    uiState = uiState,
                    onSwitchToSpeakerConsole = { viewModel.setViewMode(ViewMode.SPEAKER_CONSOLE) }
                )

                ViewMode.SETUP -> SetupModeContent(
                    uiState = uiState,
                    viewModel = viewModel
                )

                ViewMode.SETTINGS -> SettingsScreenContent(
                    uiState = uiState,
                    viewModel = viewModel,
                    micManager = micManager
                )
            }
        }
    }
}

/**
 * Dedicated Full-Screen Teleprompter Tab:
 * Allows speaker to paste full script, follow along with live electric blue word highlighting,
 * auto-scroll, and background speech keyword slide advancement.
 */
@Composable
fun TeleprompterTabContent(
    uiState: PresenterUiState,
    viewModel: PresenterViewModel,
    onToggleListening: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteTextBuffer by remember(uiState.fullScriptText) { mutableStateOf(uiState.fullScriptText) }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste / Edit Full Presentation Script") },
            text = {
                OutlinedTextField(
                    value = pasteTextBuffer,
                    onValueChange = { pasteTextBuffer = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    label = { Text("Full Script Text") },
                    placeholder = { Text("Paste your entire presentation script here...") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateFullScriptText(pasteTextBuffer)
                        showPasteDialog = false
                    }
                ) {
                    Text("Save Script")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val fullScript = uiState.fullScriptText
    val spokenCharIndex = uiState.fullScriptCharIndex.coerceIn(0, fullScript.length)
    val progressPercent = if (fullScript.isNotEmpty()) {
        ((spokenCharIndex.toFloat() / fullScript.length) * 100).toInt().coerceIn(0, 100)
    } else 0

    val currentSlide = uiState.currentSlide
    val keywords = currentSlide?.keywords ?: emptyList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Teleprompter Control Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveAudioMeter(
                            audioLevel = uiState.audioRmsLevel,
                            isListening = uiState.isListening,
                            barCount = 4,
                            activeColor = Color(0xFF2E7D32)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = if (uiState.isListening) "Mic Active" else "Mic Paused",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.isListening) Color(0xFF2E7D32) else Color.Gray
                            )
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showPasteDialog = true },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paste Script", fontSize = 11.sp)
                        }

                        Button(
                            onClick = { viewModel.applyFullScriptToSlides() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync Slides", fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Slide ${uiState.currentSlideIndex + 1}/${uiState.slides.size.coerceAtLeast(1)}: ${currentSlide?.title ?: "Presentation"}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Read: $progressPercent%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E88E5)
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.width(60.dp)) {
                            LinearProgressIndicator(
                                progress = { progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape),
                                color = Color(0xFF1E88E5)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Full Script Teleprompter Canvas with Electric Blue Highlighting
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                val annotatedScript = remember(fullScript, keywords, spokenCharIndex) {
                    buildAnnotatedString {
                        if (fullScript.isBlank()) {
                            append("No presentation script entered yet. Tap 'Paste Script' above to paste your full speech!")
                            return@buildAnnotatedString
                        }

                        val spokenPortion = fullScript.substring(0, spokenCharIndex)
                        val remainingPortion = fullScript.substring(spokenCharIndex)

                        // 1. Spoken Portion: Highlighted in Electric Blue
                        if (spokenPortion.isNotEmpty()) {
                            withStyle(
                                style = SpanStyle(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0D47A1),
                                    background = Color(0xFFBBDEFB)
                                )
                            ) {
                                append(spokenPortion)
                            }
                        }

                        // 2. Unspoken Portion with Keywords highlighted
                        if (remainingPortion.isNotEmpty()) {
                            var currentIndex = 0
                            val lowerRemaining = remainingPortion.lowercase()

                            val matches = mutableListOf<Pair<IntRange, String>>()
                            keywords.forEach { kw ->
                                val normKw = kw.trim().lowercase()
                                if (normKw.isNotEmpty()) {
                                    var startIndex = 0
                                    while (startIndex < remainingPortion.length) {
                                        val idx = lowerRemaining.indexOf(normKw, startIndex)
                                        if (idx == -1) break
                                        matches.add(idx until (idx + normKw.length) to kw)
                                        startIndex = idx + normKw.length
                                    }
                                }
                            }

                            matches.sortBy { it.first.first }

                            matches.forEach { (range, _) ->
                                if (range.first >= currentIndex) {
                                    append(remainingPortion.substring(currentIndex, range.first))
                                    withStyle(
                                        style = SpanStyle(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1565C0),
                                            textDecoration = TextDecoration.Underline
                                        )
                                    ) {
                                        append(remainingPortion.substring(range.first, range.last + 1))
                                    }
                                    currentIndex = range.last + 1
                                }
                            }

                            if (currentIndex < remainingPortion.length) {
                                append(remainingPortion.substring(currentIndex))
                            }
                        }
                    }
                }

                val scrollState = rememberScrollState()
                var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

                LaunchedEffect(spokenCharIndex, textLayoutResult) {
                    val layout = textLayoutResult
                    if (layout != null && spokenCharIndex > 0 && fullScript.isNotEmpty()) {
                        val safeIndex = spokenCharIndex.coerceIn(0, fullScript.length)
                        val line = layout.getLineForOffset(safeIndex)
                        val lineTop = layout.getLineTop(line).toInt()
                        scrollState.animateScrollTo((lineTop - 60).coerceAtLeast(0))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                ) {
                    Text(
                        text = annotatedScript,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = uiState.teleprompterFontSizeSp.sp,
                            lineHeight = (uiState.teleprompterFontSizeSp + 10).sp
                        ),
                        onTextLayout = { textLayoutResult = it }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Teleprompter Bottom Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onToggleListening,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (uiState.isListening) "Pause Mic" else "Start Mic")
            }

            Text(
                text = "Slide ${uiState.currentSlideIndex + 1} of ${uiState.slides.size.coerceAtLeast(1)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Button(
                onClick = { viewModel.nextSlide() },
                enabled = uiState.currentSlideIndex < uiState.slides.size - 1,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Next Slide")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
            }
        }
    }
}

/**
 * Speaker Backend View (User Screen for Presenter)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeakerBackendContent(
    uiState: PresenterUiState,
    viewModel: PresenterViewModel,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleListening: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSlide = uiState.currentSlide
    val nextSlidePreview = uiState.nextSlidePreview

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Row: Active Slide Preview + Next Slide Preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.3f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxSize(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (currentSlide != null) {
                        UriImage(
                            uri = currentSlide.imageUri,
                            slideTitle = currentSlide.title,
                            slideIndex = uiState.currentSlideIndex,
                            totalSlides = uiState.slides.size,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No slides loaded")
                        }
                    }

                    Text(
                        text = "LIVE NOW",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(Color(0xFFE53935), shape = RoundedCornerShape(bottomEnd = 8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxSize(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (nextSlidePreview != null) {
                        UriImage(
                            uri = nextSlidePreview.imageUri,
                            slideTitle = nextSlidePreview.title,
                            slideIndex = uiState.currentSlideIndex + 1,
                            totalSlides = uiState.slides.size,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "End of Deck",
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.Gray)
                            )
                        }
                    }

                    Text(
                        text = "UP NEXT",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(Color(0xFF1976D2), shape = RoundedCornerShape(bottomEnd = 8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Speech Listener & Sound Meter Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (uiState.isListening || uiState.isAutoAdvanceEnabled)
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiveAudioMeter(
                        audioLevel = uiState.audioRmsLevel,
                        isListening = uiState.isListening,
                        barCount = 5,
                        activeColor = Color(0xFF2E7D32)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = if (uiState.isListening) "Listening (${uiState.selectedMicLabel})" else "Voice Clicker Paused",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = onToggleListening,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = if (uiState.isListening) "Pause Mic" else "Voice Clicker",
                            fontSize = 11.sp
                        )
                    }
                }

                if (uiState.isListening) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Sound Level:",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        val meterColor = when {
                            uiState.audioRmsLevel > 0.7f -> Color(0xFFE53935)
                            uiState.audioRmsLevel > 0.3f -> Color(0xFF4CAF50)
                            else -> Color(0xFFFFA000)
                        }

                        LinearProgressIndicator(
                            progress = { uiState.audioRmsLevel.coerceIn(0.05f, 1.0f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = meterColor,
                            trackColor = Color.LightGray.copy(alpha = 0.5f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${(uiState.audioRmsLevel * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = "Timer",
                        tint = if (uiState.isAutoAdvanceEnabled) MaterialTheme.colorScheme.primary else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "Auto-Advance:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    var dropdownExpanded by remember { mutableStateOf(false) }

                    Box {
                        OutlinedButton(
                            onClick = { dropdownExpanded = true },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${uiState.autoAdvanceIntervalSeconds}s interval",
                                fontSize = 11.sp
                            )
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            listOf(5, 10, 15, 20, 30, 45, 60).forEach { interval ->
                                DropdownMenuItem(
                                    text = { Text("$interval seconds") },
                                    onClick = {
                                        viewModel.setAutoAdvanceInterval(interval)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { viewModel.toggleAutoAdvance() },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isAutoAdvanceEnabled) Color(0xFF2E7D32) else MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text(
                            text = if (uiState.isAutoAdvanceEnabled) "Auto ON (${uiState.autoAdvanceIntervalSeconds}s)" else "Auto Timer OFF",
                            fontSize = 11.sp
                        )
                    }
                }

                if (currentSlide != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Trigger Keywords (${currentSlide.keywords.size}/${Slide.MAX_KEYWORDS_PER_SLIDE}):",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    if (currentSlide.keywords.isEmpty()) {
                        Text(
                            text = "No trigger keywords set. Add keywords in Setup tab!",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            currentSlide.keywords.take(Slide.MAX_KEYWORDS_PER_SLIDE).forEach { keyword ->
                                FilterChip(
                                    selected = uiState.lastTriggeredKeyword?.equals(keyword, ignoreCase = true) == true,
                                    onClick = { },
                                    label = { Text("⚡ $keyword", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                if (uiState.liveSpokenText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Mic input: \"${uiState.liveSpokenText}\"",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Open Full Teleprompter Action Button
        Button(
            onClick = { viewModel.setViewMode(ViewMode.TELEPROMPTER) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
        ) {
            Icon(Icons.Default.Description, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Full Teleprompter & Script Reader 📜", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Slide Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onPrevious,
                enabled = uiState.currentSlideIndex > 0,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Previous")
            }

            Text(
                text = "Slide ${uiState.currentSlideIndex + 1} / ${(uiState.slides.size).coerceAtLeast(1)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Button(
                onClick = onNext,
                enabled = uiState.currentSlideIndex < uiState.slides.size - 1,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Next")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next")
            }
        }
    }
}

/**
 * Audience Live Screen View
 */
@Composable
fun AudienceLiveContent(
    uiState: PresenterUiState,
    onSwitchToSpeakerConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentSlide = uiState.currentSlide

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (currentSlide != null) {
            UriImage(
                uri = currentSlide.imageUri,
                slideTitle = currentSlide.title,
                slideIndex = uiState.currentSlideIndex,
                totalSlides = uiState.slides.size,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            )
        } else {
            Text(
                text = "AutoClick Presenter\nAudience Screen",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.75f))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "LIVE AUDIENCE SCREEN",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = onSwitchToSpeakerConsole,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Speaker Console", fontSize = 11.sp)
            }
        }
    }
}

/**
 * Settings Screen
 */
@Composable
fun SettingsScreenContent(
    uiState: PresenterUiState,
    viewModel: PresenterViewModel,
    micManager: MicrophoneManager?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Presenter Settings",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Microphone Source Selection",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Select whether to use the built-in phone mic or a connected external / Bluetooth headset mic:",
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )

                Spacer(modifier = Modifier.height(12.dp))

                val mics = uiState.availableMics

                if (mics.isEmpty()) {
                    Text("No microphone devices detected.")
                } else {
                    mics.forEach { mic ->
                        val isSelected = mic.id == uiState.selectedMicId
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    viewModel.setSelectedMicrophone(mic)
                                    micManager?.applyMicrophoneSelection(mic)
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setSelectedMicrophone(mic)
                                        micManager?.applyMicrophoneSelection(mic)
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mic.label,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (mic.isExternal) "External / Wireless Source" else "Default Device Hardware",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        micManager?.let { viewModel.updateAvailableMics(it.getAvailableMicrophones()) }
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Refresh Microphones")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FormatSize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Teleprompter Font Size",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        18 to "Small (18sp)",
                        22 to "Medium (22sp)",
                        26 to "Large (26sp)",
                        30 to "XL (30sp)"
                    ).forEach { (sizeSp, label) ->
                        val isSelected = uiState.teleprompterFontSizeSp == sizeSp
                        OutlinedButton(
                            onClick = { viewModel.setTeleprompterFontSize(sizeSp) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(
                                text = label.split(" ")[0],
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Speech Recognizer & Audio Meter",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Mic Volume Meter: ",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    LiveAudioMeter(
                        audioLevel = uiState.audioRmsLevel,
                        isListening = uiState.isListening,
                        barCount = 6,
                        activeColor = Color(0xFF4CAF50)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Active Source: ${uiState.selectedMicLabel}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Status: ${if (uiState.isListening) "LISTENING 🟢" else "PAUSED 🔴"}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupModeContent(
    uiState: PresenterUiState,
    viewModel: PresenterViewModel,
    modifier: Modifier = Modifier
) {
    val multipleImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addSlideImages(uris)
        }
    }

    val selectedSlideIndex = uiState.currentSlideIndex
    val selectedSlide = uiState.slides.getOrNull(selectedSlideIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { multipleImagesLauncher.launch("image/*") },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Upload, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload Slide Images")
            }

            Button(
                onClick = { viewModel.addBlankSlide() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Slide")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Slides Deck (${uiState.slides.size}):",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(uiState.slides) { index, slide ->
                val isSelected = index == selectedSlideIndex
                Card(
                    modifier = Modifier
                        .size(width = 120.dp, height = 90.dp)
                        .clickable { viewModel.goToSlide(index) }
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        UriImage(
                            uri = slide.imageUri,
                            slideTitle = slide.title,
                            slideIndex = index,
                            totalSlides = uiState.slides.size,
                            modifier = Modifier.fillMaxSize()
                        )

                        Text(
                            text = "${index + 1}",
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(
                                        alpha = 0.6f
                                    ),
                                    shape = RoundedCornerShape(bottomEnd = 8.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (selectedSlide != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Editing Slide ${selectedSlideIndex + 1}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        if (uiState.slides.size > 1) {
                            IconButton(onClick = { viewModel.deleteSlide(selectedSlideIndex) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete Slide",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = selectedSlide.title,
                        onValueChange = { viewModel.updateSlideTitle(selectedSlideIndex, it) },
                        label = { Text("Slide Title") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = selectedSlide.script,
                        onValueChange = { viewModel.updateSlideScript(selectedSlideIndex, it) },
                        label = { Text("Reading Script / Speech Text") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        maxLines = 6
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Auto-Click Keywords",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${selectedSlide.keywords.size}/${Slide.MAX_KEYWORDS_PER_SLIDE} keywords set",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = if (selectedSlide.keywords.size >= Slide.MAX_KEYWORDS_PER_SLIDE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }

                                Button(
                                    onClick = { viewModel.autoSuggestKeywords(selectedSlideIndex) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Auto Suggest", fontSize = 11.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            var newKeywordInput by remember(selectedSlideIndex) { mutableStateOf("") }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newKeywordInput,
                                    onValueChange = { newKeywordInput = it },
                                    placeholder = { Text("Enter keyword / phrase") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    enabled = selectedSlide.keywords.size < Slide.MAX_KEYWORDS_PER_SLIDE
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        viewModel.addKeywordToSlide(
                                            selectedSlideIndex,
                                            newKeywordInput
                                        )
                                        newKeywordInput = ""
                                    },
                                    enabled = newKeywordInput.isNotBlank() && selectedSlide.keywords.size < Slide.MAX_KEYWORDS_PER_SLIDE
                                ) {
                                    Text("Add")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedSlide.keywords.forEach { keyword ->
                                    InputChip(
                                        selected = true,
                                        onClick = { },
                                        label = { Text(keyword) },
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove keyword",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable {
                                                        viewModel.removeKeywordFromSlide(
                                                            selectedSlideIndex,
                                                            keyword
                                                        )
                                                    }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
