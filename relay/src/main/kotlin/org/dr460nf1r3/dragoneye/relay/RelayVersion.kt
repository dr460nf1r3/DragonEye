package org.dr460nf1r3.dragoneye.relay

import java.util.Properties

private const val FILE = "/relay.properties"

/** The version that the build wrote into the resources. */
internal fun relayVersion(): String {
    val properties = Properties()
    checkNotNull(RelayServer::class.java.getResourceAsStream(FILE)) { "The build has no $FILE" }.use(properties::load)
    return checkNotNull(properties.getProperty("version")) { "$FILE has no version" }
}
