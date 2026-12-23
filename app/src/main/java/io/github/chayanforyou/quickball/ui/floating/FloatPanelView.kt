package io.github.chayanforyou.quickball.ui.floating

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import io.github.chayanforyou.quickball.domain.AppPreference
import io.github.chayanforyou.quickball.domain.models.MenuConnectorStyle
import io.github.chayanforyou.quickball.domain.models.MenuStyle
import io.github.chayanforyou.quickball.domain.models.QuickBallMenuItem
import io.github.chayanforyou.quickball.ui.floating.gesture.DialRotator
import io.github.chayanforyou.quickball.ui.floating.layout.DialLayout
import io.github.chayanforyou.quickball.ui.floating.layout.FanLayout
import io.github.chayanforyou.quickball.ui.floating.layout.GridLayout
import io.github.chayanforyou.quickball.ui.floating.layout.HoneycombLayout
import io.github.chayanforyou.quickball.ui.floating.layout.PanelLayout
import io.github.chayanforyou.quickball.ui.floating.renderer.BlobRenderer
import io.github.chayanforyou.quickball.ui.floating.renderer.ConnectorRenderer
import io.github.chayanforyou.quickball.ui.floating.renderer.PanelPaints
import io.github.chayanforyou.quickball.ui.floating.renderer.PanelRenderer
import io.github.chayanforyou.quickball.ui.floating.renderer.PieRenderer
import io.github.chayanforyou.quickball.ui.floating.renderer.createButtonShape
import io.github.chayanforyou.quickball.utils.DensityUtils
import io.github.chayanforyou.quickball.utils.getMenuItemIcon
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

