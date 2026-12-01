package eu.kanade.tachiyomi.ui.reader

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import eu.kanade.tachiyomi.ui.reader.setting.GamepadAction
import eu.kanade.tachiyomi.ui.reader.setting.GamepadButton
import kotlin.math.max

/**
 * Turns presses of a gamepad's buttons and analog triggers, like the AYN Thor's, into [onAction] calls with the
 * [GamepadAction] that [actionOf] maps each button to, while [isEnabled]. Buttons mapped to nothing are left alone,
 * so they keep doing what they normally do. A trigger can report as both a key and an axis, so a press from one
 * shortly after one from the other counts once.
 */
class GamepadInput(
    private val isEnabled: () -> Boolean,
    private val actionOf: (GamepadButton) -> GamepadAction,
    private val onAction: (GamepadAction) -> Unit,
) {

    private val isTriggerPressed = mutableMapOf<GamepadButton, Boolean>()
    private val lastPressTime = mutableMapOf<GamepadButton, Long>()
    private val wasLastPressFromAxis = mutableMapOf<GamepadButton, Boolean>()

    /**
     * Handles [event] if it's from a mapped gamepad button, and returns whether it did.
     */
    fun onKeyEvent(event: KeyEvent): Boolean {
        val button = GamepadButton.fromKeyCode(event.keyCode) ?: return false
        // Keeps a keyboard's arrow keys on the reader's own handling.
        if (!isEnabled() || !event.isFromGamepad()) return false
        val action = actionOf(button)
        if (action == GamepadAction.NONE) return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            press(button, action, isFromAxis = false, event.eventTime)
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
        onTrigger(GamepadButton.L2, left, event.eventTime)
        onTrigger(GamepadButton.R2, right, event.eventTime)
    }

    // Separate press and release points, so a trigger resting near one doesn't flicker.
    private fun onTrigger(button: GamepadButton, value: Float, time: Long) {
        val isPressed = isTriggerPressed[button] ?: false
        if (!isPressed && value >= AXIS_PRESSED) {
            isTriggerPressed[button] = true
            val action = actionOf(button)
            if (action != GamepadAction.NONE) press(button, action, isFromAxis = true, time)
        } else if (isPressed && value <= AXIS_RELEASED) {
            isTriggerPressed[button] = false
        }
    }

    private fun press(button: GamepadButton, action: GamepadAction, isFromAxis: Boolean, time: Long) {
        val lastTime = lastPressTime[button]
        val isEcho = lastTime != null &&
            wasLastPressFromAxis[button] != isFromAxis &&
            time - lastTime < ECHO_WINDOW_MS
        lastPressTime[button] = time
        wasLastPressFromAxis[button] = isFromAxis
        if (!isEcho) onAction(action)
    }

    private fun KeyEvent.isFromGamepad(): Boolean {
        if (isFromSource(InputDevice.SOURCE_GAMEPAD)) return true
        // A D-pad press made from a hat axis comes as a key event of the gamepad's device.
        val device = InputDevice.getDevice(deviceId) ?: return false
        return device.supportsSource(InputDevice.SOURCE_GAMEPAD) || device.supportsSource(InputDevice.SOURCE_JOYSTICK)
    }

    private companion object {
        const val AXIS_PRESSED = 0.6f
        const val AXIS_RELEASED = 0.3f
        const val ECHO_WINDOW_MS = 150L
    }
}
