package cz.cvut.fel.dcgi.pan.boardgameclub

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object MarketRoute
@Serializable data object ReserveRoute
@Serializable data object EventsRoute
@Serializable data object GamesRoute

@Serializable data class GameDetailRoute(val id: String)
@Serializable data class EventDetailRoute(val id: String)
@Serializable data class ListingDetailRoute(val id: String)
@Serializable data class ListingEditRoute(val id: String? = null)
@Serializable data class NewsDetailRoute(val id: String)
@Serializable data class NewsEditRoute(val id: String? = null)
@Serializable data class ReservationEditRoute(val id: String)
@Serializable data object CartRoute
@Serializable data object SalesRoute
@Serializable data object NotificationsRoute
@Serializable data object AccountRoute

@Serializable data class MapRoute(val clubId: String)
@Serializable data object AccountDetailsRoute
