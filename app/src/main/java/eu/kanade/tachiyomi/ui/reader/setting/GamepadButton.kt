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
    NEXT_SINGLE_PAGE(MR.strings.gamepad_action_next_single_page),
    PREVIOUS_SINGLE_PAGE(MR.strings.gamepad_action_previous_single_page),
    FIRST_PAGE(MR.strings.gamepad_action_first_page),
    LAST_PAGE(MR.strings.gamepad_action_last_page),
    NEXT_CHAPTER(MR.strings.gamepad_action_next_chapter),
    PREVIOUS_CHAPTER(MR.strings.gamepad_action_previous_chapter),
    MENU(MR.strings.gamepad_action_menu),
    READER_SETTINGS(MR.strings.gamepad_action_reader_settings),
    READING_MODE(MR.strings.gamepad_action_reading_mode),
    PAGE_ACTIONS(MR.strings.gamepad_action_page_actions),
    TOGGLE_BOOKMARK(MR.strings.gamepad_action_toggle_bookmark),
    TOGGLE_CROP_BORDERS(MR.strings.gamepad_action_toggle_crop_borders),
    TOGGLE_DUAL_SCREEN(MR.strings.gamepad_action_toggle_dual_screen),
    EXIT_READER(MR.strings.gamepad_action_exit_reader),
}

/**
 * A gamepad button the reader can map to a [GamepadAction]. The D-pad's keys don't turn with the screen, so its
 * labels say where each one points with the AYN Thor held sideways, top screen on the left.
 */
enum class GamepadButton(val keyCode: Int, val label: String) {
    L1(KeyEvent.KEYCODE_BUTTON_L1, "L1"),
    L2(KeyEvent.KEYCODE_BUTTON_L2, "L2"),
    R1(KeyEvent.KEYCODE_BUTTON_R1, "R1"),
    R2(KeyEvent.KEYCODE_BUTTON_R2, "R2"),
    DPAD_UP(KeyEvent.KEYCODE_DPAD_UP, "D-pad up (left when sideways)"),
    DPAD_DOWN(KeyEvent.KEYCODE_DPAD_DOWN, "D-pad down (right when sideways)"),
    DPAD_LEFT(KeyEvent.KEYCODE_DPAD_LEFT, "D-pad left (down when sideways)"),
    DPAD_RIGHT(KeyEvent.KEYCODE_DPAD_RIGHT, "D-pad right (up when sideways)"),
    A(KeyEvent.KEYCODE_BUTTON_A, "A"),
    B(KeyEvent.KEYCODE_BUTTON_B, "B"),
    X(KeyEvent.KEYCODE_BUTTON_X, "X"),
    Y(KeyEvent.KEYCODE_BUTTON_Y, "Y"),
    START(KeyEvent.KEYCODE_BUTTON_START, "Start"),
    SELECT(KeyEvent.KEYCODE_BUTTON_SELECT, "Select"),
    L3(KeyEvent.KEYCODE_BUTTON_THUMBL, "L3"),
    R3(KeyEvent.KEYCODE_BUTTON_THUMBR, "R3"),
    ;

    val defaultAction: GamepadAction
        get() = GamepadLayout.TOP_SCREEN_LEFT.actionOf(this)

    companion object {
        fun fromKeyCode(keyCode: Int): GamepadButton? = entries.firstOrNull { it.keyCode == keyCode }
    }
}

/**
 * A ready-made set of [GamepadAction]s for every button, for how the device is held: the buttons that end up at the
 * bottom or on the right go forward. [CUSTOM] stands for mappings the user changed one by one.
 */
enum class GamepadLayout(val titleRes: StringResource, private val actions: Map<GamepadButton, GamepadAction>) {
    TOP_SCREEN_LEFT(
        MR.strings.gamepad_layout_top_screen_left,
        pageTurns(
            next = listOf(GamepadButton.L1, GamepadButton.L2, GamepadButton.DPAD_DOWN, GamepadButton.DPAD_LEFT),
            previous = listOf(GamepadButton.R1, GamepadButton.R2, GamepadButton.DPAD_UP, GamepadButton.DPAD_RIGHT),
        ),
    ),
    TOP_SCREEN_RIGHT(
        MR.strings.gamepad_layout_top_screen_right,
        pageTurns(
            next = listOf(GamepadButton.R1, GamepadButton.R2, GamepadButton.DPAD_UP, GamepadButton.DPAD_RIGHT),
            previous = listOf(GamepadButton.L1, GamepadButton.L2, GamepadButton.DPAD_DOWN, GamepadButton.DPAD_LEFT),
        ),
    ),
    UPRIGHT(
        MR.strings.gamepad_layout_upright,
        pageTurns(
            next = listOf(GamepadButton.R1, GamepadButton.R2, GamepadButton.DPAD_RIGHT, GamepadButton.DPAD_DOWN),
            previous = listOf(GamepadButton.L1, GamepadButton.L2, GamepadButton.DPAD_LEFT, GamepadButton.DPAD_UP),
        ),
    ),
    CUSTOM(MR.strings.gamepad_layout_custom, emptyMap()),
    ;

    fun actionOf(button: GamepadButton): GamepadAction = actions[button] ?: GamepadAction.NONE
}

// Start and Select open the menu and the reader settings in every layout; the face buttons and sticks are left free.
private fun pageTurns(next: List<GamepadButton>, previous: List<GamepadButton>): Map<GamepadButton, GamepadAction> {
    return next.associateWith { GamepadAction.NEXT_PAGE } +
        previous.associateWith { GamepadAction.PREVIOUS_PAGE } +
        mapOf(
            GamepadButton.START to GamepadAction.MENU,
            GamepadButton.SELECT to GamepadAction.READER_SETTINGS,
        )
}
