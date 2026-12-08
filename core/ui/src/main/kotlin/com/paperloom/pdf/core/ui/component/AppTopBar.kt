/**
 * Screen top bar (`core:ui`, component, P3.2, ADR-009 §3).
 *
 * Title, optional back arrow and trailing actions (`AppIconButton`s). Colours come from the
 * theme so the bar blends into the screen background in both themes.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Top app bar.
 *
 * @param title screen title; one line, ellipsized.
 * @param modifier position (the bar handles status-bar insets itself).
 * @param onBack shows a back arrow that calls this when set; no arrow when null (tab roots).
 * @param actions trailing icon buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = PaperloomTheme.colors
    TopAppBar(
        title = {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = PaperloomTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.cd_navigate_back),
                    onClick = onBack
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            scrolledContainerColor = colors.surface,
            titleContentColor = colors.content,
            navigationIconContentColor = colors.content,
            actionIconContentColor = colors.content
        )
    )
}

@PreviewLightDark
@Composable
private fun AppTopBarPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            AppTopBar(title = "Merge PDFs", onBack = {}) {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_more_vert),
                    contentDescription = "More",
                    onClick = {}
                )
            }
        }
    }
}
