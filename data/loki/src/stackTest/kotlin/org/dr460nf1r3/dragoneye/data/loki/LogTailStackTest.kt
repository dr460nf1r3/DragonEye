package org.dr460nf1r3.dragoneye.data.loki

import org.dr460nf1r3.dragoneye.testing.fakes.contract.LogTailContract

/** Loki answers through Caddy and the data source proxy of Grafana, so both must forward the WebSocket. */
class LogTailStackTest : LogTailContract() {
    override val server = LokiServer
}
