package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import kotlin.io.path.deleteIfExists
import kotlin.io.path.writeText

/**
 * What the operator does with the users, while the relay runs or not. An error has a message for the operator, and the
 * database is then as before. Only [write] sees a token or a name. It gets a token after the end of the change, so the
 * token is always valid. A token file exists before the end, so a full disk leaves no user whose token nobody knows.
 */
internal class UserCommand(
    private val users: UserStore,
    private val scopes: UserScopes,
    private val devices: DeviceLimits,
    private val clock: Clock,
    private val write: (String) -> Unit,
) {
    suspend fun run(arguments: List<String>) {
        val command = arguments.firstOrNull()
        if (command == "list") {
            require(arguments.size == 1) { USAGE }
            write(users.all().toTable(devices))
        } else {
            val name = requireNotNull(arguments.getOrNull(1)) { USAGE }
            change(command = command, name = name, arguments = arguments.drop(2))
        }
    }

    private suspend fun change(
        command: String?,
        name: String,
        arguments: List<String>,
    ) {
        when (command) {
            "add" -> {
                add(name, UserOptions.parse(arguments, permitted = UserOptions.LIMITS + UserOptions.TOKEN))
            }

            "limit" -> {
                limit(name, UserOptions.parse(arguments, permitted = UserOptions.LIMITS))
            }

            "token" -> {
                val options = UserOptions.parse(arguments, permitted = UserOptions.TOKEN)
                publish(options.tokenFile) { users.renewToken(name, it) }
            }

            "remove" -> {
                UserOptions.parse(arguments, permitted = emptySet())
                users.remove(name)
            }

            else -> {
                throw IllegalArgumentException(USAGE)
            }
        }
    }

    private suspend fun add(
        name: String,
        options: UserOptions,
    ) {
        require(NAME.matches(name)) {
            "A name has 1 to 64 letters, digits or . _ @ - and starts with a letter or a digit"
        }
        require(name != SHARED_NAME) { "The name $SHARED_NAME belongs to the user of the access token file" }
        requireGroups(options)
        publish(options.tokenFile) { token ->
            users.add(name = name, limits = options.applyTo(UserLimits()), now = clock.instant(), publish = token)
        }
    }

    private suspend fun limit(
        name: String,
        options: UserOptions,
    ) {
        require(options.hasLimits) { "Name one limit or more\n$USAGE" }
        requireGroups(options)
        users.changeLimits(name, options::applyTo)
    }

    private fun requireGroups(options: UserOptions) {
        val unknown = options.groups.orEmpty().filterNot { scopes.hasAll(listOf(it)) }
        require(unknown.isEmpty()) { "DRAGONEYE_RELAY_GROUPS_FILE does not have the group ${unknown.first()}" }
    }

    private suspend fun publish(
        file: Path?,
        change: suspend ((RelayToken) -> Unit) -> Unit,
    ) {
        if (file == null) {
            var token: RelayToken? = null
            change { token = it }
            token?.let { write(it.value) }
        } else {
            var isUnused = false
            try {
                change { token ->
                    require(!Files.exists(file)) { "The file $file exists already" }
                    Files.createFile(file, OWNER_ONLY)
                    isUnused = true
                    file.writeText("${token.value}\n")
                }
                isUnused = false
            } finally {
                if (isUnused) file.deleteIfExists()
            }
        }
    }

    companion object {
        private val NAME = Regex("[A-Za-z0-9][A-Za-z0-9._@-]{0,63}")

        const val USAGE: String =
            """Usage:
  dragoneye-relay user add <name> [--token-file <path>] [<limits>]
  dragoneye-relay user limit <name> <limits>
  dragoneye-relay user token <name> [--token-file <path>]
  dragoneye-relay user list
  dragoneye-relay user remove <name>

Limits:
  --group <group>      a group of the groups file, more than one is possible
  --no-groups
  --matcher <matcher>  for example 'team="db"', more than one is possible
  --no-matchers
  --max-devices <n>    a number from 1 to 1000, or default"""
    }
}
