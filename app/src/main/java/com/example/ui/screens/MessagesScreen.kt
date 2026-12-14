package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.device.MessagingIntentLauncher
import com.example.ui.CorePilotViewModel
import com.example.ui.MessageAiState
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingBar
import com.example.ui.components.CockpitSectionHeader

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesScreen(
    viewModel: CorePilotViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recipient by viewModel.messageRecipient.collectAsStateWithLifecycle()
    val tone by viewModel.messageTone.collectAsStateWithLifecycle()
    val incoming by viewModel.messageIncoming.collectAsStateWithLifecycle()
    val intentContext by viewModel.messageContext.collectAsStateWithLifecycle()
    val body by viewModel.messageBody.collectAsStateWithLifecycle()
    val messageAiState by viewModel.messageAiState.collectAsStateWithLifecycle()
    val savedDrafts by viewModel.savedDrafts.collectAsStateWithLifecycle()

    val tones = remember { listOf("Friendly", "Professional", "Concise", "Casual", "Urgent") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Gemini Message Studio",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        OutlinedTextField(
                            value = recipient,
                            onValueChange = viewModel::updateMessageRecipient,
                            label = { Text("Recipient Name or Phone Number") },
                            placeholder = { Text("e.g. +91 98765 43210 or Alex") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_recipient_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tones.forEach { option ->
                                FilterChip(
                                    selected = tone == option,
                                    onClick = { viewModel.updateMessageTone(option) },
                                    label = { Text(option) },
                                    modifier = Modifier.testTag("tone_chip_$option")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = incoming,
                            onValueChange = viewModel::updateMessageIncoming,
                            label = { Text("Incoming Message to Reply To (Optional)") },
                            placeholder = { Text("Paste a received text or WhatsApp message…") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_incoming_input")
                        )

                        OutlinedTextField(
                            value = intentContext,
                            onValueChange = viewModel::updateMessageContext,
                            label = { Text("What do you want to say?") },
                            placeholder = { Text("e.g. Running 15 mins late, stuck in traffic") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_context_input")
                        )

                        Button(
                            onClick = { viewModel.generateMessageDraft() },
                            enabled = messageAiState !is MessageAiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("draft_with_gemini_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Draft & Generate Quick Replies")
                        }

                        AnimatedVisibility(visible = messageAiState !is MessageAiState.Idle) {
                            when (val state = messageAiState) {
                                MessageAiState.Idle -> Unit
                                MessageAiState.Loading -> AiLoadingBar("Crafting message & smart replies…")
                                is MessageAiState.Error -> AiErrorCard(state.message)
                                is MessageAiState.Success -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Quick Reply Variants (Tap to use)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            state.result.quickReplies.forEachIndexed { idx, reply ->
                                                AssistChip(
                                                    onClick = { viewModel.updateMessageBody(reply) },
                                                    label = { Text(reply) },
                                                    modifier = Modifier.testTag("quick_reply_chip_$idx")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Final Editable Message + Dispatch Bar
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ready to Dispatch",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row {
                                IconButton(
                                    onClick = {
                                        if (body.isNotBlank()) {
                                            MessagingIntentLauncher.copyToClipboard(
                                                context,
                                                "CorePilot Message",
                                                body
                                            )
                                            onShowMessage("Copied message to clipboard")
                                        }
                                    },
                                    modifier = Modifier.testTag("copy_message_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy message"
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.saveCurrentDraft() },
                                    modifier = Modifier.testTag("save_draft_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Save draft",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = body,
                            onValueChange = viewModel::updateMessageBody,
                            label = { Text("Message Body") },
                            placeholder = { Text("Drafted or custom message text…") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_final_body_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val launched = MessagingIntentLauncher.openSmsComposer(
                                        context,
                                        recipient,
                                        body
                                    )
                                    if (!launched) onShowMessage("No SMS app available")
                                },
                                enabled = body.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("send_sms_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("SMS")
                            }

                            FilledTonalButton(
                                onClick = {
                                    val launched = MessagingIntentLauncher.openWhatsAppOrShare(
                                        context,
                                        body
                                    )
                                    if (!launched) onShowMessage("Unable to open messaging app")
                                },
                                enabled = body.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("send_whatsapp_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("WhatsApp")
                            }

                            OutlinedButton(
                                onClick = {
                                    MessagingIntentLauncher.openShareSheet(context, body)
                                },
                                enabled = body.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("share_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share via apps",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Saved Drafts Section
            item {
                CockpitSectionHeader(
                    title = "Saved Drafts",
                    subtitle = "${savedDrafts.size} stored locally"
                )
            }

            if (savedDrafts.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = "No saved drafts yet. Tap the bookmark icon after drafting a message to keep reusable templates here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(savedDrafts, key = { it.id }) { draft ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append(draft.recipient.ifBlank { "No recipient" })
                                        append(" • ")
                                        append(draft.tone)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row {
                                    IconButton(
                                        onClick = { viewModel.loadDraft(draft) },
                                        modifier = Modifier.testTag("load_draft_${draft.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Load draft into composer",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteDraft(draft.id) },
                                        modifier = Modifier.testTag("delete_draft_${draft.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete draft",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = draft.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
