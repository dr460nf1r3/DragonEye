package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Ported from packages/grafana-flamegraph/src/FlameGraph/colors.test.ts of Grafana 13.4.0 (Apache-2.0). */
class PackageNameTest {
    @Test
    fun `functions of one package have one colour`() {
        val color = packageColorOf("net/http.HandlerFunc.ServeHTTP")

        assertEquals(5, color)
        assertEquals(color, packageColorOf("net/http.(*conn).serve"))
        assertEquals(8, packageColorOf("github.com/grafana/phlare/pkg/util.Log.Wrap.func1"))
    }

    @Test
    fun `finds the package in the names of several languages`() {
        val names =
            mapOf(
                "lib/app/main.py:12 run" to "lib/app/",
                "vendor/gems/rack.rb:3 call" to "vendor/gems/",
                "./node_modules/express/lib/router.js:handle:12" to "express",
                "runtime.mallocgc" to "runtime.",
                "java/lang/Thread.run" to "java/lang/Thread.",
                "alloc" to "alloc",
            )

        assertEquals(names, names.keys.associateWith(::packageOf))
    }

    @Test
    fun `a bar has the name without the path of its import`() {
        val names =
            mapOf(
                "github.com/grafana/mimir/pkg/storegateway.(*BucketStore).Series" to
                    "storegateway.(*BucketStore).Series",
                "encoding/json.(*structEncoder).(encoding/json.encode)-fm" to
                    "json.(*structEncoder).(encoding/json.encode)-fm",
                "github.com/foo/bar.Map[k8s.io/api.Pod].Get" to "bar.Map[k8s.io/api.Pod].Get",
                "(*conn).serve" to "(*conn).serve",
            )

        assertEquals(names, names.keys.associateWith(::shortNameOf))
        assertNotEquals("", shortNameOf("lib/"))
    }
}
