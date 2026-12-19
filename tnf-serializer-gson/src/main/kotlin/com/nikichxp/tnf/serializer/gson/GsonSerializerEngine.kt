package com.nikichxp.tnf.serializer.gson

import com.google.gson.Gson
import com.nikichxp.tnf.SerializerEngine
import java.lang.reflect.Type

class GsonSerializerEngine(private val gson: Gson = Gson()) : SerializerEngine {
    override val contentType = "application/json"

    override fun serialize(value: Any, type: Type): ByteArray = gson.toJson(value, type).encodeToByteArray()

    override fun deserialize(bytes: ByteArray, type: Type): Any? = gson.fromJson(bytes.decodeToString(), type)
}
