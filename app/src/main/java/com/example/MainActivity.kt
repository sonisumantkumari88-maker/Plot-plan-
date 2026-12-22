package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.graphics.Color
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
import com.example.core.NotificationHelper
import com.example.core.configureAppCheck
import com.example.data.AppConstants
import com.example.data.GeminiAiRepository
import com.example.data.PlanTier
import com.example.data.PlotPlanRepository
import com.example.data.UiState
import com.example.data.themeFromRaw
import com.example.ui.AuthScreen
import com.example.ui.PlotPlanViewModel
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.PlansAndCheckoutScreen
import com.example.ui.screens.ProfileAndAdminScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.signOutPlotPlan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PlotPlanTheme
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class PlotPlanTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY("Today", Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
    AI("AI Chat", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
    PLANS("Plans", Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium, "nav_plans"),
    FRIENDS("Friends", Icons.Rounded.Group, Icons.Outlined.Group, "nav_friends"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before Compose UI, ViewModels, or any Firebase operations
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannel(this)
        enableEdgeToEdge()

        setContent {
            PlotPlanTheme {
                PlotPlanRoot()
            }
        }
    }
}

@Composable
private fun PlotPlanRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val isCreatorAdmin = user.email.equals(AppConstants.CREATOR_ADMIN_EMAIL, ignoreCase = true) &&
                user.isEmailVerified
            val vm: PlotPlanViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        PlotPlanViewModel(
                            repository = PlotPlanRepository(db),
                            aiRepository = GeminiAiRepository(),
                            currentUserId = user.uid,
                            currentUserEmail = user.email.orEmpty(),
                            currentUserName = user.displayName ?: "Student",
                            isCreatorAdmin = isCreatorAdmin
                        )
                    }
                }
            )
            PlotPlanAppShell(vm = vm)
        }
    }
}

@Composable
private fun PlotPlanAppShell(vm: PlotPlanViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val blocksState by vm.scheduleBlocks.collectAsStateWithLifecycle()
    val paymentConfig by vm.paymentConfig.collectAsStateWithLifecycle()
    val myOrdersState by vm.myOrders.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val community by vm.communityProfiles.collectAsStateWithLifecycle()
    val adminOrders by vm.adminOrders.collectAsStateWithLifecycle()
    val adminNotifications by vm.adminNotifications.collectAsStateWithLifecycle()
    val isAiPlotting by vm.isAiPlotting.collectAsStateWithLifecycle()
    val aiSummary by vm.aiStrategySummary.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val isChatSending by vm.isChatSending.collectAsStateWithLifecycle()
    val isSubmittingOrder by vm.isSubmittingOrder.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()
    val errorMessage by vm.errorMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val activeTier = PlanTier.fromRaw(profile?.activeTier)
    val accentTheme = themeFromRaw(profile?.selectedTheme)
    val unreadAdminCount = if (vm.isCreatorAdmin) adminNotifications.count { !it.read } else 0

    var selectedTab by rememberSaveable { mutableStateOf(PlotPlanTab.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage, errorMessage) {
        val msg = errorMessage ?: statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeMessages()
        }
    }

    // Trigger local Android notification when a brand-new order arrives for the Creator Admin
    LaunchedEffect(adminNotifications) {
        val fresh = vm.popNewUnreadNotifications(adminNotifications)
        fresh.forEach { notif ->
            NotificationHelper.showOrderNotification(
                context = context,
                notifId = notif.id.hashCode(),
                title = notif.title,
                message = notif.message
            )
        }
    }

    if (selectedTab != PlotPlanTab.TODAY) {
        BackHandler { selectedTab = PlotPlanTab.TODAY }
    }

    PlotPlanTheme(accentTheme = accentTheme) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        ) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = ObsidianSurface,
                            contentColor = Color.White,
                            actionColor = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp
                        ) {
                            PlotPlanTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab == PlotPlanTab.PROFILE && unreadAdminCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$unreadAdminCount") } }) {
                                                Icon(icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianBg,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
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
                    if (useRail) {
                        NavigationRail(
                            containerColor = ObsidianSurface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets(0))
                        ) {
                            PlotPlanTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                        if (tab == PlotPlanTab.PROFILE && unreadAdminCount > 0) {
                                            BadgedBox(badge = { Badge { Text("$unreadAdminCount") } }) {
                                                Icon(icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (selectedTab) {
                            PlotPlanTab.TODAY -> TodayScreen(
                                profileState = profileState,
                                blocksState = blocksState,
                                isAiPlotting = isAiPlotting,
                                aiSummary = aiSummary,
                                onSetEnergy = vm::setEnergyLevel,
                                onSaveContext = vm::saveContextSetup,
                                onLiveAiPlot = { vm.runLiveAiPlot() },
                                onAutoReschedule = vm::autoRescheduleLateBlocks,
                                onAddManualBlock = vm::addManualBlock,
                                onToggleBlock = vm::toggleBlock,
                                onDeleteBlock = vm::deleteBlock,
                                onOpenPlans = { selectedTab = PlotPlanTab.PLANS }
                            )

                            PlotPlanTab.AI -> AiChatScreen(
                                messages = chatMessages,
                                isSending = isChatSending,
                                activeTier = activeTier,
                                onSendMessage = vm::sendChatMessage
                            )

                            PlotPlanTab.PLANS -> PlansAndCheckoutScreen(
                                profile = profile,
                                paymentConfig = paymentConfig,
                                myOrdersState = myOrdersState,
                                isSubmittingOrder = isSubmittingOrder,
                                onLinkIrlCode = vm::linkIrlNotebookCode,
                                onSubmitOrder = vm::submitOrder,
                                onError = vm::showError
                            )

                            PlotPlanTab.FRIENDS -> FriendsScreen(
                                profile = profile,
                                friends = friends,
                                communityProfiles = community,
                                onAddFriendByHandle = vm::addFriend,
                                onRemoveFriend = vm::removeFriend
                            )

                            PlotPlanTab.PROFILE -> ProfileAndAdminScreen(
                                profile = profile,
                                userEmail = vm.currentUserEmail,
                                isCreatorAdmin = vm.isCreatorAdmin,
                                paymentConfig = paymentConfig,
                                adminOrders = adminOrders,
                                adminNotifications = adminNotifications,
                                onSaveProfile = vm::updateProfile,
                                onSavePaymentConfig = vm::savePaymentConfig,
                                onUpdateOrderStatus = vm::updateOrderStatus,
                                onMarkNotificationRead = vm::markNotificationRead,
                                onSignOut = {
                                    signOutPlotPlan(credentialManager, scope)
                                },
                                onError = vm::showError
                            )
                        }
                    }
                }
            }
        }
    }
}
