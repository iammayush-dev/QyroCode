package ai.antigem.data.agent

import android.content.Context
import ai.antigem.data.agent.claude.ClaudeBridgeClient
import ai.antigem.data.agent.claude.ClaudeProvider
import ai.antigem.data.agent.claude.ClaudeProviderModel
import ai.antigem.data.agent.codex.CodexBridgeClient
import ai.antigem.data.agent.codex.CodexProvider
import ai.antigem.data.agent.codex.CodexProviderModel
import ai.antigem.data.agent.dsh.DshBridgeClient
import ai.antigem.data.agent.dsh.DshCustomModel
import ai.antigem.data.agent.dsh.DshCustomProvider
import ai.antigem.data.agent.dsh.DshJson
import ai.antigem.data.agent.opencode.OpenCodeBridgeClient
import ai.antigem.data.agent.opencode.OpenCodeCustomModel
import ai.antigem.data.agent.opencode.OpenCodeCustomProvider
import ai.antigem.data.preferences.AuthPreferences
import ai.antigem.domain.model.AgentKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class QuickProviderSyncRequest(
    val preset: ProviderPreset,
    val baseUrl: String,
    val apiKey: String,
    val defaultModelId: String,
    val customName: String = preset.name,
    val targetAgents: Set<AgentKind> = setOf(AgentKind.OPENCODE, AgentKind.DSH, AgentKind.CLAUDE, AgentKind.CODEX)
)

data class QuickProviderSyncReport(
    val syncedAgents: List<AgentKind>,
    val errors: Map<AgentKind, String>
) {
    val anySucceeded: Boolean get() = syncedAgents.isNotEmpty()
}

/**
 * Stores the user's last quick-configured provider and pushes it into the active
 * `agy_ide_bridge` agent harnesses (OpenCode, DeepSeek Harness, Claude Code, Codex).
 */
object ProviderRouterSync {
    private const val PREFS = "qyro_provider_router"
    private const val KEY_PRESET_ID = "last_preset_id"
    private const val KEY_BASE_URL = "last_base_url"
    private const val KEY_MODEL_ID = "last_model_id"

    fun lastPresetId(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_PRESET_ID, null)

    fun lastBaseUrl(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_BASE_URL, null)

