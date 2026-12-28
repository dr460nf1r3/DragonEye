package org.dr460nf1r3.dragoneye.relay

import java.nio.file.Path

/** The environment variables that the service and the commands of the operator both read. */
data class UserSettings(
    val database: Path,
    /** Null if there are no groups. */
    val groupsFile: Path?,
    val devices: DeviceLimits,
) {
    companion object {
        /** Fails with a message for the operator if a value is missing or wrong. */
        fun parse(environment: Map<String, String>): UserSettings {
            val values = EnvironmentValues(environment)
            return UserSettings(
                database = values.requiredPath("DATABASE"),
                groupsFile = values.path("GROUPS_FILE"),
                devices =
                    DeviceLimits(
                        relay = values.limit("MAX_DEVICES", default = DeviceLimits.DEFAULT_OF_RELAY),
                        user = values.limit("MAX_DEVICES_PER_USER", default = DeviceLimits.DEFAULT_OF_USER),
                    ),
            )
        }

        private fun EnvironmentValues.limit(
            name: String,
            default: Int,
        ) = number(name = name, default = default, limit = DeviceLimits.MOST)
    }
}
