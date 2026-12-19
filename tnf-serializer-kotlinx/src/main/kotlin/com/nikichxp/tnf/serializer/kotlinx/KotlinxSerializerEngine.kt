package com.nikichxp.tnf.serializer.kotlinx

import com.nikichxp.tnf.SerializerEngine
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import java.lang.reflect.Type

class KotlinxSerializerEngine(private val json: Json = defaultJson) : SerializerEngine {
    override val contentType = "application/json"

    override fun serialize(value: Any, type: Type): ByteArray =
        json.encodeToString(json.serializersModule.serializer(type), value).encodeToByteArray()

    override fun deserialize(bytes: ByteArray, type: Type): Any? =
        json.decodeFromString(json.serializersModule.serializer(type), bytes.decodeToString())

    companion object {
        val defaultJson = Json { ignoreUnknownKeys = true }
    }
}
