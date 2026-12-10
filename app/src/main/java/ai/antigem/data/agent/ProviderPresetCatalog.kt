package ai.antigem.data.agent

/** Authentication header format expected by a provider endpoint. */
enum class ProviderAuthFormat(val headerName: String?, val prefix: String) {
    BEARER("Authorization", "Bearer "),
    X_API_KEY("x-api-key", ""),
    NONE(null, "")
}

/** Primary wire protocol of a provider endpoint. */
enum class ProviderApiProtocol {
    OPENAI_CHAT,
    OPENAI_RESPONSES,
    ANTHROPIC,
    GEMINI
}

data class PresetModel(
    val id: String,
    val displayName: String,
    val isFree: Boolean = false,
    val supportsImages: Boolean = false,
    val contextTokens: Int = 128_000
)

data class ProviderPreset(
    val id: String,
    val name: String,
    val tagline: String,
    val baseUrl: String,
    val protocol: ProviderApiProtocol,
    val authFormat: ProviderAuthFormat,
    val requiresApiKey: Boolean,
    val isFreeTierFriendly: Boolean,
    val isEditableBaseUrl: Boolean = false,
    val apiKeySignupUrl: String = "",
    val recommendedModels: List<PresetModel> = emptyList(),
    val dshEnvVar: String? = null
)

/**
 * Curated catalog of pre-configured AI providers for QyroCode's zero-setup model router.
 */
object ProviderPresetCatalog {

