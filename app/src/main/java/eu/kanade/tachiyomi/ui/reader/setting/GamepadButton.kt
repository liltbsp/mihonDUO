package eu.kanade.tachiyomi.ui.reader.setting

import android.view.KeyEvent
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR

/**
 * What a gamepad button does in the reader.
 */
enum class GamepadAction(val titleRes: StringResource) {
    NONE(MR.strings.gamepad_action_none),
    NEXT_PAGE(MR.strings.gamepad_action_next_page),
    PREVIOUS_PAGE(MR.strings.gamepad_action_previous_page),
    MENU(MR.strings.gamepad_action_menu),
    NEXT_CHAPTER(MR.strings.gamepad_action_next_chapter),
    PREVIOUS_CHAPTER(MR.strings.gamepad_action_previous_chapter),
}

/**
 * A gamepad button the reader can map to a [GamepadAction], [defaultAction] until the user picks another. The
 * defaults suit holding the AYN Thor sideways with its top screen on the left: the buttons that end up at the bottom
 * or on the right go forward. The D-pad's keys don't turn with the screen, so its labels say where each one points
 * when held that way.
 */
enum class GamepadButton(val keyCode: Int, val label: String, val defaultAction: GamepadAction) {
    L1(KeyEvent.KEYCODE_BUTTON_L1, "L1", GamepadAction.NEXT_PAGE),
    L2(KeyEvent.KEYCODE_BUTTON_L2, "L2", GamepadAction.NEXT_PAGE),
    R1(KeyEvent.KEYCODE_BUTTON_R1, "R1", GamepadAction.PREVIOUS_PAGE),
    R2(KeyEvent.KEYCODE_BUTTON_R2, "R2", GamepadAction.PREVIOUS_PAGE),
    DPAD_UP(KeyEvent.KEYCODE_DPAD_UP, "D-pad up (left when sideways)", GamepadAction.PREVIOUS_PAGE),
    DPAD_DOWN(KeyEvent.KEYCODE_DPAD_DOWN, "D-pad down (right when sideways)", GamepadAction.NEXT_PAGE),
    DPAD_LEFT(KeyEvent.KEYCODE_DPAD_LEFT, "D-pad left (down when sideways)", GamepadAction.NEXT_PAGE),
    DPAD_RIGHT(KeyEvent.KEYCODE_DPAD_RIGHT, "D-pad right (up when sideways)", GamepadAction.PREVIOUS_PAGE),
    A(KeyEvent.KEYCODE_BUTTON_A, "A", GamepadAction.NONE),
    B(KeyEvent.KEYCODE_BUTTON_B, "B", GamepadAction.NONE),
    X(KeyEvent.KEYCODE_BUTTON_X, "X", GamepadAction.NONE),
    Y(KeyEvent.KEYCODE_BUTTON_Y, "Y", GamepadAction.NONE),
    START(KeyEvent.KEYCODE_BUTTON_START, "Start", GamepadAction.MENU),
    SELECT(KeyEvent.KEYCODE_BUTTON_SELECT, "Select", GamepadAction.NONE),
    L3(KeyEvent.KEYCODE_BUTTON_THUMBL, "L3", GamepadAction.NONE),
    R3(KeyEvent.KEYCODE_BUTTON_THUMBR, "R3", GamepadAction.NONE),
    ;

    companion object {
        fun fromKeyCode(keyCode: Int): GamepadButton? = entries.firstOrNull { it.keyCode == keyCode }
    }
}
