package io.github.chayanforyou.quickball.shizuku

import kotlin.system.exitProcess

class ShellService : IShellService.Stub() {

    override fun run(command: String): String? {
        val process = ProcessBuilder("sh", "-c", command).redirectErrorStream(true).start()
        // Read all output, or the command waits when the buffer is full
        val output = process.inputStream.bufferedReader().use { it.readText() }
        return output.takeIf { process.waitFor() == 0 }
    }

    override fun destroy() {
        exitProcess(0)
    }
}
