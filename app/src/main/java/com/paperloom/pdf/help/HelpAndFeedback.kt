/** Local help answers and an opt-in feedback email draft. */
package com.paperloom.pdf.help

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.batch.BatchScaffold
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.serialization.Serializable

/** Opens the Help and FAQ page. */
@Serializable
internal data object HelpRoute

/** Opens Send feedback. */
@Serializable
internal data object FeedbackRoute

/** Expandable answers for the app's Files, privacy, password, font, purchase and merge workflows. */
@Composable
internal fun HelpScreen(onBack: () -> Unit, onFeedback: () -> Unit, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable { mutableStateOf<Int?>(null) }
    BatchScaffold(R.string.batch_d_faq, onBack, modifier) {
        for ((title, answer) in FAQ) {
            val open = expanded == title
            FaqRow(title, answer, open) { expanded = if (open) null else title }
        }
        PrimaryButton(
            stringResource(R.string.batch_d_feedback), onFeedback, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FaqRow(title: Int, answer: Int, open: Boolean, select: () -> Unit) {
    val spacing = PaperloomTheme.spacing
    Surface(
        color = PaperloomTheme.colors.surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(PaperloomTheme.radii.md)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                stringResource(title),
                modifier = Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
                    .debouncedClickable(
                        onClickLabel = stringResource(if (open) R.string.batch_d_collapse else R.string.batch_d_expand),
                        role = Role.Button,
                        onClick = select
                    ).padding(spacing.md),
                style = PaperloomTheme.typography.titleMedium
            )
            if (open) Text(stringResource(answer), modifier = Modifier.padding(start = spacing.md, bottom = spacing.md))
        }
    }
}

/** Holds the draft and manually picked image only in the active screen's memory. */
@HiltViewModel
internal class FeedbackViewModel @Inject constructor() : ViewModel() {
    /** User-entered feedback, never part of navigation or saved state. */
    var message by mutableStateOf("")
        private set

    /** A user-picked screenshot URI for the current draft. */
    var attachment by mutableStateOf<Uri?>(null)
        private set

    /** Limits the draft to a size practical for the email handoff. */
    fun edit(value: String) {
        message = value.take(MAX_FEEDBACK)
    }

    /** Replaces or removes the selected attachment. */
    fun attach(uri: Uri?) {
        attachment = uri
    }
}

/** Prepares an email without a recipient and leaves sending to the user’s app. */
@Composable
internal fun FeedbackScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    model: FeedbackViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var topic by rememberSaveable { mutableStateOf(FeedbackTopic.Other) }
    var withDevice by rememberSaveable { mutableStateOf(false) }
    var launchFailed by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.attach(uri)
    }
    BatchScaffold(R.string.batch_d_feedback, onBack, modifier) {
        FeedbackTopics(topic) { topic = it }
        OutlinedTextField(
            value = model.message,
            onValueChange = model::edit,
            label = { Text(stringResource(R.string.batch_d_message)) },
            minLines = MESSAGE_LINES,
            modifier = Modifier.fillMaxWidth()
        )
        FeedbackAttachment(
            attached = model.attachment != null,
            pick = {
                try {
                    picker.launch(arrayOf("image/*"))
                } catch (_: ActivityNotFoundException) {
                    launchFailed = true
                }
            },
            clear = { model.attach(null) }
        )
        FeedbackDeviceToggle(withDevice) { withDevice = it }
        Text(stringResource(R.string.batch_d_feedback_privacy))
        if (launchFailed) Text(stringResource(R.string.batch_d_feedback_no_app), color = PaperloomTheme.colors.error)
        val subject = stringResource(R.string.batch_d_feedback_subject, stringResource(topic.label))
        PrimaryButton(
            stringResource(R.string.batch_d_open_email),
            {
                val body = model.message.trim()
                val complete = if (withDevice) "$body\n\n${context.deviceLine()}" else body
                launchFailed = !openDraft(context, subject, complete, model.attachment)
            },
            enabled = model.message.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FeedbackTopics(topic: FeedbackTopic, select: (FeedbackTopic) -> Unit) {
    Text(stringResource(R.string.batch_d_topic), style = PaperloomTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        for (option in FeedbackTopic.entries) {
            FilterChip(topic == option, { select(option) }, label = { Text(stringResource(option.label)) })
        }
    }
}

@Composable
private fun FeedbackAttachment(attached: Boolean, pick: () -> Unit, clear: () -> Unit) {
    if (attached) {
        Text(stringResource(R.string.batch_d_image_attached))
        TextButton(onClick = clear) { Text(stringResource(R.string.batch_d_remove_image)) }
    } else {
        SecondaryButton(stringResource(R.string.batch_d_attach_image), pick)
    }
}

@Composable
private fun FeedbackDeviceToggle(withDevice: Boolean, select: (Boolean) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Row(
        Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
            .toggleable(withDevice, role = Role.Checkbox, onValueChange = select),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(withDevice, onCheckedChange = null)
        Column {
            Text(stringResource(R.string.batch_d_include_device))
            Text(stringResource(R.string.batch_d_device_explanation))
        }
    }
}

private fun openDraft(context: Context, subject: String, body: String, attachment: Uri?): Boolean {
    val email = if (attachment == null) {
        val address = Uri.parse("mailto:?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
        Intent(Intent.ACTION_SENDTO, address)
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            selector = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, attachment)
            clipData = ClipData.newRawUri(context.getString(R.string.batch_d_image_attached), attachment)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    return try {
        context.startActivity(Intent.createChooser(email, context.getString(R.string.batch_d_open_email)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

private fun Context.deviceLine(): String =
    getString(
        R.string.batch_d_device_line, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, BuildConfig.VERSION_NAME
    )

private enum class FeedbackTopic(val label: Int) {
    Bug(R.string.batch_d_bug), Idea(R.string.batch_d_idea), Other(R.string.batch_d_other)
}

private val FAQ = listOf(
    R.string.batch_d_faq_whatsapp to R.string.batch_d_answer_whatsapp,
    R.string.batch_d_faq_privacy to R.string.batch_d_answer_privacy,
    R.string.batch_d_faq_password to R.string.batch_d_answer_password,
    R.string.batch_d_faq_hindi to R.string.batch_d_answer_hindi,
    R.string.batch_d_faq_purchase to R.string.batch_d_answer_purchase,
    R.string.batch_d_faq_merge to R.string.batch_d_answer_merge
)
private const val MAX_FEEDBACK = 3000
private const val MESSAGE_LINES = 5
