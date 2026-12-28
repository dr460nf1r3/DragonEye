package org.dr460nf1r3.dragoneye.relay

import java.sql.Connection

/** Gives the only key of the database, and makes it the first time. */
internal fun Connection.signingKey(): SigningKey {
    val (public, private) = SigningKey.generate().toTexts()
    prepareStatement("INSERT OR IGNORE INTO signing_key VALUES (1, ?, ?)").use { statement ->
        statement.setAll(public, private)
        statement.executeUpdate()
    }
    return createStatement().use { statement ->
        statement.executeQuery("SELECT public_key, private_key FROM signing_key").use { row ->
            SigningKey.parse(public = row.getString("public_key"), private = row.getString("private_key"))
        }
    }
}
