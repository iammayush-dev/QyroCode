package ai.antigem.ui.devsupport

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ai.antigem.BuildConfig
import ai.antigem.R

// -------------------------------------------------------------------------------------------------
// Developer profile and payment configuration — the only values to edit when customizing this sheet.
// Replace dev_avatar.png in app/src/main/res/drawable-nodpi/ with your own picture at any time.
// -------------------------------------------------------------------------------------------------
const val ENABLE_UPI_SUPPORT = true
const val DEV_UPI_ID = "40044450@upi"
const val DEV_PAYEE_NAME = "QyroCode"
const val DEV_NAME = "Ayush"
const val DEV_HANDLE = "@iammayush-dev"
const val DEV_ROLE = "Lead Developer of QyroCode"
const val DEV_BIO = "Hi, I'm Ayush — Welcome to QyroCode! I built this workspace from the ground up so you can run Antigravity, OpenCode, Claude, and Codex natively on Android. Thanks for being part of the journey."
const val DEV_BIO_PLACEHOLDER = "Developer bio placeholder — customize your story and message here anytime."

private const val DEV_WELCOME_PREFS = "dev_welcome_prefs"
private const val LAST_SEEN_DEV_WELCOME_VERSION_CODE = "last_seen_dev_welcome_version_code"

/** The app version code that last saw the developer welcome sheet (0 = never). */
fun lastSeenDevWelcomeVersionCode(context: Context): Int =
    context.getSharedPreferences(DEV_WELCOME_PREFS, Context.MODE_PRIVATE)
        .getInt(LAST_SEEN_DEV_WELCOME_VERSION_CODE, 0)

/** Whether this app version's developer welcome still needs to be shown (once per version). */
fun shouldShowDeveloperWelcome(context: Context): Boolean =
    BuildConfig.VERSION_CODE > lastSeenDevWelcomeVersionCode(context)

/** Marks the developer welcome as shown for this app version, so it does not repeat until the next version. */
fun markDeveloperWelcomeSeen(context: Context) {
    context.getSharedPreferences(DEV_WELCOME_PREFS, Context.MODE_PRIVATE)
        .edit().putInt(LAST_SEEN_DEV_WELCOME_VERSION_CODE, BuildConfig.VERSION_CODE).apply()
}

/** A one-tap support tier: a friendly label and the amount (INR) it pays through UPI. */
private data class SupportTier(val label: String, val amount: Int)

private val SUPPORT_TIERS = listOf(
    SupportTier("Buy Me a Tea", 29),
    SupportTier("Buy Me a Coffee", 49),
    SupportTier("Pizza", 99)
)

/**
 * Developer Welcome & Support sheet: a portfolio-style developer profile (step 1) followed by a
 * "Buy Me a Coffee" UPI support view (step 2). All surfaces, borders, typography and buttons come
 * straight from MaterialTheme so the sheet follows every QyroCode theme.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperSupportSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var step by remember { mutableStateOf(0) }

    fun close() {
        markDeveloperWelcomeSeen(context)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = { close() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(220)) togetherWith fadeOut(tween(160)))
            },
            label = "developerSupportStep"
        ) { current ->
            when (current) {
                0 -> DeveloperProfileStep(
                    onNext = { step = 1 },
                    onSkip = { close() }
                )
                else -> SupportStep(onDone = { close() })
            }
        }
    }
}

@Composable
private fun DeveloperProfileStep(onNext: () -> Unit, onSkip: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Meet the Developer",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(4.dp))

        // Circular profile photo with a subtle themed border ring.
        Surface(
            modifier = Modifier.size(100.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
            shadowElevation = 2.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.dev_avatar),
                contentDescription = "$DEV_NAME profile picture",
                modifier = Modifier.size(88.dp).padding(5.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }

        Text(
            text = DEV_NAME,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = DEV_HANDLE,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Text(
            text = DEV_ROLE,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = DEV_BIO,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(16.dp)
            )
        }

        // Social icon pills.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GitHubInstagramXLinkedInWikipediaPills()
        }

        // Highlight pills.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            HighlightPills()
        }

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Next")
        }
        TextButton(onClick = onSkip) {
            Text("Skip")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupportStep(onDone: () -> Unit) {
    val context = LocalContext.current
    // Buy Me a Coffee is the default tier; Tea and Pizza are one tap away.
    var selectedTier by remember { mutableStateOf(SUPPORT_TIERS.first { it.label == "Buy Me a Coffee" }) }
    var customAmount by remember { mutableStateOf("") }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Support the Developer",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Support independent development of QyroCode",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SUPPORT_TIERS.forEach { tier ->
                FilterChip(
                    selected = selectedTier == tier,
                    onClick = { selectedTier = tier },
                    label = { Text("${tier.label} ₹${tier.amount}") }
                )
            }
        }

        OutlinedTextField(
            value = customAmount,
            onValueChange = { value -> customAmount = value.filter { it.isDigit() } },
            label = { Text("Custom amount (INR)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Native UPI ID card with a one-tap Copy action.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UPI ID",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = DEV_UPI_ID,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("UPI ID", DEV_UPI_ID))
                    showToast("UPI ID copied to clipboard")
                }) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }

        Button(
            onClick = {
                val amount = customAmount.toIntOrNull()?.takeIf { it > 0 }?.toString()
                    ?: selectedTier.amount.toString()
                val uri = buildString {
                    append("upi://pay?pa=").append(DEV_UPI_ID)
                    append("&pn=").append(DEV_PAYEE_NAME)
                    append("&cu=INR")
                    if (!amount.isNullOrBlank()) append("&am=").append(amount)
                }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                try {
                    context.startActivity(intent)
                } catch (_: android.content.ActivityNotFoundException) {
                    showToast("No UPI app is installed on this device")
                }
            },
            enabled = ENABLE_UPI_SUPPORT,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Pay via UPI App")
        }
        TextButton(
            onClick = onDone,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Done")
        }
    }
}

/** Social icon pills: GitHub, Instagram, X, LinkedIn, Wikipedia. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GitHubInstagramXLinkedInWikipediaPills() {
    val pills = listOf(
        "GitHub",
        "Instagram",
        "X",
        "LinkedIn",
        "Wikipedia"
    )
    pills.forEach { label ->
        FilterChip(
            selected = false,
            onClick = {},
            label = { Text(label) }
        )
    }
}

/** Highlight pills: Multi-Agent IDE, On-Device Linux, Built in India. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HighlightPills() {
    val pills = listOf(
        "Multi-Agent IDE",
        "On-Device Linux",
        "Built in India"
    )
    pills.forEach { label ->
        FilterChip(
            selected = false,
            onClick = {},
            label = { Text(label) }
        )
    }
}
