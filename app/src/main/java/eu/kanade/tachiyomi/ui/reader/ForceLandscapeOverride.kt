package eu.kanade.tachiyomi.ui.reader

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.shizuku.IShellInterface
import mihon.app.shizuku.ShellInterface
import rikka.shizuku.Shizuku
import tachiyomi.core.common.util.system.logcat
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

    // One at a time, so leaving and coming back to the reader apply in order.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private val shell = MutableStateFlow<IShellInterface?>(null)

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
            val shell = connectedShell() ?: return@launch
            runCatching {
                val current = shell.getSystemSetting(SETTING)
                // Kept in preferences rather than memory, so it's still put back after the reader is killed.
                if (preferences.savedForceLandscape.get().isEmpty()) {
                    preferences.savedForceLandscape.set(current)
                }
                if (current != OFF && current != UNSET) shell.putSystemSetting(SETTING, OFF)
            }
                .onFailure { logcat(LogPriority.ERROR, it) { "Couldn't turn forced landscape off" } }
        }
    }

    /**
     * Puts forced landscape back as it was before [start].
     */
    fun stop(context: Context, preferences: ReaderPreferences) {
        // A start still waiting on Shizuku saves its value later, and runs before this.
        if (!preferences.overrideForceLandscape.get() && preferences.savedForceLandscape.get().isEmpty()) return
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return
        bind(context)
        scope.launch {
            val saved = preferences.savedForceLandscape.get()
            if (saved.isEmpty()) return@launch
            val shell = connectedShell() ?: return@launch
            runCatching {
                if (saved != UNSET) shell.putSystemSetting(SETTING, saved)
                preferences.savedForceLandscape.set("")
            }
                .onFailure { logcat(LogPriority.ERROR, it) { "Couldn't put forced landscape back" } }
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
            .version(3)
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

    // What the settings command prints for a setting that was never set.
    private const val UNSET = "null"
}
