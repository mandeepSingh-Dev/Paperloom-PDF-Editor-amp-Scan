/**
 * Large-title header of the tab screens (`core:ui`, component, P4K.2; canvas `Files`, `Tools`,
 * `Settings`).
 *
 * A big display-font title on the left and up to a few outlined icon buttons on the right
 * (search, sort). Scrolls away with the content, unlike [AppTopBar], which pinned screens with a
 * back arrow use.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Tab screen header.
 *
 * @param title screen title ("Files"); announced as a heading.
 * @param modifier position; the caller adds status-bar insets.
 * @param actions trailing buttons, normally [AppIconButton] with [IconButtonStyle.Outlined].
 */
@Composable
fun ScreenTitleBar(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    val spacing = PaperloomTheme.spacing
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Text(
            text = title,
            style = PaperloomTheme.typography.headlineLarge,
            color = PaperloomTheme.colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        actions()
    }
}

@PreviewLightDark
@Composable
private fun ScreenTitleBarPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            ScreenTitleBar(title = "Files") {
                AppIconButton(
                    icon = painterResource(R.drawable.ic_search),
                    contentDescription = "Search files",
                    onClick = {},
                    style = IconButtonStyle.Outlined
                )
                AppIconButton(
                    icon = painterResource(R.drawable.ic_sort),
                    contentDescription = "Sort and filter",
                    onClick = {},
                    style = IconButtonStyle.Outlined
                )
            }
        }
    }
}
