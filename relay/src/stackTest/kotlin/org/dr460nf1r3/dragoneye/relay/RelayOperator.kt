package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import java.io.File

/** Runs `dragoneye-relay user` with the [arguments] as a second process, next to the relay of the stack. */
internal fun relayUser(arguments: List<String>): String {
    val java = File(System.getProperty("java.home"), "bin/java").path
    val command = listOf(java, "-cp", System.getProperty("java.class.path"), "org.dr460nf1r3.dragoneye.relay.MainKt")
    val builder = ProcessBuilder(command + "user" + arguments).redirectError(ProcessBuilder.Redirect.INHERIT)
    builder.environment()["DRAGONEYE_RELAY_DATABASE"] = File(TestStack.state, "relay/history.db").path
    builder.environment()["DRAGONEYE_RELAY_GROUPS_FILE"] = File(TestStack.state, "relay/groups.json").path
    val process = builder.start()
    val output = process.inputReader().use { it.readText() }
    check(process.waitFor() == 0) { "The command $arguments failed" }
    return output.trim()
}
