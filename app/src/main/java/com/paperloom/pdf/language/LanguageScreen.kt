/** Language settings destination with explicit English, Hindi and system choices. */
package com.paperloom.pdf.language

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.paperloom.pdf.R
import com.paperloom.pdf.batch.BatchScaffold
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.serialization.Serializable

/** Opens the app's language choices. */
@Serializable
internal data object LanguageRoute

/** Presents only the languages currently localized in Paperloom. */
@Composable
internal fun LanguageScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val spacing = PaperloomTheme.spacing
    var selected by remember(context) { mutableStateOf(AppLanguages.selected(context)) }
    BatchScaffold(R.string.settings_language, onBack, modifier) {
        Column(Modifier.selectableGroup()) {
            for (choice in AppLanguage.entries) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
                        .selectable(choice == selected, role = Role.RadioButton, onClick = {
                            selected = choice
                            if (AppLanguages.select(context, choice)) context.activity()?.recreate()
                        }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md)
                ) {
                    RadioButton(choice == selected, onClick = null)
                    Text(stringResource(choice.label))
                }
            }
        }
    }
}

/** Label for the Settings summary as well as the selected row. */
internal val AppLanguage.label: Int
    get() = when (this) {
        AppLanguage.System -> R.string.settings_system
        AppLanguage.English -> R.string.settings_english
        AppLanguage.Hindi -> R.string.batch_d_hindi
    }

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
