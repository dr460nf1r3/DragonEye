package org.dr460nf1r3.dragoneye.core.dashboard.model

/** A part of the dashboard that the app does not show. The rest of the dashboard works. */
public enum class DashboardNotice {
    /** The server only gave the classic form, which has neither tabs nor the variables of a section. */
    SIMPLIFIED_SECTIONS,

    /** The variables that the dashboard takes from its folder or from the organization are missing. */
    MISSING_SHARED_VARIABLES,

    /** The dashboard has more panels and rows than the app reads. */
    TOO_MANY_PANELS,

    /** A repeat has more values than the app makes copies. */
    TOO_MANY_COPIES,
}
