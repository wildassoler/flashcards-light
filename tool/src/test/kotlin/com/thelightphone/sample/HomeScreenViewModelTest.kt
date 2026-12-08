package com.thelightphone.sample

import anki.FakeAnkiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class HomeScreenViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeAnkiRepository
    private lateinit var viewModel: HomeScreenViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeAnkiRepository()
        viewModel = HomeScreenViewModel(repository, testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadDecks populates uiState correctly when decks exist`() = runTest {
        val deckId = repository.createDeck("Japanese")
        repository.addCard("Konnichiwa", "Hello", deckId)

        viewModel.loadDecks()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.decks.size)
        assertEquals("Japanese", state.decks[0].name)
        assertEquals(1, state.decks[0].totalCount)
        assertEquals(1, state.decks[0].dueCount)
    }

    @Test
    fun `createDeck adds a new deck and refreshes state`() = runTest {
        viewModel.createDeck("German")

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.decks.size)
        assertEquals("German", state.decks[0].name)
    }
}
