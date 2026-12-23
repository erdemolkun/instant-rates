package dynoapps.exchange_rates.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dynoapps.exchange_rates.data.SourceColor

/**
 * A dot in a source's [color], next to its name. The colours suit chart lines, but some are too
 * light for the name itself.
 */
@Composable
fun SourceDot(color: SourceColor, modifier: Modifier = Modifier) {
    Spacer(modifier.size(10.dp).background(RatesTheme.color(color), CircleShape))
}