    val presets: List<ProviderPreset> = listOf(
        ProviderPreset(
            id = "openrouter",
            name = "OpenRouter",
            tagline = "Free & frontier models through one API",
            baseUrl = "https://openrouter.ai/api/v1",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.BEARER,
            requiresApiKey = true,
            isFreeTierFriendly = true,
            apiKeySignupUrl = "https://openrouter.ai/keys",
            dshEnvVar = "OPENROUTER_API_KEY",
            recommendedModels = listOf(
                PresetModel("qwen/qwen3-coder:free", "Qwen3 Coder (Free)", isFree = true, contextTokens = 262_144),
                PresetModel("deepseek/deepseek-r1:free", "DeepSeek R1 (Free)", isFree = true, contextTokens = 163_840),
                PresetModel("google/gemma-3-27b-it:free", "Gemma 3 27B (Free)", isFree = true, supportsImages = true, contextTokens = 131_072),
                PresetModel("anthropic/claude-sonnet-4", "Claude Sonnet 4", supportsImages = true, contextTokens = 200_000)
            )
        ),
        ProviderPreset(
            id = "gemini",
            name = "Google Gemini API",
            tagline = "Gemini Flash & Pro free tier via AI Studio",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.BEARER,
            requiresApiKey = true,
            isFreeTierFriendly = true,
            apiKeySignupUrl = "https://aistudio.google.com/apikey",
            dshEnvVar = "GEMINI_API_KEY",
            recommendedModels = listOf(
                PresetModel("gemini-2.5-flash", "Gemini 2.5 Flash", isFree = true, supportsImages = true, contextTokens = 1_000_000),
                PresetModel("gemini-2.5-pro", "Gemini 2.5 Pro", isFree = true, supportsImages = true, contextTokens = 1_000_000),
                PresetModel("gemini-2.5-flash-lite", "Gemini 2.5 Flash-Lite", isFree = true, supportsImages = true, contextTokens = 1_000_000)
            )
        ),
        ProviderPreset(
            id = "deepseek",
            name = "DeepSeek",
            tagline = "DeepSeek Chat & Reasoner coding models",
            baseUrl = "https://api.deepseek.com/v1",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.BEARER,
            requiresApiKey = true,
            isFreeTierFriendly = false,
            apiKeySignupUrl = "https://platform.deepseek.com/api_keys",
            dshEnvVar = "DEEPSEEK_API_KEY",
            recommendedModels = listOf(
                PresetModel("deepseek-chat", "DeepSeek Chat (V3)", contextTokens = 128_000),
                PresetModel("deepseek-reasoner", "DeepSeek Reasoner (R1)", contextTokens = 128_000)
            )
        ),
        ProviderPreset(
            id = "groq",
            name = "Groq",
            tagline = "Ultra-fast open models with free tier",
            baseUrl = "https://api.groq.com/openai/v1",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.BEARER,
            requiresApiKey = true,
            isFreeTierFriendly = true,
            apiKeySignupUrl = "https://console.groq.com/keys",
            dshEnvVar = "GROQ_API_KEY",
            recommendedModels = listOf(
                PresetModel("llama-3.3-70b-versatile", "Llama 3.3 70B Versatile", isFree = true, contextTokens = 131_072),
                PresetModel("qwen/qwen3-32b", "Qwen3 32B", isFree = true, contextTokens = 131_072),
                PresetModel("openai/gpt-oss-120b", "GPT-OSS 120B", isFree = true, contextTokens = 131_072)
            )
        ),
        ProviderPreset(
            id = "anthropic",
            name = "Anthropic",
            tagline = "Claude Sonnet & Opus via Anthropic API",
            baseUrl = "https://api.anthropic.com/v1",
            protocol = ProviderApiProtocol.ANTHROPIC,
            authFormat = ProviderAuthFormat.X_API_KEY,
            requiresApiKey = true,
            isFreeTierFriendly = false,
            apiKeySignupUrl = "https://console.anthropic.com/settings/keys",
            dshEnvVar = "ANTHROPIC_API_KEY",
            recommendedModels = listOf(
                PresetModel("claude-sonnet-4-20250514", "Claude Sonnet 4", supportsImages = true, contextTokens = 200_000),
                PresetModel("claude-3-7-sonnet-latest", "Claude 3.7 Sonnet", supportsImages = true, contextTokens = 200_000),
                PresetModel("claude-3-5-haiku-latest", "Claude 3.5 Haiku", supportsImages = true, contextTokens = 200_000)
            )
        ),
        ProviderPreset(
            id = "openai",
            name = "OpenAI",
            tagline = "GPT & o-series models via OpenAI API",
            baseUrl = "https://api.openai.com/v1",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.BEARER,
            requiresApiKey = true,
            isFreeTierFriendly = false,
            apiKeySignupUrl = "https://platform.openai.com/api-keys",
            dshEnvVar = "OPENAI_API_KEY",
            recommendedModels = listOf(
                PresetModel("gpt-4.1", "GPT-4.1", supportsImages = true, contextTokens = 1_000_000),
                PresetModel("gpt-4.1-mini", "GPT-4.1 Mini", supportsImages = true, contextTokens = 1_000_000),
                PresetModel("o4-mini", "o4-mini", supportsImages = true, contextTokens = 200_000)
            )
        ),
        ProviderPreset(
            id = "ollama",
            name = "Local Ollama",
            tagline = "Run local models on-device or LAN (no API key)",
            baseUrl = "http://127.0.0.1:11434/v1",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.NONE,
            requiresApiKey = false,
            isFreeTierFriendly = true,
            isEditableBaseUrl = true,
            recommendedModels = listOf(
                PresetModel("qwen2.5-coder:7b", "Qwen 2.5 Coder 7B", isFree = true, contextTokens = 32_768),
                PresetModel("llama3.2:latest", "Llama 3.2", isFree = true, contextTokens = 131_072),
                PresetModel("deepseek-r1:8b", "DeepSeek R1 8B", isFree = true, contextTokens = 65_536)
            )
        ),
        ProviderPreset(
            id = "custom",
            name = "Custom OpenAI-Compatible",
            tagline = "Any OpenAI-compatible gateway, vLLM, or LM Studio",
            baseUrl = "https://",
            protocol = ProviderApiProtocol.OPENAI_CHAT,
            authFormat = ProviderAuthFormat.BEARER,
            requiresApiKey = false,
            isFreeTierFriendly = false,
            isEditableBaseUrl = true,
            recommendedModels = emptyList()
        )
    )

    fun findById(id: String): ProviderPreset? = presets.firstOrNull { it.id == id }
}
