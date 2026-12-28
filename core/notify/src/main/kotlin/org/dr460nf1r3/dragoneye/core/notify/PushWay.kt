package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.serialization.Serializable

/** The push service between the relay and the app. */
@Serializable
public enum class PushWay { FCM, UNIFIED_PUSH }
