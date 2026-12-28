package com.irl.app.platform

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.TextUtils
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.irl.app.R
import kotlin.math.abs

/**
 * Snapshot rendered by [DynamicIslandOverlay]. Combines an optional Phone Gate session and an
 * optional Reels counter into one unified, movable, liquid-glass Dynamic Island capsule.
 */
internal data class IslandSnapshot(
    val gate: PhoneGateSession? = null,
    val gateRemainingMillis: Long = 0L,
    val reelsApp: ReelsApp? = null,
    val reelsState: ReelsDailyState? = null,
    val reelsLimit: Int? = null,
    val todayReelsCount: Int = 0,
    val todayReelsDegraded: Boolean = false,
    val activeGoal: String = "",
    val blurEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
) {
    val hasContent: Boolean get() = gate != null || (reelsApp != null && reelsState != null)
    val requiresAttention: Boolean
        get() = gate?.phase == PhoneGatePhase.ASKING || gate?.phase == PhoneGatePhase.DONE
}

/**
 * Liquid-glass capsule background inspired by PrismalAGSL / AndroidLiquidGlass optical layers:
 * translucent dark frost, subtle ambient accent meniscus, top-left specular crescent, and a
 * multi-stop chromatic Fresnel rim. Works on all Android versions (API 29+) and pairs with real
 * WindowManager cross-window blur on API 31+ when supported by the OS.
 */
