package com.chinesedictionary.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chinesedictionary.app.data.DictionaryEntry
import com.chinesedictionary.app.ui.theme.LocalDictionaryColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DictionaryResultCard(
    entry: DictionaryEntry,
    query: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dictColors = LocalDictionaryColors.current
    val trimmedQuery = query.trim()

    val heartScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "favoriteScale",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = dictColors.cardBackground,
        border = BorderStroke(1.dp, dictColors.cardBorder),
        shadowElevation = 0.5.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top row: Traditional + optional Simplified badge + Favorite heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = highlightQuery(
                            text = entry.traditional,
                            query = trimmedQuery,
                            baseColor = dictColors.traditionalText,
                            highlightBg = dictColors.highlightBackground,
                            highlightFg = dictColors.highlightText,
                        ),
                        fontSize = 23.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (entry.hasDistinctSimplified) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(dictColors.simplifiedContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = highlightQuery(
                                    text = "简 ${entry.simplified}",
                                    query = trimmedQuery,
                                    baseColor = dictColors.simplifiedText,
                                    highlightBg = dictColors.highlightBackground,
                                    highlightFg = dictColors.highlightText,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (isFavorite) dictColors.favoriteActive else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(heartScale),
                    )
                }
            }

            // Pronunciation pills (Cantonese + Mandarin)
            if (entry.cantonese.isNotEmpty() || entry.mandarin.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (entry.cantonese.isNotEmpty()) {
                        PronunciationPill(
                            tag = "粵",
                            romanization = entry.cantonese,
                            query = trimmedQuery,
                            containerColor = dictColors.cantoneseContainer,
                            contentColor = dictColors.cantoneseOnContainer,
                        )
                    }
                    if (entry.mandarin.isNotEmpty()) {
                        PronunciationPill(
                            tag = "普",
                            romanization = entry.mandarin,
                            query = trimmedQuery,
                            containerColor = dictColors.mandarinContainer,
                            contentColor = dictColors.mandarinOnContainer,
                        )
                    }
                }
            }

            // English definitions
            if (entry.definitions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(1.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val previewDefs = entry.definitions.take(3)
                    previewDefs.forEachIndexed { index, def ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            if (entry.definitions.size > 1) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = highlightQuery(
                                    text = def,
                                    query = trimmedQuery,
                                    baseColor = MaterialTheme.colorScheme.onSurface,
                                    highlightBg = dictColors.highlightBackground,
                                    highlightFg = dictColors.highlightText,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (entry.definitions.size > 3) {
                        Text(
                            text = "+${entry.definitions.size - 3} more meanings",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PronunciationPill(
    tag: String,
    romanization: String,
    query: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val dictColors = LocalDictionaryColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(contentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
        }
        Text(
            text = highlightQuery(
                text = romanization,
                query = query,
                baseColor = contentColor,
                highlightBg = dictColors.highlightBackground,
                highlightFg = dictColors.highlightText,
            ),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun highlightQuery(
    text: String,
    query: String,
    baseColor: Color,
    highlightBg: Color,
    highlightFg: Color,
): AnnotatedString {
    if (query.isEmpty() || text.isEmpty()) {
        return buildAnnotatedString {
            pushStyle(SpanStyle(color = baseColor))
            append(text)
            pop()
        }
    }

    val lowerText = text.lowercase()
    val lowerQuery = query.lowercase()
    return buildAnnotatedString {
        pushStyle(SpanStyle(color = baseColor))
        append(text)
        pop()

        var startIndex = 0
        while (startIndex < lowerText.length) {
            val matchIndex = lowerText.indexOf(lowerQuery, startIndex)
            if (matchIndex < 0) break
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = FontWeight.Bold,
                ),
                start = matchIndex,
                end = matchIndex + lowerQuery.length,
            )
            startIndex = matchIndex + lowerQuery.length
        }
    }
}
