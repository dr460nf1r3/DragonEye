package org.dr460nf1r3.dragoneye.buildlogic

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private const val ANDROID = "http://schemas.android.com/apk/res/android"
private const val INSTALLER = "android.permission.REQUEST_INSTALL_PACKAGES"

internal class MergedManifest(
    file: File,
) {
    private val root =
        DocumentBuilderFactory
            .newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)
            .documentElement

    val applicationId: String = root.getAttribute("package")
    val versionCode: String = root.getAttributeNS(ANDROID, "versionCode")
    val versionName: String = root.getAttributeNS(ANDROID, "versionName")
    val isInstaller = root.elements("uses-permission").any { it.getAttributeNS(ANDROID, "name") == INSTALLER }

    /** What belongs to the whole phone. Android 16 keeps the process and the task of each application apart. */
    val names: Set<String> =
        root.names("provider", "authorities") + root.names("permission", "name") + root.names("data", "scheme")
}

private fun Element.names(
    element: String,
    attribute: String,
) = elements(element)
    .flatMap { it.getAttributeNS(ANDROID, attribute).split(";") }
    .filter { it.isNotEmpty() }
    .mapTo(mutableSetOf()) { "$element $it" }

private fun Element.elements(name: String): List<Element> {
    val nodes = getElementsByTagName(name)
    return (0 until nodes.length).map { nodes.item(it) as Element }
}
