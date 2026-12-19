package com.nikichxp.tnf.serializer.kotlinx

import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import kotlin.reflect.javaType
import kotlin.reflect.typeOf

@Serializable data class Item(val name: String, val count: Int)

class KotlinxSerializerEngineTest {
    @OptIn(ExperimentalStdlibApi::class)
    @Test
    fun `round-trips generic types`() {
        val engine = KotlinxSerializerEngine()
        val type = typeOf<List<Item>>().javaType
        val items = listOf(Item("a", 1), Item("b", 2))
        assertEquals(items, engine.deserialize(engine.serialize(items, type), type))
    }
}
