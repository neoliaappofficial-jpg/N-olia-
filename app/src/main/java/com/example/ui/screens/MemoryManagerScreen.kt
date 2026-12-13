package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CharacterEntity
import com.example.data.local.ConversationSummaryEntity
import com.example.data.local.PermanentMemoryEntity
import com.example.data.model.MemoryType
import com.example.data.model.relationshipStageLabel
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.RelationshipHeartsGauge
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DeepVioletBg
import com.example.ui.theme.DeepVoidBlack
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonFuchsia
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun MemoryManagerScreen(
    characters: List<CharacterEntity>,
    initialCharacterId: Long?,
    allMemories: List<PermanentMemoryEntity>,
    allSummaries: List<ConversationSummaryEntity>,
    isSummarizing: Boolean,
    showBackArrow: Boolean,
    onBack: () -> Unit,
    onAddMemory: (Long, String, String) -> Unit,
    onUpdateMemory: (PermanentMemoryEntity, String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onSaveSummary: (Long, String) -> Unit,
    onSummarizeNow: (Long) -> Unit,
    onUpdateRelationship: (Long, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCharId by remember(initialCharacterId, characters) {
        mutableStateOf(
            initialCharacterId ?: characters.firstOrNull()?.id
        )
    }
    val selectedCharacter = remember(selectedCharId, characters) {
        characters.firstOrNull { it.id == selectedCharId } ?: characters.firstOrNull()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedTypeFilter by remember { mutableStateOf<MemoryType?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<PermanentMemoryEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(DeepVoidBlack, DeepVioletBg))
            )
            .statusBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackArrow) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("memory_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour",
                        tint = TextPrimary
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.Psychology,
                contentDescription = null,
                tint = NeonFuchsia,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showBackArrow && selectedCharacter != null) {
                        "Mémoire • ${selectedCharacter.name}"
                    } else {
                        "Mémoire Permanente"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Ce que l'IA n'oubliera jamais",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            if (selectedCharacter != null) {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_memory_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ajouter", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Character Selector Strip (when viewing Global Memory or multiple characters)
        if (!showBackArrow && characters.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(characters, key = { it.id }) { char ->
                    val isSelected = selectedCharacter?.id == char.id
                    val count = allMemories.count { it.characterId == char.id }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedCharId = char.id },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) NeonFuchsia.copy(alpha = 0.2f) else SurfaceDark,
                        border = BorderStroke(1.dp, if (isSelected) NeonFuchsia else BorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CharacterAvatar(character = char, size = 28.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${char.name} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        if (selectedCharacter == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucun personnage disponible.", color = TextSecondary)
            }
            return@Column
        }

        val charMemories = remember(allMemories, selectedCharacter.id) {
            allMemories.filter { it.characterId == selectedCharacter.id }
        }
        val charSummary = remember(allSummaries, selectedCharacter.id) {
            allSummaries.firstOrNull { it.characterId == selectedCharacter.id }
        }

        val tabs = listOf(
            "Faits (${charMemories.size})",
            "Résumé",
            "Relation (${selectedCharacter.relationshipLevel}%)"
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DeepVoidBlack.copy(alpha = 0.6f),
            contentColor = NeonFuchsia,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = NeonFuchsia
                )
            }
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == idx) TextPrimary else TextMuted
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Pinned Facts / Lore / Relationship Memories
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedTypeFilter == null,
                            onClick = { selectedTypeFilter = null },
                            label = { Text("Tous (${charMemories.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonFuchsia.copy(alpha = 0.2f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                    items(MemoryType.entries) { type ->
                        val active = selectedTypeFilter == type
                        FilterChip(
                            selected = active,
                            onClick = { selectedTypeFilter = if (active) null else type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = type.badgeColor.copy(alpha = 0.2f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }

                val filteredMems = remember(charMemories, selectedTypeFilter) {
                    charMemories.filter {
                        selectedTypeFilter == null || MemoryType.fromId(it.memoryType) == selectedTypeFilter
                    }
                }

                if (filteredMems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Aucun souvenir enregistré ici",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Épingle des messages dans le chat ou ajoute un fait clé (ex: « Tu t'appelles Maya »).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredMems, key = { it.id }) { mem ->
                            val type = MemoryType.fromId(mem.memoryType)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = type.badgeColor.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, type.badgeColor.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = type.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = type.badgeColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = mem.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                    }
                                    IconButton(onClick = { editingMemory = mem }) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Modifier",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Supprimer",
                                            tint = Color(0xFFFF6B81),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Editable Story Summary
                var summaryDraft by remember(selectedCharacter.id, charSummary?.summary) {
                    mutableStateOf(charSummary?.summary ?: "")
                }
                LaunchedEffect(charSummary?.summary) {
                    if (charSummary != null) summaryDraft = charSummary.summary
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Résumé de l'histoire (éditable librement)",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Néolia injecte ce résumé dans chaque prompt pour garder la continuité du lore même après des centaines de messages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = summaryDraft,
                        onValueChange = { summaryDraft = it },
                        placeholder = {
                            Text(
                                "Ex: Maya et Lyra ont conclu un pacte au SkyLounge après avoir dérobé la puce Chronos...",
                                color = TextMuted
                            )
                        },
                        minLines = 7,
                        maxLines = 12,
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
                            .testTag("summary_editor")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSaveSummary(selectedCharacter.id, summaryDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_summary_button")
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enregistrer")
                        }
                        OutlinedButton(
                            onClick = { onSummarizeNow(selectedCharacter.id) },
                            enabled = !isSummarizing,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isSummarizing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = NeonFuchsia
                                )
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Résumer IA")
                        }
                    }
                }
            }

            else -> {
                // Relationship Evolution Gauge
                var sliderLevel by remember(selectedCharacter.id, selectedCharacter.relationshipLevel) {
                    mutableFloatStateOf(selectedCharacter.relationshipLevel.toFloat())
                }
                val currentInt = sliderLevel.roundToInt()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, NeonFuchsia.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CharacterAvatar(character = selectedCharacter, size = 76.dp)
                            Text(
                                text = selectedCharacter.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            RelationshipHeartsGauge(level = currentInt)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NeonFuchsia.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, NeonFuchsia.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Statut : ${relationshipStageLabel(currentInt)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonFuchsia,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Ajuster manuellement le lien ($currentInt / 100)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Slider(
                        value = sliderLevel,
                        onValueChange = { sliderLevel = it },
                        onValueChangeFinished = {
                            onUpdateRelationship(selectedCharacter.id, sliderLevel.roundToInt())
                        },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonFuchsia,
                            activeTrackColor = NeonFuchsia,
                            inactiveTrackColor = SurfaceElevated
                        )
                    )

                    Text(
                        text = "L'affinité augmente naturellement à chaque discussion et influence le ton émotionnel de ${selectedCharacter.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }

    if (showAddDialog && selectedCharacter != null) {
        MemoryEditDialog(
            title = "Nouveau souvenir permanent",
            initialContent = "",
            initialType = MemoryType.FACT,
            onDismiss = { showAddDialog = false },
            onConfirm = { type, content ->
                onAddMemory(selectedCharacter.id, type.id, content)
                showAddDialog = false
            }
        )
    }

    editingMemory?.let { mem ->
        MemoryEditDialog(
            title = "Modifier le souvenir",
            initialContent = mem.content,
            initialType = MemoryType.fromId(mem.memoryType),
            onDismiss = { editingMemory = null },
            onConfirm = { type, content ->
                onUpdateMemory(mem, content, type.id)
                editingMemory = null
            }
        )
    }
}

@Composable
private fun MemoryEditDialog(
    title: String,
    initialContent: String,
    initialType: MemoryType,
    onDismiss: () -> Unit,
    onConfirm: (MemoryType, String) -> Unit
) {
    var content by remember { mutableStateOf(initialContent) }
    var selectedType by remember { mutableStateOf(initialType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemoryType.entries.forEach { type ->
                        val active = selectedType == type
                        FilterChip(
                            selected = active,
                            onClick = { selectedType = type },
                            label = { Text(type.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = type.badgeColor.copy(alpha = 0.25f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = {
                        Text("Ex: Tu t'appelles Maya / Tu as volé le badge Chronos", color = TextMuted)
                    },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonFuchsia,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (content.isNotBlank()) onConfirm(selectedType, content) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia)
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextSecondary)
            }
        }
    )
}