@SuppressLint("ViewConstructor")
class FloatPanelView(
    context: Context,
    fabX: Int,
    fabY: Int,
    fabSize: Int,
    private val screenSize: Pair<Int, Int>,
    private val items: List<QuickBallMenuItem>,
    private val onDismiss: () -> Unit,
    private val onDismissFinished: () -> Unit,
    private val onMenuItemClicked: (QuickBallMenuItem) -> Unit
) : ViewGroup(context) {

    companion object {
        private val RIPPLE_COLOR = ColorStateList.valueOf("#40FFFFFF".toColorInt())

        private const val SCREEN_MARGIN_DP = 8f
        private const val GRID_EDGE_MARGIN_DP = 4f
        private const val PANEL_LINE_ALPHA = 0x33

        private const val LIST_TEXT_SP = 14f
        private const val LIST_MAX_TITLE_DP = 140f
        private const val LIST_END_PADDING_DP = 16f

        private const val ANIMATION_DURATION = 240L
        private const val CONNECTOR_DURATION = 240L
        private const val STAGGER_DELAY = 15L

        private val OVERSHOOT = OvershootInterpolator(0.8f)
        private val DECELERATE = DecelerateInterpolator(1.0f)
    }

    // Preferences & Dimensions
    private val prefs by lazy { AppPreference.getInstance(context) }
    private val buttonSize by lazy { DensityUtils.dp2px(prefs.menuSize) }
    private val iconSize by lazy { DensityUtils.dp2px(prefs.menuIconSize) }
    private val radius by lazy { DensityUtils.dp2px(prefs.menuRadius) }
    private val borderWidth by lazy {
        if (prefs.isMenuBorderEnabled) DensityUtils.dp2px(prefs.menuBorderWidth) else 0
    }

    private val panelCorner get() = DensityUtils.dp2px(PanelLayout.CORNER_DP).toFloat()

    // Floating Ball Geometry
    private val halfFab = fabSize / 2
    private val fabCenterX = fabX + halfFab
    private val fabCenterY = fabY + halfFab
    private val isOnRight by lazy {
        val (screenWidth, _) = screenSize
        fabCenterX > (screenWidth / 2)
    }

    private val style = MenuStyle.entries.find { it.name == prefs.menuStyle } ?: MenuStyle.BRANCH

    // Layout of the styles that can be turned, null for the other styles
    private val dial = when (style) {
        MenuStyle.DIAL, MenuStyle.BLOB -> DialLayout.compute(
            count = items.size,
            buttonSize = buttonSize.toFloat(),
            radius = radius.toFloat(),
            halfFab = halfFab.toFloat(),
            density = resources.displayMetrics.density,
            maxHalfSpan = maxHalfSpan(),
            hasPeek = style == MenuStyle.DIAL && prefs.isDialPeekEnabled
        )

        MenuStyle.PIE -> DialLayout.computePie(
            count = items.size,
            buttonSize = buttonSize.toFloat(),
            radius = radius.toFloat(),
            halfFab = halfFab.toFloat(),
            density = resources.displayMetrics.density
        )

        else -> null
    }
    private val dialRotator: DialRotator?
    private val blob = if (style == MenuStyle.BLOB) {
        BlobRenderer(prefs.menuColor, prefs.menuBorderColor, borderWidth.toFloat())
    } else null

    // Layout of the styles with one panel beside the ball, null for the other styles
    private val panelLayout = when (style) {
        MenuStyle.RETRO -> createPanelLayout(columns = 2, cellWidth = buttonSize)
        MenuStyle.DOCK -> createPanelLayout(columns = columnsToFit(), cellWidth = buttonSize)
        MenuStyle.LIST -> createPanelLayout(columns = columnsToFit(), cellWidth = listItemWidth())
        else -> null
    }
    private val panel = panelLayout?.let { layout ->
        PanelRenderer(
            layout = layout,
            paints = createPanelPaints(),
            cornerRadius = if (style == MenuStyle.DOCK) buttonSize / 2f else panelCorner,
            hasLines = style == MenuStyle.RETRO
        )
    }

    private val pie = if (style == MenuStyle.PIE && dial != null) {
        PieRenderer(
            layout = dial,
            paints = createPanelPaints(),
            cornerRadius = panelCorner,
            pressedColor = RIPPLE_COLOR.defaultColor
        )
    } else null
    private var pressedSlice: Int? = null
        set(value) {
            field = value
            invalidate()
        }

    // Connectors between the ball and each item
    private val connectors = ConnectorRenderer(
        style = runCatching { MenuConnectorStyle.valueOf(prefs.menuConnectorStyle) }
            .getOrDefault(MenuConnectorStyle.DOTTED),
        color = prefs.menuConnectorColor,
        strokeWidth = DensityUtils.dp2px(prefs.menuConnectorWidth).toFloat()
    )
    private val connectorStart = halfFab + DensityUtils.dp2px(ConnectorRenderer.INSET_DP).toFloat()

    // Fan geometry for the connectors, set while computing the fan
    private var arcRadius = 0f
    private var arcEdgeAngle = 0f
    private var fanShiftX = 0f
    private var fanShiftY = 0f
    private var ringStart = 0.0
    private var ringSweep = 0.0
    private var curveBends = emptyList<Float>()

    // Views & Animation State
    private val itemViews = ArrayList<FrameLayout>(items.size)
    private var itemOffsets: List<Pair<Float, Float>>
    private var isCollapsing = false
    private var hasDismissed = false
    private var connectorProgress = 1f
    private val connectorClip = Path()

    init {
        require(items.size >= 2) {
            "FloatPanelView requires at least 2 items"
        }

        clipChildren = false
        clipToPadding = false

        // The visible part of a dial takes the same places as a fan with that many items
        itemOffsets = when {
            style == MenuStyle.CYBER || style == MenuStyle.HONEYCOMB -> computeGridOffsets()
            panelLayout != null -> computePanelOffsets(panelLayout)
            pie != null && dial != null -> computePieOffsets(dial)
            dial != null -> computeFanningOffsets(DialLayout.visibleCount(items.size))
            else -> computeFanningOffsets(items.size)
        }
        FanLayout.angleRange(itemOffsets).let { (start, sweep) ->
            ringStart = start
            ringSweep = sweep
        }
        curveBends = FanLayout.curveBends(itemOffsets)

        dialRotator = dial?.let { createDialRotator(it) }
        if (dial != null) placeDialItems(dial)

        setupTouchHandling()
        createChildViews()
    }

    private fun setupTouchHandling() {
        setOnTouchListener { view, event ->
            if (dialRotator?.onTouch(event) == true) {
                pressedSlice = null
                return@setOnTouchListener true
            }

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (pie != null) pressedSlice = dialRotator?.itemAt(event)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    val slice = pressedSlice
                    pressedSlice = null
                    if (slice != null) {
                        if (dialRotator?.itemAt(event) == slice) itemViews[slice].performClick()
                    } else if (dialRotator?.isOnDisc(event) != true || isOnFab(event)) {
                        // A tap that just misses an item on the disc keeps the menu open
                        view.performClick()
                        onDismiss()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL,
                MotionEvent.ACTION_OUTSIDE -> {
                    pressedSlice = null
                    onDismiss()
                    true
                }

                else -> false
            }
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        if (pie != null) return true
        return dialRotator?.onTouch(event) ?: false
    }

    private fun isOnFab(event: MotionEvent): Boolean {
        return hypot(event.x - fabCenterX, event.y - fabCenterY) <= halfFab
    }

    private fun createChildViews() {
        items.forEachIndexed { index, item ->

            val itemView = FrameLayout(context).apply {
                val shape = createButtonShape(prefs.menuStyle, prefs.menuColor, prefs.menuBorderColor, borderWidth)

                // Blob, panel and pie are drawn behind all items at once
                if (blob == null && panel == null && pie == null) background = shape

                // Ripple foreground
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    foreground = RippleDrawable(
                        RIPPLE_COLOR,
                        null,
                        shape
                    )
                }

                addView(createIconView(item), createIconParams())
                if (style == MenuStyle.LIST) addView(createTitleView(item), createTitleParams())

                setOnClickListener {
                    if (!isCollapsing && restAlpha(index) == 1f) {
                        onMenuItemClicked(item)
                    }
                }
            }

            // Initially collapse to the FAB center
            val (offsetX, offsetY) = itemOffsets[index]

            itemView.translationX = -offsetX
            itemView.translationY = -offsetY
            itemView.scaleX = 0f
            itemView.scaleY = 0f
            itemView.alpha = 0f

            val itemWidth = when {
                panelLayout == null -> buttonSize
                panelLayout.isFullRow(index) -> panelLayout.width.toInt()
                else -> panelLayout.cellWidth.toInt()
            }
            addView(itemView, LayoutParams(itemWidth, buttonSize))
            itemViews.add(itemView)
        }
    }

    private fun createIconView(item: QuickBallMenuItem) = ImageView(context).apply {
        val appIcon = context.getMenuItemIcon(item)
        if (appIcon != null) {
            setImageDrawable(appIcon)
        } else {
            setImageResource(item.iconRes)
            setColorFilter(prefs.menuIconColor)
        }
    }

    private fun createIconParams(): FrameLayout.LayoutParams {
        if (style != MenuStyle.LIST) return FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
        return FrameLayout.LayoutParams(iconSize, iconSize, Gravity.START or Gravity.CENTER_VERTICAL).apply {
            marginStart = (buttonSize - iconSize) / 2
        }
    }

    private fun createTitleView(item: QuickBallMenuItem) = TextView(context).apply {
        text = item.getTitle(context)
        textSize = LIST_TEXT_SP
        setTextColor(prefs.menuIconColor)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    private fun createTitleParams(): FrameLayout.LayoutParams {
        return FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL).apply {
            marginStart = buttonSize
            marginEnd = DensityUtils.dp2px(LIST_END_PADDING_DP)
        }
    }

    private fun listItemWidth(): Int {
        val longestTitle = items.maxOf { item ->
            createTitleView(item).run {
                measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
                measuredWidth
            }
        }
        val titleWidth = longestTitle.coerceAtMost(DensityUtils.dp2px(LIST_MAX_TITLE_DP))
        return buttonSize + titleWidth + DensityUtils.dp2px(LIST_END_PADDING_DP)
    }

    private fun columnsToFit(): Int {
        val (_, screenHeight) = screenSize
        val maxHeight = screenHeight - 2f * DensityUtils.dp2px(SCREEN_MARGIN_DP)
        return PanelLayout.columnsToFit(items.size, buttonSize.toFloat(), maxHeight)
    }

    private fun createPanelLayout(columns: Int, cellWidth: Int): PanelLayout {
        return PanelLayout.compute(
            count = items.size,
            columns = columns,
            cellWidth = cellWidth.toFloat(),
            cellHeight = buttonSize.toFloat(),
            radius = radius.toFloat(),
            halfFab = halfFab.toFloat(),
            density = resources.displayMetrics.density,
            isOnRight = isOnRight
        )
    }

    private fun computeFanningOffsets(count: Int): List<Pair<Float, Float>> {
        val layout = FanLayout.compute(
            count = count,
            buttonSize = buttonSize.toFloat(),
            radius = radius.toFloat(),
            halfFab = halfFab.toFloat(),
            density = resources.displayMetrics.density,
            maxHalfSpan = maxHalfSpan()
        )

        val offsets = layout.offsets.map { (offsetX, offsetY) ->
            Pair(if (isOnRight) offsetX else -offsetX, offsetY)
        }

        fanShiftY = getScreenFitShift(offsets.minOf { it.second }, offsets.maxOf { it.second })

        arcEdgeAngle = layout.arcEdgeAngle
        arcRadius = layout.arcRadius

        return offsets.map { (offsetX, offsetY) -> Pair(offsetX, offsetY + fanShiftY) }
    }

    private fun computeGridOffsets(): List<Pair<Float, Float>> {
        val (screenWidth, screenHeight) = screenSize
        val margin = DensityUtils.dp2px(SCREEN_MARGIN_DP) + buttonSize / 2f

        // Buttons larger than the ball would touch the screen edge right above and below it
        val edgeDistance = if (isOnRight) screenWidth - fabCenterX else fabCenterX
        val edgeShift = (DensityUtils.dp2px(GRID_EDGE_MARGIN_DP) + buttonSize / 2f - edgeDistance).coerceAtLeast(0f)

        val spaceAbove = fabCenterY - margin
        val spaceBelow = screenHeight - margin - fabCenterY
        val spaceInwards = screenWidth - edgeDistance - edgeShift - margin
        val density = resources.displayMetrics.density

        val offsets = if (style == MenuStyle.HONEYCOMB) {
            HoneycombLayout.compute(
                items.size, buttonSize.toFloat(), radius.toFloat(), halfFab.toFloat(), density,
                spaceAbove, spaceBelow, spaceInwards
            ).offsets
        } else {
            GridLayout.compute(
                items.size, buttonSize.toFloat(), radius.toFloat(), halfFab.toFloat(), density,
                spaceAbove, spaceBelow, spaceInwards
            ).offsets
        }
        return offsets.map { (offsetX, offsetY) ->
            val shiftedX = offsetX - edgeShift
            Pair(if (isOnRight) shiftedX else -shiftedX, offsetY)
        }
    }

    private fun computePanelOffsets(layout: PanelLayout): List<Pair<Float, Float>> {
        fanShiftY = getScreenFitShift(layout.offsets.first().second, layout.offsets.last().second)
        return layout.offsets.map { (offsetX, offsetY) -> Pair(offsetX, offsetY + fanShiftY) }
    }

    private fun computePieOffsets(dial: DialLayout): List<Pair<Float, Float>> {
        val halfSpan = dial.discRadius - buttonSize / 2f
        fanShiftY = getScreenFitShift(-halfSpan, halfSpan)
        if (abs(fanShiftY) > dial.hubRadius - halfFab) {
            val shift = halfFab + DensityUtils.dp2px(DialLayout.PIE_GAP_DP).toFloat()
            fanShiftX = if (isOnRight) -shift else shift
        }
        return dialOffsets(dial)
    }

    private fun maxHalfSpan(): Float {
        val (_, screenHeight) = screenSize
        if (screenHeight <= 0) return Float.MAX_VALUE
        return (screenHeight - buttonSize) / 2f - DensityUtils.dp2px(SCREEN_MARGIN_DP)
    }

    private fun createDialRotator(dial: DialLayout): DialRotator {
        return DialRotator(
            context = context,
            layout = dial,
            centerX = fabCenterX + fanShiftX,
            centerY = fabCenterY + fanShiftY,
            isOnRight = isOnRight,
            startRotation = prefs.dialPosition,
            onRotate = { updateDial(dial) },
            onRest = { prefs.dialPosition = it }
        )
    }

    private fun placeDialItems(dial: DialLayout) {
        itemOffsets = dialOffsets(dial)
        curveBends = dialSlots(dial).map { if (isOnRight) dial.curveBend(it) else -dial.curveBend(it) }
    }

    private fun dialOffsets(dial: DialLayout): List<Pair<Float, Float>> {
        return dialSlots(dial).map { slot ->
            val (offsetX, offsetY) = dial.offset(slot)
            Pair((if (isOnRight) offsetX else -offsetX) + fanShiftX, offsetY + fanShiftY)
        }
    }

    private fun dialSlots(dial: DialLayout): List<Float> = dial.slots(dialRotator?.rotation ?: 0f)

    private fun updateDial(dial: DialLayout) {
        moveDialItems(dial)
        if (!isCollapsing) {
            itemViews.forEachIndexed { index, view ->
                view.alpha = restAlpha(index)
                view.scaleX = restScale(index)
                view.scaleY = restScale(index)
            }
        }
        invalidate()
    }

    private fun moveDialItems(dial: DialLayout) {
        placeDialItems(dial)
        layoutItems()
    }

    private fun restAlpha(index: Int): Float {
        return if (dial != null) dial.alpha(dialSlots(dial)[index]) else 1f
    }

    private fun restScale(index: Int): Float {
        return if (dial != null) dial.scale(dialSlots(dial)[index]) else 1f
    }

    private fun staggerDelays(): List<Long> {
        // These panels move as one piece
        if (panel != null || pie != null) return List(items.size) { 0L }

        val steps = if (dial != null) {
            val edge = (DialLayout.VISIBLE_ITEMS - 1) / 2f
            dialSlots(dial).map { edge - it.coerceIn(-edge, edge) }
        } else {
            itemViews.indices.map { (itemViews.size - 1 - it).toFloat() }
        }
        return steps.map { (it * STAGGER_DELAY).toLong() }
    }

    private fun getScreenFitShift(minOffsetY: Float, maxOffsetY: Float): Float {
        val (_, screenHeight) = screenSize
        if (screenHeight <= 0) return 0f

        val margin = DensityUtils.dp2px(SCREEN_MARGIN_DP)
        val halfButton = buttonSize / 2f
        val top = fabCenterY + minOffsetY - halfButton
        val bottom = fabCenterY + maxOffsetY + halfButton

        return when {
            top < margin -> margin - top
            bottom > screenHeight - margin -> screenHeight - margin - bottom
            else -> 0f
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        when {
            blob != null -> drawBlob(canvas, blob)
            panel != null -> drawWithItems(canvas) { opacity ->
                panel.draw(this, fabCenterX.toFloat(), fabCenterY + fanShiftY, opacity = opacity)
            }

            pie != null -> drawPie(canvas, pie)
            !style.hasConnectors || connectors.style == MenuConnectorStyle.NONE -> Unit
            connectors.style == MenuConnectorStyle.ARC -> drawArcConnectors(canvas)
            else -> drawRadialConnectors(canvas)
        }

        super.dispatchDraw(canvas)
    }

    private fun drawBlob(canvas: Canvas, blob: BlobRenderer) {
        val circles = itemViews.mapIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]
            BlobRenderer.Circle(
                x = fabCenterX + offsetX + itemView.translationX,
                y = fabCenterY + offsetY + itemView.translationY,
                radius = (buttonSize - borderWidth) / 2f * itemView.scaleX * itemView.alpha
            )
        }
        blob.draw(canvas, circles.filter { it.radius > 0f })
    }

    private fun createPanelPaints(): PanelPaints {
        val hasBorder = borderWidth > 0
        return PanelPaints(
            color = prefs.menuColor,
            // Without a border the lines stay visible as a faint shade of the icons
            lineColor = if (hasBorder) prefs.menuBorderColor else ColorUtils.setAlphaComponent(prefs.menuIconColor, PANEL_LINE_ALPHA),
            borderWidth = borderWidth.toFloat(),
            lineWidth = (if (hasBorder) borderWidth else DensityUtils.dp2px(1f)).toFloat()
        )
    }

    private inline fun drawWithItems(canvas: Canvas, draw: Canvas.(Float) -> Unit) {
        val item = itemViews[itemViews.indices.first { restAlpha(it) == 1f }]
        canvas.withScale(item.scaleX, item.scaleY, fabCenterX.toFloat(), fabCenterY.toFloat()) { draw(item.alpha) }
    }

    private fun drawPie(canvas: Canvas, pie: PieRenderer) {
        drawWithItems(canvas) { opacity ->
            pie.draw(
                canvas = this,
                centerX = fabCenterX + fanShiftX,
                centerY = fabCenterY + fanShiftY,
                isOnRight = isOnRight,
                rotation = dialRotator?.rotation ?: 0f,
                opacity = opacity,
                pressedItem = pressedSlice
            )
        }
    }

    private fun drawRadialConnectors(canvas: Canvas) {
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY.toFloat()

        if (connectors.hasRing && connectorProgress > 0f) {
            val sweep = ringSweep * connectorProgress
            connectors.drawRing(
                canvas,
                centerX,
                centerY,
                connectorStart,
                ringStart + (ringSweep - sweep) / 2,
                sweep,
                groupOpacity()
            )
        }

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]

            val restDistance = hypot(offsetX, offsetY)
            if (restDistance <= 0f) return@forEachIndexed

            // Lay out at the resting length and clip to the moving item, so the shape stays fixed
            val restEnd = restDistance - buttonSize / 2f
            val distance = hypot(offsetX + itemView.translationX, offsetY + itemView.translationY)
            val visibleEnd = min(distance - buttonSize / 2f * itemView.scaleX, grow(connectorStart, restEnd))

            clipToRadius(canvas, centerX, centerY, visibleEnd, restEnd) {
                connectors.drawConnector(
                    canvas = canvas,
                    centerX = centerX,
                    centerY = centerY,
                    directionX = offsetX / restDistance,
                    directionY = offsetY / restDistance,
                    start = connectorStart,
                    end = restEnd,
                    opacity = connectorOpacity(index),
                    bend = curveBends.getOrElse(index) { 0f }
                )
            }
        }
    }

    private fun drawArcConnectors(canvas: Canvas) {
        val centerX = fabCenterX.toFloat()
        val centerY = fabCenterY + fanShiftY

        // Canvas angles: 0° points right, 270° points up, clockwise positive
        val startAngle = if (isOnRight) 180f - arcEdgeAngle else 270f
        val fullSweep = 90.0 + arcEdgeAngle
        val sweep = fullSweep * connectorProgress
        if (connectorProgress > 0f) {
            connectors.drawRing(
                canvas, centerX, centerY, arcRadius,
                Math.toRadians(startAngle + (fullSweep - sweep) / 2),
                Math.toRadians(sweep),
                groupOpacity()
            )
        }

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]

            // Stub direction is fixed by the resting position of the item
            val restX = offsetX
            val restY = offsetY - fanShiftY
            val restDistance = hypot(restX, restY)
            if (restDistance <= 0f) return@forEachIndexed

            val restEnd = restDistance - buttonSize / 2f
            val distance = hypot(restX + itemView.translationX, restY + itemView.translationY)
            val visibleEnd = min(distance - buttonSize / 2f * itemView.scaleX, grow(arcRadius, restEnd))

            clipToRadius(canvas, centerX, centerY, visibleEnd, restEnd) {
                connectors.drawConnector(
                    canvas = canvas,
                    centerX = centerX,
                    centerY = centerY,
                    directionX = restX / restDistance,
                    directionY = restY / restDistance,
                    start = arcRadius,
                    end = restEnd,
                    opacity = connectorOpacity(index)
                )
            }
        }
    }

    private fun connectorOpacity(index: Int): Float {
        val restOpacity = if (dial != null) dial.connectorAlpha(dialSlots(dial)[index]) else 1f
        return itemViews[index].alpha * restOpacity
    }

    private fun groupOpacity(): Float {
        val minAlpha = itemViews.filterIndexed { index, _ -> restAlpha(index) == 1f }.minOf { it.alpha }
        return (if (isCollapsing) minAlpha * 2f - 1f else minAlpha).coerceIn(0f, 1f)
    }

    fun animateExpand() {
        isCollapsing = false
        hasDismissed = false

        // Only moves the items: their opacity is animated below
        dialRotator?.settle()
        if (dial != null) moveDialItems(dial)
        val delays = staggerDelays()

        itemViews.forEachIndexed { index, itemView ->
            itemView.animate()
                .translationX(0f)
                .translationY(0f)
                .scaleX(restScale(index))
                .scaleY(restScale(index))
                .alpha(restAlpha(index))
                .setDuration(ANIMATION_DURATION)
                .setStartDelay(delays[index])
                .setInterpolator(OVERSHOOT)
                .setUpdateListener { invalidate() }
                .start()
        }
    }

    private fun grow(start: Float, end: Float): Float {
        return start + (end - start) * connectorProgress
    }

    private inline fun clipToRadius(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        radius: Float,
        fullRadius: Float,
        draw: () -> Unit
    ) {
        if (radius >= fullRadius) {
            draw()
            return
        }
        if (radius <= 0f) return
        connectorClip.rewind()
        connectorClip.addCircle(centerX, centerY, radius, Path.Direction.CW)
        canvas.withClip(connectorClip) { draw() }
    }

    fun hideConnectors() {
        connectorProgress = 0f
        invalidate()
    }

    fun showConnectors() {
        ValueAnimator.ofFloat(connectorProgress, 1f).apply {
            duration = CONNECTOR_DURATION
            interpolator = DECELERATE
            addUpdateListener {
                connectorProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun animateCollapse() {
        if (isCollapsing) return
        isCollapsing = true

        dialRotator?.stop()
        val delays = staggerDelays()
        val lastToFinish = delays.indexOf(delays.max())

        itemViews.forEachIndexed { index, itemView ->
            val (offsetX, offsetY) = itemOffsets[index]

            val animator = itemView.animate()
                .translationX(-offsetX)
                .translationY(-offsetY)
                .scaleX(0f)
                .scaleY(0f)
                .alpha(0f)
                .setDuration(ANIMATION_DURATION)
                .setStartDelay(delays[index])
                .setInterpolator(DECELERATE)
                .setUpdateListener { invalidate() }

            if (index == lastToFinish) {
                animator.withEndAction {
                    if (!hasDismissed) {
                        hasDismissed = true
                        onDismissFinished()
                    }
                }
            }

            animator.start()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        measureChildren(widthMeasureSpec, heightMeasureSpec)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        layoutItems()
    }

    private fun layoutItems() {
        itemViews.forEachIndexed { index, child ->
            val (offsetX, offsetY) = itemOffsets[index]

            val centerX = (fabCenterX + offsetX).toInt()
            val centerY = (fabCenterY + offsetY).toInt()

            val halfWidth = child.measuredWidth / 2
            val halfHeight = child.measuredHeight / 2

            child.layout(
                centerX - halfWidth,
                centerY - halfHeight,
                centerX + halfWidth,
                centerY + halfHeight
            )
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        dialRotator?.stop()
        itemViews.forEach { it.animate().cancel() }
    }
}