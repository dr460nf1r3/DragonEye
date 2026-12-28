package org.dr460nf1r3.dragoneye.feature.settings

/**
 * The elements that `scripts/e2e.sh` and the recording of the baseline profile use, from the welcome page to the login.
 * Android shows a tag as a resource ID, which is the same in each language.
 */
internal object SetupTags {
    const val WELCOME_START = "welcome_start"
    const val UPDATES_DECLINE = "updates_decline"
    const val PROFILE_NAME = "profile_name"
    const val PROFILE_PASSWORD_LOGIN = "profile_password_login"
    const val PROFILE_GRAFANA_URL = "profile_grafana_url"
    const val PROFILE_USER_CERTIFICATES = "profile_user_certificates"
    const val PROFILE_SAVE = "profile_save"
    const val LOGIN_USER_NAME = "login_user_name"
    const val LOGIN_PASSWORD = "login_password"
    const val LOGIN_SUBMIT = "login_submit"
}
