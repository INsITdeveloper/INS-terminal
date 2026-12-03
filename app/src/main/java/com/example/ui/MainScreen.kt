package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.InsTopBar
import com.example.ui.components.PrimaryButton
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.NpmSymlinkScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfilesResetScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.TweaksScreen
import com.example.ui.theme.*

data class NavTabItem(
    val tab: InsScreenTab,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun MainScreen(
    viewModel: InsViewModel,
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val telemetry by viewModel.telemetryState.collectAsState()
    val privilege by viewModel.privilegeStatus.collectAsState()
    val onboardingDone by viewModel.isOnboardingDone.collectAsState()

    if (!onboardingDone) {
        OnboardingScreen(viewModel = viewModel, onDone = { viewModel.completeOnboarding() })
        return
    }

    val navItems = listOf(
        NavTabItem(InsScreenTab.TERMINAL, "Terminal", Icons.Rounded.Terminal, "tab_terminal"),
        NavTabItem(InsScreenTab.TWEAKS, "Tweaks", Icons.Rounded.Bolt, "tab_tweaks"),
        NavTabItem(InsScreenTab.NPM_SYMLINK, "Tools", Icons.Rounded.Extension, "tab_npm_symlink"),
        NavTabItem(InsScreenTab.PROFILES_RESET, "Reset", Icons.Rounded.Restore, "tab_reset"),
        NavTabItem(InsScreenTab.DIAGNOSTICS, "HUD", Icons.Rounded.Analytics, "tab_diagnostics")
    )

    val accessOk = privilege.isRooted || privilege.isShizukuAvailable || privilege.isAdbConnected || privilege.hasWriteSecureSettings
    val accessLabel = when {
        privilege.isRooted -> "Root aktif"
        privilege.isShizukuAvailable -> "Shizuku aktif"
        privilege.isAdbConnected -> "ADB aktif (port ${privilege.adbPort})"
        privilege.hasWriteSecureSettings -> "Settings API aktif"
        else -> "Akses terbatas — tap untuk setup"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(Modifier.background(SleekBackground).windowInsetsPadding(WindowInsets.statusBars)) {
                InsTopBar(
                    accessLabel = accessLabel,
                    accessOk = accessOk,
                    onOpenAccess = { viewModel.selectTab(InsScreenTab.TWEAKS) },
                    onResetStockClicked = { viewModel.revertToStockDefaults() }
                )
                Box(Modifier.fillMaxWidth().height(1.dp).background(SleekBorder))
            }
        },
        bottomBar = {
            Column(Modifier.background(SleekBackground)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(SleekBorder))
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    containerColor = SleekBackground,
                    tonalElevation = 0.dp
                ) {
                    navItems.forEach { item ->
                        val selected = currentTab == item.tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFamily = Lexend
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent,
                                selectedTextColor = Accent,
                                unselectedIconColor = SleekTextSubtle,
                                unselectedTextColor = SleekTextSubtle,
                                indicatorColor = SleekSurfaceCard
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        },
        containerColor = SleekBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SleekBackground)
        ) {
            Crossfade(targetState = currentTab, label = "screen_transition") { tab ->
                when (tab) {
                    InsScreenTab.TERMINAL -> TerminalScreen(viewModel = viewModel)
                    InsScreenTab.TWEAKS -> TweaksScreen(viewModel = viewModel)
                    InsScreenTab.NPM_SYMLINK -> NpmSymlinkScreen(viewModel = viewModel)
                    InsScreenTab.PROFILES_RESET -> ProfilesResetScreen(viewModel = viewModel)
                    InsScreenTab.DIAGNOSTICS -> DiagnosticsScreen(viewModel = viewModel)
                }
            }
        }
    }
}
