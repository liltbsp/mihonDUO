package eu.kanade.presentation.more.settings.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import tachiyomi.i18n.MR

/**
 * The reader's gamepad buttons on their own, a shortcut from the main settings to the same settings at the bottom of
 * the reader's.
 */
@Serializable
data object SettingsGamepadScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_gamepad

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val readerPreferences = remember { context.appGraph.readerPreferences }
        return SettingsReaderScreen.getGamepadGroup(readerPreferences).preferenceItems
    }
}
