package cz.cvut.fel.dcgi.pan.boardgameclub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navDeepLink
import androidx.navigation.compose.rememberNavController
import com.google.firebase.FirebaseApp
import cz.cvut.fel.dcgi.pan.boardgameclub.account.AccountDetailsScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.account.AccountScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthState
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.LoginScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.events.EventDetailScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.events.EventsScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameDetailScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GamesScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.map.ClubMapScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.market.CartScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.market.ListingDetailScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.market.ListingEditScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.market.MarketScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.market.SalesScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.news.AppNotification
import cz.cvut.fel.dcgi.pan.boardgameclub.news.HomeScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NewsDetailScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NewsEditScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NotificationsScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NotificationsViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.push.Notifications
import cz.cvut.fel.dcgi.pan.boardgameclub.push.rememberNotificationPermission
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.EditReservationScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ReserveScreen
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.ClubTopBar
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.EmptyView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.LoadingView
import cz.cvut.fel.dcgi.pan.boardgameclub.ui.theme.ClubTheme
import org.koin.androidx.compose.koinViewModel

private data class TopLevel(val route: Any, val label: String, val icon: ImageVector)

private val topLevel = listOf(
    TopLevel(HomeRoute, "Home", Icons.Outlined.Home),
    TopLevel(MarketRoute, "Market", Icons.Outlined.Storefront),
    TopLevel(ReserveRoute, "Reserve", Icons.Outlined.CalendarMonth),
    TopLevel(EventsRoute, "Events", Icons.Outlined.EmojiEvents),
    TopLevel(GamesRoute, "Games", Icons.Outlined.Casino),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val firebaseReady = FirebaseApp.getApps(this).isNotEmpty()
        setContent {
            ClubTheme {
                Surface(Modifier.fillMaxSize()) {
                    if (firebaseReady) {
                        ClubRoot()
                    } else {
                        EmptyView(
                            "Firebase is not set up",
                            "Put google-services.json into the app folder and build again.",
                            Modifier.safeDrawingPadding(),
                        )
                    }
                }
            }
        }
    }
}

private fun AppNotification.target(): Any? = when (targetRoute) {
    "event" -> EventDetailRoute(targetId)
    "sales" -> SalesRoute
    "game" -> GameDetailRoute(targetId)
    else -> null
}

@Composable
private fun ClubRoot(authVm: AuthViewModel = koinViewModel()) {
    val auth by authVm.authState.collectAsStateWithLifecycle()
    when (auth) {
        AuthState.Loading -> LoadingView()
        AuthState.SignedOut -> LoginScreen(authVm)
        is AuthState.SignedIn -> ClubNavigation(authVm)
    }
}

