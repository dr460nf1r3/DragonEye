package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.testing.fakes.contract.DeviceRegistryContract

class FakeDeviceRegistryTest : DeviceRegistryContract() {
    override val registry = FakeDeviceRegistry()
    override val profile = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
}
