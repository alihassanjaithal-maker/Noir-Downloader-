package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.*
import com.example.ui.theme.NoirTheme
import com.example.firebase.UpdateType
import com.example.firebase.UpdateStatus

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Ask for permissions for Android 13+ (Notifications and Storage indicators)
        requestAppPermissions()

        setContent {
            NoirTheme {
                val currentUser by viewModel.currentUser.collectAsState()
                val updateStatus by viewModel.updateStatus.collectAsState()

                // Render blocking or non-blocking Version Config Dialog Overlays
                if (updateStatus.updateType != UpdateType.NONE) {
                    UpdateOverlayDialog(
                        status = updateStatus,
                        onDismissSimulation = { viewModel.resetRemoteUpdate() }
                    )
                }

                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                // Smart local redirection on authentication modifications
                LaunchedEffect(currentUser) {
                    if (currentUser == null) {
                        navController.navigate("auth") {
                            popUpTo(0) { inclusive = true }
                        }
                    } else if (currentRoute == "auth" || currentRoute == null) {
                        navController.navigate("console") {
                            popUpTo("auth") { inclusive = true }
                        }
                    }
                }

                // Modern Monochrome Scaffolding Layout
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (currentUser != null && currentRoute != "auth") {
                            NavigationBar(
                                containerColor = Color.Black,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .testTag("bottom_nav_bar")
                            ) {
                                NavigationBarItem(
                                    selected = currentRoute == "console",
                                    onClick = { navController.navigate("console") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.Black,
                                        selectedTextColor = Color.White,
                                        indicatorColor = Color.White,
                                        unselectedIconColor = Color.Gray,
                                        unselectedTextColor = Color.Gray
                                    ),
                                    icon = { Icon(Icons.Default.Download, contentDescription = "Console", modifier = Modifier.size(20.dp)) },
                                    label = { Text("HOME", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_btn_console")
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "history",
                                    onClick = { navController.navigate("history") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.Black,
                                        selectedTextColor = Color.White,
                                        indicatorColor = Color.White,
                                        unselectedIconColor = Color.Gray,
                                        unselectedTextColor = Color.Gray
                                    ),
                                    icon = { Icon(Icons.Default.History, contentDescription = "History", modifier = Modifier.size(20.dp)) },
                                    label = { Text("LIBRARY", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_btn_history")
                                )

                                NavigationBarItem(
                                    selected = currentRoute == "settings",
                                    onClick = { navController.navigate("settings") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.Black,
                                        selectedTextColor = Color.White,
                                        indicatorColor = Color.White,
                                        unselectedIconColor = Color.Gray,
                                        unselectedTextColor = Color.Gray
                                    ),
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp)) },
                                    label = { Text("CONFIG", fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("nav_btn_settings")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = if (currentUser == null) "auth" else "console",
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .padding(innerPadding)
                    ) {
                        composable("auth") {
                            AuthScreen(
                                viewModel = viewModel,
                                onAuthSuccess = {
                                    navController.navigate("console") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("console") {
                            DownloaderScreen(viewModel = viewModel)
                        }

                        composable("history") {
                            HistoryScreen(viewModel = viewModel)
                        }

                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onLogoutClick = {
                                    navController.navigate("auth") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun requestAppPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Under Android 10, ask for write storage if compiling for legacy nodes
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
                results.forEach { (permission, granted) ->
                    android.util.Log.d("NoirMain", "Permission: $permission, Granted: $granted")
                }
            }.launch(permissionsToRequest.toTypedArray())
        }
    }
}
