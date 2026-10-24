package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.history.CalculationHistoryManager
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.*
import com.example.ui.theme.*

enum class AppNavigationItem(val title: String, val icon: ImageVector) {
    CAS("CAS", Icons.Default.Calculate),
    GRAPHER("Graph", Icons.Default.ShowChart),
    MATRIX("Matrix", Icons.Default.GridOn),
    CONSTANTS("Constants", Icons.Default.MenuBook),
    FINANCIAL("Finance", Icons.Default.AttachMoney),
    PROGRAMMER("Code", Icons.Default.Code),
    SCRIPT("Sandbox", Icons.Default.Terminal),
    STATS("Stats", Icons.Default.BarChart),
    UNITS("Units", Icons.Default.SwapHoriz),
    OFFLINE_SOLVER("Offline Solver", Icons.Default.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize persistent preferences & history
        ThemeSettingsManager.init(this)
        CalculationHistoryManager.init(this)

        setContent {
            AxiomTheme {
                var selectedNav by remember { mutableStateOf(AppNavigationItem.CAS) }
                var showSettingsDialog by remember { mutableStateOf(false) }

                if (showSettingsDialog) {
                    SettingsDialog(onDismiss = { showSettingsDialog = false })
                }

                Scaffold(
                    topBar = {
                        Column {
                            TopAppBar(
                                title = {
                                    Row {
                                        Text("AXIOM", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(" STUDIO", fontWeight = FontWeight.Light, color = AmberGold)
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { showSettingsDialog = true },
                                        modifier = Modifier.testTag("settings_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Theme Settings",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                            )
                            // Scrollable Top Navigation Bar to prevent word clipping or text splitting
                            ScrollableTabRow(
                                selectedTabIndex = selectedNav.ordinal,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                edgePadding = 12.dp,
                                divider = {}
                            ) {
                                AppNavigationItem.values().forEach { item ->
                                    Tab(
                                        selected = selectedNav == item,
                                        onClick = { selectedNav = item },
                                        text = {
                                            Text(
                                                text = item.title,
                                                fontSize = 12.sp,
                                                fontWeight = if (selectedNav == item) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        icon = { Icon(item.icon, contentDescription = item.title, modifier = Modifier.size(18.dp)) },
                                        selectedContentColor = MaterialTheme.colorScheme.primary,
                                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("nav_${item.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedNav) {
                            AppNavigationItem.CAS -> CasCalculatorScreen()
                            AppNavigationItem.GRAPHER -> GrapherScreen()
                            AppNavigationItem.MATRIX -> MatrixVectorScreen()
                            AppNavigationItem.CONSTANTS -> ConstantsFormulasScreen()
                            AppNavigationItem.FINANCIAL -> FinancialScreen()
                            AppNavigationItem.PROGRAMMER -> ProgrammerScreen()
                            AppNavigationItem.SCRIPT -> ScriptSandboxScreen()
                            AppNavigationItem.STATS -> StatsRegressionScreen()
                            AppNavigationItem.UNITS -> UnitConverterScreen()
                            AppNavigationItem.OFFLINE_SOLVER -> OfflineSolverScreen()
                        }
                    }
                }
            }
        }
    }
}
