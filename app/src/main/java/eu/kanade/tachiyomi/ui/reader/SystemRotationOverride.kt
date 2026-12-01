package eu.kanade.tachiyomi.ui.reader

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.Surface
import androidx.core.net.toUri
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences

/**
 * Turns the device's screen to the reader's [ReaderPreferences.screenRotationOverride] through the system's rotation
 * lock, and puts the lock back as it was afterwards. A device-wide forced orientation, like the AYN Thor's forced
 * landscape, ignores the orientation apps ask for but still follows the lock. Needs the permission to modify system
 * settings.
 */
class SystemRotationOverride(
    private val context: Context,
    private val preferences: ReaderPreferences,
) {

    /**
     * Applies the override, and returns false when it's on but the permission is missing.
     */
    fun apply(): Boolean {
        val rotation = preferences.screenRotationOverride.get().surfaceRotation ?: return true
        if (!canWrite(context)) return false
        val resolver = context.contentResolver
        // Kept in preferences rather than memory, so the lock is still put back after the reader is killed.
        if (preferences.savedUserRotation.get() == NOT_SAVED) {
            preferences.savedAccelerometerRotation.set(
                Settings.System.getInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0),
            )
            preferences.savedUserRotation.set(
                Settings.System.getInt(resolver, Settings.System.USER_ROTATION, Surface.ROTATION_0),
            )
        }
        Settings.System.putInt(resolver, Settings.System.ACCELEROMETER_ROTATION, 0)
        Settings.System.putInt(resolver, Settings.System.USER_ROTATION, rotation)
        return true
    }

    /**
     * Puts the system's rotation lock back as it was before [apply].
     */
    fun restore() {
        val userRotation = preferences.savedUserRotation.get()
        if (userRotation == NOT_SAVED) return
        if (canWrite(context)) {
            val resolver = context.contentResolver
            Settings.System.putInt(resolver, Settings.System.USER_ROTATION, userRotation)
            Settings.System.putInt(
                resolver,
                Settings.System.ACCELEROMETER_ROTATION,
                preferences.savedAccelerometerRotation.get(),
            )
        }
        preferences.savedUserRotation.set(NOT_SAVED)
    }

    companion object {
        const val NOT_SAVED = -1

        fun canWrite(context: Context): Boolean = Settings.System.canWrite(context)

        /**
         * The system screen where the user lets the app modify system settings.
         */
        fun permissionIntent(context: Context): Intent {
            return Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
