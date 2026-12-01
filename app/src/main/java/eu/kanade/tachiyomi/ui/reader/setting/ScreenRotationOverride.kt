package eu.kanade.tachiyomi.ui.reader.setting

import android.view.Surface
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR

/**
 * The rotation the reader puts the device's screen in through the system's rotation lock, overriding a device-wide
 * forced orientation, as the [Surface] rotation [surfaceRotation], or none when off.
 */
enum class ScreenRotationOverride(val surfaceRotation: Int?, val titleRes: StringResource) {
    OFF(null, MR.strings.screen_rotation_override_off),
    TOP_SCREEN_LEFT(Surface.ROTATION_90, MR.strings.screen_rotation_override_top_screen_left),
    TOP_SCREEN_RIGHT(Surface.ROTATION_270, MR.strings.screen_rotation_override_top_screen_right),
}
