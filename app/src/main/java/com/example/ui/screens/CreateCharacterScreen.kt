package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CharacterEntity
import com.example.data.model.ChatMode
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.parseHexColorSafe
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DeepVioletBg
import com.example.ui.theme.DeepVoidBlack
import com.example.ui.theme.NeonFuchsia
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val presetAvatarColors = listOf(
    "#FF2D65",
    "#800A23",
    "#22C55E",
    "#A855F7",
    "#38BDF8",
    "#F59E0B"
)

private val presetVoices = listOf(
    "Douce & Chaleureuse",
    "Veloutée & Magnétique",
    "Grave & Assurée",
    "Posée & Mystérieuse",
    "Poétique & Éthérée",
    "Énergique & Espiègle"
)

@Composable
fun CreateCharacterScreen(
    existingCharacter: CharacterEntity?,
    showBackArrow: Boolean,
    onBack: () -> Unit,
    onSave: (CharacterEntity) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isEditing = existingCharacter != null

    var name by remember(existingCharacter?.id) { mutableStateOf(existingCharacter?.name ?: "") }
    var tagline by remember(existingCharacter?.id) { mutableStateOf(existingCharacter?.tagline ?: "") }
    var personality by remember(existingCharacter?.id) { mutableStateOf(existingCharacter?.personality ?: "") }
    var scenario by remember(existingCharacter?.id) { mutableStateOf(existingCharacter?.scenario ?: "") }
    var firstMessage by remember(existingCharacter?.id) { mutableStateOf(existingCharacter?.firstMessage ?: "") }
    var selectedColor by remember(existingCharacter?.id) {
        mutableStateOf(existingCharacter?.avatarColor ?: "#FF2D65")
    }
    var avatarResName by remember(existingCharacter?.id) {
        mutableStateOf(existingCharacter?.avatarResName ?: "")
    }
    var selectedVoice by remember(existingCharacter?.id) {
        mutableStateOf(existingCharacter?.voiceStyle ?: presetVoices.first())
    }
    var selectedMode by remember(existingCharacter?.id) {
        mutableStateOf(
            existingCharacter?.let { ChatMode.fromIdOrLabel(it.category) } ?: ChatMode.CHILL
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmDeleteDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            avatarResName = "uri:$uri"
        }
    }

    val previewCharacter = CharacterEntity(
        id = existingCharacter?.id ?: 0L,
        name = name.ifBlank { "Nouveau Personnage" },
        tagline = tagline,
        personality = personality,
        scenario = scenario,
        firstMessage = firstMessage,
        avatarColor = selectedColor,
        avatarResName = avatarResName,
        voiceStyle = selectedVoice,
        relationshipLevel = existingCharacter?.relationshipLevel ?: 25,
        category = selectedMode.id,
        activeMode = selectedMode.id
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepVoidBlack, DeepVioletBg)))
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackArrow) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour",
                        tint = TextPrimary
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = NeonFuchsia,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isEditing) "Éditer le personnage" else "Créer un personnage",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (isEditing && onDelete != null && existingCharacter != null) {
                IconButton(onClick = { confirmDeleteDialog = true }) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Supprimer le personnage",
                        tint = Color(0xFFFF6B81)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar Preview + Color & Photo Picker
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CharacterAvatar(character = previewCharacter, size = 70.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Apparence & Aura",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            presetAvatarColors.forEach { hex ->
                                val c = parseHexColorSafe(hex)
                                val selected = selectedColor.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else BorderSubtle,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColor = hex }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choisir une image", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            CreatorTextField(
                label = "Nom du personnage *",
                value = name,
                onValueChange = { name = it; validationError = null },
                placeholder = "Ex: Aria Vance, Orion...",
                testTag = "create_name_input"
            )

            CreatorTextField(
                label = "Accroche courte *",
                value = tagline,
                onValueChange = { tagline = it; validationError = null },
                placeholder = "Ex: Hackeuse rebelle au grand cœur dans Néo-Lyon",
                testTag = "create_tagline_input"
            )

            // Default Ambiance Selector
            Text(
                text = "Ambiance par défaut",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatMode.entries) { mode ->
                    val selected = selectedMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMode = mode },
                        label = { Text("${mode.emoji} ${mode.label}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = mode.accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = TextPrimary,
                            containerColor = SurfaceDark,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = BorderSubtle,
                            selectedBorderColor = mode.accentColor
                        )
                    )
                }
            }

            // Voice Style Selector
            Text(
                text = "Style de voix & expression",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presetVoices) { voice ->
                    val selected = selectedVoice == voice
                    FilterChip(
                        selected = selected,
                        onClick = { selectedVoice = voice },
                        label = { Text(voice) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonFuchsia.copy(alpha = 0.22f),
                            selectedLabelColor = TextPrimary,
                            containerColor = SurfaceDark,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            CreatorTextField(
                label = "Personnalité détaillée *",
                value = personality,
                onValueChange = { personality = it; validationError = null },
                placeholder = "Décris son caractère, ses failles, ses manies, sa façon de parler...",
                minLines = 3,
                maxLines = 6,
                testTag = "create_personality_input"
            )

            CreatorTextField(
                label = "Scénario d'introduction",
                value = scenario,
                onValueChange = { scenario = it },
                placeholder = "Où vous rencontrez-vous et quel est le contexte initial ?",
                minLines = 2,
                maxLines = 5,
                testTag = "create_scenario_input"
            )

            CreatorTextField(
                label = "Premier message *",
                value = firstMessage,
                onValueChange = { firstMessage = it; validationError = null },
                placeholder = "*Elle ajuste son casque néon et te sourit.* Salut, tu attendais quelqu'un ?",
                minLines = 3,
                maxLines = 6,
                testTag = "create_first_msg_input"
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonFuchsia
                )
            }

            Button(
                onClick = {
                    when {
                        name.isBlank() -> validationError = "Le nom est requis."
                        tagline.isBlank() -> validationError = "L'accroche est requise."
                        personality.isBlank() -> validationError = "La personnalité est requise."
                        firstMessage.isBlank() -> validationError = "Le premier message est requis."
                        else -> {
                            onSave(
                                CharacterEntity(
                                    id = existingCharacter?.id ?: 0L,
                                    name = name.trim(),
                                    tagline = tagline.trim(),
                                    personality = personality.trim(),
                                    scenario = scenario.trim(),
                                    firstMessage = firstMessage.trim(),
                                    avatarColor = selectedColor,
                                    avatarResName = avatarResName,
                                    voiceStyle = selectedVoice,
                                    relationshipLevel = existingCharacter?.relationshipLevel ?: 25,
                                    category = selectedMode.id,
                                    activeMode = existingCharacter?.activeMode ?: selectedMode.id,
                                    createdAt = existingCharacter?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_character_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isEditing) "Mettre à jour le personnage" else "Créer & Lancer la discussion",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (confirmDeleteDialog && existingCharacter != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDialog = false },
            containerColor = SurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Supprimer ${existingCharacter.name} ?") },
            text = { Text("La discussion et les souvenirs associés à ce personnage seront supprimés.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteDialog = false
                        onDelete(existingCharacter.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5370))
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDialog = false }) {
                    Text("Annuler", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun CreatorTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 1,
    maxLines: Int = 2,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = TextMuted) },
            minLines = minLines,
            maxLines = maxLines,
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
                .testTag(testTag)
        )
    }
}
