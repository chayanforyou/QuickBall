package io.github.chayanforyou.quickball.ui.screens.settings.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.chayanforyou.quickball.domain.models.MenuConnectorStyle
import io.github.chayanforyou.quickball.ui.components.drawConnectors
import io.github.chayanforyou.quickball.ui.floating.layout.FanLayout
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val TILE_COLUMNS = 3

// Sample fan drawn in each tile, in dp before scaling: 3 items, a bit
// further from the ball than the default so the connectors are easy to see
private const val SAMPLE_ITEM_COUNT = 3
private const val SAMPLE_BALL_SIZE = 45f
private const val SAMPLE_BUTTON_SIZE = 48f
private const val SAMPLE_RADIUS = 90f

// Icon stand-in drawn inside each circle when a sample shows a theme
private const val SAMPLE_ICON_FRACTION = 0.3f

private val SampleLayout = FanLayout.compute(
    count = SAMPLE_ITEM_COUNT,
    buttonSize = SAMPLE_BUTTON_SIZE,
    radius = SAMPLE_RADIUS,
    halfFab = SAMPLE_BALL_SIZE / 2f,
    density = 1f
)

private val RowPreviewStrokeWidth = 1.dp
private val SampleStrokeWidth = 1.5.dp

/**
 * Settings row: "Style" on the left, a picture of the selected style on the right.
 * Tapping it opens [ConnectorStyleBottomSheet] with every style.
 */
@Composable
fun ConnectorStyleRow(
    title: String,
    selectedStyleName: String,
    onReset: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val selectedStyle = MenuConnectorStyle.entries.find { it.name == selectedStyleName }
        ?: MenuConnectorStyle.DOTTED

    StyleRow(
        title = title,
        styleTitle = stringResource(selectedStyle.titleRes),
        onReset = onReset,
        onClick = onClick,
        modifier = modifier
    ) { sampleModifier ->
        ConnectorStyleSample(
            style = selectedStyle,
            connectorColor = colors.onSurface,
            itemColor = colors.onSurfaceVariant.copy(alpha = 0.55f),
            ballColor = colors.onSurface,
            strokeWidth = RowPreviewStrokeWidth,
            modifier = sampleModifier
        )
    }
}

/**
 * Bottom sheet with every connector style as a picture tile. Picking one closes the sheet.
 */
@Composable
fun ConnectorStyleBottomSheet(
    title: String,
    selectedStyleName: String,
    onStyleSelected: (MenuConnectorStyle) -> Unit,
    onDismissRequest: () -> Unit
) {
    StyleBottomSheet(title = title, onDismissRequest = onDismissRequest) {
        ConnectorStyleSelector(
            selectedStyleName = selectedStyleName,
            onStyleSelected = { style ->
                onStyleSelected(style)
                onDismissRequest()
            }
        )
    }
}

/**
 * Grid of tiles, each showing a small picture of a connector style with its name.
 */
@Composable
fun ConnectorStyleSelector(
    selectedStyleName: String,
    onStyleSelected: (MenuConnectorStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MenuConnectorStyle.entries.chunked(TILE_COLUMNS).forEach { rowStyles ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowStyles.forEach { style ->
                    ConnectorStyleTile(
                        style = style,
                        isSelected = style.name == selectedStyleName,
                        onClick = { onStyleSelected(style) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectorStyleTile(
    style: MenuConnectorStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    StyleTile(
        title = stringResource(style.titleRes),
        isSelected = isSelected,
        onClick = onClick,
        modifier = modifier
    ) { accent, sampleModifier ->
        ConnectorStyleSample(
            style = style,
            connectorColor = accent,
            itemColor = itemColor,
            ballColor = accent,
            modifier = sampleModifier
        )
    }
}

/**
 * The sample fan scaled to fit the tile, ball on the right as in the overlay.
 */
@Composable
fun ConnectorStyleSample(
    style: MenuConnectorStyle,
    connectorColor: Color,
    itemColor: Color,
    ballColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = SampleStrokeWidth,
    itemBorderColor: Color? = null,
    ballBorderColor: Color? = null,
    itemIconColor: Color? = null,
    ballIconColor: Color? = null
) {
    Canvas(modifier = modifier) {
        val halfBall = SAMPLE_BALL_SIZE / 2f
        val halfButton = SAMPLE_BUTTON_SIZE / 2f

        val reach = SampleLayout.offsets.maxOf { -it.first } + halfButton
        val halfHeight = max(SampleLayout.offsets.maxOf { abs(it.second) } + halfButton, halfBall)
        val fullWidth = reach + halfBall
        val unit = min(size.width / fullWidth, size.height / (halfHeight * 2f))

        val center = Offset(
            x = (size.width - fullWidth * unit) / 2f + reach * unit,
            y = size.height / 2f
        )

        drawConnectors(
            layout = SampleLayout,
            style = style,
            color = connectorColor,
            center = center,
            unit = unit,
            strokeWidth = strokeWidth.toPx(),
            halfBall = halfBall,
            halfButton = halfButton
        )

        val borderStroke = Stroke(width = strokeWidth.toPx())
        val iconRadius = halfButton * unit * SAMPLE_ICON_FRACTION

        SampleLayout.offsets.forEach { (offsetX, offsetY) ->
            val itemCenter = center + Offset(offsetX * unit, offsetY * unit)
            drawCircle(color = itemColor, radius = halfButton * unit, center = itemCenter)
            itemBorderColor?.let {
                drawCircle(it, radius = halfButton * unit - borderStroke.width / 2f, center = itemCenter, style = borderStroke)
            }
            itemIconColor?.let { drawCircle(it, radius = iconRadius, center = itemCenter) }
        }

        drawCircle(color = ballColor, radius = halfBall * unit, center = center)
        ballBorderColor?.let {
            drawCircle(it, radius = halfBall * unit - borderStroke.width / 2f, center = center, style = borderStroke)
        }
        ballIconColor?.let { drawCircle(it, radius = iconRadius, center = center) }
    }
}
