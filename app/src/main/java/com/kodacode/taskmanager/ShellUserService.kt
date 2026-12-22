package com.kodacode.taskmanager

import java.util.concurrent.TimeUnit

class ShellUserService : IPrivilegedShell.Stub() {
    override fun execute(command: String): String {
        if (!SafeCommands.allows(command)) return "ERROR: unsafe or unsupported command"
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            val finished = process.waitFor(10, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "ERROR: command timed out"
            }
            val output = process.inputStream.bufferedReader().readText().trim()
            val error = process.errorStream.bufferedReader().readText().trim()
            if (process.exitValue() == 0) output.ifBlank { "OK" }
            else "ERROR: " + error.ifBlank { output.ifBlank { "command failed" } }
        } catch (error: Throwable) {
            "ERROR: " + (error.message ?: "shell command failed")
        }
    }
}
