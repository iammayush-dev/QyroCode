# QyroCode

**QyroCode** is an open-source Android AI coding agent, mobile IDE, and local Linux terminal environment, forked from [antigem/antigem](https://github.com/antigem/antigem).

- **Release Package ID**: `ai.qyrocod` (10 characters for byte-for-byte Termux ELF relocation compatibility)
- **Debug Package ID**: `ai.qyrodev` (10 characters, installs side-by-side with release)

## Key Features

- **5 Supported Agent Harnesses**:
  - **OpenCode** (`opencode serve`)
  - **DeepSeek Harness (`dsh`)**
  - **Claude Code (`claude`)**
  - **Codex (`codex`)**
  - **Antigravity (`agy`)**
- **1-Click Zero-Setup Multi-Provider Router**:
  - Pre-configured presets for **OpenRouter**, **Google Gemini API**, **DeepSeek**, **Groq**, **Anthropic**, **OpenAI**, **Local Ollama**, and **Custom OpenAI-Compatible** endpoints.
  - Syncs API keys, base URLs, and default models directly into your active agent harnesses from Settings or the Chat bar.
- **On-Device AI (LiteRT-LM)**: Run local models directly on your phone with on-demand runtime loading.
- **Built-in Coding Skills**: Includes `/review`, `/test-fix`, `/miniapp`, `/playground`, and `/custom_plugin` out of the box.
- **Full Mobile IDE & Termux Environment**: Sora code editor, unified diff viewer, Git checkpoints, in-app browser, and native Termux terminal without `proot`.

## Building from Source

### Prerequisites
- **JDK 21**
- **Go** (version pinned in `agy_ide_bridge/go.mod`)
- **Android SDK** (`compileSdk = 37`, `ndkVersion = 27.1.12297006`)

### Local Build
```sh
git clone --recursive https://github.com/qyrocode/qyrocode.git
cd qyrocode
./gradlew :app:assembleDebug
```

Debug APKs are output to `app/build/outputs/apk/debug/`.

### Release Signing
Release builds read signing credentials from Gradle properties, `local.properties`, or environment variables (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), falling back to debug signing when no keystore is configured.

### Cloud APK Builds (GitHub Actions)
Push to `qyrocode` or `main` (or trigger **Build QyroCode APK** manually in the **Actions** tab) to build and download `qyrocode-debug-apk` from GitHub Actions artifacts.

## License & Attribution

QyroCode is licensed under the **GNU General Public License v3.0 (GPLv3)**. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES).

QyroCode is a fork of [AntiGem](https://github.com/antigem/antigem) (`antigem/antigem`). All upstream copyrights and GPLv3 notices are preserved.