internal class LiquidGlassDrawable(
    private val cornerRadiusPx: Float,
    private val blurEnabled: Boolean,
    accentColor: Int = 0xFFD2DCE6.toInt(),
    private val isCard: Boolean = false,
    private val strokeWidthPx: Float = 2.2f,
) : Drawable() {
    private val rect = RectF()
    private val sheenClip = Path()
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private var lastW = -1f
    private var lastH = -1f

    var accentColor: Int = accentColor
        set(value) {
            if (field == value) return
            field = value
            lastW = -1f
            invalidateSelf()
        }

    var breathPhase: Float = 0f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidateSelf()
            }
        }

    var rimProgress: Float? = null
        set(value) {
            val clamped = value?.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidateSelf()
            }
        }

    private fun ensureShaders(w: Float, h: Float) {
        if (w == lastW && h == lastH) return
        lastW = w
        lastH = h
        val topAlpha = when {
            isCard && blurEnabled -> 0x6A
            isCard -> 0x98
            blurEnabled -> 0x5E
            else -> 0x84
        }
        val midAlpha = when {
            isCard && blurEnabled -> 0x50
            isCard -> 0x82
            blurEnabled -> 0x46
            else -> 0x6E
        }
        val botAlpha = when {
            isCard && blurEnabled -> 0x42
            isCard -> 0x76
            blurEnabled -> 0x3C
            else -> 0x64
        }
        bodyPaint.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(
                (topAlpha shl 24) or 0x1A222E,
                (midAlpha shl 24) or 0x10151E,
                (botAlpha shl 24) or 0x0B0F16,
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        val glowAlpha = if (isCard) 0x32 else 0x2A
        glowPaint.shader = RadialGradient(
            w * 0.16f,
            h * 0.12f,
            maxOf(w, h) * 0.78f,
            intArrayOf((glowAlpha shl 24) or (accentColor and 0x00FFFFFF), 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        sheenPaint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.48f,
            intArrayOf(0x36FFFFFF, 0x0CFFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        val rimAccent = (0x54 shl 24) or (accentColor and 0x00FFFFFF)
        rimPaint.shader = LinearGradient(
            0f, 0f, w, h,
            intArrayOf(0x96FFFFFF.toInt(), 0x44A8D8FF, rimAccent, 0x30D4C4FA, 0x48FFFFFF),
            floatArrayOf(0f, 0.25f, 0.52f, 0.76f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        if (w <= 0f || h <= 0f) return
        ensureShaders(w, h)
        val r = minOf(cornerRadiusPx, minOf(w, h) * 0.5f)
        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        canvas.drawRoundRect(rect, r, r, bodyPaint)
        glowPaint.alpha = (205 + (50 * breathPhase).toInt()).coerceIn(0, 255)
        canvas.drawRoundRect(rect, r, r, glowPaint)
        sheenClip.rewind()
        sheenClip.addRoundRect(rect, r, r, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(sheenClip)
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + h * 0.48f, sheenPaint)
        val frac = rimProgress
        if (frac != null && !isCard) {
            val barH = maxOf(2f, strokeWidthPx * 1.15f)
            val padX = r * 0.55f
            val availW = (w - padX * 2f).coerceAtLeast(1f)
            progressPaint.color = (0x55 shl 24) or (accentColor and 0x00FFFFFF)
            canvas.drawRoundRect(rect.left + padX, rect.bottom - barH - 1.5f, rect.right - padX, rect.bottom - 1.5f, barH, barH, progressPaint)
            progressPaint.color = (0xD8 shl 24) or (accentColor and 0x00FFFFFF)
            canvas.drawRoundRect(rect.left + padX, rect.bottom - barH - 1.5f, rect.left + padX + availW * frac, rect.bottom - 1.5f, barH, barH, progressPaint)
        }
        canvas.restore()
        val inset = strokeWidthPx * 0.5f
        rect.inset(inset, inset)
        rimPaint.alpha = (180 + (75 * breathPhase).toInt()).coerceIn(0, 255)
        canvas.drawRoundRect(rect, (r - inset).coerceAtLeast(1f), (r - inset).coerceAtLeast(1f), rimPaint)
    }

    override fun setAlpha(alpha: Int) {
        bodyPaint.alpha = alpha
        glowPaint.alpha = alpha
        sheenPaint.alpha = alpha
        rimPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bodyPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Drawable")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Tiny glowing circular progress ring wrapped around a pulsing center dot. */
private class ProgressDotView(context: Context, private val sizePx: Int) : View(context) {
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0x33FFFFFF
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()
    var accent: Int = 0xFFD2DCE6.toInt()
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }
    var progress: Float = 1f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            if (field != clamped) {
                field = clamped
                invalidate()
            }
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sizePx, sizePx)
    }

    override fun onDraw(canvas: Canvas) {
        val stroke = sizePx * 0.14f
        trackPaint.strokeWidth = stroke
        arcPaint.strokeWidth = stroke
        arcPaint.color = accent
        dotPaint.color = accent
        val inset = stroke * 0.7f
        oval.set(inset, inset, width - inset, height - inset)
        canvas.drawOval(oval, trackPaint)
        if (progress > 0.01f) {
            canvas.drawArc(oval, -90f, 360f * progress, false, arcPaint)
        }
        canvas.drawCircle(width * 0.5f, height * 0.5f, sizePx * 0.18f, dotPaint)
    }
}

/**
 * Compact Rio mascot rendered inside the floating Dynamic Island pill. As today's reels count
 * climbs, Rio progressively shows fatigue: bright mint smile (0-4) -> amber half-lidded (5-14)
 * -> orange under-eye rings and frown (15-29) -> coral X eyes, static lines, and wilted antenna (30+).
 */
internal class IslandMascotView(context: Context, private val sizePx: Int) : View(context) {
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val visorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF10191D.toInt() }
    private val featurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val bagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val scratchPath = Path()
    private val bodyRect = RectF()
    private val visorRect = RectF()
    private var blinking = false
    private var glitchTick = false

    private val blinkStart: Runnable = Runnable {
        if (!reducedMotion && isAttachedToWindow) {
            blinking = true
            glitchTick = !glitchTick
            invalidate()
            postDelayed(blinkEnd, 140L)
        }
    }

    private val blinkEnd: Runnable = Runnable {
        blinking = false
        invalidate()
        if (!reducedMotion && isAttachedToWindow) {
            val nextDelay = if (degraded || reelsCount >= 30) 1_100L else 3_400L
            postDelayed(blinkStart, nextDelay)
        }
    }

    var reelsCount: Int = 0
        set(value) {
            val safe = value.coerceAtLeast(0)
            if (field != safe) {
                field = safe
                invalidate()
            }
        }

    var degraded: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var reducedMotion: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (value) {
                    removeCallbacks(blinkStart)
                    removeCallbacks(blinkEnd)
                    blinking = false
                } else if (isAttachedToWindow) {
                    scheduleBlink()
                }
                invalidate()
            }
        }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!reducedMotion) scheduleBlink()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(blinkStart)
        removeCallbacks(blinkEnd)
        blinking = false
        super.onDetachedFromWindow()
    }

    private fun scheduleBlink() {
        removeCallbacks(blinkStart)
        removeCallbacks(blinkEnd)
        val delay = if (degraded || reelsCount >= 30) 1_100L else 3_200L
        postDelayed(blinkStart, delay)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sizePx, sizePx)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val tier = when {
            degraded || reelsCount >= 30 -> 3
            reelsCount >= 15 -> 2
            reelsCount >= 5 -> 1
            else -> 0
        }
        val glow = ReelsMood.fromCount(reelsCount, degraded).accentHex.toInt()
        val shell = when (tier) {
            0 -> 0xFFF2ECEB.toInt()
            1 -> 0xFFDDD5D4.toInt()
            2 -> 0xFFB8B0AF.toInt()
            else -> 0xFF8C8486.toInt()
        }

        val jitterX = if (tier >= 3 && glitchTick && !reducedMotion) w * 0.03f else 0f
        val stemBaseX = w * 0.5f
        val stemBaseY = h * 0.24f
        val tipX = w * (0.5f + tier * 0.06f) + jitterX
        val tipY = h * (0.07f + tier * 0.025f)
        featurePaint.style = Paint.Style.STROKE
        featurePaint.strokeWidth = (w * 0.075f).coerceAtLeast(1.2f)
        featurePaint.color = shell
        canvas.drawLine(stemBaseX, stemBaseY, tipX, tipY, featurePaint)
        featurePaint.style = Paint.Style.FILL
        featurePaint.color = if (tier >= 3 && glitchTick) 0x55F87171 else glow
        canvas.drawCircle(tipX, tipY, w * 0.075f, featurePaint)

        bodyRect.set(w * 0.08f, h * 0.22f, w * 0.92f, h * 0.93f)
        framePaint.style = Paint.Style.FILL
        framePaint.color = shell
        canvas.drawRoundRect(bodyRect, w * 0.26f, w * 0.26f, framePaint)

        visorRect.set(w * 0.17f, h * 0.31f, w * 0.83f, h * 0.83f)
        canvas.drawRoundRect(visorRect, w * 0.19f, w * 0.19f, visorPaint)

        val lx = w * 0.36f
        val rx = w * 0.64f
        val ey = h * 0.52f
        val eyeR = w * 0.065f
        val stroke = (w * 0.065f).coerceAtLeast(1.2f)

        if (blinking && tier < 3) {
            featurePaint.style = Paint.Style.STROKE
            featurePaint.strokeWidth = stroke
            featurePaint.color = glow
            canvas.drawLine(lx - eyeR, ey, lx + eyeR, ey, featurePaint)
            canvas.drawLine(rx - eyeR, ey, rx + eyeR, ey, featurePaint)
            if (tier == 0) {
                scratchPath.rewind()
                scratchPath.moveTo(w * 0.38f, h * 0.68f)
                scratchPath.quadTo(w * 0.50f, h * 0.76f, w * 0.62f, h * 0.68f)
                canvas.drawPath(scratchPath, featurePaint)
            } else {
                canvas.drawLine(w * 0.39f, h * 0.70f, w * 0.61f, h * 0.70f, featurePaint)
            }
            return
        }

        when (tier) {
            0 -> {
                featurePaint.style = Paint.Style.FILL
                featurePaint.color = glow
                canvas.drawCircle(lx, ey, eyeR, featurePaint)
                canvas.drawCircle(rx, ey, eyeR, featurePaint)
                featurePaint.style = Paint.Style.STROKE
                featurePaint.strokeWidth = stroke
                scratchPath.rewind()
                scratchPath.moveTo(w * 0.38f, h * 0.68f)
                scratchPath.quadTo(w * 0.50f, h * 0.76f, w * 0.62f, h * 0.68f)
                canvas.drawPath(scratchPath, featurePaint)
            }
            1 -> {
                featurePaint.style = Paint.Style.FILL
                featurePaint.color = glow
                canvas.drawRoundRect(RectF(lx - eyeR, ey - eyeR * 0.35f, lx + eyeR, ey + eyeR * 0.85f), eyeR, eyeR, featurePaint)
                canvas.drawRoundRect(RectF(rx - eyeR, ey - eyeR * 0.35f, rx + eyeR, ey + eyeR * 0.85f), eyeR, eyeR, featurePaint)
                featurePaint.style = Paint.Style.STROKE
                featurePaint.strokeWidth = stroke
                canvas.drawLine(w * 0.39f, h * 0.70f, w * 0.61f, h * 0.70f, featurePaint)
            }
            2 -> {
                bagPaint.strokeWidth = stroke * 0.75f
                bagPaint.color = 0x9994A3B8.toInt()
                canvas.drawArc(RectF(lx - eyeR * 1.15f, ey, lx + eyeR * 1.15f, ey + eyeR * 1.6f), 15f, 150f, false, bagPaint)
                canvas.drawArc(RectF(rx - eyeR * 1.15f, ey, rx + eyeR * 1.15f, ey + eyeR * 1.6f), 15f, 150f, false, bagPaint)
                featurePaint.style = Paint.Style.STROKE
                featurePaint.strokeWidth = stroke
                featurePaint.color = glow
                canvas.drawLine(lx - eyeR, ey, lx + eyeR, ey + eyeR * 0.25f, featurePaint)
                canvas.drawLine(rx - eyeR, ey + eyeR * 0.25f, rx + eyeR, ey, featurePaint)
                scratchPath.rewind()
                scratchPath.moveTo(w * 0.38f, h * 0.72f)
                scratchPath.quadTo(w * 0.50f, h * 0.64f, w * 0.62f, h * 0.72f)
                canvas.drawPath(scratchPath, featurePaint)
            }
            else -> {
                bagPaint.strokeWidth = stroke * 0.75f
                bagPaint.color = 0x66F87171
                canvas.drawLine(w * 0.22f, h * 0.39f, w * 0.78f, h * 0.43f, bagPaint)
                canvas.drawLine(w * 0.24f, h * 0.77f, w * 0.76f, h * 0.74f, bagPaint)
                featurePaint.style = Paint.Style.STROKE
                featurePaint.strokeWidth = stroke
                featurePaint.color = glow
                val xSize = eyeR * 0.95f
                canvas.drawLine(lx - xSize, ey - xSize, lx + xSize, ey + xSize, featurePaint)
                canvas.drawLine(lx - xSize, ey + xSize, lx + xSize, ey - xSize, featurePaint)
                canvas.drawLine(rx - xSize, ey - xSize, rx + xSize, ey + xSize, featurePaint)
                canvas.drawLine(rx - xSize, ey + xSize, rx + xSize, ey - xSize, featurePaint)
                scratchPath.rewind()
                scratchPath.moveTo(w * 0.35f, h * 0.71f)
                scratchPath.lineTo(w * 0.43f, h * 0.67f)
                scratchPath.lineTo(w * 0.51f, h * 0.72f)
                scratchPath.lineTo(w * 0.58f, h * 0.67f)
                scratchPath.lineTo(w * 0.65f, h * 0.71f)
                canvas.drawPath(scratchPath, featurePaint)
            }
        }
    }
}

