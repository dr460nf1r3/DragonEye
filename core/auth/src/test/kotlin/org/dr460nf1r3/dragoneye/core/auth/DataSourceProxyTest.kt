package org.dr460nf1r3.dragoneye.core.auth

import org.junit.Assert.assertEquals
import org.junit.Test

class DataSourceProxyTest {
    @Test
    fun `a UID and a name cannot leave their place in the path`() {
        assertEquals("/api/datasources/proxy/uid/a%2Fb%20c%3F/api/v1/labels", proxyPath("a/b c?", "api/v1/labels"))
        assertEquals("label/a%2F..%2Fb%2B%23/values", "label/${pathSegment("a/../b+#")}/values")
    }
}
