package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.contract.DeviceRegistryContract
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.dr460nf1r3.dragoneye.testing.stack.stackAuthentication
import org.junit.Before

class RelayDeviceRegistryStackTest : DeviceRegistryContract() {
    private val app = stackAuthentication()
    override val registry = RelayDeviceRegistry(app.relayHttp)
    override val profile = TestStack.profile

    @Before
    fun saveToken() {
        runTest { app.relayTokens.save(profile, TestStack.relayToken).expectSuccess() }
    }
}
