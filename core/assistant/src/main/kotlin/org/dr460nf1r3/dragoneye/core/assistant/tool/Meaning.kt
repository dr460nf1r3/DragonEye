package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialInfo

/** The description of a field in the schema of a tool. */
@OptIn(ExperimentalSerializationApi::class)
@SerialInfo
@Target(AnnotationTarget.PROPERTY)
internal annotation class Meaning(
    val text: String,
)
