package cz.cvut.fel.dcgi.pan.boardgameclub.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.Club
import cz.cvut.fel.dcgi.pan.boardgameclub.clubs.ClubTable
import cz.cvut.fel.dcgi.pan.boardgameclub.events.ClubEvent
import cz.cvut.fel.dcgi.pan.boardgameclub.games.Game
import cz.cvut.fel.dcgi.pan.boardgameclub.news.News
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.concurrent.TimeUnit

class SeedRepository(private val firestore: FirebaseFirestore = Firebase.firestore) {

    suspend fun seed() {
        val batch = firestore.batch()
        clubs.forEach { batch.set(firestore.collection("clubs").document(it.id), it) }
        games.forEach { batch.set(firestore.collection("games").document(it.id), it) }
        events().forEach { batch.set(firestore.collection("events").document(it.id), it) }
        news().forEach { batch.set(firestore.collection("news").document(it.id), it) }
        batch.commit().await()
    }

    private fun inDays(days: Int, hour: Int): Timestamp {
        val midnight = System.currentTimeMillis() / TimeUnit.DAYS.toMillis(1) * TimeUnit.DAYS.toMillis(1)
        return Timestamp(Date(midnight + TimeUnit.DAYS.toMillis(days.toLong()) + TimeUnit.HOURS.toMillis(hour.toLong())))
    }

    private val standardTables = listOf(
        ClubTable(1, 4, 6), ClubTable(2, 6, 8), ClubTable(3, 8, 10),
        ClubTable(4, 2, 4), ClubTable(5, 4, 6), ClubTable(6, 10, 12),
    )

    private val clubs = listOf(
        Club("karlovo", "Gaming Club - Karlovo náměstí", "Karlovo náměstí 13, 120 00 Praha", 50.0760, 14.4181, "Mon-Sun 10:00-23:00", standardTables),
        Club("dejvice", "Gaming Club - Dejvice", "Technická 1902/2, 166 27 Praha", 50.1029, 14.3923, "Mon-Fri 12:00-24:00", standardTables.take(4)),
        Club("florenc", "Gaming Club - Florenc", "Křižíkova 4, 186 00 Praha", 50.0907, 14.4396, "Tue-Sun 14:00-23:00", standardTables.take(5)),
    )

    private val games = listOf(
        Game("catan", "Catan", "Strategy", "Trade, build and settle the island of Catan. Collect resources, build roads and cities, and be the first to reach 10 points.", null, 3, 4, 90, listOf("karlovo", "dejvice")),
        Game("azul", "Azul", "Strategy", "Draft colourful tiles and decorate the walls of the royal palace of Evora.", null, 2, 4, 45, listOf("karlovo")),
        Game("root", "Root", "Strategy", "An asymmetric war game in the woods: each faction plays by its own rules.", null, 2, 4, 90, listOf("dejvice")),
        Game("ticket-to-ride", "Ticket to Ride", "Family", "Collect train cards and claim railway routes across the map.", null, 2, 5, 60, listOf("karlovo", "florenc")),
        Game("monopoly", "Monopoly", "Family", "Buy streets, build houses and bankrupt your friends.", null, 2, 6, 120, listOf("florenc")),
        Game("exploding-kittens", "Exploding Kittens", "Party", "A card game of kittens, explosions and the occasional goat.", null, 2, 5, 15, listOf("karlovo", "dejvice", "florenc")),
        Game("munchkin", "Munchkin", "Party", "Kill monsters, steal treasure and stab your friends in the back.", null, 3, 6, 60, listOf("dejvice")),
        Game("codenames", "Codenames", "Party", "Two teams, one-word clues, and 25 secret agents to find.", null, 4, 8, 15, listOf("karlovo")),
        Game("cards-against-humanity", "Cards Against Humanity", "18+", "A party game for horrible people.", null, 4, 10, 30, listOf("florenc")),
        Game("gloomhaven", "Gloomhaven", "Other", "A cooperative campaign of tactical combat in a changing world.", null, 1, 4, 120, listOf("karlovo")),
    )

    private fun events() = listOf(
        ClubEvent("poker", "Poker Tournament", "Texas hold'em for beginners and sharks. Chips are on the club, bring your poker face.", "Tournament", null, "karlovo", inDays(3, 18), inDays(3, 23), emptyList(), emptyList(), 16),
        ClubEvent("warhammer", "Warhammer 40k Campaign", "The third chapter of our narrative campaign. New players get a ready army.", "Campaign", null, "dejvice", inDays(4, 13), inDays(4, 19), emptyList(), emptyList(), 8),
        ClubEvent("pizza-party", "Pizza Party", "A relaxed game night: come and get 1 free pizza for your table.", "Game night", null, "florenc", inDays(8, 19), inDays(8, 23), listOf("catan", "exploding-kittens", "codenames"), emptyList(), 0),
    )

    private fun news() = listOf(
        News("pizza-party", "Pizza Party", "Come and get 1 free pizza for your table", "Every table at the Pizza Party gets one free pizza. See you at Florenc!", null, "florenc", inDays(0, 9)),
        News("new-games", "New Games Added", "New titles in the library", "Root and Gloomhaven are new in the library. Borrow them in the app.", null, null, inDays(-1, 9)),
    )
}
