package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** Why an alert has no verdict. The words for it have no text of a server. */
@Serializable
public enum class InvestigationProblem {
    /** The model server does not answer, or the connection broke. */
    UNREACHABLE,
    KEY_REFUSED,

    /** The limit of the account at the provider. */
    LIMIT_REACHED,

    /** The model or its provider does not answer this question. */
    REFUSED,
    TOOK_TOO_LONG,

    /** The assistant was turned off, or its model changed during the work. */
    TURNED_OFF,

    /** Each other error of the model server. */
    SERVER_FAILED,
}
