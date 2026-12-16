package io.github.mikejhill.activityworkbench.feature.common

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Tone of a [Badge]. */
public enum class BadgeTone {
    NEUTRAL,
    GOOD,
    WARNING,
}

/** A small rounded label, such as "Exported" or "Launcher". */
@Composable
public fun Badge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.NEUTRAL,
) {
    val colors = MaterialTheme.colorScheme
    val (container: Color, content: Color) =
        when (tone) {
            BadgeTone.NEUTRAL -> colors.surfaceVariant to colors.onSurfaceVariant
            BadgeTone.GOOD -> colors.primaryContainer to colors.onPrimaryContainer
            BadgeTone.WARNING -> colors.tertiaryContainer to colors.onTertiaryContainer
        }
    Surface(modifier = modifier, color = container, contentColor = content, shape = RoundedCornerShape(6.dp)) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
