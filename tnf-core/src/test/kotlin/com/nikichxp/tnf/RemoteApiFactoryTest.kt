package com.nikichxp.tnf

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.HttpRequest
import com.nikichxp.tnf.http.HttpResponse
import com.nikichxp.tnf.serializer.jackson.JacksonSerializerEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import kotlin.time.Duration.Companion.milliseconds

data class Item(val name: String, val count: Int)

@RequestMapping("/api/items")
interface ItemApi {
    @GetMapping("/{id}")
    suspend fun get(@PathVariable id: String, @RequestParam("v") version: Int?): Item?

    @PostMapping
    suspend fun save(@RequestHeader("X-Trace") trace: String, @RequestBody item: Item): Item

    @GetMapping
    fun list(@RequestParam tags: List<String>): List<Item>

    @DeleteMapping("/{id}")
    suspend fun delete(@PathVariable("id") itemId: String)
}

class RemoteApiFactoryTest {
    private class FakeEngine(val respond: suspend (HttpRequest) -> HttpResponse) : HttpEngine {
        val requests = mutableListOf<HttpRequest>()

        override suspend fun execute(request: HttpRequest): HttpResponse {
            requests += request
            return respond(request)
        }
    }

    private fun ok(body: String) = HttpResponse(200, emptyMap(), body.toByteArray())

    private fun api(engine: HttpEngine, config: RemoteApiConfig = RemoteApiConfig()) =
        RemoteApiFactory(config, engine, JacksonSerializerEngine()).create<ItemApi>("http://items:8080/")

    @Test
    fun `suspend get builds path and query and decodes body`() = runBlocking {
        val engine = FakeEngine { ok("""{"name":"a b","count":2}""") }
        assertEquals(Item("a b", 2), api(engine).get("a b", 3))
        val request = engine.requests.single()
        assertEquals("GET", request.method)
        assertEquals("http://items:8080/api/items/a%20b?v=3", request.uri.toString())
        assertEquals("application/json", request.header("Accept"))
    }

    @Test
    fun `nullable return maps 404 to null`() = runBlocking {
        assertNull(api(FakeEngine { HttpResponse(404, emptyMap(), ByteArray(0)) }).get("x", null))
    }

    @Test
    fun `post sends header, json body and interceptor headers`() = runBlocking {
        val engine = FakeEngine { ok(it.body!!.decodeToString()) }
        val config = remoteApis { client<ItemApi> { header("X-Token") { "secret" } } }
        assertEquals(Item("x", 1), api(engine, config).save("t-1", Item("x", 1)))
        val request = engine.requests.single()
        assertEquals("POST", request.method)
        assertEquals("t-1", request.header("X-Trace"))
        assertEquals("secret", request.header("X-Token"))
        assertEquals("application/json", request.contentType)
    }

    @Test
    fun `blocking call repeats collection query params and decodes generic list`() {
        val engine = FakeEngine { ok("""[{"name":"a","count":1}]""") }
        assertEquals(listOf(Item("a", 1)), api(engine).list(listOf("x", "y")))
        assertEquals("http://items:8080/api/items?tags=x&tags=y", engine.requests.single().uri.toString())
    }

    @Test
    fun `error status throws response exception`() {
        val error = assertThrows<RemoteApiResponseException> {
            runBlocking { api(FakeEngine { HttpResponse(500, emptyMap(), "boom".toByteArray()) }).delete("1") }
        }
        assertEquals(500, error.status)
    }

    @Test
    fun `timeout throws timeout exception`() {
        val config = remoteApis { defaults { timeout = 50.milliseconds } }
        assertThrows<RemoteApiTimeoutException> {
            runBlocking { api(FakeEngine { delay(1000); ok("") }, config).delete("1") }
        }
    }
}
