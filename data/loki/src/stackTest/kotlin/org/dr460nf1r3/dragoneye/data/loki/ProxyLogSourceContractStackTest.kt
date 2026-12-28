package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogSourceContract

class ProxyLogSourceContractStackTest : LogSourceContract() {
    override val server = LokiServer
}
