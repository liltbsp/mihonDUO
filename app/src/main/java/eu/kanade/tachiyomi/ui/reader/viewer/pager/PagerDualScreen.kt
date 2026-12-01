package eu.kanade.tachiyomi.ui.reader.viewer.pager

import android.app.Presentation
import android.content.Context
import android.graphics.ColorFilter
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.util.system.createReaderThemeContext
import eu.kanade.tachiyomi.util.system.readerBackgroundColor
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

/**
 * Shows a neighbour of the [viewer]'s current item on a second display, such as the AYN Thor's bottom screen, so
 * both screens read as an open book. The neighbour is the item on the side where the second display physically
 * sits, which [offset] tells, and [onChange] is called whenever it may have changed.
 */
class PagerDualScreen(
    private val viewer: PagerViewer,
    private val onChange: () -> Unit,
) : DefaultLifecycleObserver, DisplayManager.DisplayListener {

    private val activity = viewer.activity

    private val displayManager = activity.getSystemService<DisplayManager>()

    private var presentation: PagePresentation? = null

    /**
     * A display that refused the presentation, not to be tried again for as long as it's there.
     */
    private var refusedDisplayId: Int? = null

    var isEnabled = false
        set(value) {
            if (field == value) return
            field = value
            update()
        }

    val isShowing: Boolean
        get() = presentation != null

    /**
     * Where the second display's item is in the pager, relative to the current one, or null when it isn't showing.
     */
    var offset: Int? = null
        private set

    var pageColorFilter: ColorFilter? = null
        set(value) {
            field = value
            presentation?.pageColorFilter = value
        }

    var theme: ReaderPreferences.ReaderTheme? = null
        set(value) {
            field = value
            presentation?.theme = value
        }

    init {
        activity.lifecycle.addObserver(this)
        displayManager?.registerDisplayListener(this, null)
    }

    fun destroy() {
        activity.lifecycle.removeObserver(this)
        displayManager?.unregisterDisplayListener(this)
        dismiss()
    }

    /**
     * Shows [item] on the second display, remaking its view when [reload] even if it's the same item, and returns
     * whether it changed.
     */
    fun setItem(item: Any?, reload: Boolean = false): Boolean {
        return presentation?.setItem(item, reload) ?: false
    }

    override fun onStart(owner: LifecycleOwner) = update()

    override fun onStop(owner: LifecycleOwner) = update()

    override fun onDisplayAdded(displayId: Int) = update()

    override fun onDisplayRemoved(displayId: Int) {
        if (displayId == refusedDisplayId) refusedDisplayId = null
        update()
    }

    // Also how a rotation of the reader's own display is told.
    override fun onDisplayChanged(displayId: Int) = update()

    private fun update() {
        val ownDisplay = ContextCompat.getDisplayOrDefault(activity)
        val display = secondDisplay(ownDisplay)
            ?.takeIf { isEnabled && activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) }

        val isNewDisplay = presentation?.display?.displayId != display?.displayId
        if (isNewDisplay) {
            dismiss()
            presentation = display?.let(::show)
        }
        val newOffset = presentation?.let {
            val rotation = (ownDisplay.rotation.degrees - it.display.rotation.degrees + 360) % 360
            it.contentRotation = rotation
            offsetFor(rotation)
        }
        if (isNewDisplay || newOffset != offset) {
            offset = newOffset
            onChange()
        }
    }

    private fun secondDisplay(ownDisplay: Display): Display? {
        return displayManager?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            ?.firstOrNull {
                it.displayId != ownDisplay.displayId &&
                    it.displayId != refusedDisplayId &&
                    it.state != Display.STATE_OFF
            }
    }

    private fun show(display: Display): PagePresentation? {
        return try {
            PagePresentation(viewer, display).also {
                it.pageColorFilter = pageColorFilter
                it.theme = theme
                it.show()
            }
        } catch (e: WindowManager.InvalidDisplayException) {
            logcat(LogPriority.ERROR, e) { "Couldn't show the page on display ${display.displayId}" }
            refusedDisplayId = display.displayId
            null
        }
    }

    private fun dismiss() {
        presentation?.dismiss()
        presentation = null
    }

    /**
     * The pager's pages run left to right on screen whichever the reading direction, as right to left readers reverse
     * them, so the second display takes the item on its side. [rotation] is how far the reader's display is turned
     * clockwise from the second's: by 90° the second display is to its right, as when holding the AYN Thor with its
     * top screen on the left.
     */
    private fun offsetFor(rotation: Int): Int {
        val forward = if (viewer is R2LPagerViewer) -1 else 1
        return when (rotation) {
            90 -> 1
            270 -> -1
            180 -> -forward
            else -> forward
        }
    }
}

private val Int.degrees: Int
    get() = when (this) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_180 -> 180
        Surface.ROTATION_270 -> 270
        else -> 0
    }

/**
 * The window of the second display, which holds one pager item turned by [contentRotation] degrees.
 */
private class PagePresentation(
    private val viewer: PagerViewer,
    display: Display,
) : Presentation(viewer.activity, display) {

    private val content = RotatedLayout(context)

    private var item: Any? = null

    var contentRotation: Int by content::contentRotation

    var pageColorFilter: ColorFilter? = null
        set(value) {
            field = value
            content.children.filterIsInstance<PagerPageHolder>().forEach { it.pageColorFilter = value }
        }

    var theme: ReaderPreferences.ReaderTheme? = null
        set(value) {
            field = value
            value?.let { content.setBackgroundColor(context.readerBackgroundColor(it)) }
        }

    init {
        // Gamepad and key input must keep going to the reader, even after a touch on this display.
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        // The loading, error and transition views are Compose, which finds these from its window, and a window on
        // another display doesn't get the activity's.
        content.setViewTreeLifecycleOwner(viewer.activity)
        content.setViewTreeSavedStateRegistryOwner(viewer.activity)
        content.setViewTreeViewModelStoreOwner(viewer.activity)
        setContentView(content)
        window?.let { window ->
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun setItem(item: Any?, reload: Boolean): Boolean {
        if (item == this.item && !reload) return false
        val isNewItem = item != this.item
        this.item = item
        content.removeAllViews()

        val themedContext = context.createReaderThemeContext()
        val view: View = when (item) {
            is ReaderPage -> PagerPageHolder(themedContext, viewer, item).apply {
                pageColorFilter = this@PagePresentation.pageColorFilter
                onViewClicked = viewer.activity::toggleMenu
            }
            is ChapterTransition -> PagerTransitionHolder(themedContext, viewer, item)
            else -> return isNewItem
        }
        content.addView(view)
        return isNewItem
    }
}

/**
 * Lays its children out turned clockwise by [contentRotation], a multiple of 90 degrees, filling it.
 */
private class RotatedLayout(context: Context) : FrameLayout(context) {

    var contentRotation = 0
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val isSideways = contentRotation % 180 != 0
        val childWidthSpec = MeasureSpec.makeMeasureSpec(if (isSideways) height else width, MeasureSpec.EXACTLY)
        val childHeightSpec = MeasureSpec.makeMeasureSpec(if (isSideways) width else height, MeasureSpec.EXACTLY)
        children.forEach { it.measure(childWidthSpec, childHeightSpec) }
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        children.forEach { child ->
            val childLeft = (right - left - child.measuredWidth) / 2
            val childTop = (bottom - top - child.measuredHeight) / 2
            child.layout(childLeft, childTop, childLeft + child.measuredWidth, childTop + child.measuredHeight)
            child.pivotX = child.measuredWidth / 2f
            child.pivotY = child.measuredHeight / 2f
            child.rotation = contentRotation.toFloat()
        }
    }
}
