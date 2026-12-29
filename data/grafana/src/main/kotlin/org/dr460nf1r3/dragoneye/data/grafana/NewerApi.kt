package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.pathSegment

/** The paths of the newer API for one organization. */
internal class NewerApi(
    private val namespace: String,
) {
    fun dashboard(
        version: String,
        uid: String,
    ): ApiRequest = ApiRequest(Method.GET, "${folder(version)}/dashboards/${pathSegment(uid)}")

    fun variables(query: List<Pair<String, String>>): ApiRequest =
        ApiRequest(Method.GET, "${folder("v2beta1")}/variables", query)

    private fun folder(version: String) = "/apis/dashboard.grafana.app/$version/namespaces/${pathSegment(namespace)}"
}
