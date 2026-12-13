package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CharacterEntity
import com.example.data.model.ChatMode
import com.example.data.model.relationshipHeartCount
import com.example.ui.theme.ActionVioletItalic
import com.example.ui.theme.BordeauxDark
import com.example.ui.theme.DeepVioletBg
import com.example.ui.theme.NeonFuchsia
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

fun parseHexColorSafe(hex: String, fallback: Color = NeonFuchsia): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun drawableResForCharacter(resName: String): Int? = when (resName) {
    "img_char_lyra" -> R.drawable.img_char_lyra
    "img_char_kaelen" -> R.drawable.img_char_kaelen
    "img_char_soren" -> R.drawable.img_char_soren
    "img_char_nova" -> R.drawable.img_char_nova
    else -> null
}

@Composable
fun NeoliaCherryLogo(
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color(0xFFFDE5B9),
        border = BorderStroke(1.5.dp, NeonFuchsia.copy(alpha = 0.7f))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_neolia_cherry),
            contentDescription = "Logo cerises Néolia",
            contentScale = ContentScale.Crop,
            modifier = Modifier.clip(CircleShape)
        )
    }
}

@Composable
fun CharacterAvatar(
    character: CharacterEntity,
    size: Dp = 56.dp,
    cornerRadius: Dp? = null,
    modifier: Modifier = Modifier
) {
    val accent = remember(character.avatarColor) { parseHexColorSafe(character.avatarColor) }
    val shape = if (cornerRadius != null) RoundedCornerShape(cornerRadius) else CircleShape
    val drawableId = drawableResForCharacter(character.avatarResName)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(1.5.dp, accent.copy(alpha = 0.75f), shape),
        contentAlignment = Alignment.Center
    ) {
        when {
            drawableId != null -> {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = "Avatar de ${character.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            character.avatarResName.startsWith("uri:") -> {
                val uri = Uri.parse(character.avatarResName.removePrefix("uri:"))
                AsyncImage(
                    model = uri,
                    contentDescription = "Avatar de ${character.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.85f),
                                    BordeauxDark,
                                    DeepVioletBg
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val initials = character.name
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "N" }
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = (size.value * 0.34f).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ModeBadgePill(
    mode: ChatMode,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = mode.accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, mode.accentColor.copy(alpha = 0.45f))
    ) {
        Text(
            text = if (compact) "${mode.emoji} ${mode.shortLabel}" else "${mode.emoji} ${mode.label}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RelationshipHeartsGauge(
    level: Int,
    showPercentage: Boolean = true,
    modifier: Modifier = Modifier
) {
    val filledHearts = relationshipHeartCount(level)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(5) { index ->
            val isFilled = index < filledHearts
            Icon(
                imageVector = if (isFilled) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = null,
                tint = if (isFilled) NeonFuchsia else TextMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp)
            )
        }
        if (showPercentage) {
            Text(
                text = " $level%",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
fun RoleplayFormattedText(
    content: String,
    isUser: Boolean,
    isStreaming: Boolean = false,
    modifier: Modifier = Modifier
) {
    val styled = remember(content, isUser, isStreaming) {
        parseRoleplayAnnotatedString(
            raw = if (isStreaming) "$content ▌" else content,
            actionColor = if (isUser) Color(0xFFE7CEFF) else ActionVioletItalic,
            dialogueColor = TextPrimary
        )
    }
    Text(
        text = styled,
        style = MaterialTheme.typography.bodyLarge,
        modifier = modifier
    )
}

fun parseRoleplayAnnotatedString(
    raw: String,
    actionColor: Color,
    dialogueColor: Color
): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        var inAction = false
        val segment = StringBuilder()

        fun flushSegment(asAction: Boolean) {
            if (segment.isEmpty()) return
            val text = segment.toString()
            val start = length
            append(text)
            addStyle(
                style = if (asAction) {
                    SpanStyle(
                        color = actionColor,
                        fontStyle = FontStyle.Italic
                    )
                } else {
                    SpanStyle(
                        color = dialogueColor,
                        fontStyle = FontStyle.Normal
                    )
                },
                start = start,
                end = start + text.length
            )
            segment.clear()
        }

        while (i < raw.length) {
            val c = raw[i]
            if (c == '*') {
                flushSegment(inAction)
                inAction = !inAction
            } else {
                segment.append(c)
            }
            i++
        }
        flushSegment(inAction)
    }
}

@Composable
fun NeoliaCardSurface(
    modifier: Modifier = Modifier,
    borderColor: Color = Color(0xFF332252),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = SurfaceElevated.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        content()
    }
}
