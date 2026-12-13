package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CharacterEntity
import com.example.data.local.MessageEntity
import com.example.data.local.PermanentMemoryEntity
import com.example.data.model.ChatMode
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.ModeBadgePill
import com.example.ui.components.NeoliaCherryLogo
import com.example.ui.components.RelationshipHeartsGauge
import com.example.ui.components.drawableResForCharacter
import com.example.ui.components.parseHexColorSafe
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BordeauxDark
import com.example.ui.theme.DeepVioletBg
import com.example.ui.theme.DeepVoidBlack
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NeonFuchsia
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    characters: List<CharacterEntity>,
    allMessages: List<MessageEntity>,
    allMemories: List<PermanentMemoryEntity>,
    showDiscussionsOnly: Boolean,
    hasApiKey: Boolean,
    onSelectCharacter: (Long) -> Unit,
    onSwitchToDiscussions: () -> Unit,
    onSwitchToExplore: () -> Unit,
    onNavigateCreate: () -> Unit,
    onNavigateGlobalMemory: () -> Unit,
    onNavigateSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedModeFilter by remember { mutableStateOf<ChatMode?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val memoriesByCharacter = remember(allMemories) {
        allMemories.groupBy { it.characterId }
    }
    val messagesByCharacter = remember(allMessages) {
        allMessages.groupBy { it.characterId }
    }

    val filteredCharacters = remember(characters, searchQuery, selectedModeFilter) {
        characters.filter { char ->
            val matchesMode = selectedModeFilter == null ||
                ChatMode.fromIdOrLabel(char.category) == selectedModeFilter ||
                ChatMode.fromIdOrLabel(char.activeMode) == selectedModeFilter
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isBlank() ||
                char.name.lowercase().contains(q) ||
                char.tagline.lowercase().contains(q) ||
                char.personality.lowercase().contains(q)
            matchesMode && matchesQuery
        }
    }

    val discussionCharacters = remember(filteredCharacters, messagesByCharacter) {
        filteredCharacters.sortedByDescending { char ->
            messagesByCharacter[char.id]?.lastOrNull()?.timestamp ?: char.createdAt
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepVoidBlack, DeepVioletBg, DeepVioletBg)
                )
            )
            .statusBarsPadding()
    ) {
        // Header with Cherry Logo, Néolia Title, Search & Notifications
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeoliaCherryLogo(size = 42.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Néolia",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "100% Gratuit",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldOnline,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Mémoire infinie • Sans pub • Illimité",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            IconButton(
                onClick = { searchVisible = !searchVisible },
                modifier = Modifier.testTag("search_button")
            ) {
                Icon(
                    imageVector = if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = "Rechercher un personnage",
                    tint = TextPrimary
                )
            }

            IconButton(
                onClick = { showNotificationsSheet = true },
                modifier = Modifier.testTag("notifications_button")
            ) {
                Icon(
                    imageVector = if (allMemories.isNotEmpty()) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                    contentDescription = "Notifications et souvenirs",
                    tint = if (hasApiKey) TextPrimary else NeonFuchsia
                )
            }
        }

        // Expandable search bar
        AnimatedVisibility(visible = searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Rechercher un personnage, univers, trait...", color = TextMuted) },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = NeonFuchsia)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Effacer", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonFuchsia,
                    unfocusedBorderColor = BorderSubtle,
                    focusedContainerColor = SurfaceDark,
                    unfocusedContainerColor = SurfaceDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("search_input")
            )
        }

        // Top Navigation Tabs (Polybuzz quick tabs)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            item {
                HomeQuickTab(
                    label = "Explorer",
                    selected = !showDiscussionsOnly,
                    onClick = onSwitchToExplore,
                    modifier = Modifier.testTag("tab_explore")
                )
            }
            item {
                HomeQuickTab(
                    label = "Mes Chats (${characters.size})",
                    selected = showDiscussionsOnly,
                    onClick = onSwitchToDiscussions,
                    modifier = Modifier.testTag("tab_my_chats")
                )
            }
            item {
                HomeQuickTab(
                    label = "+ Créer",
                    selected = false,
                    onClick = onNavigateCreate,
                    modifier = Modifier.testTag("tab_create")
                )
            }
            item {
                HomeQuickTab(
                    label = "Mémoire globale (${allMemories.size})",
                    selected = false,
                    onClick = onNavigateGlobalMemory,
                    modifier = Modifier.testTag("tab_global_memory")
                )
            }
        }

        // Ambiance / Chat Mode Horizontal Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedModeFilter == null,
                    onClick = { selectedModeFilter = null },
                    label = { Text("✨ Tous") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonFuchsia.copy(alpha = 0.22f),
                        selectedLabelColor = TextPrimary,
                        containerColor = SurfaceDark,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedModeFilter == null,
                        borderColor = BorderSubtle,
                        selectedBorderColor = NeonFuchsia
                    ),
                    shape = RoundedCornerShape(50)
                )
            }
            items(ChatMode.entries) { mode ->
                val isSelected = selectedModeFilter == mode
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedModeFilter = if (isSelected) null else mode
                    },
                    label = { Text("${mode.emoji} ${mode.label}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = mode.accentColor.copy(alpha = 0.22f),
                        selectedLabelColor = TextPrimary,
                        containerColor = SurfaceDark,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = BorderSubtle,
                        selectedBorderColor = mode.accentColor
                    ),
                    shape = RoundedCornerShape(50)
                )
            }
        }

        // Optional non-blocking API key prompt banner if user hasn't added a key yet
        if (!hasApiKey) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { onNavigateSettings() }
                    .testTag("api_key_banner"),
                shape = RoundedCornerShape(16.dp),
                color = BordeauxDark.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, NeonFuchsia.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "🍒", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Connecte ton IA gratuite en 30 sec",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Clé Google AI Studio, Groq ou OpenRouter dans Profil",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = "Configurer →",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonFuchsia
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (showDiscussionsOnly) {
            // Discussions / My Chats List
            if (discussionCharacters.isEmpty()) {
                EmptyCharacterState(onCreateClick = onNavigateCreate)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(discussionCharacters, key = { it.id }) { char ->
                        val msgs = messagesByCharacter[char.id].orEmpty()
                        val lastMsg = msgs.lastOrNull()
                        val memCount = memoriesByCharacter[char.id]?.size ?: 0
                        DiscussionRowCard(
                            character = char,
                            lastMessage = lastMsg?.content ?: char.firstMessage,
                            lastTimestamp = lastMsg?.timestamp ?: char.createdAt,
                            memoryCount = memCount,
                            onClick = { onSelectCharacter(char.id) }
                        )
                    }
                }
            }
        } else {
            // Polybuzz-style Character Discovery Feed
            if (filteredCharacters.isEmpty()) {
                EmptyCharacterState(onCreateClick = onNavigateCreate)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 165.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredCharacters, key = { it.id }) { char ->
                        val memCount = memoriesByCharacter[char.id]?.size ?: 0
                        CharacterExploreCard(
                            character = char,
                            memoryCount = memCount,
                            onClick = { onSelectCharacter(char.id) }
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        CreateBannerCard(onClick = onNavigateCreate)
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeoliaCherryLogo(size = 32.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Centre Néolia & Souvenirs",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Base SQLite locale active",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldOnline
                        )
                        Text(
                            text = "${characters.size} personnages • ${allMessages.size} messages • ${allMemories.size} souvenirs permanents stockés sur ton appareil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                if (!hasApiKey) {
                    Button(
                        onClick = {
                            showNotificationsSheet = false
                            onNavigateSettings()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Configurer ma clé API gratuite")
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeQuickTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) NeonFuchsia else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) NeonFuchsia else BorderSubtle)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else TextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun CharacterExploreCard(
    character: CharacterEntity,
    memoryCount: Int,
    onClick: () -> Unit
) {
    val activeMode = remember(character.activeMode) { ChatMode.fromIdOrLabel(character.activeMode) }
    val accent = remember(character.avatarColor) { parseHexColorSafe(character.avatarColor) }
    val drawableId = drawableResForCharacter(character.avatarResName)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("character_card_${character.id}"),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        tonalElevation = 4.dp
    ) {
        Column {
            // Illustrated portrait header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.95f)
            ) {
                when {
                    drawableId != null -> {
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = "Portrait de ${character.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    character.avatarResName.startsWith("uri:") -> {
                        AsyncImage(
                            model = android.net.Uri.parse(character.avatarResName.removePrefix("uri:")),
                            contentDescription = "Portrait de ${character.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.75f), BordeauxDark, DeepVioletBg)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = character.name.take(2).uppercase(),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }
                    }
                }

                // Gradient scrim at bottom of artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, SurfaceDark)
                            )
                        )
                )

                // Ambiance badge top-left
                ModeBadgePill(
                    mode = activeMode,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )

                // Memory count badge top-right
                if (memoryCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = DeepVoidBlack.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = NeonFuchsia,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$memoryCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = character.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                RelationshipHeartsGauge(level = character.relationshipLevel, showPercentage = false)
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonFuchsia.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NeonFuchsia.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            tint = NeonFuchsia,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Discuter",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscussionRowCard(
    character: CharacterEntity,
    lastMessage: String,
    lastTimestamp: Long,
    memoryCount: Int,
    onClick: () -> Unit
) {
    val mode = remember(character.activeMode) { ChatMode.fromIdOrLabel(character.activeMode) }
    val timeLabel = remember(lastTimestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastTimestamp))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("discussion_row_${character.id}"),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                CharacterAvatar(character = character, size = 58.dp)
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(EmeraldOnline)
                        .align(Alignment.BottomEnd)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Text(
                    text = lastMessage.replace("*", ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeBadgePill(mode = mode, compact = true)
                    RelationshipHeartsGauge(level = character.relationshipLevel, showPercentage = false)
                    if (memoryCount > 0) {
                        Text(
                            text = "📌 $memoryCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonFuchsia
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateBannerCard(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceElevated.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, NeonFuchsia.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = NeonFuchsia.copy(alpha = 0.2f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = NeonFuchsia)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Créer ton propre personnage IA",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Définis sa personnalité, son scénario et sa voix en illimité.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun EmptyCharacterState(onCreateClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Psychology,
            contentDescription = null,
            tint = NeonFuchsia,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Aucun personnage trouvé",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Essaie un autre filtre ou crée un compagnon IA sur mesure.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onCreateClick,
            colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Créer un personnage")
        }
    }
}
