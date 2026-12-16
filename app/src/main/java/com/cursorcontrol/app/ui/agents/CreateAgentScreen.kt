package com.cursorcontrol.app.ui.agents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAgentScreen(
    state: CreateAgentUiState,
    onUpdate: ((CreateAgentUiState) -> CreateAgentUiState) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
) {
    LaunchedEffect(state.createdAgentId) {
        state.createdAgentId?.let(onCreated)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New agent") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.prompt,
                onValueChange = { value -> onUpdate { it.copy(prompt = value) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                label = { Text("Prompt") },
                enabled = !state.isSubmitting,
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = { value -> onUpdate { it.copy(name = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Name (optional)") },
                singleLine = true,
                enabled = !state.isSubmitting,
            )
            OutlinedTextField(
                value = state.repoUrl,
                onValueChange = { value -> onUpdate { it.copy(repoUrl = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Repo URL (optional)") },
                singleLine = true,
                enabled = !state.isSubmitting,
            )
            OutlinedTextField(
                value = state.startingRef,
                onValueChange = { value -> onUpdate { it.copy(startingRef = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Starting ref") },
                singleLine = true,
                enabled = !state.isSubmitting && state.repoUrl.isNotBlank(),
            )
            OutlinedTextField(
                value = state.modelId,
                onValueChange = { value -> onUpdate { it.copy(modelId = value) } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Model id (optional)") },
                placeholder = { Text("composer-2") },
                singleLine = true,
                enabled = !state.isSubmitting,
            )

            Text("Execution target", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.envTarget == EnvTarget.CLOUD,
                    onClick = { onUpdate { it.copy(envTarget = EnvTarget.CLOUD) } },
                    label = { Text("Cloud") },
                    enabled = !state.isSubmitting,
                )
                FilterChip(
                    selected = state.envTarget == EnvTarget.MACHINE,
                    onClick = { onUpdate { it.copy(envTarget = EnvTarget.MACHINE) } },
                    label = { Text("My Machine") },
                    enabled = !state.isSubmitting,
                )
            }
            if (state.envTarget == EnvTarget.MACHINE) {
                OutlinedTextField(
                    value = state.machineName,
                    onValueChange = { value -> onUpdate { it.copy(machineName = value) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Machine name") },
                    singleLine = true,
                    enabled = !state.isSubmitting,
                )
                Text(
                    text = "Use the machine name shown in Cursor desktop / dashboard for your worker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = state.autoCreatePr,
                    onCheckedChange = { checked -> onUpdate { it.copy(autoCreatePr = checked) } },
                    enabled = !state.isSubmitting,
                )
                Text("Auto-create PR")
            }

            if (state.error != null) {
                Text(state.error, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onSubmit,
                enabled = !state.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.isSubmitting) "Creating…" else "Create agent")
            }
        }
    }
}
