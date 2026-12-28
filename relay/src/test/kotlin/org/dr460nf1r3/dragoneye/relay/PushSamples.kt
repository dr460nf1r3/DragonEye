package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import java.nio.file.Path

internal val PHONE = DeviceId("8d8ac610-566d-4ef0-9c22-186b2a5ed793")
internal val TABLET = DeviceId("0c1cbb3f-6a27-4c8e-8f0f-4f1f9a6b2d11")

/** The keys of the example in section 5 of RFC 8291. */
internal val SUBSCRIPTION =
    PushEndpoint.UnifiedPush(
        url = "https://push.example.org/up1",
        publicKey = "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4",
        auth = "BTBZMqHH6r4Tts7J_aSIgg",
    )

/** Records the messages and gives the [answers] in their order. The last one repeats. */
internal class FakePushSender(
    vararg answers: PushResult = arrayOf(PushResult.Delivered),
    override val way: PushWay = PushWay.UNIFIED_PUSH,
) : PushSender {
    private val answers = answers.toMutableList()
    val sent = mutableListOf<Pair<PushEndpoint, PushMessage>>()

    override suspend fun send(
        endpoint: PushEndpoint,
        message: PushMessage,
    ): PushResult {
        sent += endpoint to message
        return if (answers.size > 1) answers.removeFirst() else answers.single()
    }
}

internal fun devices(
    folder: Path,
    limits: DeviceLimits = DeviceLimits(),
    test: suspend (DeviceStore) -> Unit,
) = runTest { DeviceStore(folder.resolve("relay.db"), limits = limits).use { test(it) } }
