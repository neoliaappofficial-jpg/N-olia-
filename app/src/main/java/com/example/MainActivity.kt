package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreateCharacterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MemoryManagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeepVioletBg
import com.example.ui.theme.DeepVoidBlack
import com.example.ui.theme.NeonFuchsia
import com.example.ui.theme.NeoliaTheme
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.NeoliaViewModel

private object NeoliaRoutes {
    const val DISCOVER = "discover"
    const val DISCUSSIONS = "discussions"
    const val CREATE = "create"
    const val GLOBAL_MEMORY = "global_memory"
    const val PROFILE = "profile"
    const val CHAT = "chat/{characterId}"
    const val MEMORY = "memory/{characterId}"
    const val EDIT_CHARACTER = "edit_character/{characterId}"

    fun chat(id: Long) = "chat/$id"
    fun memory(id: Long) = "memory/$id"
    fun editCharacter(id: Long) = "edit_character/$id"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeoliaTheme {
                NeoliaApp()
            }
        }
    }
}

@Composable
fun NeoliaApp(viewModel: NeoliaViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    val allMemories by viewModel.allMemories.collectAsStateWithLifecycle()
    val allSummaries by viewModel.allSummaries.collectAsStateWithLifecycle()
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val streamingCharacterId by viewModel.streamingCharacterId.collectAsStateWithLifecycle()
    val streamingMessageId by viewModel.streamingMessageId.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val needsApiKey by viewModel.needsApiKey.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()
    val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()
    val isSummarizing by viewModel.isSummarizing.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val bottomTabs = remember {
        listOf(
            BottomNavTab(
                route = NeoliaRoutes.DISCOVER,
                label = "Découvrir",
                selectedIcon = Icons.Filled.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                testTag = "nav_discover"
            ),
            BottomNavTab(
                route = NeoliaRoutes.DISCUSSIONS,
                label = "Discussions",
                selectedIcon = Icons.AutoMirrored.Filled.Chat,
                unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
                testTag = "nav_discussions"
            ),
            BottomNavTab(
                route = NeoliaRoutes.CREATE,
                label = "Créer",
                selectedIcon = Icons.Filled.AddCircle,
                unselectedIcon = Icons.Outlined.AddCircleOutline,
                testTag = "nav_create"
            ),
            BottomNavTab(
                route = NeoliaRoutes.GLOBAL_MEMORY,
                label = "Mémoire",
                selectedIcon = Icons.Filled.Psychology,
                unselectedIcon = Icons.Outlined.Psychology,
                testTag = "nav_memory"
            ),
            BottomNavTab(
                route = NeoliaRoutes.PROFILE,
                label = "Profil",
                selectedIcon = Icons.Filled.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_profile"
            )
        )
    }

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = DeepVioletBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = DeepVoidBlack.copy(alpha = 0.96f),
                    tonalElevation = 8.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NeonFuchsia,
                                selectedTextColor = TextPrimary,
                                indicatorColor = SurfaceElevated,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = NeoliaRoutes.DISCOVER
            ) {
                composable(NeoliaRoutes.DISCOVER) {
                    HomeScreen(
                        characters = characters,
                        allMessages = allMessages,
                        allMemories = allMemories,
                        showDiscussionsOnly = false,
                        hasApiKey = settings.apiKey.isNotBlank(),
                        onSelectCharacter = { id -> navController.navigate(NeoliaRoutes.chat(id)) },
                        onSwitchToDiscussions = { navigateTopTab(NeoliaRoutes.DISCUSSIONS) },
                        onSwitchToExplore = { },
                        onNavigateCreate = { navigateTopTab(NeoliaRoutes.CREATE) },
                        onNavigateGlobalMemory = { navigateTopTab(NeoliaRoutes.GLOBAL_MEMORY) },
                        onNavigateSettings = { navigateTopTab(NeoliaRoutes.PROFILE) }
                    )
                }

                composable(NeoliaRoutes.DISCUSSIONS) {
                    HomeScreen(
                        characters = characters,
                        allMessages = allMessages,
                        allMemories = allMemories,
                        showDiscussionsOnly = true,
                        hasApiKey = settings.apiKey.isNotBlank(),
                        onSelectCharacter = { id -> navController.navigate(NeoliaRoutes.chat(id)) },
                        onSwitchToDiscussions = { },
                        onSwitchToExplore = { navigateTopTab(NeoliaRoutes.DISCOVER) },
                        onNavigateCreate = { navigateTopTab(NeoliaRoutes.CREATE) },
                        onNavigateGlobalMemory = { navigateTopTab(NeoliaRoutes.GLOBAL_MEMORY) },
                        onNavigateSettings = { navigateTopTab(NeoliaRoutes.PROFILE) }
                    )
                }

                composable(NeoliaRoutes.CREATE) {
                    CreateCharacterScreen(
                        existingCharacter = null,
                        showBackArrow = false,
                        onBack = { navController.popBackStack() },
                        onSave = { newChar ->
                            viewModel.saveCharacter(newChar) { createdId ->
                                navController.navigate(NeoliaRoutes.chat(createdId))
                            }
                        }
                    )
                }

                composable(NeoliaRoutes.GLOBAL_MEMORY) {
                    MemoryManagerScreen(
                        characters = characters,
                        initialCharacterId = characters.firstOrNull()?.id,
                        allMemories = allMemories,
                        allSummaries = allSummaries,
                        isSummarizing = isSummarizing,
                        showBackArrow = false,
                        onBack = { },
                        onAddMemory = viewModel::addMemory,
                        onUpdateMemory = viewModel::updateMemory,
                        onDeleteMemory = viewModel::deleteMemory,
                        onSaveSummary = viewModel::saveSummary,
                        onSummarizeNow = viewModel::summarizeNow,
                        onUpdateRelationship = viewModel::updateRelationshipLevel
                    )
                }

                composable(NeoliaRoutes.PROFILE) {
                    SettingsScreen(
                        settings = settings,
                        connectionTestState = connectionTestState,
                        isTestingConnection = isTestingConnection,
                        characterCount = characters.size,
                        memoryCount = allMemories.size,
                        onSaveApiConfig = viewModel::saveApiConfig,
                        onTestConnection = viewModel::testConnection,
                        onSavePersona = viewModel::savePersona,
                        onExportJson = viewModel::exportBackupJson,
                        onImportJson = viewModel::importBackupJson
                    )
                }

                composable(
                    route = NeoliaRoutes.CHAT,
                    arguments = listOf(navArgument("characterId") { type = NavType.LongType })
                ) { entry ->
                    val charId = entry.arguments?.getLong("characterId") ?: return@composable
                    val character by viewModel.observeCharacter(charId).collectAsStateWithLifecycle(initialValue = null)
                    val messages by viewModel.observeMessages(charId).collectAsStateWithLifecycle(initialValue = emptyList())
                    val memories by viewModel.observeMemories(charId).collectAsStateWithLifecycle(initialValue = emptyList())

                    ChatScreen(
                        character = character,
                        messages = messages,
                        memories = memories,
                        isStreaming = streamingCharacterId == charId,
                        streamingMessageId = streamingMessageId,
                        chatError = chatError,
                        needsApiKey = needsApiKey,
                        onBack = { navController.popBackStack() },
                        onOpenMemory = { navController.navigate(NeoliaRoutes.memory(charId)) },
                        onEditCharacter = { navController.navigate(NeoliaRoutes.editCharacter(charId)) },
                        onOpenSettings = {
                            viewModel.clearChatError()
                            navigateTopTab(NeoliaRoutes.PROFILE)
                        },
                        onSendMessage = { text, img -> viewModel.sendMessage(charId, text, img) },
                        onStopStreaming = viewModel::stopStreaming,
                        onRegenerateLast = { viewModel.regenerateLastReply(charId) },
                        onTogglePin = viewModel::togglePinMessage,
                        onDeleteMessage = viewModel::deleteMessage,
                        onChangeMode = { mode -> viewModel.updateActiveMode(charId, mode) },
                        onResetChat = { character?.let(viewModel::resetConversation) },
                        onDismissError = viewModel::clearChatError
                    )
                }

                composable(
                    route = NeoliaRoutes.MEMORY,
                    arguments = listOf(navArgument("characterId") { type = NavType.LongType })
                ) { entry ->
                    val charId = entry.arguments?.getLong("characterId") ?: return@composable
                    MemoryManagerScreen(
                        characters = characters,
                        initialCharacterId = charId,
                        allMemories = allMemories,
                        allSummaries = allSummaries,
                        isSummarizing = isSummarizing,
                        showBackArrow = true,
                        onBack = { navController.popBackStack() },
                        onAddMemory = viewModel::addMemory,
                        onUpdateMemory = viewModel::updateMemory,
                        onDeleteMemory = viewModel::deleteMemory,
                        onSaveSummary = viewModel::saveSummary,
                        onSummarizeNow = viewModel::summarizeNow,
                        onUpdateRelationship = viewModel::updateRelationshipLevel
                    )
                }

                composable(
                    route = NeoliaRoutes.EDIT_CHARACTER,
                    arguments = listOf(navArgument("characterId") { type = NavType.LongType })
                ) { entry ->
                    val charId = entry.arguments?.getLong("characterId") ?: return@composable
                    val existing = characters.firstOrNull { it.id == charId }
                    CreateCharacterScreen(
                        existingCharacter = existing,
                        showBackArrow = true,
                        onBack = { navController.popBackStack() },
                        onSave = { updated ->
                            viewModel.saveCharacter(updated) {
                                navController.popBackStack()
                            }
                        },
                        onDelete = { id ->
                            viewModel.deleteCharacter(id) {
                                navController.popBackStack(NeoliaRoutes.DISCOVER, inclusive = false)
                            }
                        }
                    )
                }
            }
        }
    }
}
