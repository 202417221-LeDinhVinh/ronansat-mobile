package com.ronansat.mobile.ui.navigation

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.ronansat.mobile.R
import com.ronansat.mobile.RonanSatApp
import com.ronansat.mobile.ui.about.AboutScreen
import com.ronansat.mobile.ui.common.RonanSatViewModelFactory
import com.ronansat.mobile.ui.errorlog.ErrorLogScreen
import com.ronansat.mobile.ui.history.HistoryScreen
import com.ronansat.mobile.ui.home.HomeScreen
import com.ronansat.mobile.ui.home.HomeViewModel
import com.ronansat.mobile.ui.liveroom.LiveRoomScreen
import com.ronansat.mobile.ui.login.LoginScreen
import com.ronansat.mobile.ui.nativelab.NativeLabScreen
import com.ronansat.mobile.ui.practice.PracticeSetupScreen
import com.ronansat.mobile.ui.questionbank.QuestionBankScreen
import com.ronansat.mobile.ui.result.ResultScreen
import com.ronansat.mobile.ui.settings.SettingsScreen
import com.ronansat.mobile.ui.splash.SplashScreen
import com.ronansat.mobile.ui.test.TestScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Single-Activity navigation routes. Test arguments travel as query parameters so the
 * ViewModel's SavedStateHandle receives them on every configuration change and process death.
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Lifecycles / SavedStateHandle
 */
object RonanSatRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val HOME = "home"
    const val PRACTICE_SETUP = "practice_setup"
    const val TEST = "test"
    const val RESULT = "result/{attemptId}"
    const val HISTORY = "history"
    const val ERROR_LOG = "error_log"
    const val QUESTION_BANK = "question_bank"
    const val LIVE_ROOM = "live_room"
    const val NATIVE_LAB = "native_lab"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun result(attemptId: Long): String = "result/$attemptId"

    /** Builds the test route; nulls and blanks are omitted so defaults apply. */
    fun test(
        sectionName: String? = null,
        domainNames: List<String> = emptyList(),
        difficultyName: String? = null,
        questionCount: Int = 10,
        timed: Boolean = false,
        questionIds: List<String> = emptyList(),
    ): String = buildString {
        append(TEST)
        val params = mutableListOf<String>()
        sectionName?.takeIf { it.isNotBlank() }?.let { params += "sectionName=$it" }
        if (domainNames.isNotEmpty()) params += "domainNames=" + domainNames.joinToString(",")
        difficultyName?.takeIf { it.isNotBlank() }?.let { params += "difficultyName=$it" }
        params += "questionCount=$questionCount"
        params += "timed=$timed"
        if (questionIds.isNotEmpty()) params += "questionIds=" + questionIds.joinToString(",")
        if (params.isNotEmpty()) {
            append("?")
            append(params.joinToString("&"))
        }
    }
}

val LocalSnackbarHost = staticCompositionLocalOf { SnackbarHostState() }

/** Shared ViewModel factory for every screen. Syllabus: Ch8 UI architecture */
@Composable
fun ronanSatViewModels(): RonanSatViewModelFactory {
    val app = LocalContext.current.applicationContext as RonanSatApp
    return remember(app) { RonanSatViewModelFactory(app.container) }
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
)

private val BottomDestinations = listOf(
    TopLevelDestination(RonanSatRoutes.HOME, R.string.nav_home, Icons.Filled.Home),
    TopLevelDestination(RonanSatRoutes.PRACTICE_SETUP, R.string.nav_practice, Icons.Filled.PlayArrow),
    TopLevelDestination(RonanSatRoutes.HISTORY, R.string.nav_history, Icons.Filled.Schedule),
    TopLevelDestination(RonanSatRoutes.ERROR_LOG, R.string.nav_error_log, Icons.Filled.Warning),
)

private val DrawerDestinations = BottomDestinations + listOf(
    TopLevelDestination(RonanSatRoutes.QUESTION_BANK, R.string.menu_question_bank, Icons.Filled.Storage),
    TopLevelDestination(RonanSatRoutes.LIVE_ROOM, R.string.menu_live_room, Icons.Filled.Info),
    TopLevelDestination(RonanSatRoutes.NATIVE_LAB, R.string.menu_native_lab, Icons.Filled.Science),
    TopLevelDestination(RonanSatRoutes.SETTINGS, R.string.menu_settings, Icons.Filled.Settings),
)

