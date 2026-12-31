package cz.cvut.fel.dcgi.pan.boardgameclub.di

import cz.cvut.fel.dcgi.pan.boardgameclub.account.AccountDetailsViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.account.AccountViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.account.FirestoreUserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.account.UserRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.AuthViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.auth.FirebaseAuthRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.FirestoreClubRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.data.SeedRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.events.EventDetailViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.events.EventRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.events.EventsViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.events.FirestoreEventRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.games.FirestoreGameRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameDetailViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GameRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.games.GamesViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.map.MapViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.market.CartViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.market.FirestoreMarketRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.FirestorePurchaseRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.ListingDetailViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.market.ListingEditViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.market.MarketRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.MarketViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.market.PurchaseRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.market.SalesViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.news.FirestoreNewsRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.news.HomeViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NewsDetailViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NewsEditViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NewsRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.news.NotificationsViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.photos.FirebasePhotoRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.photos.PhotoRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.push.FirebasePushRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.push.PushRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.EditReservationViewModel
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.FirestoreReservationRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ReservationRepository
import cz.cvut.fel.dcgi.pan.boardgameclub.reservations.ReserveViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<UserRepository> { FirestoreUserRepository() }
    single<AuthRepository> { FirebaseAuthRepository(get()) }
    single<ClubRepository> { FirestoreClubRepository() }
    single<GameRepository> { FirestoreGameRepository() }
    single<EventRepository> { FirestoreEventRepository() }
    single<ReservationRepository> { FirestoreReservationRepository() }
    single<MarketRepository> { FirestoreMarketRepository() }
    single<PurchaseRepository> { FirestorePurchaseRepository() }
    single<NewsRepository> { FirestoreNewsRepository() }
    single<PhotoRepository> { FirebasePhotoRepository(androidContext()) }
    single<PushRepository> { FirebasePushRepository() }
    single { SeedRepository() }

    viewModel { AuthViewModel(get(), get(), get()) }
    viewModel { AccountViewModel(get()) }
    viewModel { AccountDetailsViewModel(get()) }
    viewModel { GamesViewModel(get(), get()) }
    viewModel { GameDetailViewModel(get(), get(), get(), get(), get()) }
    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { MarketViewModel(get(), get(), get(), get()) }
    viewModel { ListingDetailViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { ListingEditViewModel(get(), get(), get(), get()) }
    viewModel { CartViewModel(get(), get(), get(), get()) }
    viewModel { SalesViewModel(get(), get(), get(), get()) }
    viewModel { NewsDetailViewModel(get(), get(), get()) }
    viewModel { NewsEditViewModel(get(), get(), get(), get()) }
    viewModel { NotificationsViewModel(get(), get()) }
    viewModel { EventsViewModel(get(), get()) }
    viewModel { EventDetailViewModel(get(), get(), get(), get(), get()) }
    viewModel { ReserveViewModel(get(), get(), get(), get()) }
    viewModel { EditReservationViewModel(get(), get(), get(), get()) }
    viewModel { MapViewModel(get(), get()) }
}
