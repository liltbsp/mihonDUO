package eu.kanade.tachiyomi.ui.reader

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.max

/**
 * Turns presses of a gamepad's shoulder buttons and analog triggers, like the AYN Thor's, into [onPress] calls
 * telling which side was pressed, while [isEnabled]. A trigger can report as both a key and an axis, so a press from
 * one shortly after one from the other on the same side counts once.
 */
class ShoulderButtons(
    private val isEnabled: () -> Boolean,
    private val onPress: (isLeft: Boolean) -> Unit,
) {

    private val isAxisPressed = BooleanArray(2)
    private val lastPressTime = LongArray(2)
    private val wasLastPressFromAxis = BooleanArray(2)

    /**
     * Handles [event] if it's from a shoulder button, and returns whether it did.
     */
    fun onKeyEvent(event: KeyEvent): Boolean {
        val isLeft = when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_L2 -> true
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_R2 -> false
            else -> return false
        }
        if (!isEnabled()) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            press(isLeft, isFromAxis = false, event.eventTime)
        }
        return true
    }

    /**
     * Reads the analog triggers from [event]. The sticks share these events, so they're never consumed.
     */
    fun onMotionEvent(event: MotionEvent) {
        if (!event.isFromSource(InputDevice.SOURCE_JOYSTICK) || event.action != MotionEvent.ACTION_MOVE) return
        if (!isEnabled()) return
        val left = max(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
        val right = max(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))
        onAxis(isLeft = true, left, event.eventTime)
        onAxis(isLeft = false, right, event.eventTime)
    }

    // Separate press and release points, so a trigger resting near one doesn't flicker.
    private fun onAxis(isLeft: Boolean, value: Float, time: Long) {
        val side = side(isLeft)
        if (!isAxisPressed[side] && value >= AXIS_PRESSED) {
            isAxisPressed[side] = true
            press(isLeft, isFromAxis = true, time)
        } else if (isAxisPressed[side] && value <= AXIS_RELEASED) {
            isAxisPressed[side] = false
        }
    }

    private fun press(isLeft: Boolean, isFromAxis: Boolean, time: Long) {
        val side = side(isLeft)
        val isEcho = wasLastPressFromAxis[side] != isFromAxis && time - lastPressTime[side] < ECHO_WINDOW_MS
        lastPressTime[side] = time
        wasLastPressFromAxis[side] = isFromAxis
        if (!isEcho) onPress(isLeft)
    }

    private fun side(isLeft: Boolean) = if (isLeft) 0 else 1

    private companion object {
        const val AXIS_PRESSED = 0.6f
        const val AXIS_RELEASED = 0.3f
        const val ECHO_WINDOW_MS = 150L
    }
}
