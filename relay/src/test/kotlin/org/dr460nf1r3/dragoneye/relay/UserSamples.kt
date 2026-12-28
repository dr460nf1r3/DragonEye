package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import java.nio.file.Path
import java.time.Instant

/** The user that each new database has. */
internal val SHARED = RelayUser(id = 1, name = "shared", login = RelayUser.Login.SHARED)
internal val EACH_LOGIN = RelayUser.Login.entries.toSet()
internal val ONLY_DB = listOf(LabelMatcher(name = "team", value = "db"))
internal val GROUPS = UserScopes(mapOf("db" to ONLY_DB, "web" to listOf(LabelMatcher(name = "team", value = "web"))))

internal suspend fun UserStore.newUser(
    name: String,
    limits: UserLimits = UserLimits(),
): RelayToken {
    var token: RelayToken? = null
    add(name = name, limits = limits, now = NOW) { token = it }
    return checkNotNull(token)
}

internal suspend fun UserStore.named(name: String): RelayUser = all().map(UserSummary::user).single { it.name == name }

/**
 * Opens the file a second time, as a command of the operator does while the relay runs. A test with virtual time needs
 * its own [dispatcher], because the time runs on while it waits for a real thread.
 */
internal suspend fun <T> asOperator(
    folder: Path,
    dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1),
    work: suspend UserStore.() -> T,
): T = UserStore(folder.resolve("relay.db"), dispatcher).use { it.work() }

internal suspend fun DeviceStore.save(
    id: DeviceId,
    endpoint: PushEndpoint,
    now: Instant,
): SaveResult = save(user = SHARED, id = id, registration = DeviceRegistration(endpoint), now = now)

internal suspend fun DeviceStore.save(
    user: RelayUser,
    id: DeviceId,
    registration: DeviceRegistration = DeviceRegistration(SUBSCRIPTION),
): SaveResult = save(user = user, id = id, registration = registration, now = NOW)

internal suspend fun DeviceStore.all(): List<Device> = receivers(EACH_LOGIN).map(Receiver::device)

internal suspend operator fun DeviceStore.contains(device: Device): Boolean = receiver(device) != null

internal suspend fun DeviceStore.remove(id: DeviceId) {
    remove(SHARED, id)
}

internal fun loginOf(
    users: UserStore,
    shared: String?,
    logger: FakeLogger = FakeLogger(),
    clock: SettableClock = SettableClock(),
) = UserLogin(users = users, shared = shared?.let(::SharedSecret), clock = clock, logger = logger)
