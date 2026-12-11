package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.LiveEmerald
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val HOLD_QUICKPLAY_DURATION_MS = 1200L

@Stable
class HoldQuickPlayController(private val scope: CoroutineScope) {
    var isVisible by mutableStateOf(false)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var snapped by mutableStateOf(false)
        private set

    private var activeJob: Job? = null
    private var completedCurrentHold = false
    private var holdingActive = false

    fun beginHold(onQuickPlay: () -> Unit) {
        if (holdingActive) return
        activeJob?.cancel()
        holdingActive = true
        completedCurrentHold = false
        snapped = false
        progress = 0f

        activeJob = scope.launch {
            val startMs = System.currentTimeMillis()
            while (holdingActive) {
                val elapsed = System.currentTimeMillis() - startMs
                val ratio = (elapsed.toFloat() / HOLD_QUICKPLAY_DURATION_MS.toFloat()).coerceIn(0f, 1f)
                if (elapsed >= 130L) {
                    isVisible = true
                    progress = ratio
                }
                if (elapsed >= HOLD_QUICKPLAY_DURATION_MS) {
                    completedCurrentHold = true
                    holdingActive = false
                    snapped = true
                    progress = 1f
                    onQuickPlay()
                    delay(280L)
                    isVisible = false
                    snapped = false
                    progress = 0f
                    return@launch
                }
                delay(16L)
            }
        }
    }

    /**
     * Ends an in-progress hold. Returns true if it was a short press (<1200ms)
     * so caller should execute the normal click action.
     */
    fun releaseHold(): Boolean {
        val wasShortPress = holdingActive && !completedCurrentHold
        holdingActive = false
        activeJob?.cancel()
        activeJob = null
        if (!snapped) {
            isVisible = false
            progress = 0f
        }
        return wasShortPress
    }

    fun cancelHold() {
        holdingActive = false
        activeJob?.cancel()
        activeJob = null
        isVisible = false
        snapped = false
        progress = 0f
    }
}

@Composable
fun rememberHoldQuickPlayController(): HoldQuickPlayController {
    val scope = rememberCoroutineScope()
    return remember(scope) { HoldQuickPlayController(scope) }
}

/**
 * Supports BOTH Android TV D-pad OK (DirectionCenter / Enter) hold for 1200ms
 * and touch pointer press-and-hold for 1200ms.
 * - Release < 1200ms -> invokes [onShortClick]
 * - Hold >= 1200ms -> invokes [onQuickPlay]
 */
fun Modifier.holdQuickPlayGesture(
    controller: HoldQuickPlayController,
    onShortClick: () -> Unit,
    onQuickPlay: () -> Unit
): Modifier = composed {
    this
        .onPreviewKeyEvent { keyEvent ->
            val isOk = keyEvent.key == Key.DirectionCenter ||
                keyEvent.key == Key.Enter ||
                keyEvent.key == Key.NumPadEnter
            if (!isOk) return@onPreviewKeyEvent false

            when (keyEvent.type) {
                KeyEventType.KeyDown -> {
                    if (keyEvent.nativeKeyEvent.repeatCount == 0) {
                        controller.beginHold(onQuickPlay)
                    }
                    true
                }
                KeyEventType.KeyUp -> {
                    if (controller.releaseHold()) {
                        onShortClick()
                    }
                    true
                }
                else -> false
            }
        }
        .pointerInput(controller, onShortClick, onQuickPlay) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                controller.beginHold(onQuickPlay)
                val dragThresholdPx = 10f
                var cancelledByDrag = false
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                    if (change == null) {
                        controller.cancelHold()
                        break
                    }
                    if (!change.pressed) {
                        if (!cancelledByDrag && controller.releaseHold()) {
                            onShortClick()
                        }
                        break
                    }
                    if ((change.position - down.position).getDistance() > dragThresholdPx) {
                        cancelledByDrag = true
                        controller.cancelHold()
                        break
                    }
                }
            }
        }
}

/**
 * Centered Juicy Glass circular progress ring around a minimalist cinema clapperboard
 * whose top arm snaps shut right at 1200ms with a subtle scale pulse.
 */
@Composable
fun HoldQuickPlayRingOverlay(
    controller: HoldQuickPlayController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(controller.snapped) {
        if (controller.snapped) {
            performRasagullaHaptic(context, 25L)
        }
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (controller.snapped) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "clapper_snap_scale"
    )

    AnimatedVisibility(
        visible = controller.isVisible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .size(116.dp)
                    .scale(pulseScale)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 5.dp.toPx()
                        val pad = strokeWidth * 1.4f
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)

                        // Track ring
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Progress ring
                        drawArc(
                            color = if (controller.snapped) LiveEmerald else CrimsonAccent,
                            startAngle = -90f,
                            sweepAngle = 360f * controller.progress.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeWidth + 1f, cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Minimalist Cinema Clapperboard SVG-style Canvas whose top arm snaps shut at 1200ms
                        Canvas(modifier = Modifier.size(38.dp)) {
                            val w = size.width
                            val h = size.height
                            val bodyTop = h * 0.42f
                            val bodyH = h * 0.44f
                            val left = w * 0.14f
                            val boxW = w * 0.72f

                            // Clapperboard body
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.14f),
                                topLeft = Offset(left, bodyTop),
                                size = Size(boxW, bodyH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(left, bodyTop),
                                size = Size(boxW, bodyH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                style = Stroke(width = 2.dp.toPx())
                            )

                            // Hinged top arm (open -28 deg -> snaps shut to 0 deg right at 1200ms)
                            val armAngle = if (controller.snapped) {
                                0f
                            } else {
                                -28f * (1f - controller.progress * 0.3f)
                            }
                            rotate(
                                degrees = armAngle,
                                pivot = Offset(left, bodyTop)
                            ) {
                                drawRoundRect(
                                    color = if (controller.snapped) LiveEmerald else Color.White,
                                    topLeft = Offset(left, bodyTop - h * 0.16f),
                                    size = Size(boxW, h * 0.15f),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }

                            // Center play triangle
                            val playPath = Path().apply {
                                val cx = w * 0.46f
                                val cy = bodyTop + bodyH * 0.5f
                                moveTo(cx - 3.dp.toPx(), cy - 4.5.dp.toPx())
                                lineTo(cx - 3.dp.toPx(), cy + 4.5.dp.toPx())
                                lineTo(cx + 5.5.dp.toPx(), cy)
                                close()
                            }
                            drawPath(path = playPath, color = Color.White)
                        }

                        Text(
                            text = if (controller.snapped) "PLAYING" else "HOLD OK",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (controller.snapped) LiveEmerald else Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
