package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.device.YouTubeIntentLauncher
import com.example.ui.CorePilotViewModel
import com.example.ui.YouTubeAiState
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingBar
import com.example.ui.components.CockpitSectionHeader

@Composable
fun YouTubeScreen(
    viewModel: CorePilotViewModel,
    onAskEngineer: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val queryInput by viewModel.youtubeQuery.collectAsStateWithLifecycle()
    val youtubeAiState by viewModel.youtubeAiState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.savedBookmarks.collectAsStateWithLifecycle()

    val detectedVideoId = remember(queryInput) {
        YouTubeIntentLauncher.extractVideoId(queryInput)
    }

    val starterTopics = remember {
        listOf(
            "Jetpack Compose State & Flow",
            "Snapdragon 665 architecture",
            "ESP32 & Embedded C SPI tutorial",
            "Lo-fi coding focus music"
        )
    }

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
                                imageVector = Icons.Rounded.SmartDisplay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "YouTube Learning & Media Hub",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        OutlinedTextField(
                            value = queryInput,
                            onValueChange = viewModel::updateYouTubeQuery,
                            label = { Text("Search topic or paste YouTube URL") },
                            placeholder = { Text("e.g. Kotlin Coroutines or https://youtu.be/...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { viewModel.planYouTubeSearch() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("youtube_query_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.planYouTubeSearch() },
                                enabled = queryInput.isNotBlank() && youtubeAiState !is YouTubeAiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("youtube_plan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Gemini Plan")
                            }

                            FilledTonalButton(
                                onClick = {
                                    val launched = if (detectedVideoId != null) {
                                        YouTubeIntentLauncher.openYouTubeVideo(context, queryInput)
                                    } else {
                                        YouTubeIntentLauncher.openYouTubeSearch(context, queryInput)
                                    }
                                    if (!launched) onShowMessage("Unable to open YouTube")
                                },
                                enabled = queryInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("youtube_open_direct_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(if (detectedVideoId != null) "Play Video" else "Open YouTube")
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            starterTopics.forEachIndexed { idx, topic ->
                                AssistChip(
                                    onClick = { viewModel.planYouTubeSearch(topic) },
                                    label = { Text(topic) },
                                    modifier = Modifier.testTag("youtube_starter_chip_$idx")
                                )
                            }
                        }
                    }
                }
            }

            // Detected Video URL card
            if (detectedVideoId != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "YouTube Video ID Detected: $detectedVideoId",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        YouTubeIntentLauncher.openYouTubeVideo(context, detectedVideoId)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_detected_video_button")
                                ) {
                                    Text("Launch Video")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onAskEngineer(
                                            "Help me study and break down technical concepts from this YouTube video link: $queryInput"
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("study_detected_video_button")
                                ) {
                                    Text("Study in Lab")
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.saveYouTubeBookmark(
                                            title = "Video $detectedVideoId",
                                            queryOrUrl = queryInput,
                                            category = "Video"
                                        )
                                    },
                                    modifier = Modifier.testTag("bookmark_detected_video_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Bookmark video",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Gemini Discovery Plan Output
            item {
                AnimatedVisibility(visible = youtubeAiState !is YouTubeAiState.Idle) {
                    when (val state = youtubeAiState) {
                        YouTubeAiState.Idle -> Unit
                        YouTubeAiState.Loading -> AiLoadingBar("Architecting YouTube queries & study guide…")
                        is YouTubeAiState.Error -> AiErrorCard(state.message)
                        is YouTubeAiState.Success -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Gemini Watch & Study Guide",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = state.result.studySummary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (state.result.keyConcepts.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            state.result.keyConcepts.forEach { concept ->
                                                Row(
                                                    verticalAlignment = Alignment.Top,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircleOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = concept,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                state.result.suggestions.forEachIndexed { idx, suggestion ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = suggestion.categoryTag.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                                Text(
                                                    text = suggestion.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = suggestion.searchQuery,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    viewModel.saveYouTubeBookmark(
                                                        title = suggestion.title,
                                                        queryOrUrl = suggestion.searchQuery,
                                                        category = suggestion.categoryTag
                                                    )
                                                },
                                                modifier = Modifier.testTag("bookmark_yt_suggestion_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.BookmarkAdd,
                                                    contentDescription = "Save bookmark",
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    val ok = YouTubeIntentLauncher.openYouTubeSearch(
                                                        context,
                                                        suggestion.searchQuery
                                                    )
                                                    if (!ok) onShowMessage("Unable to open YouTube")
                                                },
                                                modifier = Modifier.testTag("watch_yt_suggestion_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.size(4.dp))
                                                Text("Watch")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bookmarks
            item {
                CockpitSectionHeader(
                    title = "Saved YouTube Queue",
                    subtitle = "${bookmarks.size} saved topics & videos"
                )
            }

            if (bookmarks.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = "Bookmark curated YouTube searches or pasted video links to build your engineering & learning queue.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(bookmarks, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.queryOrUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (item.isDirectVideo) {
                                        YouTubeIntentLauncher.openYouTubeVideo(context, item.queryOrUrl)
                                    } else {
                                        YouTubeIntentLauncher.openYouTubeSearch(context, item.queryOrUrl)
                                    }
                                },
                                modifier = Modifier.testTag("launch_bookmark_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Launch YouTube bookmark",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteYouTubeBookmark(item.id) },
                                modifier = Modifier.testTag("delete_bookmark_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove bookmark",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
