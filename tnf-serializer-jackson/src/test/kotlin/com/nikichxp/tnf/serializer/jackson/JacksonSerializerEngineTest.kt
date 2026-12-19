package com.nikichxp.tnf.serializer.jackson

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.reflect.javaType
import kotlin.reflect.typeOf

data class Item(val name: String, val count: Int)

class JacksonSerializerEngineTest {
    @OptIn(ExperimentalStdlibApi::class)
    @Test
    fun `round-trips generic types`() {
        val engine = JacksonSerializerEngine()
        val type = typeOf<List<Item>>().javaType
        val items = listOf(Item("a", 1), Item("b", 2))
        assertEquals(items, engine.deserialize(engine.serialize(items, type), type))
    }
}
