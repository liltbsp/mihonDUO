package eu.kanade.tachiyomi.ui.reader

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.shizuku.IShellInterface
import mihon.app.shizuku.ShellInterface
import rikka.shizuku.Shizuku
import tachiyomi.core.common.util.system.logcat
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Turns the AYN Thor's forced landscape off while the reader is shown, so the reader's own rotation applies, and puts
 * it back afterwards. Forced landscape is the system setting [SETTING], which holds a window above every app that
 * asks for landscape, and the Thor ignores the rotation lock. Apps can't change the system's private settings, so this
 * goes through Shizuku.
 */
object ForceLandscapeOverride {

    private const val SETTING = "force_landscape"
    private const val SHIZUKU_PERMISSION_REQUEST_CODE = 14046
    private val CONNECT_TIMEOUT = 5.seconds
    private val BINDER_TIMEOUT = 3.seconds

    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    // One change at a time, even across waiting for the shell, so leaving and coming back to the reader apply in
    // order. Fair, so in the order they were asked for.
    private val changes = Mutex()

    private val shell = MutableStateFlow<IShellInterface?>(null)

    // Lets the shell know when this process dies, so it puts forced landscape back itself.
    private val client = Binder()

    private var isBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shell.value = IShellInterface.Stub.asInterface(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shell.value = null
            isBound = false
        }
    }

    private var onPermissionGranted: (() -> Unit)? = null

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE && grantResult == PackageManager.PERMISSION_GRANTED) {
            onPermissionGranted?.invoke()
        }
        onPermissionGranted = null
    }

    init {
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderDeadListener {
            shell.value = null
            isBound = false
        }
    }

    /**
     * Turns forced landscape off if the reader's [preferences] say to, asking for Shizuku's permission first if
     * needed, or calls [onShizukuUnavailable] when Shizuku isn't running.
     */
    fun start(context: Context, preferences: ReaderPreferences, onShizukuUnavailable: () -> Unit) {
        if (!preferences.overrideForceLandscape.get()) return
        if (!Shizuku.pingBinder()) {
            onShizukuUnavailable()
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            onPermissionGranted = { start(context, preferences, onShizukuUnavailable) }
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            return
        }
        bind(context)
        scope.launch {
            changes.withLock { turnOff(preferences) }
        }
    }

    private suspend fun turnOff(preferences: ReaderPreferences) {
        val shell = connectedShell() ?: return
        runCatching {
            // Empty when it was already off, so there's nothing to put back.
            val previous = shell.overrideSystemSetting(SETTING, OFF, client)
            // Kept in preferences too, so it's put back even if both this process and the shell's were killed.
            if (previous.isNotEmpty()) preferences.savedForceLandscape.set(previous)
        }
            .onFailure { logcat(LogPriority.ERROR, it) { "Couldn't turn forced landscape off" } }
    }

    /**
     * Puts forced landscape back as it was before [start], or calls [onShizukuUnavailable] when it's still off and
     * Shizuku isn't running to turn it back on.
     */
    fun stop(context: Context, preferences: ReaderPreferences, onShizukuUnavailable: () -> Unit) {
        // A start still waiting on Shizuku saves its value later, and runs before this.
        if (!preferences.overrideForceLandscape.get() && preferences.savedForceLandscape.get().isEmpty()) return
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            if (preferences.savedForceLandscape.get().isNotEmpty()) onShizukuUnavailable()
            return
        }
        bind(context)
        scope.launch {
            changes.withLock { putBack(preferences) }
        }
    }

    private suspend fun putBack(preferences: ReaderPreferences) {
        val saved = preferences.savedForceLandscape.get()
        if (saved.isEmpty()) return
        val shell = connectedShell() ?: return
        runCatching {
            shell.restoreSystemSetting(SETTING, saved)
            preferences.savedForceLandscape.set("")
        }
            .onFailure { logcat(LogPriority.ERROR, it) { "Couldn't put forced landscape back" } }
    }

    /**
     * Puts forced landscape back if the reader left it off, like when it was killed while open. For screens other
     * than the reader.
     */
    fun restoreLeftOver(context: Context, preferences: ReaderPreferences, onShizukuUnavailable: () -> Unit) {
        if (preferences.savedForceLandscape.get().isEmpty()) return
        val appContext = context.applicationContext
        scope.launch {
            // Shizuku's binder arrives a moment after the app starts.
            withTimeoutOrNull(BINDER_TIMEOUT) {
                while (!Shizuku.pingBinder()) delay(100.milliseconds)
            }
            withContext(Dispatchers.Main) { stop(appContext, preferences, onShizukuUnavailable) }
        }
    }

    private fun bind(context: Context) {
        if (isBound) return
        isBound = true
        val args = Shizuku.UserServiceArgs(ComponentName(context.applicationContext, ShellInterface::class.java))
            .tag("reader_shell")
            .processNameSuffix("reader_shell")
            .debuggable(BuildConfig.DEBUG)
            .daemon(false)
            .version(4)
        Shizuku.bindUserService(args, connection)
    }

    private suspend fun connectedShell(): IShellInterface? {
        return withTimeoutOrNull(CONNECT_TIMEOUT) { shell.filterNotNull().first() }
            ?: run {
                logcat(LogPriority.ERROR) { "Shizuku shell didn't connect" }
                null
            }
    }

    private const val OFF = "0"
}
