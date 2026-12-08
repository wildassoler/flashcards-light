package anki

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AnkiRepositoryTest {

    @Test
    fun `CardRating enum has expected ratings`() {
        val ratings = CardRating.entries
        assertEquals(3, ratings.size)
        assertEquals(CardRating.HARD, ratings[0])
        assertEquals(CardRating.GOOD, ratings[1])
        assertEquals(CardRating.VERY_GOOD, ratings[2])
    }

    @Test
    fun `ReviewCard holds expected properties`() {
        val states = anki.scheduler.SchedulingStates.getDefaultInstance()
        val card = ReviewCard(
            cardId = 100L,
            front = "What is Kotlin?",
            back = "A modern programming language.",
            states = states,
        )

        assertEquals(100L, card.cardId)
        assertEquals("What is Kotlin?", card.front)
        assertEquals("A modern programming language.", card.back)
        assertEquals(states, card.states)
    }

    @Test
    fun `FakeAnkiRepository handles deck and card operations correctly`() {
        val repository = FakeAnkiRepository()

        // Test deck creation
        val deckId = repository.createDeck("Spanish")
        val decks = repository.listDecks()
        assertEquals(1, decks.size)
        assertEquals("Spanish", decks[0].second)

        // Test card addition
        repository.addCard("Hola", "Hello", deckId)
        assertEquals(1, repository.countCardsInDeck("Spanish"))
        assertEquals(1, repository.countReviewableInDeck("Spanish"))

        // Test listing cards
        val cards = repository.listCardsInDeck("Spanish")
        assertEquals(1, cards.size)
        assertEquals("Hola", cards[0].second)
        assertEquals("Hello", cards[0].third)

        // Test renaming deck
        repository.renameDeck(deckId, "Español")
        val updatedDecks = repository.listDecks()
        assertEquals("Español", updatedDecks[0].second)

        // Test card update
        val noteId = cards[0].first
        repository.updateCard(noteId, "Hola amigo", "Hello friend")
        val updatedCards = repository.listCardsInDeck("Español")
        assertEquals("Hola amigo", updatedCards[0].second)
        assertEquals("Hello friend", updatedCards[0].third)

        // Test card deletion
        repository.deleteCard(noteId)
        assertEquals(0, repository.countCardsInDeck("Español"))

        // Test deck deletion
        repository.deleteDeck(deckId)
        assertEquals(0, repository.listDecks().size)
    }
}

/** Fake repository for testing without JNI native library dependencies. */
class FakeAnkiRepository : AnkiRepository {
    private val decks = mutableMapOf<Long, String>()
    private val cards = mutableMapOf<Long, Triple<Long, String, String>>() // noteId -> (deckId, front, back)
    private var nextId = 1L

    override fun listDecks(): List<Pair<Long, String>> {
        return decks.map { it.key to it.value }
    }

    override fun createDeck(name: String): Long {
        val id = nextId++
        decks[id] = name.trim()
        return id
    }

    override fun renameDeck(deckId: Long, newName: String) {
        if (decks.containsKey(deckId)) {
            decks[deckId] = newName.trim()
        }
    }

    override fun deleteDeck(deckId: Long) {
        decks.remove(deckId)
        cards.entries.removeIf { it.value.first == deckId }
    }

    override fun countCardsInDeck(deckName: String): Int {
        val deckId = decks.entries.find { it.value == deckName }?.key ?: return 0
        return cards.values.count { it.first == deckId }
    }

    override fun countReviewableInDeck(deckName: String): Int {
        return countCardsInDeck(deckName)
    }

    override fun listCardsInDeck(deckName: String): List<Triple<Long, String, String>> {
        val deckId = decks.entries.find { it.value == deckName }?.key ?: return emptyList()
        return cards.filter { it.value.first == deckId }.map { Triple(it.key, it.value.second, it.value.third) }
    }

    override fun addCard(front: String, back: String, deckId: Long) {
        val noteId = nextId++
        cards[noteId] = Triple(deckId, front, back)
    }

    override fun updateCard(noteId: Long, front: String, back: String) {
        val existing = cards[noteId] ?: return
        cards[noteId] = Triple(existing.first, front, back)
    }

    override fun deleteCard(noteId: Long) {
        cards.remove(noteId)
    }

    override fun getNextCardInDeck(deckName: String): ReviewCard? {
        val cardList = listCardsInDeck(deckName)
        val first = cardList.firstOrNull() ?: return null
        return ReviewCard(
            cardId = first.first,
            front = first.second,
            back = first.third,
            states = anki.scheduler.SchedulingStates.getDefaultInstance(),
        )
    }

    override fun answerReviewCard(reviewCard: ReviewCard, rating: CardRating) {
        // No-op for fake test
    }
}
