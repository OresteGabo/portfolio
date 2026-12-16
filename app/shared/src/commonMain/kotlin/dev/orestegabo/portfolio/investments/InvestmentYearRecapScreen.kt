package dev.orestegabo.portfolio.investments

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.awaitCancellation

@Composable
internal fun InvestmentYearRecapScreen(
    recap: InvestmentYearRecap,
    onClose: () -> Unit,
    yearToDate: Boolean = false,
    embedded: Boolean = false,
    autoPlay: Boolean = false,
) {
    val film = remember(recap) { InvestmentRecapFilm(recap) }
    val hidden = LocalNumbersHidden.current
    val reducedMotion = LocalReducedMotion.current
    var positionMillis by rememberSaveable(recap.year) { mutableFloatStateOf(0f) }
    var playing by remember(recap.year) { mutableStateOf(autoPlay) }
    var started by rememberSaveable(recap.year) { mutableStateOf(autoPlay) }
    var muted by rememberSaveable(recap.year) { mutableStateOf(false) }
    var dragPosition by remember { mutableStateOf<Float?>(null) }
    var seekRevision by remember { mutableIntStateOf(0) }
    val running = playing && dragPosition == null
    val visualPosition = dragPosition ?: positionMillis
    val ended = positionMillis >= film.durationMillis
    val cue = film.cueAt(visualPosition)
    val cueProgress = cue.progressAt(visualPosition)
    val steadyFrame = reducedMotion || visualPosition == 0f || visualPosition >= film.durationMillis
    val pane = localized(if (yearToDate) "Your year so far" else "Your year in Inzira")
    val sliderLabel = localized("Recap playback position")

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { playing = false }
    LaunchedEffect(film, running, seekRevision) {
        if (running) {
            val startingPosition = positionMillis
            val frameOrigin = withFrameNanos { it }
            while (positionMillis < film.durationMillis) {
                val elapsed = withFrameNanos { (it - frameOrigin) / 1_000_000f }
                positionMillis = (startingPosition + elapsed).coerceAtMost(film.durationMillis.toFloat())
            }
            playing = false
        }
    }

    RecapSoundtrackEffect(film, started && !muted, hidden, running, seekRevision) { positionMillis.toInt() }

    fun togglePlayback() {
        if (ended) {
            positionMillis = 0f
            seekRevision++
        }
        started = true
        playing = !running
    }

    Surface(Modifier.fillMaxSize().semantics { paneTitle = pane }, color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            RecapFilmAtmosphere(visualPosition / 1_000f, reducedMotion)
            Column(
                Modifier.widthIn(max = 680.dp)
                    .fillMaxSize()
                    .then(if (embedded) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing))
                    .padding(horizontal = 20.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onClose) { AppIcon(Icons.Outlined.Close, "Close recap") }
                }
                val scroll = key(cue.startMillis, hidden) { rememberScrollState() }
                Box(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
                    contentAlignment = Alignment.Center,
                ) {
                    RecapFilmFrame(recap, film, cue.shot, cueProgress, steadyFrame, hidden, yearToDate)
                }
                Slider(
                    value = (visualPosition / film.durationMillis).coerceIn(0f, 1f),
                    onValueChange = { dragPosition = film.positionAt(it).toFloat() },
                    onValueChangeFinished = {
                        dragPosition?.let { positionMillis = it }
                        dragPosition = null
                        seekRevision++
                        if (positionMillis >= film.durationMillis) playing = false
                    },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = sliderLabel },
                )
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppText(
                        recapPlaybackTime(visualPosition.toInt()) + " / " + recapPlaybackTime(film.durationMillis),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    FilledTonalIconButton(onClick = ::togglePlayback) {
                        when {
                            ended -> AppIcon(Icons.Outlined.Refresh, "Replay recap")
                            running -> AppIcon(Icons.Outlined.Pause, "Pause recap")
                            else -> AppIcon(Icons.Outlined.PlayArrow, "Play recap")
                        }
                    }
                    RecapAudioButton(muted) { muted = !muted }
                }
            }
        }
    }
}

@Composable
private fun RecapAudioButton(muted: Boolean, toggle: () -> Unit) {
    val action = localized(if (muted) "Unmute recap" else "Mute recap")
    val ink = MaterialTheme.colorScheme.onSurface
    IconButton(onClick = toggle, modifier = Modifier.semantics { contentDescription = action }) {
        Canvas(Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val speaker =
                Path().apply {
                    moveTo(w * 0.10f, h * 0.40f)
                    lineTo(w * 0.28f, h * 0.40f)
                    lineTo(w * 0.49f, h * 0.23f)
                    lineTo(w * 0.49f, h * 0.77f)
                    lineTo(w * 0.28f, h * 0.60f)
                    lineTo(w * 0.10f, h * 0.60f)
                    close()
                }
            drawPath(speaker, ink)
            val stroke = 1.65.dp.toPx()
            if (muted) {
                drawLine(ink, Offset(w * 0.62f, h * 0.38f), Offset(w * 0.87f, h * 0.63f), stroke, StrokeCap.Round)
                drawLine(ink, Offset(w * 0.87f, h * 0.38f), Offset(w * 0.62f, h * 0.63f), stroke, StrokeCap.Round)
            } else {
                for (radius in listOf(0.19f, 0.34f)) {
                    drawArc(
                        ink,
                        startAngle = -53f,
                        sweepAngle = 106f,
                        useCenter = false,
                        topLeft = Offset(w * (0.55f - radius), h * (0.5f - radius)),
                        size = Size(w * 2 * radius, h * 2 * radius),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecapSoundtrackEffect(
    film: InvestmentRecapFilm,
    enabled: Boolean,
    hidden: Boolean,
    running: Boolean,
    seekRevision: Int,
    currentPosition: () -> Int,
) {
    var audio by remember { mutableStateOf<RecapSoundtrackPlayer?>(null) }
    val position by rememberUpdatedState(currentPosition)
    LaunchedEffect(film, enabled, hidden) {
        if (enabled) {
            val cues = if (hidden) emptyList() else film.confirmedAchievementCuesMillis
            val created = createRecapSoundtrack(film.durationMillis, cues) ?: return@LaunchedEffect
            try {
                audio = created
                awaitCancellation()
            } finally {
                audio = null
                created.release()
            }
        }
    }
    LaunchedEffect(audio, running, seekRevision) {
        audio?.let { if (running) it.playFrom(position()) else it.pause() }
    }
}

private fun recapPlaybackTime(milliseconds: Int): String {
    val seconds = milliseconds / 1_000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
