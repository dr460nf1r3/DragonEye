package org.dr460nf1r3.dragoneye.core.assistant.tool

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

private const val TYPE = "type"
private const val OBJECT = "object"

/**
 * The JSON schema of a typed input. It comes from the same class that reads the input, so the two are never
 * different. A field with a default value is optional.
 */
@OptIn(ExperimentalSerializationApi::class)
internal fun schemaOf(input: SerialDescriptor): JsonObject =
    buildJsonObject {
        put(key = TYPE, value = OBJECT)
        put("properties", JsonObject(input.fields().associate { input.getElementName(it) to input.fieldSchema(it) }))
        putJsonArray("required") {
            input.fields().filterNot(input::isElementOptional).forEach { add(JsonPrimitive(input.getElementName(it))) }
        }
        put("additionalProperties", false)
    }

@OptIn(ExperimentalSerializationApi::class)
private fun SerialDescriptor.fields() = 0..<elementsCount

@OptIn(ExperimentalSerializationApi::class)
private fun SerialDescriptor.fieldSchema(index: Int): JsonElement {
    val meaning = getElementAnnotations(index).filterIsInstance<Meaning>().singleOrNull()
    val description = meaning?.let { mapOf("description" to JsonPrimitive(it.text)) }.orEmpty()
    return JsonObject(typeSchema(getElementDescriptor(index)) + description)
}

@OptIn(ExperimentalSerializationApi::class)
private fun typeSchema(value: SerialDescriptor): JsonObject =
    when (value.kind) {
        SerialKind.ENUM -> {
            buildJsonObject {
                put(key = TYPE, value = "string")
                putJsonArray("enum") { value.fields().forEach { add(JsonPrimitive(value.getElementName(it))) } }
            }
        }

        StructureKind.LIST -> {
            buildJsonObject {
                put(key = TYPE, value = "array")
                put("items", typeSchema(value.getElementDescriptor(0)))
            }
        }

        StructureKind.MAP -> {
            val element = value.getElementDescriptor(1)
            if (element.kind is PolymorphicKind) named(OBJECT) else mapSchema(element)
        }

        StructureKind.CLASS, StructureKind.OBJECT -> {
            schemaOf(value)
        }

        PrimitiveKind.BOOLEAN -> {
            named("boolean")
        }

        PrimitiveKind.INT, PrimitiveKind.LONG, PrimitiveKind.SHORT, PrimitiveKind.BYTE -> {
            named("integer")
        }

        PrimitiveKind.DOUBLE, PrimitiveKind.FLOAT -> {
            named("number")
        }

        PrimitiveKind.STRING, PrimitiveKind.CHAR -> {
            named("string")
        }

        is PolymorphicKind, SerialKind.CONTEXTUAL -> {
            error("A tool has no field of the kind ${value.kind}")
        }
    }

@OptIn(ExperimentalSerializationApi::class)
private fun mapSchema(element: SerialDescriptor) =
    buildJsonObject {
        put(key = TYPE, value = OBJECT)
        put("additionalProperties", typeSchema(element))
    }

private fun named(type: String) = JsonObject(mapOf(TYPE to JsonPrimitive(type)))
