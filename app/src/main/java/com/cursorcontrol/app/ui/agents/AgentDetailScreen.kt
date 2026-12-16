package com.cursorcontrol.app.ui.agents

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.cursorcontrol.app.data.ChatLine
import com.cursorcontrol.app.data.ChatLineKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentDetailScreen(
    state: AgentDetailUiState,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: (steer: Boolean) -> Unit,
    onCancel: () -> Unit,
    onArchive: () -> Unit,
    onReload: () -> Unit,
) {
    val listState = rememberLazyListState()
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) {
            listState.animateScrollToItem(state.lines.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.agent?.name ?: "Agent",
                            maxLines = 1,
                        )
                        Text(
                            text = buildString {
                                append(state.runStatus ?: state.agent?.status ?: "…")
                                if (state.isStreaming) append(" · live")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = onCancel,
                        enabled = !state.isCancelling,
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Cancel run")
                    }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Reload") },
                            onClick = {
                                menuOpen = false
                                onReload()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Archive agent") },
                            onClick = {
                                menuOpen = false
                                onArchive()
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
                else -> {
                    if (state.error != null) {
                        Text(
                            text = state.error,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.lines, key = { it.id }) { line ->
                            ChatBubble(line)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            ) {
                OutlinedTextField(
                    value = state.draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Follow-up or steer…") },
                    minLines = 2,
                    maxLines = 5,
                    enabled = !state.isSending,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onSend(true) },
                        enabled = !state.isSending && state.draft.isNotBlank(),
                    ) {
                        Text("Steer")
                    }
                    Spacer(Modifier.weight(1f))
                    FilledIconButton(
                        onClick = { onSend(false) },
                        enabled = !state.isSending && state.draft.isNotBlank(),
                    ) {
                        if (state.isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.height(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(line: ChatLine) {
    val alignEnd = line.kind == ChatLineKind.USER
    val background = when (line.kind) {
        ChatLineKind.USER -> MaterialTheme.colorScheme.primary
        ChatLineKind.ASSISTANT -> MaterialTheme.colorScheme.surfaceVariant
        ChatLineKind.THINKING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ChatLineKind.TOOL -> MaterialTheme.colorScheme.secondaryContainer
        ChatLineKind.SYSTEM -> MaterialTheme.colorScheme.surface
        ChatLineKind.ERROR -> MaterialTheme.colorScheme.errorContainer
    }
    val content = when (line.kind) {
        ChatLineKind.USER -> MaterialTheme.colorScheme.onPrimary
        ChatLineKind.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(background)
                .padding(12.dp),
        ) {
            if (line.kind != ChatLineKind.USER && line.kind != ChatLineKind.ASSISTANT) {
                Text(
                    text = line.kind.name.lowercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = content.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(text = line.text, color = content, style = MaterialTheme.typography.bodyMedium)
            if (!line.meta.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = line.meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = content.copy(alpha = 0.65f),
                )
            }
        }
    }
}
