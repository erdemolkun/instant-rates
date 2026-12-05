package dynoapps.exchange_rates

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * A screen at the nine window sizes the testing guidance asks for: compact, medium and expanded
 * widths (400, 610, 900 dp) by short, medium and tall heights (400, 500, 1000 dp).
 */
@Preview(name = "w400-h400", widthDp = 400, heightDp = 400, showBackground = true)
@Preview(name = "w400-h500", widthDp = 400, heightDp = 500, showBackground = true)
@Preview(name = "w400-h1000", widthDp = 400, heightDp = 1000, showBackground = true)
@Preview(name = "w610-h400", widthDp = 610, heightDp = 400, showBackground = true)
@Preview(name = "w610-h500", widthDp = 610, heightDp = 500, showBackground = true)
@Preview(name = "w610-h1000", widthDp = 610, heightDp = 1000, showBackground = true)
@Preview(name = "w900-h400", widthDp = 900, heightDp = 400, showBackground = true)
@Preview(name = "w900-h500", widthDp = 900, heightDp = 500, showBackground = true)
@Preview(name = "w900-h1000", widthDp = 900, heightDp = 1000, showBackground = true)
annotation class ScreenSizes

/** A phone-sized screen in the dark theme and with a large font. */
@Preview(
    name = "dark",
    widthDp = 400,
    heightDp = 500,
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "font150", widthDp = 400, heightDp = 500, showBackground = true, fontScale = 1.5f)
annotation class ScreenVariants

/** A component in the light and dark themes and with a large font. */
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL)
@Preview(name = "font150", showBackground = true, fontScale = 1.5f)
annotation class ComponentVariants
