package org.dr460nf1r3.dragoneye.link

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager.GET_META_DATA
import android.content.res.XmlResourceParser
import org.xmlpull.v1.XmlPullParser

private const val ANDROID = "http://schemas.android.com/apk/res/android"

/** The intents of the shortcuts in the manifest. Android reads them without the strings of the app, as this does. */
internal fun Activity.staticShortcuts(): List<Intent> {
    val info = packageManager.getActivityInfo(componentName, GET_META_DATA)
    val xml = checkNotNull(info.loadXmlMetaData(packageManager, "android.app.shortcuts"))
    return generateSequence { xml.next() }
        .takeWhile { it != XmlPullParser.END_DOCUMENT }
        .filter { it == XmlPullParser.START_TAG && xml.name == "intent" }
        .map { xml.intent() }
        .toList()
}

private fun XmlResourceParser.intent() =
    Intent(getAttributeValue(ANDROID, "action")).setClassName(
        getAttributeValue(ANDROID, "targetPackage"),
        getAttributeValue(ANDROID, "targetClass"),
    )