@Composable
private fun ClubNavigation(authVm: AuthViewModel, notificationsVm: NotificationsViewModel = koinViewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val profile by authVm.profile.collectAsStateWithLifecycle()
    val unread by notificationsVm.unread.collectAsStateWithLifecycle()

    val askForNotifications = rememberNotificationPermission()

    var selected by rememberSaveable { mutableIntStateOf(0) }
    val current = topLevel.indexOfFirst { backStack?.destination?.hasRoute(it.route::class) == true }
    SideEffect { if (current >= 0) selected = current }

    val bar = @Composable { back: Boolean ->
        ClubTopBar(
            profile = profile,
            onAccount = { navController.navigate(AccountRoute) { launchSingleTop = true } },
            onCart = { navController.navigate(CartRoute) { launchSingleTop = true } },
            onNotifications = {
                askForNotifications()
                navController.navigate(NotificationsRoute) { launchSingleTop = true }
            },
            cartOpen = backStack?.destination?.hasRoute(CartRoute::class) == true,
            notificationsOpen = backStack?.destination?.hasRoute(NotificationsRoute::class) == true,
            unreadNotifications = unread,
            onBack = if (back) ({ navController.popBackStack() }) else null,
        )
    }
    val tabBar = @Composable { bar(false) }
    val detailBar = @Composable { bar(true) }

    Column(Modifier.fillMaxSize()) {
        NavHost(
            navController,
            startDestination = HomeRoute,
            Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars),
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    authVm,
                    tabBar,
                    onOpenNews = { navController.navigate(NewsDetailRoute(it)) },
                    onEditNews = { navController.navigate(NewsEditRoute(it)) },
                    onEditReservation = { navController.navigate(ReservationEditRoute(it)) },
                    onOpenGame = { navController.navigate(GameDetailRoute(it)) },
                    onOpenListing = { navController.navigate(ListingDetailRoute(it)) },
                    onEditListing = { navController.navigate(ListingEditRoute(it)) },
                    onOpenSales = { navController.navigate(SalesRoute) },
                )
            }
            composable<MarketRoute> {
                MarketScreen(
                    authVm,
                    tabBar,
                    onOpen = { navController.navigate(ListingDetailRoute(it)) },
                    onEdit = { navController.navigate(ListingEditRoute(it)) },
                )
            }
            composable<ReserveRoute> {
                ReserveScreen(tabBar, onEdit = { navController.navigate(ReservationEditRoute(it)) })
            }
            composable<EventsRoute> {
                EventsScreen(tabBar, onOpen = { navController.navigate(EventDetailRoute(it)) })
            }
            composable<GamesRoute> {
                GamesScreen(authVm, tabBar, onOpen = { navController.navigate(GameDetailRoute(it)) })
            }

            composable<GameDetailRoute>(deepLinks = listOf(navDeepLink<GameDetailRoute>("${Notifications.LINK}game"))) {
                GameDetailScreen(authVm, detailBar, onOpenMap = { navController.navigate(MapRoute(it)) })
            }
            composable<EventDetailRoute>(deepLinks = listOf(navDeepLink<EventDetailRoute>("${Notifications.LINK}event"))) {
                EventDetailScreen(
                    detailBar,
                    onOpenMap = { navController.navigate(MapRoute(it)) },
                    onOpenGame = { navController.navigate(GameDetailRoute(it)) },
                )
            }
            composable<ListingDetailRoute> {
                ListingDetailScreen(authVm, detailBar, onEdit = { navController.navigate(ListingEditRoute(it)) })
            }
            composable<ListingEditRoute> {
                ListingEditScreen(
                    authVm,
                    detailBar,
                    onDone = { navController.popBackStack() },
                    onDeleted = {
                        if (!navController.popBackStack<ListingDetailRoute>(inclusive = true)) navController.popBackStack()
                    },
                )
            }
            composable<NewsDetailRoute> {
                NewsDetailScreen(detailBar, onOpenMap = { navController.navigate(MapRoute(it)) })
            }
            composable<NewsEditRoute> {
                NewsEditScreen(authVm, detailBar, onDone = { navController.popBackStack() })
            }
            composable<ReservationEditRoute> {
                EditReservationScreen(detailBar, onDone = { navController.popBackStack() })
            }
            composable<CartRoute> {
                CartScreen(detailBar, onOpen = { navController.navigate(ListingDetailRoute(it)) })
            }
            composable<SalesRoute>(deepLinks = listOf(navDeepLink { uriPattern = "${Notifications.LINK}sales/{listingId}" })) {
                SalesScreen(detailBar, onOpen = { navController.navigate(ListingDetailRoute(it)) })
            }
            composable<NotificationsRoute> {
                NotificationsScreen(detailBar, onOpen = { notification ->
                    notification.target()?.let { navController.navigate(it) }
                })
            }
            composable<AccountRoute> {
                AccountScreen(
                    authVm,
                    detailBar,
                    onAccountDetails = { navController.navigate(AccountDetailsRoute) },
                    onNotifications = { navController.navigate(NotificationsRoute) },
                )
            }

            composable<MapRoute> { ClubMapScreen(detailBar) }
            composable<AccountDetailsRoute> { AccountDetailsScreen(authVm, detailBar) }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            topLevel.forEachIndexed { index, item ->
                NavigationBarItem(
                    selected = index == selected,
                    onClick = {
                        val reselected = index == selected && navController.popBackStack(item.route, inclusive = false)
                        if (!reselected) {
                            selected = index
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                            navController.popBackStack<ReservationEditRoute>(inclusive = true)
                        }
                    },
                    icon = { Icon(item.icon, null) },
                    label = { Text(item.label) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}
