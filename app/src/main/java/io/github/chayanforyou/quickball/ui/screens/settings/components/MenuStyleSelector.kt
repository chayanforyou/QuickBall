package io.github.chayanforyou.quickball.ui.screens.settings.components

import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.domain.AppDefaults
import io.github.chayanforyou.quickball.domain.models.MenuConnectorStyle
import io.github.chayanforyou.quickball.domain.models.MenuStyle
import io.github.chayanforyou.quickball.ui.components.drawConnectors
import io.github.chayanforyou.quickball.ui.floating.renderer.BlobRenderer
import io.github.chayanforyou.quickball.ui.floating.layout.DialLayout
import io.github.chayanforyou.quickball.ui.floating.layout.FanLayout
import io.github.chayanforyou.quickball.ui.floating.layout.GridLayout
import io.github.chayanforyou.quickball.ui.floating.layout.HoneycombLayout
import io.github.chayanforyou.quickball.ui.floating.layout.PanelLayout
import io.github.chayanforyou.quickball.ui.floating.renderer.PanelPaints
import io.github.chayanforyou.quickball.ui.floating.renderer.PanelRenderer
import io.github.chayanforyou.quickball.ui.floating.renderer.PieRenderer
import io.github.chayanforyou.quickball.ui.floating.renderer.cutCornerPath
import io.github.chayanforyou.quickball.ui.floating.renderer.hexagonPath
import kotlin.math.max

private const val TILE_COLUMNS = 3

private const val HALF_BALL = AppDefaults.BALL_SIZE / 2f
private const val HALF_BUTTON = AppDefaults.MENU_SIZE / 2f

// Opacity of the items at the ends of the dial, which hint that it can be turned
private const val DIAL_END_ALPHA = 0.2f
private const val ITEM_ALPHA = 0.55f

// Dot that stands for an icon on a panel
private const val SAMPLE_ICON_RADIUS = 9f

private val BranchSample = FanLayout.compute(
    count = 5,
    buttonSize = AppDefaults.MENU_SIZE,
    radius = AppDefaults.MENU_RADIUS,
    halfFab = HALF_BALL,
    density = 1f
)
// Two more than fit, to show that it turns
private val DialSample = DialLayout.compute(
    count = 7,
    buttonSize = AppDefaults.MENU_SIZE,
    radius = AppDefaults.MENU_RADIUS,
    halfFab = HALF_BALL,
    density = 1f
)
private val PieSample = DialLayout.computePie(
    count = 5,
    buttonSize = AppDefaults.MENU_SIZE,
    radius = AppDefaults.MENU_RADIUS,
    halfFab = HALF_BALL,
    density = 1f
)
private val CyberSample = GridLayout.compute(
    count = 5,
    buttonSize = AppDefaults.MENU_SIZE,
    radius = AppDefaults.MENU_RADIUS,
    halfFab = HALF_BALL,
    density = 1f
)
private val HoneycombSample = HoneycombLayout.compute(
    count = 5,
    buttonSize = AppDefaults.MENU_SIZE,
    radius = AppDefaults.MENU_RADIUS,
    halfFab = HALF_BALL,
    density = 1f
)
private val DockSample = createPanelSample(count = 4, columns = 1)
private val ListSample = createPanelSample(count = 3, columns = 1, cellWidth = 120f)
private val RetroSample = createPanelSample(count = 6, columns = 2)

private fun createPanelSample(count: Int, columns: Int, cellWidth: Float = AppDefaults.MENU_SIZE): PanelLayout {
    return PanelLayout.compute(
        count = count,
        columns = columns,
        cellWidth = cellWidth,
        cellHeight = AppDefaults.MENU_SIZE,
        radius = AppDefaults.MENU_RADIUS,
        halfFab = HALF_BALL,
        density = 1f
    )
}

// Height of the tallest sample. All pictures share it, so the ball has the same size in each
private const val SAMPLE_HEIGHT = 216f

