package ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ui.screens.workouts.WorkoutsScreen
import ui.auth.RegisterScreen
import ui.auth.LoginScreen
import ui.screens.profile.ProfileScreen
import ui.auth.AuthViewModel
import ui.auth.AuthState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.navigation.NavType
import androidx.navigation.navArgument
import ui.screens.calendar.HistoryDetailScreen
import ui.screens.calendar.HistoryScreen
import ui.screens.profile.EditProfileScreen
import ui.screens.session.SessionViewModel
import ui.screens.workouts.RunSessionScreen
import ui.screens.workouts.CreateSessionScreen
import ui.screens.workouts.EditSessionScreen
import ui.screens.workouts.ExercisePickerScreen
import ui.screens.workouts.StartTrainingScreen

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val authVM: AuthViewModel = viewModel()
    val authState by authVM.state.collectAsState()

    val items = listOf(
        BottomItem("Calendar", "calendar", Icons.Filled.CalendarMonth),
        BottomItem("Training", "workouts", Icons.Filled.FitnessCenter),
        BottomItem("Profile", "profile", Icons.Filled.Person)
    )

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: "workouts"

    Scaffold(
        bottomBar = {
            if (authState is AuthState.Authenticated) {
                NavigationBar {
                    items.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (authState is AuthState.Authenticated && currentRoute == "workouts") {
                FloatingActionButton(onClick = { navController.navigate("createSession") }) {
                    Icon(Icons.Default.Add, contentDescription = "Dodaj trening")
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (authState is AuthState.Authenticated) "workouts" else "login",
            modifier = androidx.compose.ui.Modifier.padding(innerPadding)
        ) {
            composable("login") {
                LoginScreen(
                    vm = authVM,
                    onRegisterClick = { navController.navigate("register") },
                    onLoggedIn = {
                        navController.navigate("workouts") {
                            popUpTo(0); launchSingleTop = true
                        }
                    }
                )
            }

            composable("register") {
                RegisterScreen(
                    vm = authVM,
                    onBackToLogin = { navController.popBackStack() },
                    onRegistered = {
                        navController.navigate("workouts") {
                            popUpTo(0); launchSingleTop = true
                        }
                    }
                )
            }

            composable("workouts") {
                WorkoutsScreen(
                    navController = navController,
                    onCreateSession = { navController.navigate("createSession") },
                    onEditSession   = { id -> navController.navigate("editSession/$id") },
                    onStartSession  = { id -> navController.navigate("runSession/$id") }
                )
            }

            composable("calendar") {
                HistoryScreen(navController = navController)
            }

            composable("createSession") {
                CreateSessionScreen(
                    navController = navController,
                    onGoToRun = { newId -> navController.navigate("runSession/$newId") }
                )
            }

            composable(
                route = "runSession/{sessionId}",
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStack ->
                val id = backStack.arguments?.getLong("sessionId") ?: return@composable
                val vm: SessionViewModel = viewModel()
                RunSessionScreen(
                    navController = navController,
                    sessionId = id,
                    onDone = {
                        val popped = navController.popBackStack(route = "workouts", inclusive = false)
                        if (!popped) {
                            navController.navigate("workouts") {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onEdit = { sessionId ->
                        navController.navigate("editSession/$sessionId")
                    },
                    onDelete = { sessionId ->
                        vm.deleteSession(sessionId)
                        navController.popBackStack(route = "workouts", inclusive = false)
                    }
                )
            }

            composable(
                route = "startTraining/{sessionId}",
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStack ->
                val id = backStack.arguments?.getLong("sessionId") ?: return@composable
                StartTrainingScreen(
                    navController = navController,
                    sessionId = id
                )
            }

            composable(
                route = "editSession/{sessionId}",
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStack ->
                val id = backStack.arguments?.getLong("sessionId") ?: return@composable
                EditSessionScreen(sessionId = id, navController = navController)
            }

            composable("profile") {
                ProfileScreen(
                    onEdit = { navController.navigate("profile/edit") },
                    onLogout = {
                        authVM.signOut()
                        navController.navigate("login") { popUpTo(0) }
                    },
                    onBack = null
                )
            }

            composable("profile/edit") {
                EditProfileScreen(
                    onBack = { navController.popBackStack() },
                    onLogout = {
                        authVM.signOut()
                        navController.navigate("login") { popUpTo(0) }
                    }
                )
            }

            composable("exercisePicker") {
                ExercisePickerScreen(
                    navController = navController,
                    preselectedIds = emptyList(),
                    onConfirm = { selectedIds ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("selectedExercises", selectedIds)
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "historyDetail/{sessionId}/{dateMillis}",
                arguments = listOf(
                    navArgument("sessionId") { type = NavType.LongType },
                    navArgument("dateMillis") { type = NavType.LongType }
                )
            ) { backStack ->
                val sessionId = backStack.arguments?.getLong("sessionId") ?: return@composable
                val dateMillis = backStack.arguments?.getLong("dateMillis") ?: 0L
                HistoryDetailScreen(
                    navController = navController,
                    sessionId = sessionId,
                    dateMillis = dateMillis
                )
            }
        }
    }
}

data class BottomItem(
    val label: String,
    val route: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