    fun lastModelId(context: Context): String? =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODEL_ID, null)

    suspend fun saveAndSync(
        context: Context,
        authPreferences: AuthPreferences,
        request: QuickProviderSyncRequest
    ): QuickProviderSyncReport = withContext(Dispatchers.IO) {
        val cleanUrl = request.baseUrl.trim().trimEnd('/')
        val cleanKey = request.apiKey.trim()
        val cleanModel = request.defaultModelId.trim()
        val displayName = request.customName.trim().ifBlank { request.preset.name }

        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PRESET_ID, request.preset.id)
            .putString(KEY_BASE_URL, cleanUrl)
            .putString(KEY_MODEL_ID, cleanModel)
            .apply()

        if (cleanModel.isNotBlank()) {
            val modelLabel = request.preset.recommendedModels.firstOrNull { it.id == cleanModel }?.displayName ?: cleanModel
            authPreferences.savePreferredModel(cleanModel, cleanModel, modelLabel)
        }

        val synced = mutableListOf<AgentKind>()
        val errors = linkedMapOf<AgentKind, String>()
        val enabledAgents = AgentPreferences.enabledSync(context)
        val targets = request.targetAgents.filter { it in enabledAgents }.ifEmpty { request.targetAgents }

        if (AgentKind.OPENCODE in targets) {
            syncOpenCode(request, displayName, cleanUrl, cleanKey, cleanModel)
                .onSuccess { synced += AgentKind.OPENCODE }
                .onFailure { errors[AgentKind.OPENCODE] = it.message ?: "OpenCode sync failed" }
        }

        if (AgentKind.DSH in targets) {
            syncDsh(request, displayName, cleanUrl, cleanKey, cleanModel)
                .onSuccess { synced += AgentKind.DSH }
                .onFailure { errors[AgentKind.DSH] = it.message ?: "DeepSeek Harness sync failed" }
        }

        if (AgentKind.CLAUDE in targets && request.preset.protocol == ProviderApiProtocol.ANTHROPIC) {
            syncClaude(request, displayName, cleanUrl, cleanKey, cleanModel)
                .onSuccess { synced += AgentKind.CLAUDE }
                .onFailure { errors[AgentKind.CLAUDE] = it.message ?: "Claude Code sync failed" }
        }

        if (AgentKind.CODEX in targets &&
            (request.preset.protocol == ProviderApiProtocol.OPENAI_CHAT || request.preset.protocol == ProviderApiProtocol.OPENAI_RESPONSES)
        ) {
            syncCodex(request, displayName, cleanUrl, cleanKey, cleanModel)
                .onSuccess { synced += AgentKind.CODEX }
                .onFailure { errors[AgentKind.CODEX] = it.message ?: "Codex sync failed" }
        }

        QuickProviderSyncReport(syncedAgents = synced, errors = errors)
    }

    private suspend fun syncOpenCode(
        request: QuickProviderSyncRequest,
        displayName: String,
        cleanUrl: String,
        cleanKey: String,
        cleanModel: String
    ): Result<Unit> = runCatching {
        val client = OpenCodeBridgeClient()
        val existing = client.customProviders().getOrNull().orEmpty()
            .firstOrNull { it.base_url.trimEnd('/') == cleanUrl || it.name.equals(displayName, ignoreCase = true) }

        val kind = if (request.preset.protocol == ProviderApiProtocol.ANTHROPIC) "anthropic" else "openai"
        val models = buildList {
            if (cleanModel.isNotBlank()) {
                val presetModel = request.preset.recommendedModels.firstOrNull { it.id == cleanModel }
                add(
                    OpenCodeCustomModel(
                        id = cleanModel,
                        name = presetModel?.displayName ?: cleanModel,
                        context_length = (presetModel?.contextTokens ?: 128_000).toLong(),
                        images = presetModel?.supportsImages ?: false
                    )
                )
            }
            request.preset.recommendedModels
                .filter { it.id != cleanModel }
                .forEach { m ->
                    add(
                        OpenCodeCustomModel(
                            id = m.id,
                            name = m.displayName,
                            context_length = m.contextTokens.toLong(),
                            images = m.supportsImages
                        )
                    )
                }
        }

        val provider = OpenCodeCustomProvider(
            id = existing?.id.orEmpty(),
            name = displayName,
            kind = kind,
            base_url = cleanUrl,
            api_key = cleanKey.ifBlank { null },
            models = models
        )
        client.saveCustomProvider(provider).getOrThrow()
    }

    private suspend fun syncDsh(
        request: QuickProviderSyncRequest,
        displayName: String,
        cleanUrl: String,
        cleanKey: String,
        cleanModel: String
    ): Result<Unit> = runCatching {
        val client = DshBridgeClient()
        val envVar = request.preset.dshEnvVar
        if (envVar != null && cleanKey.isNotBlank()) {
            val patch = buildJsonObject {
                put("keys", buildJsonObject { put(envVar, cleanKey) })
                if (cleanModel.isNotBlank()) {
                    put("model", cleanModel)
                }
            }
            client.saveConfig(patch).getOrThrow()
            return@runCatching
        }

        val currentConfig = client.config().getOrThrow()
        val existingList = currentConfig.custom_providers
        val existing = existingList.firstOrNull {
            it.base_url.trimEnd('/') == cleanUrl || it.name.equals(displayName, ignoreCase = true)
        }
        val providerId = existing?.id?.ifBlank { request.preset.id } ?: request.preset.id
        val apiType = when (request.preset.protocol) {
            ProviderApiProtocol.ANTHROPIC -> DshCustomProvider.API_ANTHROPIC
            ProviderApiProtocol.OPENAI_RESPONSES -> DshCustomProvider.API_RESPONSES
            ProviderApiProtocol.GEMINI -> DshCustomProvider.API_GEMINI
            ProviderApiProtocol.OPENAI_CHAT -> DshCustomProvider.API_CHAT
        }
        val models = buildList {
            if (cleanModel.isNotBlank()) {
                val presetModel = request.preset.recommendedModels.firstOrNull { it.id == cleanModel }
                add(
                    DshCustomModel(
                        id = cleanModel,
                        name = presetModel?.displayName ?: cleanModel,
                        context = presetModel?.contextTokens ?: 128_000,
                        images = presetModel?.supportsImages ?: false
                    )
                )
            }
            request.preset.recommendedModels
                .filter { it.id != cleanModel }
                .forEach { m ->
                    add(
                        DshCustomModel(
                            id = m.id,
                            name = m.displayName,
                            context = m.contextTokens,
                            images = m.supportsImages
                        )
                    )
                }
        }
        val updated = DshCustomProvider(
            id = providerId,
            name = displayName,
            base_url = cleanUrl,
            api = apiType,
            models = models
        )
        val merged = existingList.filterNot { it.id == providerId } + updated
        val encodedProviders = JsonArray(merged.map { DshJson.encodeToJsonElement(DshCustomProvider.serializer(), it) })
        val patch = buildJsonObject {
            put("custom_providers", encodedProviders)
            if (cleanKey.isNotBlank()) {
                val keyEnv = currentConfig.custom_key_envs[providerId] ?: "QYRO_${providerId.uppercase()}_API_KEY"
                put("keys", buildJsonObject { put(keyEnv, cleanKey) })
            }
            if (cleanModel.isNotBlank()) {
                put("provider", providerId)
                put("model", cleanModel)
            }
        }
        client.saveConfig(patch).getOrThrow()
    }

    private suspend fun syncClaude(
        request: QuickProviderSyncRequest,
        displayName: String,
        cleanUrl: String,
        cleanKey: String,
        cleanModel: String
    ): Result<Unit> = runCatching {
        val client = ClaudeBridgeClient()
        val existing = client.providers().getOrNull()?.providers.orEmpty()
            .firstOrNull { it.base_url.trimEnd('/') == cleanUrl || it.name.equals(displayName, ignoreCase = true) }
        val models = request.preset.recommendedModels.map { m ->
            ClaudeProviderModel(id = m.id, name = m.displayName, context_length = m.contextTokens.toLong())
        }.ifEmpty {
            if (cleanModel.isNotBlank()) listOf(ClaudeProviderModel(id = cleanModel, name = cleanModel)) else emptyList()
        }
        val provider = ClaudeProvider(
            id = existing?.id.orEmpty(),
            name = displayName,
            base_url = cleanUrl,
            api_key = cleanKey.ifBlank { null },
            auth_mode = if (request.preset.authFormat == ProviderAuthFormat.X_API_KEY) "x-api-key" else "bearer",
            small_model = cleanModel,
            models = models,
            openrouter = request.preset.id == "openrouter"
        )
        client.saveProvider(provider).getOrThrow()
    }

    private suspend fun syncCodex(
        request: QuickProviderSyncRequest,
        displayName: String,
        cleanUrl: String,
        cleanKey: String,
        cleanModel: String
    ): Result<Unit> = runCatching {
        val client = CodexBridgeClient()
        val existing = client.providers().getOrNull()?.providers.orEmpty()
            .firstOrNull { it.base_url.trimEnd('/') == cleanUrl || it.name.equals(displayName, ignoreCase = true) }
        val models = request.preset.recommendedModels.map { m ->
            CodexProviderModel(
                id = m.id,
                name = m.displayName,
                context_length = m.contextTokens.toLong(),
                images = m.supportsImages
            )
        }.ifEmpty {
            if (cleanModel.isNotBlank()) listOf(CodexProviderModel(id = cleanModel, name = cleanModel)) else emptyList()
        }
        val provider = CodexProvider(
            id = existing?.id.orEmpty(),
            name = displayName,
            base_url = cleanUrl,
            api_key = cleanKey.ifBlank { null },
            models = models
        )
        client.saveProvider(provider).getOrThrow()
    }
}
