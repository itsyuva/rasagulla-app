package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

enum class SpritePlaybackMode {
    FOCUSED_9FPS,
    ADJACENT_IDLE_4FPS,
    DISTANT_PAUSED_FRAME0
}

/**
 * Process-wide decoded ImageBitmap cache for all 10 transparent 2x6 anime sprite sheets.
 * Preloaded asynchronously at app boot so switching focus never flickers on Android TV.
 */
object SpriteSheetCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    fun get(@DrawableRes resId: Int): ImageBitmap? = cache[resId]

    suspend fun preloadAll(context: Context, resIds: List<Int>) = withContext(Dispatchers.IO) {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
        }
        resIds.forEach { resId ->
            if (!cache.containsKey(resId)) {
                runCatching {
                    BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
                }.getOrNull()?.let { bmp ->
                    cache[resId] = bmp
                }
            }
        }
    }

    suspend fun getOrLoad(context: Context, @DrawableRes resId: Int): ImageBitmap? {
        cache[resId]?.let { return it }
        return withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            runCatching {
                BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
            }.getOrNull()?.also { bmp ->
                cache[resId] = bmp
            }
        }
    }
}

/**
 * Reusable GPU-composited 2x6 transparent anime sprite loop anchored to a shared bottom baseline.
 * Exclusively used on the Home 2-Row Ensemble Stage and Up Next player cameo (never on cards).
 * Supports smooth 500ms ease-out GPU transforms for crowd-parting & back-row step-forward motion.
 */
@Composable
fun SpriteLoop(
    @DrawableRes spriteResId: Int,
    mode: SpritePlaybackMode,
    primaryGlowColor: Color,
    secondaryGlowColor: Color,
    pulseTrigger: Boolean = false,
    showFloorRimGlow: Boolean = true,
    compactCameo: Boolean = false,
    scaleOverride: Float? = null,
    brightnessOverride: Float? = null,
    alphaOverride: Float = 1f,
    offsetXdp: Dp = 0.dp,
    offsetYdp: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var spriteBitmap by remember(spriteResId) { mutableStateOf(SpriteSheetCache.get(spriteResId)) }

    LaunchedEffect(spriteResId) {
        if (spriteBitmap == null) {
            spriteBitmap = SpriteSheetCache.getOrLoad(context, spriteResId)
        }
    }

    val isFocused = mode == SpritePlaybackMode.FOCUSED_9FPS
    var frameIndex by remember(spriteResId, mode) { mutableIntStateOf(0) }

    LaunchedEffect(mode, spriteResId) {
        frameIndex = 0
        when (mode) {
            SpritePlaybackMode.DISTANT_PAUSED_FRAME0 -> Unit
            SpritePlaybackMode.ADJACENT_IDLE_4FPS -> {
                while (true) {
                    delay(250L) // 4 FPS gentle idle loop
                    frameIndex = (frameIndex + 1) % 6
                }
            }
            SpritePlaybackMode.FOCUSED_9FPS -> {
                while (true) {
                    delay(111L) // 9 FPS lively focused loop
                    frameIndex = (frameIndex + 1) % 6
                }
            }
        }
    }

    val motionSpec = tween<Float>(durationMillis = 500, easing = FastOutSlowInEasing)

    val targetScale = when {
        compactCameo -> 1.0f
        pulseTrigger -> (scaleOverride ?: 1.10f) * 1.08f
        scaleOverride != null -> scaleOverride
        isFocused -> 1.10f
        else -> 0.96f
    }
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = motionSpec,
        label = "sprite_scale"
    )

    val targetBrightness = when {
        compactCameo -> 1.05f
        brightnessOverride != null -> brightnessOverride
        isFocused -> 1.10f
        else -> 0.55f
    }
    val animatedBrightness by animateFloatAsState(
        targetValue = targetBrightness,
        animationSpec = motionSpec,
        label = "sprite_brightness"
    )

    val animatedAlpha by animateFloatAsState(
        targetValue = if (compactCameo) 1f else alphaOverride,
        animationSpec = motionSpec,
        label = "sprite_alpha"
    )

    val targetOffsetXPx = with(density) { offsetXdp.toPx() }
    val targetOffsetYPx = with(density) { offsetYdp.toPx() }
    val animatedOffsetX by animateFloatAsState(
        targetValue = targetOffsetXPx,
        animationSpec = motionSpec,
        label = "sprite_part_x"
    )
    val animatedOffsetY by animateFloatAsState(
        targetValue = targetOffsetYPx,
        animationSpec = motionSpec,
        label = "sprite_step_y"
    )

    val brightnessFilter = remember(animatedBrightness) {
        ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToScale(animatedBrightness, animatedBrightness, animatedBrightness, 1f)
            }
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = animatedScale
            scaleY = animatedScale
            translationX = animatedOffsetX
            translationY = animatedOffsetY
            alpha = animatedAlpha
            // Lock bottom center so characters grow upward cleanly from the floor line
            transformOrigin = TransformOrigin(0.5f, 1.0f)
        }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Color-matched borderless rim-light aura & floor rim glow behind focused character
            if (isFocused && showFloorRimGlow) {
                val center = Offset(w * 0.5f, h * 0.56f)
                val radius = maxOf(w, h) * 0.52f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlowColor.copy(alpha = 0.36f),
                            secondaryGlowColor.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )

                val floorCenter = Offset(w * 0.5f, h * 0.96f)
                val floorRadius = w * 0.64f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlowColor.copy(alpha = 0.54f),
                            secondaryGlowColor.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = floorCenter,
                        radius = floorRadius
                    ),
                    radius = floorRadius,
                    center = floorCenter
                )
            }

            val bmp = spriteBitmap ?: return@Canvas
            val cols = 6
            val rows = 2
            val frameW = bmp.width / cols
            val frameH = bmp.height / rows
            if (frameW <= 0 || frameH <= 0) return@Canvas

            val rowIdx = if (isFocused) 1 else 0
            val colIdx = frameIndex.coerceIn(0, cols - 1)

            // Fit single frame preserving aspect ratio, anchored strictly to bottom baseline
            val frameAspect = frameW.toFloat() / frameH.toFloat()
            val canvasAspect = if (h > 0f) w / h else frameAspect
            val dstW: Int
            val dstH: Int
            if (canvasAspect > frameAspect) {
                dstH = h.roundToInt()
                dstW = (h * frameAspect).roundToInt()
            } else {
                dstW = w.roundToInt()
                dstH = (w / frameAspect).roundToInt()
            }
            val dstLeft = ((w - dstW) * 0.5f).roundToInt()
            val dstTop = (h - dstH).roundToInt()

            drawImage(
                image = bmp,
                srcOffset = IntOffset(colIdx * frameW, rowIdx * frameH),
                srcSize = IntSize(frameW, frameH),
                dstOffset = IntOffset(dstLeft, dstTop),
                dstSize = IntSize(dstW.coerceAtLeast(1), dstH.coerceAtLeast(1)),
                colorFilter = brightnessFilter,
                filterQuality = FilterQuality.High
            )
        }
    }
}
