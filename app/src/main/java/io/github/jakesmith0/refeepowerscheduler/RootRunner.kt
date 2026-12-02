package io.github.jakesmith0.refeepowerscheduler

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class CommandResult(
    val ok: Boolean,
    val exitCode: Int,
    val output: String
)

object RootRunner {
    fun run(command: String, timeoutSeconds: Long = 5): CommandResult {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                CommandResult(false, -1, "timeout")
            } else {
                val output = BufferedReader(InputStreamReader(process.inputStream)).readText().trim()
                CommandResult(process.exitValue() == 0, process.exitValue(), output)
            }
        } catch (t: Throwable) {
            CommandResult(false, -1, t.javaClass.simpleName + ": " + (t.message ?: ""))
        }
    }
}
