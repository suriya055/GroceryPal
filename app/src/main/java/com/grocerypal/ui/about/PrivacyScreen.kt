package com.grocerypal.ui.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Privacy Statement",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Our Plain-Language Privacy Pledge",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "GroceryPal is built from the ground up to respect your financial, dietary, and personal privacy. We do not collect, sell, or transmit your personal data.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            PrivacyPillarCard(
                icon = Icons.Outlined.CloudOff,
                title = "Local-First Architecture & Network Disclosures",
                description = "All shopping lists, item prices, pantry inventories, recipes, and shopping trip records are stored in your local SQLite/Room database. GroceryPal has no cloud backend, no account system, and no remote server sync. Note on permissions: While GroceryPal's application code makes no HTTP requests, android.permission.INTERNET is merged into the APK manifest transitively by Google's bundled ML Kit barcode library (datatransport backend)."
            )

            PrivacyPillarCard(
                icon = Icons.Outlined.Fingerprint,
                title = "Zero App Analytics & Zero Trackers",
                description = "GroceryPal embeds no analytics SDKs, no behavioral trackers, no advertising IDs, and no third-party profiling tools. We cannot see what you buy, how much you spend, or which stores you frequent."
            )

            PrivacyPillarCard(
                icon = Icons.Outlined.Storage,
                title = "Transparent Local Backups",
                description = "Backup files (JSON) and exports (CSV) are created only when you explicitly tap export. Files are saved to your chosen local storage location. Backups are plain JSON to allow full auditability and portable ownership of your data."
            )

            PrivacyPillarCard(
                icon = Icons.Outlined.Mic,
                title = "Microphone & Speech Recognition Service Notice",
                description = "Voice Quick-Add uses Android's SpeechRecognizer API. GroceryPal neither records nor stores audio files; only the transcribed text is returned to the app. However, depending on your device settings and chosen speech service provider (such as Google Speech Services), your operating system's speech engine may process or transmit audio to its recognition servers."
            )

            PrivacyPillarCard(
                icon = Icons.Outlined.Lock,
                title = "On-Device Bundled Vision & Financial Isolation",
                description = "Barcode scanning uses Google ML Kit's bundled barcode model (libbarhopper_v3.so packaged directly within the APK); it does not download vision models dynamically from the web. GroceryPal does not link to credit cards, bank accounts, or store loyalty systems. All financial math is deterministic and runs 100% on-device."
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PrivacyPillarCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(28.dp)
                    .padding(top = 2.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
