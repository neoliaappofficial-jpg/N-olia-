package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CharacterEntity
import com.example.data.local.MessageEntity
import com.example.data.local.PermanentMemoryEntity
import com.example.data.model.ChatMode
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.NeoliaCherryLogo
import com.example.ui.components.RoleplayFormattedText
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BordeauxDark
import com.example.ui.theme.DeepVioletBg
import com.example.ui.theme.DeepVoidBlack
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonFuchsia
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceTranslucent
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    character: CharacterEntity?,
    messages: List<MessageEntity>,
    memories: List<PermanentMemoryEntity>,
    isStreaming: Boolean,
    streamingMessageId: Long?,
    chatError: String?,
    needsApiKey: Boolean,
    onBack: () -> Unit,
    onOpenMemory: () -> Unit,
    onEditCharacter: () -> Unit,
    onOpenSettings: () -> Unit,
    onSendMessage: (String, String?) -> Unit,
    onStopStreaming: () -> Unit,
    onRegenerateLast: () -> Unit,
    onTogglePin: (MessageEntity) -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onChangeMode: (ChatMode) -> Unit,
    onResetChat: () -> Unit,
    onDismissError: () -> Unit
) {
    if (character == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepVioletBg),
            contentAlignment = Alignment.Center
        ) {
            Text("Chargement...", color = TextSecondary)
        }
        return
    }

    val context = LocalContext.current
    val activeMode = remember(character.activeMode) { ChatMode.fromIdOrLabel(character.activeMode) }
    var inputText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<String?>(null) }
    var pinSelectionMode by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var selectedMessageForMenu by remember { mutableStateOf<MessageEntity?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            attachedImageUri = uri.toString()
        }
    }

    Scaffold(
        containerColor = DeepVioletBg,
        topBar = {
            Surface(
                color = DeepVoidBlack.copy(alpha = 0.94f),
                border = BorderStroke(0.5.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Retour",
                                tint = TextPrimary
                            )
                        }

                        Box {
                            CharacterAvatar(character = character, size = 40.dp)
                            NeoliaCherryLogo(
                                size = 18.dp,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldOnline)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "En ligne • ${activeMode.emoji} ${activeMode.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // 📌 Mémoire (X faits)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenMemory)
                                .testTag("chat_memory_button"),
                            shape = RoundedCornerShape(50),
                            color = NeonFuchsia.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonFuchsia.copy(alpha = 0.55f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "Mémoire permanente",
                                    tint = NeonFuchsia,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${memories.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }

                        // ✨ Épingler toggle
                        IconButton(
                            onClick = { pinSelectionMode = !pinSelectionMode },
                            modifier = Modifier.testTag("chat_pin_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Mode épinglage de souvenirs",
                                tint = if (pinSelectionMode) NeonFuchsia else TextSecondary
                            )
                        }

                        // ⚙️ Mode switcher
                        IconButton(
                            onClick = { showModeSheet = true },
                            modifier = Modifier.testTag("chat_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Changer le mode de discussion",
                                tint = TextSecondary
                            )
                        }
                    }

                    AnimatedVisibility(visible = pinSelectionMode) {
                        Surface(
                            color = NeonFuchsia.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "✨ Mode Épingler : touche un message pour l'enregistrer à vie",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { pinSelectionMode = false },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Fermer le mode épinglage",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = DeepVoidBlack.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, BorderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (attachedImageUri != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            AsyncImage(
                                model = Uri.parse(attachedImageUri),
                                contentDescription = "Image jointe",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Image prête à envoyer",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { attachedImageUri = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Retirer l'image", tint = TextMuted)
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceElevated)
                                .testTag("chat_media_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = "Joindre une image",
                                tint = TextSecondary
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    "Parle ou écris *une action*...",
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonFuchsia,
                                unfocusedBorderColor = BorderSubtle,
                                focusedContainerColor = SurfaceDark,
                                unfocusedContainerColor = SurfaceDark,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field")
                        )

                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (isStreaming) {
                                        onStopStreaming()
                                    } else {
                                        val msg = inputText
                                        val img = attachedImageUri
                                        inputText = ""
                                        attachedImageUri = null
                                        onSendMessage(msg, img)
                                    }
                                }
                                .testTag("chat_send_button"),
                            shape = CircleShape,
                            color = if (isStreaming) BordeauxDark else NeonFuchsia
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isStreaming) Icons.Filled.Stop else Icons.AutoMirrored.Filled.Send,
                                    contentDescription = if (isStreaming) "Arrêter" else "Envoyer",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "100% Gratuit • Mémoire permanente",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 4.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(DeepVoidBlack, DeepVioletBg, Color(0xFF170D26))
                    )
                )
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Scenario intro banner
                if (character.scenario.isNotBlank()) {
                    item(key = "scenario_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceDark.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "SCÉNARIO • ${activeMode.emoji} ${activeMode.label.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeMode.accentColor
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = character.scenario,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                itemsIndexed(messages, key = { _, msg -> msg.id }) { index, message ->
                    val isLastAssistant = message.role == "assistant" && index == messages.lastIndex
                    val isCurrentlyStreaming = isStreaming && message.id == streamingMessageId
                    ChatMessageBubble(
                        message = message,
                        characterName = character.name,
                        isCurrentlyStreaming = isCurrentlyStreaming,
                        isLastAssistant = isLastAssistant,
                        pinSelectionMode = pinSelectionMode,
                        onBubbleClick = {
                            if (pinSelectionMode) {
                                onTogglePin(message)
                            } else {
                                selectedMessageForMenu = message
                            }
                        },
                        onPinClick = { onTogglePin(message) },
                        onRegenerateClick = onRegenerateLast
                    )
                }

                if (chatError != null) {
                    item(key = "error_banner") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BordeauxDark.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, NeonFuchsia),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = chatError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (needsApiKey) {
                                        Button(
                                            onClick = onOpenSettings,
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonFuchsia)
                                        ) {
                                            Text("Configurer ma clé gratuite")
                                        }
                                    }
                                    OutlinedButton(onClick = onDismissError) {
                                        Text("Fermer", color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Message Action Bottom Sheet
    selectedMessageForMenu?.let { msg ->
        ModalBottomSheet(
            onDismissRequest = { selectedMessageForMenu = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Options du message",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                SheetActionRow(
                    icon = if (msg.isPinned) Icons.Filled.Bookmark else Icons.Filled.PushPin,
                    label = if (msg.isPinned) "Retirer l'épingle" else "Épingler au journal de mémoire",
                    tint = NeonFuchsia,
                    onClick = {
                        onTogglePin(msg)
                        selectedMessageForMenu = null
                    }
                )

                if (msg.role == "assistant" && msg.id == messages.lastOrNull()?.id && !isStreaming) {
                    SheetActionRow(
                        icon = Icons.Filled.Refresh,
                        label = "Régénérer la réponse",
                        tint = EmeraldOnline,
                        onClick = {
                            selectedMessageForMenu = null
                            onRegenerateLast()
                        }
                    )
                }

                SheetActionRow(
                    icon = Icons.Filled.ContentCopy,
                    label = "Copier le texte",
                    tint = TextPrimary,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Néolia", msg.content))
                        selectedMessageForMenu = null
                    }
                )

                SheetActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Supprimer ce message",
                    tint = Color(0xFFFF6B81),
                    onClick = {
                        onDeleteMessage(msg.id)
                        selectedMessageForMenu = null
                    }
                )
            }
        }
    }

    // Chat Mode & Character Actions Bottom Sheet
    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ambiance & Contrôle du Chat",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Bascule l'ambiance à tout moment sans perdre la mémoire permanente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                ChatMode.entries.forEach { mode ->
                    val isSelected = activeMode == mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onChangeMode(mode)
                                showModeSheet = false
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) mode.accentColor.copy(alpha = 0.2f) else SurfaceElevated,
                        border = BorderStroke(1.dp, if (isSelected) mode.accentColor else BorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = mode.emoji, style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (isSelected) {
                                Text(
                                    text = "Actif",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mode.accentColor
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showModeSheet = false
                            onEditCharacter()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Éditer fiche")
                    }
                    OutlinedButton(
                        onClick = {
                            showModeSheet = false
                            onResetChat()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nouveau chat")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: MessageEntity,
    characterName: String,
    isCurrentlyStreaming: Boolean,
    isLastAssistant: Boolean,
    pinSelectionMode: Boolean,
    onBubbleClick: () -> Unit,
    onPinClick: () -> Unit,
    onRegenerateClick: () -> Unit
) {
    val isUser = message.role == "user"
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isUser) 20.dp else 6.dp,
        bottomEnd = if (isUser) 6.dp else 20.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (!isUser) {
            Text(
                text = characterName,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(start = 6.dp, bottom = 3.dp)
            )
        }

        Surface(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(bubbleShape)
                .clickable(onClick = onBubbleClick),
            shape = bubbleShape,
            color = if (isUser) BordeauxDark.copy(alpha = 0.78f) else SurfaceTranslucent,
            border = BorderStroke(
                width = if (message.isPinned || pinSelectionMode) 1.5.dp else 1.dp,
                color = when {
                    message.isPinned -> NeonFuchsia
                    pinSelectionMode -> NeonFuchsia.copy(alpha = 0.55f)
                    isUser -> NeonFuchsia.copy(alpha = 0.45f)
                    else -> BorderSubtle
                }
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!message.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(message.imageUri),
                        contentDescription = "Image envoyée",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                RoleplayFormattedText(
                    content = if (message.content.isBlank() && isCurrentlyStreaming) "..." else message.content,
                    isUser = isUser,
                    isStreaming = isCurrentlyStreaming
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (message.isPinned) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = "Souvenir épinglé",
                                tint = NeonFuchsia,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Épinglé",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonFuchsia
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Filled.BookmarkBorder,
                            contentDescription = "Épingler",
                            tint = TextMuted,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable(onClick = onPinClick)
                        )
                    }

                    if (isLastAssistant && !isCurrentlyStreaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onRegenerateClick)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Régénérer",
                                tint = TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Régénérer",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
    }
}
