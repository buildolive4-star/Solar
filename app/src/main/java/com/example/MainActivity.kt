package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalSolarRepository
import com.example.data.local.SolarDatabase
import com.example.data.model.UiState
import com.example.ui.crm.ProjectsCrmScreen
import com.example.ui.estimate.EstimateScreen
import com.example.ui.inquiry.InquiryScreen
import com.example.ui.studio.Studio3DScreen
import com.example.ui.theme.HelioGridTheme
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SolarOrange
import com.example.ui.theme.SolarWarmSoft
import com.example.viewmodel.HelioGridViewModel

private enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DESIGN_3D("design_3d", "3D Design", Icons.Filled.ViewInAr, Icons.Outlined.ViewInAr),
    ESTIMATE("estimate", "Estimate", Icons.Filled.Calculate, Icons.Outlined.Calculate),
    INQUIRY("inquiry", "Inquiry", Icons.Filled.QuestionAnswer, Icons.Outlined.QuestionAnswer),
    SAVED("saved", "Saved", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            HelioGridTheme {
                HelioGridWorkspace()
            }
        }
    }
}

@Composable
private fun HelioGridWorkspace() {
    val viewModel: HelioGridViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = SolarDatabase.getInstance(app)
                HelioGridViewModel(
                    LocalSolarRepository(
                        projectDao = db.solarProjectDao(),
                        inquiryDao = db.solarInquiryDao(),
                        profileDao = db.companyProfileDao()
                    )
                )
            }
        }
    )

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.DESIGN_3D) }
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val inquiriesState by viewModel.inquiriesState.collectAsStateWithLifecycle()
    val inquiryCount = (inquiriesState as? UiState.Success)?.data?.size ?: 0
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    BackHandler(enabled = selectedTab != AppTab.DESIGN_3D) {
        selectedTab = AppTab.DESIGN_3D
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
                        containerColor = PureWhiteSurface,
                        tonalElevation = 4.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    TabIconWithOptionalBadge(
                                        tab = tab,
                                        selected = selected,
                                        inquiryCount = inquiryCount
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SolarOrange,
                                    selectedTextColor = SolarOrange,
                                    indicatorColor = SolarWarmSoft,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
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
                        containerColor = PureWhiteSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    TabIconWithOptionalBadge(
                                        tab = tab,
                                        selected = selected,
                                        inquiryCount = inquiryCount
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SolarOrange,
                                    selectedTextColor = SolarOrange,
                                    indicatorColor = SolarWarmSoft,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        AppTab.DESIGN_3D -> Studio3DScreen(viewModel = viewModel)
                        AppTab.ESTIMATE -> EstimateScreen(viewModel = viewModel)
                        AppTab.INQUIRY -> InquiryScreen(
                            viewModel = viewModel,
                            onOpenIn3D = { selectedTab = AppTab.DESIGN_3D }
                        )
                        AppTab.SAVED -> ProjectsCrmScreen(
                            viewModel = viewModel,
                            onOpenInStudio = { selectedTab = AppTab.DESIGN_3D }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithOptionalBadge(
    tab: AppTab,
    selected: Boolean,
    inquiryCount: Int
) {
    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.INQUIRY && inquiryCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = SolarOrange,
                    contentColor = Color.White
                ) {
                    Text(if (inquiryCount > 99) "99+" else inquiryCount.toString())
                }
            }
        ) {
            Icon(imageVector = iconVec, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = iconVec, contentDescription = tab.label)
    }
}
