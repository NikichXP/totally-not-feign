package com.nikichxp.tnf

import java.lang.reflect.Type

interface SerializerEngine {
    val contentType: String

    fun serialize(value: Any, type: Type): ByteArray

    fun deserialize(bytes: ByteArray, type: Type): Any?
}