@Composable
fun MenuStyleRow(
    title: String,
    selectedStyleName: String,
    onReset: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val selectedStyle = MenuStyle.entries.find { it.name == selectedStyleName } ?: MenuStyle.BRANCH

    StyleRow(
        title = title,
        styleTitle = stringResource(selectedStyle.titleRes),
        onReset = onReset,
        onClick = onClick,
        modifier = modifier
    ) { sampleModifier ->
        MenuStyleSample(
            style = selectedStyle,
            itemColor = colors.onSurfaceVariant,
            ballColor = colors.onSurface,
            strokeWidth = 1.dp,
            modifier = sampleModifier
        )
    }
}

@Composable
fun MenuStyleBottomSheet(
    title: String,
    selectedStyleName: String,
    onStyleSelected: (MenuStyle) -> Unit,
    onDismissRequest: () -> Unit
) {
    val itemColor = MaterialTheme.colorScheme.onSurfaceVariant

    StyleBottomSheet(title = title, onDismissRequest = onDismissRequest) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuStyle.entries.chunked(TILE_COLUMNS).forEach { rowStyles ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowStyles.forEach { style ->
                        StyleTile(
                            title = stringResource(style.titleRes),
                            isSelected = style.name == selectedStyleName,
                            onClick = {
                                onStyleSelected(style)
                                onDismissRequest()
                            },
                            modifier = Modifier.weight(1f)
                        ) { accent, sampleModifier ->
                            MenuStyleSample(style, itemColor, accent, strokeWidth = 1.5.dp, modifier = sampleModifier)
                        }
                    }
                    // Keep the tiles of a row that is not full at the same width
                    repeat(TILE_COLUMNS - rowStyles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MenuStyleSample(
    style: MenuStyle,
    itemColor: Color,
    ballColor: Color,
    strokeWidth: Dp,
    modifier: Modifier = Modifier
) {
    val dialSlots = DialSample.slots(1f)
    val panel = when (style) {
        MenuStyle.DOCK -> DockSample
        MenuStyle.LIST -> ListSample
        MenuStyle.RETRO -> RetroSample
        else -> null
    }
    val offsets = when (style) {
        MenuStyle.BRANCH -> BranchSample.offsets
        MenuStyle.DIAL -> dialSlots.map { DialSample.offset(it) }
        MenuStyle.BLOB -> dialSlots.filter { DialSample.alpha(it) > 0f }.map { DialSample.offset(it) }
        MenuStyle.PIE -> PieSample.slots(0f).map { PieSample.offset(it) }
        MenuStyle.CYBER -> CyberSample.offsets
        MenuStyle.HONEYCOMB -> HoneycombSample.offsets
        MenuStyle.DOCK, MenuStyle.LIST, MenuStyle.RETRO -> panel?.offsets.orEmpty()
    }

    Canvas(modifier = modifier) {
        val left = offsets.maxOf { -it.first } + (panel?.cellWidth ?: AppDefaults.MENU_SIZE) / 2f
        val right = max(offsets.maxOf { it.first } + HALF_BUTTON, HALF_BALL)
        val unit = size.minDimension / SAMPLE_HEIGHT
        val center = Offset(x = (size.width + (left - right) * unit) / 2f, y = size.height / 2f)

        if (style == MenuStyle.BRANCH) {
            drawConnectors(
                layout = BranchSample,
                style = MenuConnectorStyle.LINE,
                color = ballColor,
                center = center,
                unit = unit,
                strokeWidth = strokeWidth.toPx(),
                halfBall = HALF_BALL,
                halfButton = HALF_BUTTON
            )
        }

        val centers = offsets.map { (offsetX, offsetY) -> center + Offset(offsetX * unit, offsetY * unit) }
        val fillColor = itemColor.copy(alpha = ITEM_ALPHA)
        when (style) {
            MenuStyle.BRANCH -> centers.forEach { drawCircle(fillColor, HALF_BUTTON * unit, it) }
            MenuStyle.DIAL -> centers.forEachIndexed { index, itemCenter ->
                val isEnd = DialSample.alpha(dialSlots[index]) == 0f
                val color = if (isEnd) itemColor.copy(alpha = DIAL_END_ALPHA) else fillColor
                drawCircle(color, HALF_BUTTON * unit, itemCenter)
            }

            MenuStyle.BLOB -> {
                val circles = centers.map { BlobRenderer.Circle(it.x, it.y, HALF_BUTTON * unit) }
                drawIntoCanvas { BlobRenderer(fillColor.toArgb()).draw(it.nativeCanvas, circles) }
            }

            MenuStyle.PIE -> {
                // The renderer scales its lines too
                val paints = samplePaints(itemColor, strokeWidth.toPx() / unit)
                val renderer = PieRenderer(PieSample, paints, PanelLayout.CORNER_DP)
                drawIntoCanvas { renderer.draw(it.nativeCanvas, center.x, center.y, scale = unit) }
            }

            MenuStyle.DOCK, MenuStyle.LIST, MenuStyle.RETRO -> panel?.let { layout ->
                val renderer = PanelRenderer(
                    layout = layout,
                    paints = samplePaints(itemColor, strokeWidth.toPx() / unit),
                    cornerRadius = if (style == MenuStyle.DOCK) HALF_BUTTON else PanelLayout.CORNER_DP,
                    hasLines = style == MenuStyle.RETRO
                )
                drawIntoCanvas { renderer.draw(it.nativeCanvas, center.x, center.y, scale = unit) }
                if (style != MenuStyle.RETRO) {
                    centers.forEach { drawPanelItem(itemColor, it, layout.cellWidth * unit, unit) }
                }
            }

            MenuStyle.CYBER -> centers.forEach { drawShape(fillColor, HALF_BUTTON * unit, it, ::cutCornerPath) }
            MenuStyle.HONEYCOMB -> centers.forEach { drawShape(fillColor, HALF_BUTTON * unit, it, ::hexagonPath) }
        }

        when (style) {
            MenuStyle.CYBER -> drawShape(ballColor, HALF_BALL * unit, center, ::cutCornerPath)
            MenuStyle.HONEYCOMB -> drawShape(ballColor, HALF_BALL * unit, center, ::hexagonPath)
            MenuStyle.LIST, MenuStyle.RETRO -> drawRoundedSquare(ballColor, HALF_BALL * unit, center, unit)
            else -> drawCircle(color = ballColor, radius = HALF_BALL * unit, center = center)
        }
    }
}

private fun samplePaints(itemColor: Color, lineWidth: Float) = PanelPaints(
    color = itemColor.copy(alpha = ITEM_ALPHA).toArgb(),
    lineColor = itemColor.toArgb(),
    borderWidth = lineWidth,
    lineWidth = lineWidth
)

private fun DrawScope.drawRoundedSquare(color: Color, halfSize: Float, center: Offset, unit: Float) {
    drawRoundRect(
        color = color,
        topLeft = center - Offset(halfSize, halfSize),
        size = Size(halfSize * 2f, halfSize * 2f),
        cornerRadius = CornerRadius(PanelLayout.CORNER_DP * unit)
    )
}

private fun DrawScope.drawPanelItem(color: Color, center: Offset, cellWidth: Float, unit: Float) {
    val start = center.x - cellWidth / 2f
    val iconX = start + HALF_BUTTON * unit
    drawCircle(color, SAMPLE_ICON_RADIUS * unit, Offset(iconX, center.y))

    val barStart = start + AppDefaults.MENU_SIZE * unit
    val barEnd = start + cellWidth - HALF_BUTTON * unit
    if (barEnd <= barStart) return
    drawLine(
        color = color,
        start = Offset(barStart, center.y),
        end = Offset(barEnd, center.y),
        strokeWidth = SAMPLE_ICON_RADIUS * unit,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawShape(
    color: Color,
    halfSize: Float,
    center: Offset,
    path: (centerX: Float, centerY: Float, size: Float) -> Path
) {
    drawPath(path(center.x, center.y, halfSize * 2f).asComposePath(), color)
}
