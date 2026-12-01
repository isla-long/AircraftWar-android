package edu.hitsz.aircraftwar.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import edu.hitsz.aircraftwar.ui.theme.MonoPalette

@Composable
internal fun MonoActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f),
        label = "button scale"
    )

    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 54.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = CircleShape,
        interactionSource = interactionSource,
        content = content
    )
}

internal val MonoBorder = BorderStroke(1.dp, MonoPalette.BorderGray)

@Composable
internal fun monoFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MonoPalette.PureWhite,
    unfocusedContainerColor = MonoPalette.PureWhite,
    unfocusedBorderColor = MonoPalette.BorderGray
)
