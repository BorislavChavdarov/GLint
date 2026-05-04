package com.example.glint

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.glint.notifications.AuthSessionStore
import com.example.glint.notifications.NotificationDisplayManager
import com.example.glint.ui.screens.*
import com.example.glint.ui.theme.GLintTheme
import com.example.glint.ui.viewmodel.GlintViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        NotificationDisplayManager.ensureChannelExists(this)
        val startDestination = resolveStartDestination()
        enableEdgeToEdge()
        setContent {
            GLintTheme {
                GlintApp(startDestination = startDestination)
            }
        }
    }

    private fun resolveStartDestination(): String {
        val hasSavedSession = !AuthSessionStore.getAuthToken(applicationContext).isNullOrBlank()
        val productId = intent?.getStringExtra(NotificationDisplayManager.EXTRA_PRODUCT_ID)
            ?.takeIf { it.isNotBlank() }
        val openInventory = intent?.getBooleanExtra(NotificationDisplayManager.EXTRA_OPEN_INVENTORY, false) == true

        return when {
            !hasSavedSession -> "login"
            productId != null -> "productDetails/$productId"
            openInventory -> "inventory"
            else -> "products"
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }
}

@Composable
fun GlintApp(startDestination: String = "login") {
    val navController = rememberNavController()
    val viewModel: GlintViewModel = viewModel()

    NavHost(navController = navController, startDestination = startDestination) {
        composable("login") {
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = {
                    navController.navigate("products") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onRegisterClick = {
                    navController.navigate("register")
                }
            )
        }
        composable("register") {
            RegisterScreen(
                viewModel = viewModel,
                onRegisterSuccess = {
                    navController.navigate("products") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        composable("products") {
            ProductListScreen(
                viewModel = viewModel,
                onProductClick = { productId ->
                    navController.navigate("productDetails/$productId")
                },
                onCompareClick = { productIds ->
                    val idsString = productIds.joinToString(",")
                    navController.navigate("compare/$idsString")
                },
                onInventoryClick = {
                    navController.navigate("inventory")
                },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "productDetails/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId") ?: return@composable
            ProductDetailScreen(
                viewModel = viewModel,
                productId = productId,
                onBack = { navController.popBackStack() }
            )
        }
        composable("inventory") {
            InventoryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "compare/{productIds}",
            arguments = listOf(navArgument("productIds") { type = NavType.StringType })
        ) { backStackEntry ->
            val idsString = backStackEntry.arguments?.getString("productIds") ?: return@composable
            val productIds = idsString.split(",").filter { it.isNotBlank() }
            ComparisonScreen(
                viewModel = viewModel,
                productIds = productIds,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
