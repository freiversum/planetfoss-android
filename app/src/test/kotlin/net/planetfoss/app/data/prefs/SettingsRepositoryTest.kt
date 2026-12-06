// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.data.prefs

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import androidx.datastore.preferences.core.edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun countingForTheSourcesIsOptIn() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher())
        val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("s.preferences_pb") })
        // F-Droid's Tracking anti-feature: nothing about what the user reads leaves the phone unless switched on
        assertFalse(repo.settings.first().countReach)
        repo.setCountReach(true)
        assertTrue(repo.settings.first().countReach)
    }

    @Test
    fun setupAssistantIsDueUntilFinishedAndRetiresTheOldHint() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher())
        val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("t.preferences_pb") })
        val first = repo.settings.first()
        assertTrue(first.loaded)
        assertFalse(first.setupDone)
        repo.finishSetup()
        val done = repo.settings.first()
        assertTrue(done.setupDone)
        assertTrue(done.introClosed)
    }

    @Test
    fun followNotificationsAreOnUntilSwitchedOff() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher())
        val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("f.preferences_pb") })
        // the bell on a list means "tell me" (it asks for Android's permission); the setup assistant stores "off" itself
        assertTrue(repo.settings.first().followNotify)
        repo.setFollowNotify(false)
        assertFalse(repo.settings.first().followNotify)
    }

    @Test
    fun timelineIsSwitchedApartFromTheLayout() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher())
        val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("h.preferences_pb") })
        assertEquals(HomeView.FRONT, repo.settings.first().homeView)
        assertTrue(Hints.TIMELINE !in repo.settings.first().seenHints)
        repo.setHomeLayout(HomeView.GRID)
        assertEquals(HomeView.GRID, repo.settings.first().homeView)
        // the icon in Latest: timeline on, the layout from the settings stays for the way back
        repo.setHomeTimeline(true)
        val on = repo.settings.first()
        assertEquals(HomeView.TIMELINE, on.homeView)
        assertEquals(HomeView.GRID, on.homeLayout)
        assertTrue(Hints.TIMELINE in on.seenHints)
        repo.setHomeTimeline(false)
        assertEquals(HomeView.GRID, repo.settings.first().homeView)
    }

    @Test
    fun oldTimelineValueBecomesTheSwitch() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher())
        val store = PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("o.preferences_pb") }
        store.edit { it[androidx.datastore.preferences.core.stringPreferencesKey("home_view")] = "TIMELINE" }
        val s = SettingsRepository(store).settings.first()
        assertEquals(HomeView.TIMELINE, s.homeView)
        assertEquals(HomeView.FRONT, s.homeLayout)
    }

    @Test
    fun coachMarksWaitForSetupAndForEachOther() = runTest {
        val scope = TestScope(UnconfinedTestDispatcher())
        val repo = SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { tmp.newFile("c.preferences_pb") })
        // never beside the first-start assistant or the intro card
        assertFalse(Hints.due(repo.settings.first(), Hints.TIMELINE))
        repo.finishSetup()
        assertTrue(Hints.due(repo.settings.first(), Hints.TIMELINE))
        repo.markHintSeen(Hints.TIMELINE)
        assertFalse(Hints.due(repo.settings.first(), Hints.TIMELINE))
    }
}
