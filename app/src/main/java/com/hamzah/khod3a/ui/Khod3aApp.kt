package com.hamzah.khod3a.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hamzah.khod3a.R
import com.hamzah.khod3a.audio.AudioController
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Khod3aApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { AudioController(scope) }
    val snackbarHostState = remember { SnackbarHostState() }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            controller.startRecording()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.permission_needed))
            }
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> controller.stopAll()
                Lifecycle.Event.ON_RESUME -> {
                    hasMicPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(controller.errorMessage) {
        val message = controller.errorMessage ?: return@LaunchedEffect
        controller.consumeError()
        snackbarHostState.showSnackbar(context.getString(message))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Khod3aScreen(
            controller = controller,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            onRecordClick = {
                when {
                    controller.isRecording -> controller.stopRecording()
                    hasMicPermission -> controller.startRecording()
                    else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onListenClick = { controller.play(reverse = false) },
            onReverseClick = { controller.play(reverse = true) },
        )
    }
}

@Composable
private fun Khod3aScreen(
    controller: AudioController,
    onRecordClick: () -> Unit,
    onListenClick: () -> Unit,
    onReverseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var elapsedMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(controller.isRecording) {
        if (controller.isRecording) {
            val startedAt = SystemClock.elapsedRealtime()
            elapsedMillis = 0L
            while (true) {
                elapsedMillis = SystemClock.elapsedRealtime() - startedAt
                delay(100)
            }
        }
    }

    val statusRes = when {
        controller.isRecording -> R.string.status_recording
        controller.isPlaying && controller.playingReverse -> R.string.status_playing_reverse
        controller.isPlaying -> R.string.status_playing
        controller.hasRecording -> R.string.status_ready
        else -> R.string.status_idle
    }

    val showDuration = controller.isRecording || controller.hasRecording
    val shownMillis = if (controller.isRecording) elapsedMillis else controller.recordedMillis
    val actionsEnabled = controller.hasRecording && !controller.isRecording

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))

        MicOrb(
            recording = controller.isRecording,
            playing = controller.isPlaying,
            reverse = controller.playingReverse,
        )

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = statusRes, label = "status") { res ->
                Text(
                    text = stringResource(res),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }

        Box(
            modifier = Modifier.height(38.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (showDuration) {
                DurationChip(
                    millis = shownMillis,
                    recording = controller.isRecording,
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        BigRecordButton(
            recording = controller.isRecording,
            onClick = onRecordClick,
        )

        Spacer(Modifier.height(14.dp))

        BigActionButton(
            labelRes = R.string.listen,
            iconRes = R.drawable.ic_listen,
            enabled = actionsEnabled,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onListenClick,
        )

        Spacer(Modifier.height(14.dp))

        OutlinedActionButton(
            labelRes = R.string.reverse,
            iconRes = R.drawable.ic_reverse,
            enabled = actionsEnabled,
            onClick = onReverseClick,
        )

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun MicOrb(
    recording: Boolean,
    playing: Boolean,
    reverse: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val active = recording || playing

    val accent = when {
        recording -> scheme.error
        playing -> scheme.tertiary
        else -> scheme.primary
    }
    val container = when {
        recording -> scheme.errorContainer
        playing -> scheme.tertiaryContainer
        else -> scheme.primaryContainer
    }
    val onContainer = when {
        recording -> scheme.onErrorContainer
        playing -> scheme.onTertiaryContainer
        else -> scheme.onPrimaryContainer
    }

    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.08f else 1f,
        animationSpec = tween(durationMillis = 450),
        label = "iconScale",
    )

    Box(
        modifier = Modifier.size(200.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (active) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startRadius = size.minDimension * 0.35f
                val endRadius = size.minDimension * 0.5f
                repeat(2) { index ->
                    val progress = (pulse + index * 0.5f) % 1f
                    drawCircle(
                        color = accent.copy(alpha = (1f - progress) * 0.30f),
                        radius = startRadius + (endRadius - startRadius) * progress,
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.size(136.dp),
            shape = CircleShape,
            color = container,
            tonalElevation = 3.dp,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(
                        when {
                            recording -> R.drawable.ic_stop
                            playing && reverse -> R.drawable.ic_reverse
                            else -> R.drawable.ic_mic
                        },
                    ),
                    contentDescription = null,
                    tint = onContainer,
                    modifier = Modifier
                        .size(66.dp)
                        .scale(iconScale),
                )
            }
        }
    }
}

@Composable
private fun DurationChip(
    millis: Long,
    recording: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = scheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(if (recording) scheme.error else scheme.primary, CircleShape),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.duration_label, formatDuration(millis)),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BigRecordButton(
    recording: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (recording) scheme.error else scheme.primary,
            contentColor = if (recording) scheme.onError else scheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (recording) 0.dp else 2.dp),
    ) {
        Icon(
            painter = painterResource(if (recording) R.drawable.ic_stop else R.drawable.ic_mic),
            contentDescription = null,
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = stringResource(if (recording) R.string.stop_recording else R.string.record),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
private fun BigActionButton(
    labelRes: Int,
    iconRes: Int,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurfaceVariant.copy(alpha = 0.45f),
        ),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun OutlinedActionButton(
    labelRes: Int,
    iconRes: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = scheme.tertiary,
            disabledContentColor = scheme.onSurfaceVariant.copy(alpha = 0.45f),
        ),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (enabled) scheme.tertiary else scheme.outlineVariant.copy(alpha = 0.5f),
        ),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
