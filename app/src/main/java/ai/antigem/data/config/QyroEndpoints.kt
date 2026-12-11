package ai.antigem.data.config

/**
 * Centralized release, update, and documentation endpoints for QyroCode.
 *
 * Forking or self-hosting QyroCode only requires updating the repository coordinates here.
 */
object QyroEndpoints {
    const val REPO_SLUG = "iammayush-dev/QyroCode"
    const val REPO_URL = "https://github.com/$REPO_SLUG"
    const val REPO_DISPLAY = "github.com/$REPO_SLUG"
    const val RELEASES_URL = "$REPO_URL/releases"
    const val LATEST_RELEASE_URL = "$REPO_URL/releases/latest"
    const val ISSUES_URL = "$REPO_URL/issues/new"
    const val CONTRIBUTORS_URL = "$REPO_URL/graphs/contributors"
    const val SAFETY_GUIDE_URL = "$REPO_URL/blob/main/docs/safety.md"
    const val VERSION_JSON_URL = "https://raw.githubusercontent.com/$REPO_SLUG/main/version.json"

    const val ROOTFS_TAG = "rootfs-v2"
    const val ROOTFS_PAGE = "$REPO_URL/releases/tag/$ROOTFS_TAG"
    fun rootfsUrl(assetName: String): String = "$REPO_URL/releases/download/$ROOTFS_TAG/$assetName"

    const val RENDER_BUNDLE_TAG = "render-v1"
    const val RENDER_BUNDLE_ZIP = "qyrocode-render-bundle-v1.zip"
    const val RENDER_BUNDLE_URL = "$REPO_URL/releases/download/$RENDER_BUNDLE_TAG/$RENDER_BUNDLE_ZIP"

    const val TERMUX_API_RELEASES_URL = "https://github.com/qyrocode/termux-api/releases"

    fun apkDownloadUrl(versionName: String, suffix: String): String =
        "$REPO_URL/releases/download/v$versionName/QyroCode-v$versionName$suffix.apk"
}
