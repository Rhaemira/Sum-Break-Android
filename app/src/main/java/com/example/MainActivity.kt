package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.audio.SoundEffectsManager
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.AppUpdateConfig
import com.example.data.PlayerSettings
import com.example.data.SettingsRepository
import com.example.data.SumBreakRepository
import com.example.engine.Difficulty
import com.example.engine.ReplicatedWorkerPool
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.EndlessScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalSumBreakPalette
import com.example.ui.theme.SumBreakTheme
import com.example.viewmodel.SumBreakViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_HOME = "home"
private const val ROUTE_ENDLESS = "endless"
private const val ROUTE_STATS = "stats"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_GAME = "game"
private const val ROUTE_HOW_TO_PLAY = "how_to_play"

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_TABS = listOf(
    TopTab(ROUTE_HOME, R.string.nav_home, Icons.Rounded.GridView, Icons.Outlined.GridView),
    TopTab(ROUTE_ENDLESS, R.string.nav_arcade, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopTab(ROUTE_STATS, R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    TopTab(ROUTE_SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
)

data class LaunchRequest(
    val destination: String,
    val presetGridSize: Int = 5,
    val presetDifficulty: Difficulty = Difficulty.CHALLENGING,
    val presetWildcard: Boolean = true,
) {
    companion object {
        fun fromIntent(intent: Intent?): LaunchRequest? {
            val dest = intent?.getStringExtra(LaunchContract.EXTRA_LAUNCH_DESTINATION) ?: return null
            val size = intent.getIntExtra(LaunchContract.EXTRA_PRESET_GRID_SIZE, 5).coerceIn(3, 6)
            val diffName = intent.getStringExtra(LaunchContract.EXTRA_PRESET_DIFFICULTY)
            val diff = Difficulty.entries.firstOrNull { it.name == diffName } ?: Difficulty.CHALLENGING
            val wild = intent.getBooleanExtra(LaunchContract.EXTRA_PRESET_WILDCARD, true)
            return LaunchRequest(dest, size, diff, wild)
        }
    }
}

class MainActivity : ComponentActivity() {
    private var pendingLaunchRequest by mutableStateOf<LaunchRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingLaunchRequest = LaunchRequest.fromIntent(intent)
        val settingsRepo = SettingsRepository(applicationContext)
        setContent {
            val liveSettings by settingsRepo.settingsFlow.collectAsStateWithLifecycle(
                initialValue = PlayerSettings()
            )
            SumBreakTheme(
                themeOption = liveSettings.themeOption,
                themeMode = liveSettings.themeMode,
            ) {
                AppNavigation(
                    pendingLaunchRequest = pendingLaunchRequest,
                    onConsumeLaunchRequest = { pendingLaunchRequest = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingLaunchRequest = LaunchRequest.fromIntent(intent)
    }
}

@Composable
fun AppNavigation(
    pendingLaunchRequest: LaunchRequest? = null,
    onConsumeLaunchRequest: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = LocalSumBreakPalette.current
    val isFirebaseReady = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }
    if (!isFirebaseReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Firebase Config Required",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.accent,
                )
                Text(
                    text = "This APK was built without app/google-services.json. Add your GOOGLE_SERVICES_JSON secret in GitHub Actions and re-run the build to enable Google Sign-In and cloud sync.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                )
            }
        }
        return
    }

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val updateRepository = remember(context) { SumBreakRepository(context.applicationContext) }
    val liveUpdateConfig by updateRepository.observeAppUpdateConfig()
        .collectAsStateWithLifecycle(initialValue = null)
    var activeUpdateConfig by remember { mutableStateOf<AppUpdateConfig?>(null) }
    var dismissedUpdateKey by remember { mutableStateOf<String?>(null) }
    var manualOpenUpdateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(liveUpdateConfig) {
        activeUpdateConfig = liveUpdateConfig
    }

    DisposableEffect(lifecycleOwner, updateRepository) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch {
                    val fresh = updateRepository.fetchAppUpdateConfig()
                    if (fresh != null) {
                        activeUpdateConfig = fresh
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val updateAvailable = activeUpdateConfig?.isUpdateAvailableFor(
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME,
    ) == true
    val isMandatoryUpdate = activeUpdateConfig?.isMandatoryFor(BuildConfig.VERSION_CODE) == true
    val updateKey = activeUpdateConfig?.let {
        "${it.latestVersionCode}:${it.latestVersionName}:${it.minSupportedVersionCode}:${it.forceUpdate}"
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser },
        )
    } else {
        key(user.uid) {
            AuthenticatedAppShell(
                currentUserId = user.uid,
                displayName = user.displayName,
                userEmail = user.email,
                pendingLaunchRequest = pendingLaunchRequest,
                onConsumeLaunchRequest = onConsumeLaunchRequest,
                updateAvailableConfig = activeUpdateConfig,
                onCheckForUpdates = {
                    val fresh = updateRepository.fetchAppUpdateConfig()
                    if (fresh != null) {
                        activeUpdateConfig = fresh
                    }
                    val candidate = fresh ?: activeUpdateConfig
                    when {
                        candidate == null -> context.getString(R.string.settings_updates_unavailable)
                        candidate.isUpdateAvailableFor(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME) -> {
                            manualOpenUpdateDialog = true
                            null
                        }
                        else -> context.getString(R.string.settings_updates_up_to_date, BuildConfig.VERSION_NAME)
                    }
                },
            )
        }
    }

    val updateSnapshot = activeUpdateConfig
    if (updateSnapshot != null &&
        updateAvailable &&
        (isMandatoryUpdate || manualOpenUpdateDialog || dismissedUpdateKey != updateKey)
    ) {
        UpdateAvailableDialog(
            config = updateSnapshot,
            isMandatory = isMandatoryUpdate,
            onDismiss = {
                manualOpenUpdateDialog = false
                dismissedUpdateKey = updateKey
            },
        )
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    displayName: String?,
    userEmail: String?,
    pendingLaunchRequest: LaunchRequest?,
    onConsumeLaunchRequest: () -> Unit,
    updateAvailableConfig: AppUpdateConfig?,
    onCheckForUpdates: suspend () -> String?,
) {
    val context = LocalContext.current
    val palette = LocalSumBreakPalette.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val soundManager = remember { SoundEffectsManager() }

    DisposableEffect(soundManager) {
        onDispose { soundManager.release() }
    }

    val viewModel: SumBreakViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SumBreakViewModel(
                    appContext = app.applicationContext,
                    repository = SumBreakRepository(db),
                    settingsRepository = SettingsRepository(app.applicationContext),
                    workerPool = ReplicatedWorkerPool(),
                    soundManager = soundManager,
                    currentUserId = currentUserId,
                    currentDisplayName = displayName,
                )
            }
        },
    )

    val userStatsState by viewModel.userStats.collectAsStateWithLifecycle()
    val levelProgressState by viewModel.levelProgressMap.collectAsStateWithLifecycle()
    val dailyCompletionsState by viewModel.dailyCompletionsMap.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.solverTelemetry.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val isAccountActionBusy by viewModel.isAccountActionBusy.collectAsStateWithLifecycle()
    val accountStatusMessage by viewModel.accountStatusMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopChrome = currentRoute in TOP_TABS.map { it.route }

    LaunchedEffect(pendingLaunchRequest) {
        val req = pendingLaunchRequest ?: return@LaunchedEffect
        when (req.destination) {
            LaunchContract.DEST_DAILY -> {
                viewModel.startDailyChallenge()
                navController.navigate(ROUTE_GAME) { launchSingleTop = true }
            }
            LaunchContract.DEST_RESUME -> {
                if (viewModel.hasActiveBoard()) {
                    navController.navigate(ROUTE_GAME) { launchSingleTop = true }
                } else {
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
            }
            LaunchContract.DEST_ENDLESS -> {
                navController.navigate(ROUTE_ENDLESS) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            LaunchContract.DEST_ENDLESS_PRESET -> {
                viewModel.startEndlessPuzzle(
                    rows = req.presetGridSize,
                    cols = req.presetGridSize,
                    difficulty = req.presetDifficulty,
                    allowWildcard = req.presetWildcard,
                )
                navController.navigate(ROUTE_GAME) { launchSingleTop = true }
            }
            LaunchContract.DEST_STATS -> {
                navController.navigate(ROUTE_STATS) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            LaunchContract.DEST_HOME -> {
                navController.navigate(ROUTE_HOME) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
        onConsumeLaunchRequest()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom))),
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentColor = palette.textPrimary,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = palette.navBar,
                        contentColor = palette.accent,
                    ) {
                        TOP_TABS.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    indicatorColor = palette.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = palette.textMuted,
                                    unselectedTextColor = palette.textMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopChrome && useNavRail) {
                    NavigationRail(
                        containerColor = palette.navBar,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        TOP_TABS.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any {
                                it.route == tab.route
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    indicatorColor = palette.accent.copy(alpha = 0.16f),
                                    unselectedIconColor = palette.textMuted,
                                    unselectedTextColor = palette.textMuted,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(ROUTE_HOME) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                HomeScreen(
                                    displayName = displayName,
                                    userStatsState = userStatsState,
                                    levelProgressState = levelProgressState,
                                    dailyCompletionsState = dailyCompletionsState,
                                    onPlayCampaignLevel = { levelId ->
                                        viewModel.startCampaignLevel(levelId)
                                        navController.navigate(ROUTE_GAME)
                                    },
                                    onPlayDailyChallenge = {
                                        viewModel.startDailyChallenge()
                                        navController.navigate(ROUTE_GAME)
                                    },
                                    onOpenHowToPlay = { navController.navigate(ROUTE_HOW_TO_PLAY) },
                                )
                            }
                        }

                        composable(ROUTE_ENDLESS) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                EndlessScreen(
                                    onLaunchEndless = { rows, cols, difficulty, allowWildcard ->
                                        viewModel.startEndlessPuzzle(rows, cols, difficulty, allowWildcard)
                                        navController.navigate(ROUTE_GAME)
                                    },
                                )
                            }
                        }

                        composable(ROUTE_STATS) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                StatsScreen(
                                    userStatsState = userStatsState,
                                    levelProgressState = levelProgressState,
                                    dailyCompletionsState = dailyCompletionsState,
                                )
                            }
                        }

                        composable(ROUTE_SETTINGS) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                SettingsScreen(
                                    settings = settings,
                                    userEmail = userEmail,
                                    isAccountActionBusy = isAccountActionBusy,
                                    accountStatusMessage = accountStatusMessage,
                                    onDismissAccountStatus = viewModel::dismissAccountStatusMessage,
                                    onSelectTheme = viewModel::setThemeOption,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onSelectIconTheme = viewModel::setIconThemeOption,
                                    onSetSyncIconWithTheme = viewModel::setSyncIconWithTheme,
                                    onToggleSound = viewModel::toggleSound,
                                    onToggleHaptics = viewModel::toggleHaptics,
                                    onToggleValidTargets = viewModel::toggleValidTargets,
                                    onToggleWorkerBadge = viewModel::toggleWorkerBadge,
                                    onSetLiveActivityEnabled = viewModel::setLiveActivityEnabled,
                                    onWorkerCountChanged = viewModel::setWorkerCount,
                                    onOpenHowToPlay = { navController.navigate(ROUTE_HOW_TO_PLAY) },
                                    onResetAllProgress = viewModel::resetAllProgress,
                                    onDeleteAccountAndData = {
                                        viewModel.deleteAccountAndData(context, credentialManager)
                                    },
                                    onSignOut = {
                                        signOutUser(context, credentialManager, scope)
                                    },
                                    updateAvailableConfig = updateAvailableConfig,
                                    onCheckForUpdates = onCheckForUpdates,
                                )
                            }
                        }

                        composable(ROUTE_GAME) {
                            GameScreen(
                                state = gameState,
                                settings = settings,
                                telemetry = telemetry,
                                soundManager = soundManager,
                                onBack = { navController.popBackStack() },
                                onOpenHowToPlay = { navController.navigate(ROUTE_HOW_TO_PLAY) },
                                onCellTap = viewModel::onCellTapped,
                                onDragMerge = viewModel::attemptDragMerge,
                                onUndo = viewModel::undo,
                                onRestart = viewModel::restartLevel,
                                onRewindSolvable = viewModel::rewindToSolvableState,
                                onDismissDeadEnd = viewModel::dismissDeadEndModal,
                                onRequestHint = viewModel::requestHint,
                                onApplyHint = viewModel::applyActiveHint,
                                onRequestSolution = viewModel::requestFullSolution,
                                onStepSolutionForward = viewModel::stepSolutionForward,
                                onStepSolutionBackward = viewModel::stepSolutionBackward,
                                onToggleSolutionAutoPlay = viewModel::toggleSolutionAutoPlay,
                                onToggleSolutionSpeed = viewModel::toggleSolutionSpeed,
                                onExitSolutionMode = viewModel::exitSolutionMode,
                                onNextLevel = { nextId -> viewModel.startCampaignLevel(nextId) },
                                onNewEndlessBoard = {
                                    viewModel.startEndlessPuzzle(
                                        gameState.level.rows,
                                        gameState.level.cols,
                                        gameState.level.difficulty,
                                        gameState.level.initialCells.any { it == com.example.engine.BoardState.WILDCARD_X2 },
                                    )
                                },
                                onWorkerCountChanged = viewModel::setWorkerCount,
                                onPinLiveActivity = viewModel::pinOrUnpinLiveActivity,
                                isLiveActivityPinned = viewModel::isLiveActivityPinnedForCurrentRun,
                                onScreenVisibilityChanged = viewModel::setInGameScreen,
                            )
                        }

                        composable(ROUTE_HOW_TO_PLAY) {
                            HowToPlayScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
