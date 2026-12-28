package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.ui.AiHubScreen
import com.example.ui.AuthScreen
import com.example.ui.HomeScreen
import com.example.ui.ManualStudioScreen
import com.example.ui.ProjectsScreen
import com.example.ui.StudioToastBanner
import com.example.ui.StudioViewModel
import com.example.ui.TemplatesScreen
import com.example.ui.theme.EditFlowTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

object Routes {
    const val HOME = "home"
    const val MANUAL = "manual"
    const val AI = "ai"
    const val TEMPLATES = "templates"
    const val PROJECTS = "projects"
}

private data class NavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItem(Routes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(Routes.MANUAL, R.string.nav_manual, Icons.Rounded.Layers, Icons.Outlined.Layers),
    NavItem(Routes.AI, R.string.nav_ai, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem(Routes.TEMPLATES, R.string.nav_templates, Icons.Rounded.GridView, Icons.Outlined.GridView),
    NavItem(Routes.PROJECTS, R.string.nav_projects, Icons.Rounded.Folder, Icons.Outlined.Folder)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any Compose UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge and mount EditFlow AI UI.
        enableEdgeToEdge()
        setContent {
            EditFlowTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email ?: "creator@editflow.ai"
        key(uid) {
            EditFlowMainShell(uid = uid, userEmail = email)
        }
    }
}

@Composable
private fun EditFlowMainShell(uid: String, userEmail: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val studioViewModel: StudioViewModel = viewModel(
        key = uid,
        factory = StudioViewModel.provideFactory(context)
    )

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    var aiInitialWorkflow by remember { mutableIntStateOf(0) }
    val toastMsg by studioViewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(3200L)
            studioViewModel.clearToast()
        }
    }

    val navigateTo: (String) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBg)
    ) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = StudioBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isWide) {
                    NavigationBar(
                        containerColor = Color(0xFF111521),
                        tonalElevation = 12.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = Color(0xFF94A3B8),
                                    unselectedTextColor = Color(0xFF94A3B8)
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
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
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWide) {
                        NavigationRail(
                            containerColor = StudioSurface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                userEmail = userEmail,
                                viewModel = studioViewModel,
                                onOpenManualStudio = { navigateTo(Routes.MANUAL) },
                                onOpenAiHub = { idx ->
                                    aiInitialWorkflow = idx
                                    navigateTo(Routes.AI)
                                },
                                onOpenTemplates = { navigateTo(Routes.TEMPLATES) },
                                onOpenProjects = { navigateTo(Routes.PROJECTS) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                        composable(Routes.MANUAL) {
                            ManualStudioScreen(viewModel = studioViewModel)
                        }
                        composable(Routes.AI) {
                            AiHubScreen(
                                initialWorkflow = aiInitialWorkflow,
                                viewModel = studioViewModel,
                                onOpenStudio = { navigateTo(Routes.MANUAL) }
                            )
                        }
                        composable(Routes.TEMPLATES) {
                            TemplatesScreen(
                                viewModel = studioViewModel,
                                onApplyTemplate = { navigateTo(Routes.MANUAL) }
                            )
                        }
                        composable(Routes.PROJECTS) {
                            ProjectsScreen(
                                viewModel = studioViewModel,
                                onOpenProjectInStudio = { navigateTo(Routes.MANUAL) }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = toastMsg != null,
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    toastMsg?.let { msg ->
                        StudioToastBanner(message = msg, onDismiss = studioViewModel::clearToast)
                    }
                }
            }
        }
    }
}
