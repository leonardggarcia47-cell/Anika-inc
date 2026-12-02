package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.AccentRole
import com.example.data.model.LinkIconKey
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun accentColorsFor(roleName: String): Pair<Color, Color> {
    val brand = LocalAnikaBrandColors.current
    return when (runCatching { AccentRole.valueOf(roleName) }.getOrDefault(AccentRole.COBALT)) {
        AccentRole.COBALT -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        AccentRole.CYAN -> brand.cyan to brand.cyanContainer
        AccentRole.VIOLET -> brand.violet to brand.violetContainer
        AccentRole.EMERALD -> brand.emerald to brand.emeraldContainer
        AccentRole.AMBER -> brand.amber to brand.amberContainer
    }
}

fun iconForLink(iconKey: String): ImageVector {
    return when (runCatching { LinkIconKey.valueOf(iconKey) }.getOrDefault(LinkIconKey.CUSTOM)) {
        LinkIconKey.INSTAGRAM -> Icons.Filled.AutoAwesome
        LinkIconKey.TIKTOK -> Icons.Filled.Videocam
        LinkIconKey.FACEBOOK -> Icons.Filled.Public
        LinkIconKey.MUSIC -> Icons.Filled.GraphicEq
        LinkIconKey.SUNO -> Icons.Filled.Bolt
        LinkIconKey.SPOTIFY -> Icons.Filled.PlayCircle
        LinkIconKey.TOKEN -> Icons.Filled.Token
        LinkIconKey.VAULT -> Icons.Filled.AccountBalance
        LinkIconKey.WORLDS -> Icons.Filled.Album
        LinkIconKey.CUSTOM -> Icons.Filled.Link
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun openExternalUrl(context: Context, rawUrl: String, onError: (String) -> Unit) {
    val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
        rawUrl
    } else {
        "https://$rawUrl"
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("Could not open URL: $normalized")
    }
}

fun shareText(context: Context, title: String, content: String) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
