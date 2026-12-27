package org.dr460nf1r3.dragoneye.testing.fakes

class FakeProfileStoreTest : ProfileStoreContract() {
    override val store = FakeProfileStore()
}
