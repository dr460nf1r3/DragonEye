package org.dr460nf1r3.dragoneye.relay

import java.time.Clock
import kotlin.io.path.exists
import kotlin.system.exitProcess

/** Without [arguments] it is the service, and with arguments it is a command of the operator. */
suspend fun main(arguments: Array<String>) {
    if (arguments.isEmpty()) {
        RelayService(RelaySettings.parse(System.getenv())).run()
    } else {
        isolated { runCommand(arguments.toList()) }.onFailure { failure ->
            writeError(failure.message ?: failure.name)
            exitProcess(1)
        }
    }
}

private suspend fun runCommand(arguments: List<String>) {
    require(arguments.first() == "user") { UserCommand.USAGE }
    val settings = UserSettings.parse(System.getenv())
    require(settings.database.exists()) { "There is no database ${settings.database}. Start the relay first." }
    UserStore(settings.database).use { users ->
        UserCommand(
            users = users,
            scopes = UserScopes.read(settings.groupsFile),
            devices = settings.devices,
            clock = Clock.systemUTC(),
            write = ::writeOutput,
        ).run(arguments.drop(1))
    }
}
