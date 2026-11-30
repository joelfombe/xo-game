package com.game.xo_game.signin

import com.game.xo_game.core.player.GuestNames
import com.game.xo_game.core.player.NameError
import com.game.xo_game.core.player.PlayerProfile
import com.game.xo_game.profile.SettingsProfileStore
import com.russhwolf.settings.MapSettings
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SignInViewModelTest {

    private val settings = MapSettings()
    private val store = SettingsProfileStore(settings)
    private val viewModel = SignInViewModel(store, Random(11))

    @Test
    fun startsWithASuggestedNameAndTheFirstAvatar() {
        val state = viewModel.state.value
        assertTrue(Regex("^[A-Za-z]+#\\d{4}$").matches(state.name), state.name)
        assertEquals(0, state.avatar)
        assertNull(state.error)
    }

    @Test
    fun diceSuggestsANewName() {
        val names = (1..5).map {
            viewModel.rollName()
            viewModel.state.value.name
        }
        assertTrue(names.toSet().size > 1)
    }

    @Test
    fun nameInputIsCappedAtTheMaximumLength() {
        viewModel.onNameChange("A".repeat(40))
        assertEquals(GuestNames.MAX_INPUT_LENGTH, viewModel.state.value.name.length)
    }

    @Test
    fun avatarsOutsideThePaletteAreIgnored() {
        viewModel.pickAvatar(3)
        viewModel.pickAvatar(PlayerProfile.AVATAR_COUNT)
        viewModel.pickAvatar(-1)
        assertEquals(3, viewModel.state.value.avatar)
    }

    @Test
    fun invalidNameShowsAnErrorAndSavesNothing() {
        viewModel.onNameChange("A")
        assertNull(viewModel.submit())
        assertEquals(NameError.TOO_SHORT, viewModel.state.value.error)
        assertNull(store.load())
    }

    @Test
    fun editingClearsTheError() {
        viewModel.onNameChange("A")
        viewModel.submit()
        viewModel.onNameChange("Ab")
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun validNameIsTaggedSavedAndReturned() {
        viewModel.onNameChange("Joel")
        viewModel.pickAvatar(2)
        val profile = assertNotNull(viewModel.submit())
        assertTrue(Regex("^Joel#\\d{4}$").matches(profile.name), profile.name)
        assertEquals(2, profile.avatar)
        assertEquals(profile, store.load())
        assertEquals(profile.name, viewModel.state.value.name)
    }

    @Test
    fun storeIgnoresCorruptedData() {
        settings.putString("profile.name", "not valid!")
        settings.putInt("profile.avatar", 1)
        assertNull(store.load())
        settings.putString("profile.name", "Fox#4821")
        settings.putInt("profile.avatar", 9)
        assertNull(store.load())
        settings.putInt("profile.avatar", 4)
        assertEquals(PlayerProfile("Fox#4821", 4), store.load())
    }

    @Test
    fun clearRemovesTheProfile() {
        store.save(PlayerProfile("Fox#4821", 1))
        store.clear()
        assertNull(store.load())
        assertTrue(settings.keys.isEmpty())
    }
}
