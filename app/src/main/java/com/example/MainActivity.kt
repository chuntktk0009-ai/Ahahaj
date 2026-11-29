package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.RubikRepository
import com.example.learn.LessonsCurriculum
import com.example.ui.screens.CameraScanScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SolverGuideScreen
import com.example.ui.screens.SolverInputScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.RubikMasterTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.SolverViewModel

object AppRoutes {
    const val HOME = "home"
    const val SOLVE_INPUT = "solve_input"
    const val SOLVE_GUIDE = "solve_guide"
    const val SCAN = "scan"
    const val LEARN = "learn"
    const val PRACTICE = "practice"
    const val TIMER = "timer"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TOP_LEVEL_TABS = listOf(
    NavTab(AppRoutes.HOME, "Trang chủ", Icons.Rounded.Home),
    NavTab(AppRoutes.SOLVE_INPUT, "Giải", Icons.Rounded.Palette),
    NavTab(AppRoutes.SCAN, "Quét", Icons.Rounded.CameraAlt),
    NavTab(AppRoutes.LEARN, "Học", Icons.Rounded.School),
    NavTab(AppRoutes.PRACTICE, "Luyện", Icons.Rounded.Casino),
    NavTab(AppRoutes.TIMER, "Đồng hồ", Icons.Rounded.Timer)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RubikMasterApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RubikMasterApp(
    appViewModel: AppViewModel = viewModel(),
    solverViewModel: SolverViewModel = viewModel()
) {
    val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
    val easyModeDefault by appViewModel.easyModeDefault.collectAsStateWithLifecycle()
    val playbackSpeed by appViewModel.playbackSpeed.collectAsStateWithLifecycle()
    val solveHistory by appViewModel.solveHistory.collectAsStateWithLifecycle()
    val timerStats by appViewModel.timerStats.collectAsStateWithLifecycle()
    val lessonProgress by appViewModel.lessonProgressMap.collectAsStateWithLifecycle()
    val solverUiState by solverViewModel.uiState.collectAsStateWithLifecycle()

    var pendingTimerScramble by remember { mutableStateOf<String?>(null) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    RubikMasterTheme(themeMode = themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    if (currentRoute == AppRoutes.SOLVE_GUIDE) {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = "Hướng dẫn xoay 3D",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("guide_back_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại")
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && currentRoute != AppRoutes.SOLVE_GUIDE) {
                        NavigationBar {
                            TOP_LEVEL_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_tab_${tab.route}")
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
                    if (useNavRail && currentRoute != AppRoutes.SOLVE_GUIDE) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            TOP_LEVEL_TABS.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.HOME
                        ) {
                            composable(AppRoutes.HOME) {
                                val completedLessons = LessonsCurriculum.lessons.count {
                                    lessonProgress[it.id]?.isCompleted == true
                                }
                                val bestFormatted = timerStats.bestMs?.let { RubikRepository.formatTimeMs(it) }
                                HomeScreen(
                                    themeMode = themeMode,
                                    easyModeDefault = easyModeDefault,
                                    completedLessonsCount = completedLessons,
                                    totalLessonsCount = LessonsCurriculum.lessons.size,
                                    bestTimeFormatted = bestFormatted,
                                    onCycleThemeMode = appViewModel::cycleThemeMode,
                                    onToggleEasyMode = appViewModel::setEasyModeDefault,
                                    onNavigateToSolve = { navigateTopLevel(AppRoutes.SOLVE_INPUT) },
                                    onNavigateToScan = { navigateTopLevel(AppRoutes.SCAN) },
                                    onNavigateToLearn = { navigateTopLevel(AppRoutes.LEARN) },
                                    onNavigateToPractice = { navigateTopLevel(AppRoutes.PRACTICE) },
                                    onNavigateToTimer = { navigateTopLevel(AppRoutes.TIMER) }
                                )
                            }

                            composable(AppRoutes.SOLVE_INPUT) {
                                SolverInputScreen(
                                    uiState = solverUiState,
                                    onSelectFace = solverViewModel::selectFace,
                                    onSelectBrushColor = solverViewModel::selectBrushColor,
                                    onPaintFacelet = solverViewModel::paintFacelet,
                                    onUndo = solverViewModel::undo,
                                    onClearFace = solverViewModel::clearCurrentFace,
                                    onResetAll = solverViewModel::resetAllFaces,
                                    onLoadScrambleSample = { solverViewModel.loadRandomScramble(16) },
                                    onValidate = { solverViewModel.validateInput() },
                                    onSolve = {
                                        solverViewModel.solveCurrentInput {
                                            navController.navigate(AppRoutes.SOLVE_GUIDE)
                                        }
                                    },
                                    onOpenCameraScan = { navigateTopLevel(AppRoutes.SCAN) }
                                )
                            }

                            composable(AppRoutes.SOLVE_GUIDE) {
                                SolverGuideScreen(
                                    initialCube = solverUiState.initialCubeForGuide,
                                    solveResult = solverUiState.solveResult,
                                    isEasyMode = easyModeDefault,
                                    playbackSpeed = playbackSpeed,
                                    onToggleEasyMode = appViewModel::setEasyModeDefault,
                                    onSpeedChange = appViewModel::setPlaybackSpeed,
                                    onBackToInput = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.SCAN) {
                                CameraScanScreen(
                                    uiState = solverUiState,
                                    onCommitScannedFace = solverViewModel::applyScannedFace,
                                    onGoToManualInput = { navigateTopLevel(AppRoutes.SOLVE_INPUT) },
                                    onSolveAllScanned = {
                                        solverViewModel.solveCurrentInput {
                                            navController.navigate(AppRoutes.SOLVE_GUIDE)
                                        }
                                    }
                                )
                            }

                            composable(AppRoutes.LEARN) {
                                LearnScreen(
                                    progressMap = lessonProgress,
                                    onRecordLessonProgress = appViewModel::markLessonCompleted
                                )
                            }

                            composable(AppRoutes.PRACTICE) {
                                PracticeScreen(
                                    onSolveThisCube = { cubeState ->
                                        solverViewModel.solveSpecificState(cubeState) {
                                            navController.navigate(AppRoutes.SOLVE_GUIDE)
                                        }
                                    },
                                    onPracticeWithTimer = { scramble ->
                                        pendingTimerScramble = scramble
                                        navigateTopLevel(AppRoutes.TIMER)
                                    }
                                )
                            }

                            composable(AppRoutes.TIMER) {
                                TimerScreen(
                                    solveHistory = solveHistory,
                                    stats = timerStats,
                                    initialScramble = pendingTimerScramble,
                                    onSaveSolve = { timeMs, scramble ->
                                        pendingTimerScramble = null
                                        appViewModel.saveSolveTime(timeMs, scramble)
                                    },
                                    onTogglePlusTwo = appViewModel::togglePlusTwo,
                                    onToggleDnf = appViewModel::toggleDnf,
                                    onDeleteSolve = appViewModel::deleteSolve,
                                    onClearAll = appViewModel::clearAllSolves
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
