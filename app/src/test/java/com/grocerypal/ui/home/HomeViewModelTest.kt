package com.grocerypal.ui.home

import com.grocerypal.domain.model.ShoppingList
import com.grocerypal.ui.MainDispatcherRule
import com.grocerypal.ui.fake.FakeShoppingListRepository
import com.grocerypal.ui.fake.FakeUserPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeShoppingListRepository
    private lateinit var preferencesRepo: FakeUserPreferencesRepository
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        repository = FakeShoppingListRepository()
        preferencesRepo = FakeUserPreferencesRepository()
        viewModel = HomeViewModel(repository, preferencesRepo)
    }

    @Test
    fun testTabSelection() {
        assertEquals(0, viewModel.selectedTab.value)
        viewModel.selectTab(1)
        assertEquals(1, viewModel.selectedTab.value)
    }

    @Test
    fun testCreateAndRenameList() = runTest {
        val list = ShoppingList(
            id = "list-1",
            name = "Weekly Groceries"
        )
        viewModel.createList(list)

        val active = repository.getActiveLists().first()
        assertEquals(1, active.size)
        assertEquals("Weekly Groceries", active[0].name)

        viewModel.renameList("list-1", "Weekend BBQ")
        val updated = repository.getListByIdSync("list-1")
        assertNotNull(updated)
        assertEquals("Weekend BBQ", updated?.name)
    }

    @Test
    fun testDuplicateList() = runTest {
        val list = ShoppingList(
            id = "list-orig",
            name = "Costco Trip"
        )
        repository.createList(list)

        viewModel.duplicateList("list-orig", "Costco Trip (Copy)")
        val active = repository.getActiveLists().first()
        assertEquals(2, active.size)
        assertTrue(active.any { it.name == "Costco Trip (Copy)" })
    }

    @Test
    fun testToggleArchiveAndDeleteList() = runTest {
        val list = ShoppingList(
            id = "list-archive",
            name = "Party Snacks",
            isArchived = false
        )
        repository.createList(list)

        viewModel.toggleArchive("list-archive", isCurrentlyArchived = false)
        val activeAfter = repository.getActiveLists().first()
        val archivedAfter = repository.getArchivedLists().first()
        assertEquals(0, activeAfter.size)
        assertEquals(1, archivedAfter.size)
        assertEquals("Party Snacks", archivedAfter[0].name)

        viewModel.deleteList("list-archive")
        val archivedFinal = repository.getArchivedLists().first()
        assertEquals(0, archivedFinal.size)
    }

    @Test
    fun testDefaultCurrencyCodeReflectsPreferences() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.defaultCurrencyCode.collect {}
        }
        preferencesRepo.updateDefaultCurrency("EUR")
        assertEquals("EUR", viewModel.defaultCurrencyCode.value)
    }
}