/**
 * Root LinearLayout that intercepts drag movements beyond touchSlop so child buttons remain 100%
 * clickable while dragging anywhere on the island moves the window smoothly.
 */
private class DraggableIslandContainer(
    context: Context,
    private val touchSlop: Int,
    private val onTapBackground: () -> Unit,
    private val onDragStart: (MotionEvent) -> Unit,
    private val onDragMove: (MotionEvent) -> Unit,
    private val onDragEnd: () -> Unit,
) : LinearLayout(context) {
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.rawX
                downY = ev.rawY
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && (abs(ev.rawX - downX) > touchSlop || abs(ev.rawY - downY) > touchSlop)) {
                    dragging = true
                    onDragStart(ev)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && (abs(event.rawX - downX) > touchSlop || abs(event.rawY - downY) > touchSlop)) {
                    dragging = true
                    onDragStart(event)
                }
                if (dragging) onDragMove(event)
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    dragging = false
                    onDragEnd()
                } else {
                    onTapBackground()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    dragging = false
                    onDragEnd()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

internal interface IslandActions {
    fun onGateAnswer(done: Boolean)
    fun onGateClosePhone()
    fun onGateDismiss()
    fun onOpenReelsSettings()
    fun onPauseMedia()
}

/**
 * Manages the single unified Apple Dynamic Island-style movable liquid-glass pill overlay.
 * Persists horizontal snap zone (LEFT / CENTER / RIGHT) and vertical fraction in SharedPreferences.
 */
internal class DynamicIslandOverlay(
    private val context: Context,
    private val windowManager: WindowManager,
    private val overlayTypeProvider: () -> Int,
    private val actions: IslandActions,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private var root: DraggableIslandContainer? = null
    private var params: WindowManager.LayoutParams? = null
    private var compactGateText: TextView? = null
    private var gateDot: ProgressDotView? = null
    private var compactReelsText: TextView? = null
    private var compactReelsDot: ProgressDotView? = null
    private var compactMascot: IslandMascotView? = null
    private var expandedMascot: IslandMascotView? = null
    private var expandedCountdown: TextView? = null
    private var expandedGateFill: View? = null
    private var expandedSummary: TextView? = null
    private var expandedLock: TextView? = null
    private val displayTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.irl_space_grotesk) ?: Typeface.DEFAULT
    }

    private var expanded = false
    private var structureKey = ""
    private var snapAnimator: ValueAnimator? = null
    private var breathAnimator: ValueAnimator? = null
    private var pillDrawable: LiquidGlassDrawable? = null
    private var collapseRunnable: Runnable? = null

    private var dragStartRawX = 0f
    private var dragStartRawY = 0f
    private var dragStartWinX = 0
    private var dragStartWinY = 0

    private var snapSlot: Int = prefs.getInt(KEY_SNAP_SLOT, SNAP_CENTER)
    private var savedYFraction: Float = prefs.getFloat(KEY_Y_FRACTION, -1f)
    private var isDragging = false
    private var lastSnapshot: IslandSnapshot = IslandSnapshot()

    fun update(snapshot: IslandSnapshot) {
        val previous = lastSnapshot
        lastSnapshot = snapshot
        if (!snapshot.hasContent) {
            detach()
            return
        }
        val forceExpanded = snapshot.requiresAttention
        val showExpanded = forceExpanded || expanded
        val nextKey = buildString {
            append(showExpanded)
            append('|')
            append(snapshot.blurEnabled)
            append('|')
            snapshot.gate?.let { append("G:${it.id}:${it.phase}:${it.endsAt}:${it.extraMinutes}") }
            append('|')
            snapshot.reelsApp?.let {
                append("R:${it.packageName}:${snapshot.reelsLimit}")
            }
            append("|${snapshot.activeGoal}|${snapshot.reducedMotion}")
            append("|${context.resources.configuration.screenWidthDp}:${context.resources.configuration.fontScale}")
        }

        val currentRoot = root
        if (nextKey == structureKey && currentRoot?.isAttachedToWindow == true) {
            updateLiveValues(snapshot, previous.reelsState)
            return
        }
        if (currentRoot == null || !currentRoot.isAttachedToWindow) {
            buildAndAttach(snapshot, showExpanded)
        } else {
            morphInPlace(currentRoot, snapshot, showExpanded)
        }
        // buildAndAttach detaches the previous window and clears the old key.
        structureKey = nextKey
        if (showExpanded && !forceExpanded) scheduleAutoCollapse() else cancelAutoCollapse()
    }

    fun detach() {
        cancelAutoCollapse()
        snapAnimator?.cancel()
        snapAnimator = null
        breathAnimator?.cancel()
        breathAnimator = null
        pillDrawable = null
        val view = root
        root = null
        params = null
        clearContentReferences()
        structureKey = ""
        expanded = false
        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
    }

    private fun clearContentReferences() {
        compactReelsText?.animate()?.cancel()
        compactGateText = null
        gateDot = null
        compactReelsText = null
        compactReelsDot = null
        compactMascot = null
        expandedMascot = null
        expandedCountdown = null
        expandedGateFill = null
        expandedSummary = null
        expandedLock = null
    }

    private fun buildAndAttach(snapshot: IslandSnapshot, showExpanded: Boolean) {
        detach()
        lastSnapshot = snapshot
        expanded = showExpanded
        val container = DraggableIslandContainer(
            context = context,
            touchSlop = touchSlop,
            onTapBackground = {
                if (!lastSnapshot.requiresAttention) {
                    expanded = !expanded
                    performTick()
                    update(lastSnapshot)
                }
            },
            onDragStart = { ev ->
                isDragging = true
                cancelAutoCollapse()
                snapAnimator?.cancel()
                val lp = params ?: return@DraggableIslandContainer
                dragStartRawX = ev.rawX
                dragStartRawY = ev.rawY
                dragStartWinX = lp.x
                dragStartWinY = lp.y
                performTick()
                if (!lastSnapshot.reducedMotion) {
                    root?.animate()?.scaleX(1.045f)?.scaleY(1.045f)?.setDuration(110)?.start()
                }
            },
            onDragMove = { ev ->
                val lp = params ?: return@DraggableIslandContainer
                val view = root ?: return@DraggableIslandContainer
                val (screenW, screenH) = screenSize()
                val maxX = (screenW - view.width).coerceAtLeast(0)
                val minY = statusBarHeight() + dp(4)
                val maxY = (screenH - view.height - dp(24)).coerceAtLeast(minY)
                lp.x = (dragStartWinX + (ev.rawX - dragStartRawX).toInt()).coerceIn(0, maxX)
                lp.y = (dragStartWinY + (ev.rawY - dragStartRawY).toInt()).coerceIn(minY, maxY)
                safeUpdateLayout(view, lp)
            },
            onDragEnd = {
                isDragging = false
                if (!lastSnapshot.reducedMotion) {
                    root?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(150)?.start()
                }
                snapToEdgeAndSave()
                if (expanded && !lastSnapshot.requiresAttention) scheduleAutoCollapse()
            },
        ).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            if (Build.VERSION.SDK_INT >= 21) elevation = dp(10).toFloat()
        }

        populateContent(container, snapshot, showExpanded)
        container.addOnLayoutChangeListener { view, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (isDragging || snapAnimator?.isRunning == true) return@addOnLayoutChangeListener
            val newW = right - left
            val oldW = oldRight - oldLeft
            if (newW > 0 && newW != oldW) {
                val currentLp = params ?: return@addOnLayoutChangeListener
                val (screenW, screenH) = screenSize()
                val desiredX = targetXForSlot(snapSlot, newW, screenW)
                val minY = statusBarHeight() + dp(4)
                val maxY = (screenH - view.height - dp(24)).coerceAtLeast(minY)
                val desiredY = currentLp.y.coerceIn(minY, maxY)
                if (desiredX != currentLp.x || desiredY != currentLp.y) {
                    currentLp.x = desiredX
                    currentLp.y = desiredY
                    safeUpdateLayout(view, currentLp)
                }
            }
        }
        val lp = createLayoutParams(snapshot)
        root = container
        params = lp

        if (!snapshot.reducedMotion) {
            container.alpha = 0f
            container.scaleX = 0.86f
            container.scaleY = 0.86f
        }
        runCatching { windowManager.addView(container, lp) }
        container.post {
            val view = root ?: return@post
            val currentLp = params ?: return@post
            val (screenW, screenH) = screenSize()
            currentLp.x = targetXForSlot(snapSlot, view.width, screenW)
            currentLp.y = initialY(view.height, screenH)
            safeUpdateLayout(view, currentLp)
            if (!snapshot.reducedMotion) {
                view.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(240)
                    .setInterpolator(OvershootInterpolator(1.05f))
                    .start()
            }
        }
    }

    private fun morphInPlace(container: DraggableIslandContainer, snapshot: IslandSnapshot, showExpanded: Boolean) {
        if (!snapshot.reducedMotion) {
            val transition = AutoTransition().apply {
                duration = 230L
                interpolator = PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f)
            }
            runCatching { TransitionManager.beginDelayedTransition(container, transition) }
        }
        populateContent(container, snapshot, showExpanded)
        val lp = params ?: return
        if (Build.VERSION.SDK_INT >= 31) {
            lp.blurBehindRadius = if (snapshot.blurEnabled) dp(24) else 0
        }
        container.post {
            val view = root ?: return@post
            val currentLp = params ?: return@post
            val (screenW, screenH) = screenSize()
            val minY = statusBarHeight() + dp(4)
            val maxY = (screenH - view.height - dp(24)).coerceAtLeast(minY)
            currentLp.x = targetXForSlot(snapSlot, view.width, screenW)
            currentLp.y = currentLp.y.coerceIn(minY, maxY)
            safeUpdateLayout(view, currentLp)
        }
    }

    private fun populateContent(container: LinearLayout, snapshot: IslandSnapshot, showExpanded: Boolean) {
        container.removeAllViews()
        clearContentReferences()

        val accent = primaryAccent(snapshot)
        val cornerRadius = if (showExpanded) dp(26).toFloat() else dp(24).toFloat()
        val drawable = LiquidGlassDrawable(
            cornerRadiusPx = cornerRadius,
            blurEnabled = snapshot.blurEnabled,
            accentColor = accent,
            isCard = showExpanded,
            strokeWidthPx = dpF(1.2f),
        )
        pillDrawable = drawable
        container.background = drawable
        syncBreathAnimator(snapshot.reducedMotion)
        if (showExpanded) {
            container.setPadding(dp(16), dp(13), dp(16), dp(13))
            buildExpanded(container, snapshot)
        } else {
            container.setPadding(dp(12), dp(8), dp(13), dp(9))
            buildCompact(container, snapshot)
        }
        updateLiveValues(snapshot)
    }

    private fun syncBreathAnimator(reducedMotion: Boolean) {
        if (reducedMotion) {
            breathAnimator?.cancel()
            breathAnimator = null
            pillDrawable?.breathPhase = 0.35f
            return
        }
        if (breathAnimator?.isRunning == true) return
        breathAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2_400L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener { anim ->
                pillDrawable?.breathPhase = anim.animatedValue as Float
            }
            start()
        }
    }

    private fun buildCompact(container: LinearLayout, snapshot: IslandSnapshot) {
        val config = context.resources.configuration
        val stack = snapshot.gate != null && snapshot.reelsApp != null &&
            (config.screenWidthDp < 360 || config.fontScale > 1.2f)
        val row = LinearLayout(context).apply {
            orientation = if (stack) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            clipChildren = false
        }
        val timerRow = if (stack) LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            row.addView(this)
        } else row
        val mascot = IslandMascotView(context, dp(22)).apply {
            reelsCount = snapshot.reelsState?.count ?: snapshot.todayReelsCount
            degraded = snapshot.todayReelsDegraded
            reducedMotion = snapshot.reducedMotion
        }
        compactMascot = mascot
        timerRow.addView(
            mascot,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { marginEnd = dp(8) },
        )
        val gate = snapshot.gate
        val reelsApp = snapshot.reelsApp
        val reelsState = snapshot.reelsState

        if (gate != null) {
            val dot = ProgressDotView(context, dp(16)).apply {
                accent = gate.topic.accentArgb.toInt()
                progress = gateFraction(gate, snapshot.gateRemainingMillis)
            }
            gateDot = dot
            timerRow.addView(dot)
            val text = makeText("", 12.5f, COLOR_PRIMARY, bold = true).apply {
                letterSpacing = 0.02f
            }
            compactGateText = text
            timerRow.addView(text, marginStart(6))
        }

        if (!stack && gate != null && reelsApp != null && reelsState != null) {
            val divider = View(context).apply {
                setBackgroundColor(0x36FFFFFF)
            }
            row.addView(
                divider,
                LinearLayout.LayoutParams(dp(1), dp(14)).apply {
                    marginStart = dp(10)
                    marginEnd = dp(10)
                },
            )
        }

        if (reelsApp != null && reelsState != null) {
            val counter = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                clipChildren = false
            }
            val dot = ProgressDotView(context, dp(16))
            compactReelsDot = dot
            counter.addView(dot)
            counter.addView(makeText(reelsApp.shortLabel, 12.5f, COLOR_SECONDARY, bold = true), marginStart(6))
            val number = makeText("", 16f, COLOR_PRIMARY, bold = true).apply {
                fontFeatureSettings = "tnum"
                minWidth = kotlin.math.ceil(paint.measureText("88")).toInt()
                gravity = Gravity.END
            }
            compactReelsText = number
            counter.addView(number, marginStart(4))
            snapshot.reelsLimit?.let {
                counter.addView(makeText("/$it", 12.5f, COLOR_SECONDARY, bold = true), marginStart(1))
            }
            row.addView(counter, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { if (stack) topMargin = dp(4) })
        }
        container.addView(row)
    }

    private fun buildExpanded(container: LinearLayout, snapshot: IslandSnapshot) {
        val gate = snapshot.gate
        val reelsApp = snapshot.reelsApp
        val reelsState = snapshot.reelsState
        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            minimumWidth = dp(256)
        }

        if (snapshot.activeGoal.isNotBlank()) {
            col.addView(
                makeText("Goal · ${snapshot.activeGoal}", 11f, COLOR_ACCENT_SOFT, bold = true, maxWidthDp = 250),
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(8) },
            )
        }

        if (gate != null) {
            val accent = gate.topic.accentArgb.toInt()
            val headerRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            headerRow.addView(
                ProgressDotView(context, dp(18)).apply {
                    gateDot = this
                    this.accent = accent
                    progress = gateFraction(gate, snapshot.gateRemainingMillis)
                },
            )
            headerRow.addView(
                badgeView(gate.topic.code, accent),
                marginStart(7),
            )
            val titleText = when (gate.phase) {
                PhoneGatePhase.ACTIVE -> gate.topic.label
                PhoneGatePhase.ASKING -> checkInQuestion(gate)
                PhoneGatePhase.DONE -> "Task done"
            }
            headerRow.addView(
                makeText(titleText, 13.5f, COLOR_PRIMARY, bold = true, maxWidthDp = 175),
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(8)
                },
            )
            if (gate.phase == PhoneGatePhase.ACTIVE) {
                val timer = makeText("", 13f, accent, bold = true)
                expandedCountdown = timer
                headerRow.addView(timer, marginStart(8))
            }
            col.addView(headerRow)

            when (gate.phase) {
                PhoneGatePhase.ACTIVE -> {
                    if (gate.reason != gate.topic.label) {
                        col.addView(
                            makeText(gate.reason, 11.5f, COLOR_SECONDARY, maxWidthDp = 250),
                            marginTop(5),
                        )
                    }
                    col.addView(
                        progressBar(accent),
                        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(4)).apply {
                            topMargin = dp(8)
                        },
                    )
                    val actionsRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    }
                    actionsRow.addView(
                        actionButton("Pause media", filled = false) {
                            performTick()
                            actions.onPauseMedia()
                        },
                    )
                    actionsRow.addView(
                        actionButton("End", filled = false) {
                            expanded = false
                            actions.onGateDismiss()
                        },
                        marginStart(6),
                    )
                    if (!snapshot.requiresAttention) {
                        actionsRow.addView(
                            actionButton("Hide", filled = false) {
                                expanded = false
                                performTick()
                                update(lastSnapshot)
                            },
                            marginStart(6),
                        )
                    }
                    col.addView(actionsRow, marginTop(9))
                }
                PhoneGatePhase.ASKING -> {
                    val actionsRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    }
                    actionsRow.addView(
                        actionButton("No · +5m", filled = false) {
                            performTick()
                            expanded = false
                            actions.onGateAnswer(done = false)
                        },
                    )
                    actionsRow.addView(
                        actionButton("Yes · Screen off", filled = true, accent = accent) {
                            performTick()
                            actions.onGateAnswer(done = true)
                        },
                        marginStart(7),
                    )
                    col.addView(actionsRow, marginTop(11))
                }
                PhoneGatePhase.DONE -> {
                    col.addView(
                        makeText("Close your phone or keep going.", 12f, COLOR_SECONDARY, maxWidthDp = 250),
                        marginTop(4),
                    )
                    val actionsRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.END or Gravity.CENTER_VERTICAL
                    }
                    actionsRow.addView(
                        actionButton("Keep going", filled = false) {
                            performTick()
                            expanded = false
                            actions.onGateDismiss()
                        },
                    )
                    actionsRow.addView(
                        actionButton("Close phone", filled = true, accent = accent) {
                            performTick()
                            actions.onGateClosePhone()
                        },
                        marginStart(7),
                    )
                    col.addView(actionsRow, marginTop(11))
                }
            }
        }

        if (gate != null && reelsApp != null && reelsState != null) {
            val sep = View(context).apply { setBackgroundColor(0x28FFFFFF) }
            col.addView(
                sep,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                    topMargin = dp(10)
                    bottomMargin = dp(9)
                },
            )
        }

        if (reelsApp != null && reelsState != null) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val mascot = IslandMascotView(context, dp(32)).apply {
                reelsCount = reelsState.count
                degraded = snapshot.todayReelsDegraded
                reducedMotion = snapshot.reducedMotion
            }
            expandedMascot = mascot
            row.addView(mascot)
            val limit = snapshot.reelsLimit
            val summary = makeText("", 13.5f, COLOR_PRIMARY, bold = true, maxWidthDp = 224).apply {
                maxLines = Int.MAX_VALUE
            }
            expandedSummary = summary
            row.addView(
                summary,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(8)
                },
            )
            col.addView(row)
            val reelsActions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
            reelsActions.addView(
                actionButton("Pause media", filled = false) {
                    performTick()
                    actions.onPauseMedia()
                },
            )
            reelsActions.addView(
                actionButton("Settings", filled = false) {
                    expanded = false
                    actions.onOpenReelsSettings()
                },
                marginStart(6),
            )
            reelsActions.addView(
                actionButton("Screen off", filled = true, accent = reelsAccent(reelsState, limit, snapshot.todayReelsDegraded)) {
                    performTick()
                    expanded = false
                    actions.onGateClosePhone()
                }.also { expandedLock = it },
                marginStart(6),
            )
            col.addView(reelsActions, marginTop(9))
        }
        container.addView(col)
    }

    private fun updateLiveValues(snapshot: IslandSnapshot, previous: ReelsDailyState? = null) {
        pillDrawable?.accentColor = primaryAccent(snapshot)
        val currentReelsCount = snapshot.reelsState?.count ?: snapshot.todayReelsCount
        val degraded = snapshot.todayReelsDegraded
        compactMascot?.apply {
            reelsCount = currentReelsCount
            this.degraded = degraded
            reducedMotion = snapshot.reducedMotion
        }
        expandedMascot?.apply {
            reelsCount = currentReelsCount
            this.degraded = degraded
            reducedMotion = snapshot.reducedMotion
        }
        pillDrawable?.rimProgress = when {
            snapshot.gate != null -> gateFraction(snapshot.gate, snapshot.gateRemainingMillis)
            snapshot.reelsState != null && snapshot.reelsLimit != null -> reelsFraction(snapshot.reelsState, snapshot.reelsLimit)
            else -> null
        }
        snapshot.gate?.let { gate ->
            val timeStr = PhoneGateRules.formatRemaining(snapshot.gateRemainingMillis)
            compactGateText?.text = "${gate.topic.code} $timeStr"
            val fraction = gateFraction(gate, snapshot.gateRemainingMillis)
            gateDot?.progress = fraction
            expandedGateFill?.scaleX = fraction
            gateDot?.accent = gate.topic.accentArgb.toInt()
            expandedCountdown?.text = timeStr
        }
        val reelsApp = snapshot.reelsApp
        val reelsState = snapshot.reelsState
        if (reelsApp != null && reelsState != null) {
            val limit = snapshot.reelsLimit
            val accent = reelsAccent(reelsState, limit, degraded)
            compactReelsDot?.progress = reelsFraction(reelsState, limit)
            compactReelsDot?.accent = accent
            if (previous == null || previous.count != currentReelsCount || previous.degradedToday != degraded) {
                val total = if (limit == null) "$currentReelsCount" else "$currentReelsCount / $limit"
                val mood = ReelsMood.fromCount(currentReelsCount, degraded).label
                val summary = "${reelsApp.label} · $total today · $mood"
                expandedSummary?.text = summary
                (expandedLock?.background as? GradientDrawable)?.setColor(accent)
                compactReelsText?.let { number ->
                    (number.parent as ViewGroup).contentDescription = summary
                    number.text = currentReelsCount.toString()
                    number.animate().cancel()
                    number.translationY = 0f
                    if (previous != null && previous.date == reelsState.date &&
                        previous.count < currentReelsCount && !snapshot.reducedMotion &&
                        ValueAnimator.areAnimatorsEnabled()
                    ) {
                        number.translationY = dpF(2f)
                        number.animate().translationY(0f).setDuration(140L).start()
                    }
                }
            }
        }
    }

    private fun snapToEdgeAndSave() {
        val view = root ?: return
        val lp = params ?: return
        val (screenW, screenH) = screenSize()
        val viewW = view.width
        val centerX = lp.x + viewW * 0.5f
        val leftSlot = targetXForSlot(SNAP_LEFT, viewW, screenW)
        val centerSlot = targetXForSlot(SNAP_CENTER, viewW, screenW)
        val rightSlot = targetXForSlot(SNAP_RIGHT, viewW, screenW)

        snapSlot = when {
            centerX < screenW * 0.34f -> SNAP_LEFT
            centerX > screenW * 0.66f -> SNAP_RIGHT
            else -> SNAP_CENTER
        }
        val targetX = when (snapSlot) {
            SNAP_LEFT -> leftSlot
            SNAP_RIGHT -> rightSlot
            else -> centerSlot
        }
        val minY = statusBarHeight() + dp(4)
        val maxY = (screenH - view.height - dp(24)).coerceAtLeast(minY)
        savedYFraction = if (maxY > minY) ((lp.y - minY).toFloat() / (maxY - minY)).coerceIn(0f, 1f) else 0f
        prefs.edit()
            .putInt(KEY_SNAP_SLOT, snapSlot)
            .putFloat(KEY_Y_FRACTION, savedYFraction)
            .apply()

        if (lastSnapshot.reducedMotion || lp.x == targetX) {
            lp.x = targetX
            safeUpdateLayout(view, lp)
            return
        }
        val startX = lp.x
        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
            duration = 260L
            interpolator = OvershootInterpolator(0.85f)
            addUpdateListener { anim ->
                val activeView = root ?: return@addUpdateListener
                val activeLp = params ?: return@addUpdateListener
                activeLp.x = anim.animatedValue as Int
                safeUpdateLayout(activeView, activeLp)
            }
            start()
        }
        performTick()
    }

    private fun scheduleAutoCollapse() {
        cancelAutoCollapse()
        val view = root ?: return
        val runnable = Runnable {
            if (expanded && !lastSnapshot.requiresAttention) {
                expanded = false
                update(lastSnapshot)
            }
        }
        collapseRunnable = runnable
        view.postDelayed(runnable, AUTO_COLLAPSE_MS)
    }

    private fun cancelAutoCollapse() {
        val view = root
        val r = collapseRunnable
        if (view != null && r != null) view.removeCallbacks(r)
        collapseRunnable = null
    }

    private fun createLayoutParams(snapshot: IslandSnapshot): WindowManager.LayoutParams {
        val (screenW, screenH) = screenSize()
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayTypeProvider(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (Build.VERSION.SDK_INT >= 31 && snapshot.blurEnabled) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = targetXForSlot(snapSlot, dp(110), screenW)
            y = initialY(dp(42), screenH)
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= 31 && snapshot.blurEnabled) {
                blurBehindRadius = dp(24)
            }
        }
    }

    private fun targetXForSlot(slot: Int, viewWidth: Int, screenWidth: Int): Int {
        val margin = dp(12)
        val maxX = (screenWidth - viewWidth - margin).coerceAtLeast(margin)
        return when (slot) {
            SNAP_LEFT -> margin
            SNAP_RIGHT -> maxX
            else -> ((screenWidth - viewWidth) / 2).coerceIn(margin, maxX)
        }
    }

    private fun initialY(viewHeight: Int, screenHeight: Int): Int {
        val minY = statusBarHeight() + dp(4)
        val maxY = (screenHeight - viewHeight - dp(24)).coerceAtLeast(minY)
        return if (savedYFraction < 0f) {
            (statusBarHeight() + dp(10)).coerceIn(minY, maxY)
        } else {
            (minY + savedYFraction * (maxY - minY)).toInt().coerceIn(minY, maxY)
        }
    }

    private fun safeUpdateLayout(view: View, lp: WindowManager.LayoutParams) {
        if (!view.isAttachedToWindow) return
        runCatching { windowManager.updateViewLayout(view, lp) }
    }

    private fun screenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= 30) {
            val bounds = windowManager.currentWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val dm = context.resources.displayMetrics
            dm.widthPixels to dm.heightPixels
        }
    }

    private fun statusBarHeight(): Int {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else dp(26)
    }

    private fun gateFraction(gate: PhoneGateSession, remainingMs: Long): Float {
        if (gate.phase != PhoneGatePhase.ACTIVE) return 1f
        val total = (gate.topic.minutes + gate.extraMinutes).coerceAtLeast(1) * MILLIS_PER_MINUTE
        return (remainingMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    private fun reelsFraction(state: ReelsDailyState, limit: Int?): Float {
        if (limit == null || limit <= 0) return 0.35f
        return (state.count.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    }

    private fun reelsAccent(state: ReelsDailyState, limit: Int?, degraded: Boolean = false): Int = when {
        degraded -> 0xFFF87171.toInt()
        limit != null && state.count >= limit -> 0xFFFF5A4E.toInt()
        limit != null && state.count >= limit * 0.8f -> 0xFFFB923C.toInt()
        else -> ReelsMood.fromCount(state.count, degraded).accentHex.toInt()
    }

    private fun primaryAccent(snapshot: IslandSnapshot): Int =
        snapshot.gate?.topic?.accentArgb?.toInt()
            ?: snapshot.reelsState?.let { reelsAccent(it, snapshot.reelsLimit, snapshot.todayReelsDegraded) }
            ?: ReelsMood.fromCount(snapshot.todayReelsCount, snapshot.todayReelsDegraded).accentHex.toInt()

    private fun checkInQuestion(session: PhoneGateSession): String =
        if (session.reason != session.topic.label) {
            "Done: ${session.reason}?"
        } else {
            when (session.topic) {
                PhoneGateTopic.CALLING -> "Call finished?"
                PhoneGateTopic.MESSAGES -> "Message sent?"
                PhoneGateTopic.URGENT -> "Urgent handled?"
                PhoneGateTopic.ENTERTAINMENT -> "Break over?"
                PhoneGateTopic.CUSTOM -> "Task done?"
            }
        }

    private fun performTick() {
        if (lastSnapshot.hapticsEnabled) {
            root?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    private fun badgeView(code: String, accent: Int): TextView = TextView(context).apply {
        text = code
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
        setTextColor(accent)
        typeface = Typeface.create(displayTypeface, Typeface.BOLD)
        letterSpacing = 0.08f
        includeFontPadding = false
        setPadding(dp(6), dp(3), dp(6), dp(3))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(7).toFloat()
            setColor((0x28 shl 24) or (accent and 0x00FFFFFF))
            setStroke(dp(1), (0x66 shl 24) or (accent and 0x00FFFFFF))
        }
    }

    private fun progressBar(accent: Int): View {
        val frame = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(2).toFloat()
                setColor(0x28FFFFFF)
            }
        }
        val fill = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(2).toFloat()
                setColor(accent)
            }
        }
        frame.addView(
            fill,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        fill.pivotX = 0f
        expandedGateFill = fill
        return frame
    }

    private fun actionButton(
        text: String,
        filled: Boolean,
        accent: Int = COLOR_PRIMARY,
        onClick: () -> Unit,
    ): TextView = TextView(context).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTextColor(if (filled) 0xFF0A0F14.toInt() else COLOR_PRIMARY)
        typeface = Typeface.create(displayTypeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        includeFontPadding = false
        setPadding(dp(12), dp(7), dp(12), dp(7))
        minHeight = dp(32)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            if (filled) setColor(accent) else setColor(0x24FFFFFF)
            if (!filled) setStroke(dp(1), 0x3DFFFFFF)
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    private fun makeText(
        value: CharSequence,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        maxWidthDp: Int = 260,
    ): TextView = TextView(context).apply {
        text = value
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        setTextColor(color)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        maxWidth = dp(maxWidthDp)
        includeFontPadding = false
        typeface = if (bold) Typeface.create(displayTypeface, Typeface.BOLD) else displayTypeface
    }

    private fun marginStart(valueDp: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    ).apply { marginStart = dp(valueDp) }

    private fun marginTop(valueDp: Int) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
    ).apply { topMargin = dp(valueDp) }

    private fun dp(value: Int): Int = dpF(value.toFloat()).toInt()
    private fun dpF(value: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value,
        context.resources.displayMetrics,
    )

    companion object {
        private const val PREFS_NAME = "irl_overlay_prefs"
        private const val KEY_SNAP_SLOT = "snap_slot"
        private const val KEY_Y_FRACTION = "y_fraction"
        private const val SNAP_LEFT = 0
        private const val SNAP_CENTER = 1
        private const val SNAP_RIGHT = 2
        private const val AUTO_COLLAPSE_MS = 5_500L
        private const val COLOR_PRIMARY = 0xFFF3F6FA.toInt()
        private const val COLOR_SECONDARY = 0xFFC0CBD7.toInt()
        private const val COLOR_ACCENT_SOFT = 0xFF9CB4CE.toInt()
    }
}
