package com.dynoapps.currencies.ui.compose

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.dynoapps.currencies.ui.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The app's top bar: [title], a back button and optional [actions]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatesTopAppBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { BackButton(onBack) },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}

/** The back button of a top bar. */
@Composable
fun BackButton(onClick: () -> Unit) = BarAction(Res.drawable.ic_arrow_back, stringResource(Res.string.back), onClick)

/** An icon button for an action in a top bar or toolbar. */
@Composable
fun BarAction(icon: DrawableResource, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(icon), contentDescription = label)
    }
}

@Preview
@Composable
private fun RatesTopAppBarPreview() = RatesTheme {
    RatesTopAppBar(title = "Alarms", onBack = {}) {
        BarAction(Res.drawable.ic_sources, "Sources") {}
    }
}