/**
 * Application root: adaptive navigation (bottom bar on compact phones, rail on medium tablets,
 * permanent drawer on expanded screens) around a single NavHost.
 * Syllabus: Ch6 Navigation
 * Syllabus: Ch7 Adaptive UI with WindowSizeClass
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RonanSatAppRoot(widthSizeClass: WindowWidthSizeClass) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val onAuthScreens = currentRoute == RonanSatRoutes.SPLASH || currentRoute == RonanSatRoutes.LOGIN
    val context = LocalContext.current
    val app = context.applicationContext as RonanSatApp
    val scope = rememberCoroutineScope()
    val onShareProgress: () -> Unit = {
        scope.launch(app.container.ioDispatcher) {
            val attempts = app.container.attemptRepository.observeAll().first()
            val text = if (attempts.isEmpty()) {
                context.getString(R.string.share_progress_none)
            } else {
                val best = attempts.maxOf { attempt -> attempt.total }
                context.getString(R.string.share_progress_text, best, attempts.size)
            }
            scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        },
                        context.getString(R.string.common_share_chooser),
                    ),
                )
            }
        }
    }
    val onLogout: () -> Unit = {
        scope.launch {
            app.container.session.clear()
            navController.navigate(RonanSatRoutes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    CompositionLocalProvider(LocalSnackbarHost provides snackbarHostState) {
        val content: @Composable () -> Unit = {
            Scaffold(
                topBar = {
                    if (!onAuthScreens) {
                        RonanSatTopBar(
                            currentRoute = currentRoute,
                            onShareProgress = onShareProgress,
                            onOpenSettings = { navController.navigateSingleTop(RonanSatRoutes.SETTINGS) },
                            onOpenAbout = { navController.navigateSingleTop(RonanSatRoutes.ABOUT) },
                            onLogout = onLogout,
                        )
                    }
                },
                bottomBar = {
                    if (!onAuthScreens && widthSizeClass == WindowWidthSizeClass.Compact) {
                        NavigationBar {
                            BottomDestinations.forEach { destination ->
                                val selected = currentRoute == destination.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navController.navigateSingleTop(destination.route) },
                                    icon = { Icon(destination.icon, contentDescription = null) },
                                    label = { Text(stringResource(destination.labelRes)) },
                                )
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { padding ->
                Row(Modifier.fillMaxSize()) {
                    if (!onAuthScreens && widthSizeClass == WindowWidthSizeClass.Medium) {
                        NavigationRail {
                            BottomDestinations.forEach { destination ->
                                val selected = currentRoute == destination.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navController.navigateSingleTop(destination.route) },
                                    icon = { Icon(destination.icon, contentDescription = null) },
                                    label = { Text(stringResource(destination.labelRes)) },
                                )
                            }
                        }
                    }
                    Box(Modifier.weight(1f).padding(padding)) {
                        RonanSatNavHost(navController)
                    }
                }
            }
        }

        when {
            onAuthScreens -> content()
            widthSizeClass == WindowWidthSizeClass.Expanded -> {
                PermanentNavigationDrawer(drawerContent = {
                    PermanentDrawerSheet {
                        DrawerContent(
                            currentRoute = currentRoute,
                            onNavigate = { navController.navigateSingleTop(it) },
                            onLogout = onLogout,
                        )
                    }
                }) { content() }
            }
            widthSizeClass == WindowWidthSizeClass.Medium -> content()
            else -> {
                ModalNavigationDrawer(
                    drawerState = androidx.compose.material3.rememberDrawerState(DrawerValue.Closed),
                    drawerContent = {
                        androidx.compose.material3.ModalDrawerSheet {
                            val scope = rememberCoroutineScope()
                            val state = androidx.compose.material3.rememberDrawerState(DrawerValue.Closed)
                            DrawerContent(
                                currentRoute = currentRoute,
                                onNavigate = {
                                    navController.navigateSingleTop(it)
                                    scope.launch { state.close() }
                                },
                                onLogout = onLogout,
                            )
                        }
                    },
                ) { content() }
            }
        }
    }
}

@Composable
private fun DrawerContent(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as RonanSatApp
    val displayName by app.container.session.displayName.collectAsStateWithLifecycle(initialValue = null)
    val email by app.container.session.email.collectAsStateWithLifecycle(initialValue = null)
    Text(
        text = displayName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.login_welcome),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(
            start = 28.dp,
            top = 24.dp,
            end = 28.dp,
            bottom = 4.dp,
        ),
    )
    Text(
        text = email?.takeIf { it.isNotBlank() } ?: stringResource(R.string.login_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = 28.dp,
            end = 28.dp,
            bottom = 16.dp,
        ),
    )
    DrawerDestinations.forEach { destination ->
        NavigationDrawerItem(
            label = { Text(stringResource(destination.labelRes)) },
            selected = currentRoute == destination.route,
            onClick = { onNavigate(destination.route) },
            icon = { Icon(destination.icon, contentDescription = null) },
        )
    }
    NavigationDrawerItem(
        label = { Text(stringResource(R.string.menu_about)) },
        selected = currentRoute == RonanSatRoutes.ABOUT,
        onClick = { onNavigate(RonanSatRoutes.ABOUT) },
        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
    )
    NavigationDrawerItem(
        label = { Text(stringResource(R.string.menu_logout)) },
        selected = false,
        onClick = onLogout,
        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RonanSatTopBar(
    currentRoute: String?,
    onShareProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onLogout: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        actions = {
            if (currentRoute != RonanSatRoutes.TEST) {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more_options))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_share_progress)) },
                        leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onShareProgress()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_settings)) },
                        leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onOpenSettings()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_about)) },
                        leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onOpenAbout()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_logout)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onLogout()
                        },
                    )
                }
            }
        },
    )
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Single NavHost replacing nav_graph.xml and all NavHostFragments.
 * Syllabus: Ch6 Navigation
 */
