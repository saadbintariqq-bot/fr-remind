package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.core.configureAppCheck
import com.example.data.model.UiState
import com.example.data.repository.FirestoreRepository
import com.example.service.NotificationHelper
import com.example.ui.MainViewModel
import com.example.ui.components.AddLeadSheet
import com.example.ui.components.AddReminderSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.LeadsScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.theme.FRRemindTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    RADAR("radar", R.string.nav_radar, Icons.Rounded.NotificationsActive, Icons.Outlined.NotificationsActive),
    LEADS("leads", R.string.nav_leads, Icons.Rounded.People, Icons.Outlined.PeopleOutline),
    SCANNER("scanner", R.string.nav_scanner, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    CONNECT("connect", R.string.nav_connect, Icons.Rounded.Hub, Icons.Outlined.Hub)
}

class MainActivity : ComponentActivity() {

    private var incomingSharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        NotificationHelper.ensureChannels(this)
        handleIncomingShare(intent)

        enableEdgeToEdge()
        setContent {
            FRRemindTheme {
                FRRemindRoot(
                    incomingSharedText = incomingSharedText,
                    onConsumeSharedText = { incomingSharedText = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun handleIncomingShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                incomingSharedText = shared
            }
        }
    }
}

@Composable
private fun FRRemindRoot(
    incomingSharedText: String?,
    onConsumeSharedText: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email.orEmpty()
        val displayName = currentUser!!.displayName.orEmpty()

        key(uid) {
            val vm: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer { MainViewModel(FirestoreRepository(context.applicationContext)) }
                }
            )
            AuthenticatedAppShell(
                viewModel = vm,
                userEmail = email,
                userName = displayName,
                incomingSharedText = incomingSharedText,
                onConsumeSharedText = onConsumeSharedText,
                onSignOut = {
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    viewModel: MainViewModel,
    userEmail: String,
    userName: String,
    incomingSharedText: String?,
    onConsumeSharedText: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(AppTab.RADAR) }
    var showAddReminderSheet by remember { mutableStateOf(false) }
    var showAddLeadSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val leadsState by viewModel.leadsState.collectAsStateWithLifecycle()
    val capturedChatsState by viewModel.capturedChatsState.collectAsStateWithLifecycle()
    val connectedAppsState by viewModel.connectedAppsState.collectAsStateWithLifecycle()
    val aiScanState by viewModel.aiScanState.collectAsStateWithLifecycle()
    val sharedChatDraft by viewModel.sharedChatDraft.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val unreadChatsCount = (capturedChatsState as? UiState.Success)?.data?.count { !it.analyzed } ?: 0

    LaunchedEffect(Unit) {
        viewModel.bootstrapWorkspace(context)
    }

    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) {
            viewModel.setSharedChatDraft(incomingSharedText)
            activeTab = AppTab.SCANNER
            onConsumeSharedText()
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = ObsidianSurfaceHigh
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = PureWhite,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = ObsidianSurfaceHigh
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        AppTab.RADAR -> RadarScreen(
                            remindersState = remindersState,
                            leadsState = leadsState,
                            unreadChatsCount = unreadChatsCount,
                            onOpenScanner = { activeTab = AppTab.SCANNER },
                            onOpenLeads = { activeTab = AppTab.LEADS },
                            onAddReminderClick = { showAddReminderSheet = true },
                            onToggleDone = { viewModel.toggleReminderDone(context, it) },
                            onDeleteReminder = { viewModel.deleteReminder(context, it) }
                        )

                        AppTab.LEADS -> LeadsScreen(
                            leadsState = leadsState,
                            onAddLeadClick = { showAddLeadSheet = true },
                            onUpdateLeadStage = { lead, stage, priority ->
                                viewModel.updateLeadStage(lead, stage, priority)
                            },
                            onDeleteLead = { viewModel.deleteLead(it) },
                            onNotifyMessage = { viewModel.notifyMessage(it) }
                        )

                        AppTab.SCANNER -> ScannerScreen(
                            capturedChatsState = capturedChatsState,
                            aiScanState = aiScanState,
                            sharedChatDraft = sharedChatDraft,
                            onClearSharedDraft = { viewModel.clearSharedChatDraft() },
                            onAnalyzeChat = { sender, app, text, chatId ->
                                viewModel.analyzeChat(sender, app, text, chatId)
                            },
                            onSaveAnalysis = { result, chatId ->
                                viewModel.saveAiAnalysis(context, result, chatId)
                            },
                            onResetScan = { viewModel.resetAiScan() },
                            onSyncCaptures = { viewModel.syncIncomingCaptures(context) },
                            onDeleteChat = { viewModel.deleteCapturedChat(it) },
                            onNotifyMessage = { viewModel.notifyMessage(it) }
                        )

                        AppTab.CONNECT -> ConnectScreen(
                            userEmail = userEmail,
                            userName = userName,
                            connectedAppsState = connectedAppsState,
                            onToggleApp = { app, enabled, all ->
                                viewModel.toggleConnectedApp(context, app, enabled, all)
                            },
                            onSignOut = onSignOut,
                            onNotifyMessage = { viewModel.notifyMessage(it) }
                        )
                    }
                }
            }
        }
    }

    if (showAddReminderSheet) {
        AddReminderSheet(
            onDismiss = { showAddReminderSheet = false },
            onSave = { client, title, notes, category, priority, source, due, amount ->
                viewModel.addManualReminder(context, client, title, notes, category, priority, source, due, amount)
                showAddReminderSheet = false
            }
        )
    }

    if (showAddLeadSheet) {
        AddLeadSheet(
            onDismiss = { showAddLeadSheet = false },
            onSave = { name, phone, source, summary, priority, score, stage, action, value ->
                viewModel.addManualLead(name, phone, source, summary, priority, score, stage, action, value)
                showAddLeadSheet = false
            }
        )
    }
}
