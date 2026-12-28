package org.dr460nf1r3.dragoneye.core.alerts.kept

import kotlinx.serialization.builtins.ListSerializer
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Profile

/** All alerts of an Alertmanager. The ID is the UID of its data source. */
public val KEPT_ALERTS: KeptKind<List<Alert>> =
    KeptKind(name = "alerts", version = 1, serializer = ListSerializer(Alert.serializer()))

/** All silences of an Alertmanager. The ID is the UID of its data source. */
public val KEPT_SILENCES: KeptKind<List<Silence>> =
    KeptKind(name = "silences", version = 1, serializer = ListSerializer(Silence.serializer()))

public suspend fun KeptStore.alerts(profile: Profile): Dated<List<Alert>>? = last(profile, KEPT_ALERTS)

public suspend fun KeptStore.silences(profile: Profile): Dated<List<Silence>>? = last(profile, KEPT_SILENCES)

private suspend fun <T> KeptStore.last(
    profile: Profile,
    kind: KeptKind<T>,
): Dated<T>? = profile.alertmanagerUid?.let { read(profile, kind, it) }