@Composable
fun RonanSatNavHost(navController: NavHostController) {
    val factory = ronanSatViewModels()
    NavHost(navController = navController, startDestination = RonanSatRoutes.SPLASH) {
        composable(RonanSatRoutes.SPLASH) {
            SplashScreen(
                onSignedIn = {
                    navController.navigate(RonanSatRoutes.HOME) {
                        popUpTo(RonanSatRoutes.SPLASH) { inclusive = true }
                    }
                },
                onSignedOut = {
                    navController.navigate(RonanSatRoutes.LOGIN) {
                        popUpTo(RonanSatRoutes.SPLASH) { inclusive = true }
                    }
                },
            )
        }
        composable(RonanSatRoutes.LOGIN) {
            LoginScreen(
                viewModel = viewModel(factory = factory),
                onLoggedIn = {
                    navController.navigate(RonanSatRoutes.HOME) {
                        popUpTo(RonanSatRoutes.LOGIN) { inclusive = true }
                    }
                },
            )
        }
        composable(RonanSatRoutes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(factory = factory)
            HomeScreen(
                viewModel = homeViewModel,
                onQuickStart = {
                    navController.navigate(
                        RonanSatRoutes.test(sectionName = "BOTH", questionCount = 10, timed = true),
                    )
                },
                onCustomPractice = { navController.navigate(RonanSatRoutes.PRACTICE_SETUP) },
            )
        }
        composable(
            route = RonanSatRoutes.PRACTICE_SETUP,
            deepLinks = listOf(navDeepLink { uriPattern = "ronansat://practice" }),
        ) {
            PracticeSetupScreen(
                viewModel = viewModel(factory = factory),
                onStartTest = { section, domains, difficulty, count, timed ->
                    navController.navigate(
                        RonanSatRoutes.test(
                            sectionName = section,
                            domainNames = domains,
                            difficultyName = difficulty,
                            questionCount = count,
                            timed = timed,
                        ),
                    )
                },
            )
        }
        composable(
            route = "${RonanSatRoutes.TEST}?sectionName={sectionName}&domainNames={domainNames}" +
                "&difficultyName={difficultyName}&questionCount={questionCount}" +
                "&timed={timed}&questionIds={questionIds}",
            arguments = listOf(
                navArgument("sectionName") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("domainNames") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("difficultyName") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("questionCount") { type = NavType.IntType; defaultValue = 10 },
                navArgument("timed") { type = NavType.BoolType; defaultValue = false },
                navArgument("questionIds") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) {
            TestScreen(
                viewModel = viewModel(factory = factory),
                onFinished = { attemptId ->
                    navController.navigate(RonanSatRoutes.result(attemptId)) {
                        popUpTo(RonanSatRoutes.PRACTICE_SETUP) { inclusive = false }
                    }
                },
                onLeave = { navController.popBackStack() },
            )
        }
        composable(
            route = RonanSatRoutes.RESULT,
            arguments = listOf(navArgument("attemptId") { type = NavType.LongType }),
        ) {
            ResultScreen(
                viewModel = viewModel(factory = factory),
                onPracticeAgain = { navController.navigate(RonanSatRoutes.PRACTICE_SETUP) },
                onReviewMistakes = { navController.navigate(RonanSatRoutes.ERROR_LOG) },
            )
        }
        composable(RonanSatRoutes.HISTORY) {
            HistoryScreen(
                viewModel = viewModel(factory = factory),
                onOpenAttempt = { attemptId -> navController.navigate(RonanSatRoutes.result(attemptId)) },
            )
        }
        composable(RonanSatRoutes.ERROR_LOG) {
            ErrorLogScreen(
                viewModel = viewModel(factory = factory),
                onPracticeQuestions = { ids ->
                    navController.navigate(RonanSatRoutes.test(questionIds = ids))
                },
            )
        }
        composable(RonanSatRoutes.QUESTION_BANK) {
            QuestionBankScreen(viewModel = viewModel(factory = factory))
        }
        composable(RonanSatRoutes.LIVE_ROOM) {
            LiveRoomScreen(viewModel = viewModel(factory = factory))
        }
        composable(RonanSatRoutes.NATIVE_LAB) {
            NativeLabScreen()
        }
        composable(RonanSatRoutes.SETTINGS) {
            SettingsScreen(viewModel = viewModel(factory = factory))
        }
        composable(RonanSatRoutes.ABOUT) {
            AboutScreen()
        }
    }
}
