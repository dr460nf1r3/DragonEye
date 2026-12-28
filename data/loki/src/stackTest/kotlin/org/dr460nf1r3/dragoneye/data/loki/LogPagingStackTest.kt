package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogPagingContract

class LogPagingStackTest : LogPagingContract() {
    override val server = LokiServer
}
