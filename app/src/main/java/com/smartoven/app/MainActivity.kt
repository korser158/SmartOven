package com.smartoven.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult   // ← добавить
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts      // ← добавить
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*                                         // LaunchedEffect уже покрыт *
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartoven.app.ui.components.ThinDivider
import com.smartoven.app.ui.editor.EditorScreen
import com.smartoven.app.ui.main.MainScreen
import com.smartoven.app.ui.main.MainViewModel
import com.smartoven.app.ui.programs.ProgramsScreen
import com.smartoven.app.ui.settings.SettingsScreen
import com.smartoven.app.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartOvenTheme {
                MainApp()
            }
        }
    }
}

private data class TabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val icon: ImageVector
)

private val tabs = listOf(
    TabItem("main", "Духовка", Icons.Filled.LocalFireDepartment, Icons.Outlined.LocalFireDepartment),
    TabItem("programs", "Программы", Icons.Filled.Layers, Icons.Outlined.Layers),
    TabItem("settings", "Настройки", Icons.Filled.Tune, Icons.Outlined.Tune)
)

@Composable
fun MainApp() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val mainViewModel: MainViewModel = viewModel()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute?.startsWith("editor") != true

    Scaffold(
        containerColor = Graphite950,
        contentColor = TextPrimary,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = Graphite700,
                    contentColor = TextPrimary,
                    actionColor = Ember,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                OvenBottomBar(navController = navController, currentRoute = currentRoute)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "main",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("main") {
                MainScreen(viewModel = mainViewModel)
            }
            composable("programs") {
                ProgramsScreen(
                    onEditClick = { id ->
                        val route = if (id == null) "editor" else "editor?programId=$id"
                        navController.navigate(route)
                    },
                    snackbarHostState = snackbarHostState
                )
            }
            composable(
                route = "editor?programId={programId}",
                arguments = listOf(navArgument("programId") {
                    type = NavType.IntType
                    defaultValue = -1
                })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getInt("programId") ?: -1
                EditorScreen(
                    programId = if (id == -1) null else id,
                    onBack = { navController.popBackStack() },
                    snackbarHostState = snackbarHostState
                )
            }
            composable("settings") {
                SettingsScreen(snackbarHostState = snackbarHostState)
            }
        }
    }
}

@Composable
private fun OvenBottomBar(navController: NavHostController, currentRoute: String?) {
    Column {
        ThinDivider()
        NavigationBar(
            containerColor = Graphite900,
            contentColor = TextSecondary,
            tonalElevation = 0.dp
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    icon = {
                        Icon(
                            if (selected) tab.selectedIcon else tab.icon,
                            contentDescription = tab.label
                        )
                    },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Ember,
                        selectedTextColor = TextPrimary,
                        indicatorColor = EmberContainer,
                        unselectedIconColor = TextTertiary,
                        unselectedTextColor = TextTertiary
                    )
                )
            }
        }
    }
}