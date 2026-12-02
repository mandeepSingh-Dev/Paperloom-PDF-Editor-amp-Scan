/**
 * Rounded search box (`core:ui`, component, P4K.4; canvas `Tools`, `Search`).
 *
 * White field with a hairline border, a leading search icon, placeholder text and a clear button
 * once something is typed. Stateless: the screen holds the query in its `UiState`.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Search field.
 *
 * @param query current text.
 * @param onQueryChange called on every edit.
 * @param placeholder hint shown while empty ("Search 60+ tools"); also the field's TalkBack label.
 * @param modifier position; fills the width.
 * @param onSearch called when the keyboard's search key is pressed; the screen may ignore it when
 *   results update as you type.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {}
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(PaperloomTheme.sizes.searchFieldHeight)
            .background(colors.surface, shape)
            .border(PaperloomTheme.sizes.border, colors.outline, shape)
            .padding(start = spacing.md, end = spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm - spacing.xxs / 2)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = colors.contentMuted,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm + spacing.xxs / 2)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = PaperloomTheme.typography.bodyLarge,
                    color = colors.contentMuted,
                    maxLines = 1
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = PaperloomTheme.typography.bodyLarge.copy(color = colors.content),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = placeholder }
            )
        }
        if (query.isNotEmpty()) {
            AppIconButton(
                icon = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.cd_clear_search),
                onClick = { onQueryChange("") },
                tint = colors.contentMuted
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SearchFieldPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            SearchField(
                query = "",
                onQueryChange = {},
                placeholder = "Search 60+ tools",
                modifier = Modifier.padding(PaperloomTheme.spacing.md)
            )
        }
    }
}
