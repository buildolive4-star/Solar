package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CompassCalibration
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOutUser
import com.example.data.firebase.SolarRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.crm.ProjectsCrmScreen
import com.example.ui.engineering.EngineeringScreen
import com.example.ui.field.FieldToolsScreen
import com.example.ui.proposal.ProposalScreen
import com.example.ui.studio.Studio3DScreen
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.HelioGridTheme
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberContainer
import com.example.ui.theme.SolarGoldBright
import com.example.viewmodel.HelioGridViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class StudioTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    STUDIO("studio_3d", "3D Studio", Icons.Filled.ViewInAr, Icons.Outlined.ViewInAr),
    ENGINEERING("engineering", "SLD & BOM", Icons.Filled.Bolt, Icons.Outlined.Bolt),
    PROPOSAL("proposal", "ROI & PDF", Icons.Filled.Description, Icons.Outlined.Description),
    FIELD("field_tools", "Field Kit", Icons.Filled.CompassCalibration, Icons.Outlined.CompassCalibration),
    CRM("projects_crm", "CRM", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HelioGridTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives transition automatically */ })
    } else {
        key(user.uid) {
            HelioGridWorkspace(
                currentUserId = user.uid,
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun HelioGridWorkspace(
    currentUserId: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HelioGridViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HelioGridViewModel(SolarRepository(db), currentUserId)
            }
        }
    )

    var selectedTab by rememberSaveable { mutableStateOf(StudioTab.STUDIO) }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    // Back press on secondary tabs navigates cleanly back to 3D Studio
    BackHandler(enabled = selectedTab != StudioTab.STUDIO) {
        selectedTab = StudioTab.STUDIO
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = DeepObsidian,
                        tonalElevation = 4.dp
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SolarGoldBright,
                                    selectedTextColor = SolarGoldBright,
                                    indicatorColor = SolarAmberContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = DeepObsidian,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StudioTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        StudioTab.STUDIO -> Studio3DScreen(viewModel = viewModel)
                        StudioTab.ENGINEERING -> EngineeringScreen(viewModel = viewModel)
                        StudioTab.PROPOSAL -> ProposalScreen(viewModel = viewModel)
                        StudioTab.FIELD -> FieldToolsScreen(
                            viewModel = viewModel,
                            onNavigateToStudio = { selectedTab = StudioTab.STUDIO }
                        )
                        StudioTab.CRM -> ProjectsCrmScreen(
                            viewModel = viewModel,
                            userEmail = userEmail,
                            onOpenInStudio = { selectedTab = StudioTab.STUDIO },
                            onSignOut = {
                                signOutUser(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }
                }
            }
        }
    }
}
