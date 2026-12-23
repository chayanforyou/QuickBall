package io.github.chayanforyou.quickball.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import io.github.chayanforyou.quickball.BuildConfig
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

object ShizukuShell {

    enum class State { NOT_RUNNING, NO_PERMISSION, READY }

    const val DOWNLOAD_URL = "https://github.com/thedjchi/Shizuku/releases/latest"

    private const val TAG = "ShizukuShell"
    private const val PACKAGE_NAME = "moe.shizuku.privileged.api"
    private const val CONNECT_TIMEOUT_SECONDS = 5L

    // Older versions let the app switch Wi-Fi and Bluetooth by itself
    val isSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    val state: State
        get() = runCatching {
            when {
                !isSupported || !Shizuku.pingBinder() || Shizuku.isPreV11() -> State.NOT_RUNNING
                Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> State.NO_PERMISSION
                else -> State.READY
            }
        }.getOrDefault(State.NOT_RUNNING)

    fun isInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(PACKAGE_NAME, 0)
    }.isSuccess

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var service: IShellService? = null

    @Volatile
    private var connected = CountDownLatch(1)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            service = IShellService.Stub.asInterface(binder)
            connected.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName) {
            service = null
        }
    }

    // Calls onResult on the main thread with the output, or null if the command failed
    fun run(command: String, onResult: (String?) -> Unit) {
        executor.execute {
            val output = try {
                (service ?: connect())?.run(command)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to run: $command", e)
                null
            }
            mainHandler.post { onResult(output) }
        }
    }

    private fun connect(): IShellService? {
        val component = ComponentName(BuildConfig.APPLICATION_ID, ShellService::class.java.name)
        val args = Shizuku.UserServiceArgs(component)
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)

        connected = CountDownLatch(1)
        Shizuku.bindUserService(args, connection)
        connected.await(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        return service
    }
}
