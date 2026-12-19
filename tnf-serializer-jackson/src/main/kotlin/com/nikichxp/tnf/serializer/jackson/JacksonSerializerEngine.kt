package com.nikichxp.tnf.serializer.jackson

import com.nikichxp.tnf.SerializerEngine
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.json.JsonMapper
import java.lang.reflect.Type

class JacksonSerializerEngine(private val mapper: ObjectMapper = defaultMapper()) : SerializerEngine {
    override val contentType = "application/json"

    override fun serialize(value: Any, type: Type): ByteArray = mapper.writerFor(mapper.constructType(type)).writeValueAsBytes(value)

    override fun deserialize(bytes: ByteArray, type: Type): Any? = mapper.readValue(bytes, mapper.constructType(type))

    companion object {
        fun defaultMapper(): JsonMapper = JsonMapper.builder().findAndAddModules().build()
    }
}
