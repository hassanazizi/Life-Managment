package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsMap by viewModel.settingsMap.collectAsState()
            val isSettingsLoaded = settingsMap.containsKey("app_theme")
            val themeSetting = settingsMap["app_theme"] ?: "light"
            val lang = settingsMap["app_language"] ?: "fa"
            val isDarkTheme = themeSetting == "dark"

            MyApplicationTheme(darkTheme = isDarkTheme) {
                // Apply RTL or LTR dynamically based on settings
                val layoutDirection = if (lang == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    
                    if (!isSettingsLoaded) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        val userName = settingsMap["user_name"] ?: ""
                        if (userName.isBlank()) {
                            OnboardingScreen(
                                viewModel = viewModel,
                                onFinished = {}
                            )
                        } else {
                            val isPinRequired by viewModel.isPinRequired.collectAsState()
                            val isAuthenticated by viewModel.isAuthenticated.collectAsState()

                            if (isPinRequired && !isAuthenticated) {
                                SecurityOverlay(viewModel = viewModel, onAuthenticated = {})
                            } else {
                                MainScaffold(viewModel = viewModel, lang = lang)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Lock app on stop if configured
        viewModel.lockApp()
    }
}

@Composable
fun MainScaffold(
    viewModel: MainViewModel,
    lang: String
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val isFarsi = lang == "fa"

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                // Tab 0: Dashboard
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "داشبورد") },
                    label = { Text(if (isFarsi) "داشبورد" else "Home") },
                    modifier = Modifier.testTag("tab_home")
                )

                // Tab 1: Transactions
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "تراکنش‌ها") },
                    label = { Text(if (isFarsi) "تراکنش‌ها" else "Finances") },
                    modifier = Modifier.testTag("tab_transactions")
                )

                // Tab 2: Reminders
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = { Icon(Icons.Default.Alarm, contentDescription = "یادآورها") },
                    label = { Text(if (isFarsi) "یادآورها" else "Reminders") },
                    modifier = Modifier.testTag("tab_reminders")
                )

                // Tab 3: Settings
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { viewModel.selectTab(3) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "تنظیمات") },
                    label = { Text(if (isFarsi) "تنظیمات" else "Settings") },
                    modifier = Modifier.testTag("tab_settings")
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            0 -> DashboardScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            1 -> TransactionsScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            2 -> RemindersScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            3 -> ProfileScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
