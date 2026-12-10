package ai.antigem.ui.agents

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.data.agent.ProviderApiProtocol
import ai.antigem.data.agent.ProviderPreset
import ai.antigem.data.agent.ProviderPresetCatalog
import ai.antigem.data.agent.ProviderRouterSync
import ai.antigem.data.agent.QuickProviderSyncReport
import ai.antigem.data.agent.QuickProviderSyncRequest
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.domain.model.AgentKind
import ai.antigem.theme.QuotaGreen
import ai.antigem.ui.components.label
import kotlinx.coroutines.launch

/**
 * 1-click Zero-Setup Multi-Provider & Free-Tier Model Router sheet.
 *
 * Lets the user pick a preset (OpenRouter, Gemini, DeepSeek, Groq, Anthropic, OpenAI,
 * Local Ollama, or Custom), paste an API key (or toggle No Key / Local), and sync
 * directly into OpenCode, DeepSeek Harness, Claude Code, and Codex.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickProviderSetupSheet(
    authPreferences: AuthPreferences,
    onSynced: (QuickProviderSyncReport) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialPreset = remember {
        ProviderRouterSync.lastPresetId(context)?.let { ProviderPresetCatalog.findById(it) }
            ?: ProviderPresetCatalog.presets.first()
    }
    var selectedPreset by remember { mutableStateOf(initialPreset) }
    var customName by remember { mutableStateOf(initialPreset.name) }
    var baseUrl by remember {
        mutableStateOf(
            if (initialPreset.id == ProviderRouterSync.lastPresetId(context)) {
                ProviderRouterSync.lastBaseUrl(context) ?: initialPreset.baseUrl
            } else {
                initialPreset.baseUrl
            }
        )
    }
    var apiKey by remember { mutableStateOf("") }
    var showApiKey by remember { mutableStateOf(false) }
    var noKeyLocal by remember { mutableStateOf(!initialPreset.requiresApiKey) }
    var selectedModelId by remember {
        mutableStateOf(
            ProviderRouterSync.lastModelId(context)?.takeIf {
                initialPreset.id == ProviderRouterSync.lastPresetId(context)
            } ?: initialPreset.recommendedModels.firstOrNull()?.id.orEmpty()
        )
    }

    var syncTargets by remember(selectedPreset) {
        mutableStateOf(
            buildSet {
                add(AgentKind.OPENCODE)
                add(AgentKind.DSH)
                if (selectedPreset.protocol == ProviderApiProtocol.ANTHROPIC) add(AgentKind.CLAUDE)
                if (selectedPreset.protocol == ProviderApiProtocol.OPENAI_CHAT ||
                    selectedPreset.protocol == ProviderApiProtocol.OPENAI_RESPONSES
                ) {
                    add(AgentKind.CODEX)
                }
            }
        )
    }

    var isSyncing by remember { mutableStateOf(false) }
    var syncReport by remember { mutableStateOf<QuickProviderSyncReport?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun selectPreset(preset: ProviderPreset) {
        selectedPreset = preset
        customName = preset.name
        baseUrl = preset.baseUrl
        noKeyLocal = !preset.requiresApiKey
        selectedModelId = preset.recommendedModels.firstOrNull()?.id.orEmpty()
        validationError = null
        syncReport = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Add Provider / Free Tier",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Configure once and sync to your active coding agents",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Provider Preset Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderPresetCatalog.presets.forEach { preset ->
                    val isSelected = preset.id == selectedPreset.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectPreset(preset) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(preset.name)
                                if (preset.isFreeTierFriendly) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = QuotaGreen.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "Free",
                                            fontSize = 10.sp,
                                            color = QuotaGreen,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // Preset description + signup link
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedPreset.name,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Text(
                            text = selectedPreset.tagline,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedPreset.apiKeySignupUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(selectedPreset.apiKeySignupUrl))
                                    )
                                }
                            }
                        ) {
                            Text("Get Key", fontSize = 12.sp)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (selectedPreset.id == "custom") {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Provider Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2. Endpoint Base URL
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Base URL") },
                singleLine = true,
                enabled = selectedPreset.isEditableBaseUrl,
                modifier = Modifier.fillMaxWidth()
            )

            // 3. API Key / Local No-Key Toggle
            if (!selectedPreset.requiresApiKey) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("No Key / Local Endpoint", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Skip API key for local Ollama or unauthenticated LAN servers",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = noKeyLocal,
                        onCheckedChange = { noKeyLocal = it }
                    )
                }
            }

            if (!noKeyLocal) {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        validationError = null
                    },
                    label = { Text("API Key") },
                    placeholder = { Text("Paste key (e.g. sk-..., AIza..., gsk_...)") },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showApiKey) "Hide key" else "Show key"
                            )
                        }
                    },
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. Recommended Models + Custom Model ID
            if (selectedPreset.recommendedModels.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Recommended Models",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedPreset.recommendedModels.forEach { model ->
                            FilterChip(
                                selected = selectedModelId == model.id,
                                onClick = { selectedModelId = model.id },
                                label = {
                                    Text(
                                        text = if (model.isFree) "${model.displayName} • Free" else model.displayName,
                                        fontSize = 12.sp
                                    )
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = selectedModelId,
                onValueChange = { selectedModelId = it },
                label = { Text("Default Model ID") },
                placeholder = { Text("e.g. qwen/qwen3-coder:free") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 5. Target Harnesses
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sync to Agent Harnesses",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val compatibleAgents = listOfNotNull(
                        AgentKind.OPENCODE,
                        AgentKind.DSH,
                        if (selectedPreset.protocol == ProviderApiProtocol.ANTHROPIC) AgentKind.CLAUDE else null,
                        if (selectedPreset.protocol == ProviderApiProtocol.OPENAI_CHAT ||
                            selectedPreset.protocol == ProviderApiProtocol.OPENAI_RESPONSES
                        ) AgentKind.CODEX else null
                    )
                    compatibleAgents.forEach { kind ->
                        val active = kind in syncTargets
                        FilterChip(
                            selected = active,
                            onClick = {
                                syncTargets = if (active && syncTargets.size > 1) syncTargets - kind else syncTargets + kind
                            },
                            label = { Text(kind.label(), fontSize = 12.sp) }
                        )
                    }
                }
            }

            validationError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }

            syncReport?.let { report ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (report.anySucceeded) QuotaGreen.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (report.syncedAgents.isNotEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = QuotaGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Synced to: ${report.syncedAgents.joinToString { it.label() }}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        report.errors.forEach { (agent, msg) ->
                            Text(
                                text = "${agent.label()}: $msg",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        val trimmedUrl = baseUrl.trim()
                        if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                            validationError = "Enter a valid http:// or https:// base URL."
                            return@Button
                        }
                        if (!noKeyLocal && selectedPreset.requiresApiKey && apiKey.isBlank()) {
                            validationError = "Paste an API key for ${selectedPreset.name}."
                            return@Button
                        }
                        validationError = null
                        isSyncing = true
                        scope.launch {
                            val report = ProviderRouterSync.saveAndSync(
                                context = context,
                                authPreferences = authPreferences,
                                request = QuickProviderSyncRequest(
                                    preset = selectedPreset,
                                    baseUrl = trimmedUrl,
                                    apiKey = if (noKeyLocal) "" else apiKey,
                                    defaultModelId = selectedModelId,
                                    customName = customName,
                                    targetAgents = syncTargets
                                )
                            )
                            isSyncing = false
                            syncReport = report
                            onSynced(report)
                        }
                    },
                    enabled = !isSyncing,
                    modifier = Modifier.weight(1.6f)
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (isSyncing) "Syncing..." else "Save & Sync to Agents")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
