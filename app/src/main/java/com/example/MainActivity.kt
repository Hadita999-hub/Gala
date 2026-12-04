package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.ProductEntity
import com.example.data.repository.CloudBusinessRepository
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.AppBackgroundLayer
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CustomizeAndBackupScreen
import com.example.ui.screens.CustomersAndFinanceScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.theme.PedidoProTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ORDERS("pedidos", "Pedidos", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    PRODUCTS("productos", "Productos", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    CATALOG("catalogo", "Catálogo", Icons.Rounded.Storefront, Icons.Outlined.Storefront),
    CLIENTS("clientes", "Clientes", Icons.Rounded.Group, Icons.Outlined.Group),
    CUSTOMIZE("ajustes", "Ajustes", Icons.Rounded.Palette, Icons.Outlined.Palette)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }
            var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            val signedInUser = currentUser
            if (signedInUser == null) {
                PedidoProTheme {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            } else {
                key(signedInUser.uid) {
                    val uid = signedInUser.uid
                    val viewModel: MainViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                MainViewModel(
                                    repository = CloudBusinessRepository(applicationContext),
                                    currentUserId = uid
                                )
                            }
                        }
                    )
                    PedidoProApp(
                        viewModel = viewModel,
                        userEmail = signedInUser.email,
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = {
                                    currentUser = null
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PedidoProApp(
    viewModel: MainViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.ORDERS.route
    var preselectedProductForOrder by remember { mutableStateOf<ProductEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    PedidoProTheme(
        palette = state.settings.palette,
        themeMode = state.settings.themeMode,
        cornerStyle = state.settings.cornerStyle
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            AppBackgroundLayer(settings = state.settings)

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.route}")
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
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            state.errorMessage?.let { err ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (!state.isReady) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.padding(8.dp))
                                    Text(
                                        text = "Sincronizando con tu nube...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                NavHost(
                                    navController = navController,
                                    startDestination = AppDestination.ORDERS.route,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    composable(AppDestination.ORDERS.route) {
                                        OrdersScreen(
                                            state = state,
                                            preselectedProductForOrder = preselectedProductForOrder,
                                            onClearPreselectedProduct = { preselectedProductForOrder = null },
                                            onCreateOrder = viewModel::createOrder,
                                            onAddPayment = viewModel::addPayment,
                                            onDeletePayment = viewModel::deletePayment,
                                            onUpdateOrderStatus = viewModel::updateOrderStatus,
                                            onDeleteOrder = viewModel::deleteOrderEntity
                                        )
                                    }
                                    composable(AppDestination.PRODUCTS.route) {
                                        ProductsScreen(
                                            state = state,
                                            onSaveProduct = viewModel::saveProduct,
                                            onDeleteProduct = viewModel::deleteProduct
                                        )
                                    }
                                    composable(AppDestination.CATALOG.route) {
                                        CatalogScreen(
                                            state = state,
                                            onToggleColumns = { cols ->
                                                viewModel.updateSettings { it.copy(catalogColumns = cols) }
                                            },
                                            onOrderFromProduct = { product ->
                                                preselectedProductForOrder = product
                                                navigateTo(AppDestination.ORDERS.route)
                                            },
                                            onGoToProducts = {
                                                navigateTo(AppDestination.PRODUCTS.route)
                                            }
                                        )
                                    }
                                    composable(AppDestination.CLIENTS.route) {
                                        CustomersAndFinanceScreen(
                                            state = state,
                                            onSaveCustomer = viewModel::saveCustomer,
                                            onDeleteCustomer = viewModel::deleteCustomer,
                                            onSaveExpense = viewModel::saveExpense,
                                            onDeleteExpense = viewModel::deleteExpense
                                        )
                                    }
                                    composable(AppDestination.CUSTOMIZE.route) {
                                        CustomizeAndBackupScreen(
                                            state = state,
                                            userEmail = userEmail,
                                            onSignOut = onSignOut,
                                            onUpdateSettings = viewModel::updateSettings,
                                            onGenerateBackupJson = viewModel::generateBackupJson,
                                            onRestoreBackupJson = viewModel::restoreBackupJson,
                                            onShowMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
