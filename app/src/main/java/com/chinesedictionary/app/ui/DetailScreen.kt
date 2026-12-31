package com.chinesedictionary.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesedictionary.app.R
import com.chinesedictionary.app.audio.SpeechLanguage
import com.chinesedictionary.app.audio.SpeechResult
import com.chinesedictionary.app.data.DictionaryEntry
import com.chinesedictionary.app.ui.theme.ChineseDictionaryTheme
import com.chinesedictionary.app.ui.theme.LocalDictionaryColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    entry: DictionaryEntry,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    onSpeak: (text: String, language: SpeechLanguage) -> SpeechResult,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val dictColors = LocalDictionaryColors.current

    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "detailFavoriteScale",
    )

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        scope.launch {
            snackbarHostState.showSnackbar("$label copied to clipboard")
        }
    }

    fun shareEntry() {
        val summary = buildString {
            append(entry.traditional)
            if (entry.hasDistinctSimplified) append(" (${entry.simplified})")
            if (entry.cantonese.isNotEmpty()) append("\nCantonese: ${entry.cantonese}")
            if (entry.mandarin.isNotEmpty()) append("\nMandarin: ${entry.mandarin}")
            if (entry.definitions.isNotEmpty()) append("\n\n${entry.meaningBulleted}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share entry")) }
    }

    fun speakAndNotify(text: String, language: SpeechLanguage) {
        when (onSpeak(text, language)) {
            SpeechResult.Spoken -> Unit
            SpeechResult.NotReady -> scope.launch {
                snackbarHostState.showSnackbar("Text-to-Speech is still initializing…")
            }
            is SpeechResult.LanguageUnavailable -> scope.launch {
                val langName = if (language == SpeechLanguage.CANTONESE) "Cantonese" else "Mandarin"
                snackbarHostState.showSnackbar("$langName voice data is not installed on this device.")
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = entry.traditional,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) dictColors.favoriteActive else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.scale(heartScale),
                        )
                    }
                    IconButton(onClick = ::shareEntry) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Character Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = dictColors.cardBackground,
                border = BorderStroke(1.dp, dictColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (entry.traditional.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "TRADITIONAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CopyIconButton(
                                    contentDescription = "Copy Traditional",
                                    onClick = { copyToClipboard("Traditional", entry.traditional) },
                                )
                            }
                            Text(
                                text = entry.traditional,
                                fontSize = 44.sp,
                                lineHeight = 52.sp,
                                fontWeight = FontWeight.Bold,
                                color = dictColors.traditionalText,
                            )
                        }
                    }

                    if (entry.hasDistinctSimplified) {
                        if (entry.traditional.isNotEmpty()) {
                            HorizontalDivider(color = dictColors.cardBorder)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "SIMPLIFIED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                CopyIconButton(
                                    contentDescription = "Copy Simplified",
                                    onClick = { copyToClipboard("Simplified", entry.simplified) },
                                )
                            }
                            Text(
                                text = entry.simplified,
                                fontSize = 36.sp,
                                lineHeight = 44.sp,
                                fontWeight = FontWeight.Bold,
                                color = dictColors.simplifiedText,
                            )
                        }
                    }
                }
            }

            // Pronunciation Cards
            if (entry.cantonese.isNotEmpty() || entry.mandarin.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = dictColors.cardBackground,
                    border = BorderStroke(1.dp, dictColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "PRONUNCIATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (entry.cantonese.isNotEmpty()) {
                            PronunciationAudioTile(
                                tag = "粵",
                                languageLabel = "Cantonese (Yale / Jyutping)",
                                romanization = entry.cantonese,
                                containerColor = dictColors.cantoneseContainer,
                                accentColor = dictColors.cantoneseOnContainer,
                                onSpeakClick = {
                                    speakAndNotify(entry.traditional, SpeechLanguage.CANTONESE)
                                },
                            )
                        }
                        if (entry.mandarin.isNotEmpty()) {
                            PronunciationAudioTile(
                                tag = "普",
                                languageLabel = "Mandarin (Pinyin)",
                                romanization = entry.mandarin,
                                containerColor = dictColors.mandarinContainer,
                                accentColor = dictColors.mandarinOnContainer,
                                onSpeakClick = {
                                    val spokenText = entry.simplified.ifEmpty { entry.traditional }
                                    speakAndNotify(spokenText, SpeechLanguage.MANDARIN)
                                },
                            )
                        }
                    }
                }
            }

            // Definitions Card
            if (entry.definitions.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = dictColors.cardBackground,
                    border = BorderStroke(1.dp, dictColors.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "DEFINITIONS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            CopyIconButton(
                                contentDescription = "Copy Meaning",
                                onClick = { copyToClipboard("Meaning", entry.meaningBulleted) },
                            )
                        }
                        entry.definitions.forEachIndexed { index, def ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = def,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Tone Reference Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = dictColors.cardBackground,
                border = BorderStroke(1.dp, dictColors.cardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "TONE REFERENCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Image(
                        painter = painterResource(id = R.drawable.tones),
                        contentDescription = "Chinese Tone Reference Chart",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.FillWidth,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun CopyIconButton(
    contentDescription: String,
    onClick: () -> Unit,
) {
    val dictColors = LocalDictionaryColors.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1400L)
            copied = false
        }
    }

    Surface(
        onClick = {
            copied = true
            onClick()
        },
        shape = CircleShape,
        color = if (copied) {
            dictColors.cantoneseContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        modifier = Modifier.size(34.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.75f)) togetherWith
                        (fadeOut() + scaleOut(targetScale = 0.75f))
                },
                label = "copyIconState",
            ) { isCopied ->
                Icon(
                    imageVector = if (isCopied) Icons.Default.Check else Icons.Outlined.ContentCopy,
                    contentDescription = if (isCopied) "Copied" else contentDescription,
                    tint = if (isCopied) {
                        dictColors.cantoneseOnContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun PronunciationAudioTile(
    tag: String,
    languageLabel: String,
    romanization: String,
    containerColor: Color,
    accentColor: Color,
    onSpeakClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                )
            }
            Column {
                Text(
                    text = languageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor.copy(alpha = 0.85f),
                )
                Text(
                    text = romanization,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                )
            }
        }
        IconButton(
            onClick = onSpeakClick,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accentColor),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Pronounce $languageLabel",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailScreenPreview() {
    ChineseDictionaryTheme {
        DetailScreen(
            entry = DictionaryEntry(
                id = 1005,
                traditional = "一無所有",
                simplified = "一无所有",
                cantonese = "yat1 mou4 so2 yau5",
                mandarin = "yi1 wu2 suo3 you3",
                definitions = listOf(
                    "not having anything at all (idiom); utterly lacking",
                    "without two sticks to rub together",
                ),
                rawLine = "",
            ),
            isFavorite = true,
            onToggleFavorite = {},
            onBack = {},
            onSpeak = { _, _ -> SpeechResult.Spoken },
        )
    }
}
