package com.nikichxp.tnf

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.HttpRequest
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.net.URI

abstract class HttpEngineContract {
    abstract fun engine(): HttpEngine

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange ->
            val body = exchange.requestBody.readAllBytes()
            val status = exchange.requestURI.path.removePrefix("/status/").toIntOrNull() ?: 200
            exchange.responseHeaders.add("X-Echo-Method", exchange.requestMethod)
            exchange.responseHeaders.add("X-Echo-Uri", exchange.requestURI.toString())
            exchange.responseHeaders.add("X-Echo-Header", exchange.requestHeaders.getFirst("X-Test").orEmpty())
            exchange.responseHeaders.add("X-Echo-Content-Type", exchange.requestHeaders.getFirst("Content-Type").orEmpty())
            exchange.sendResponseHeaders(status, if (body.isEmpty()) -1 else body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        start()
    }

    private fun uri(path: String) = URI("http://127.0.0.1:${server.address.port}$path")

    @AfterEach
    fun stopServer() = server.stop(0)

    @Test
    fun `sends method, query, headers and body`() = runBlocking {
        val response = engine().execute(
            HttpRequest(
                method = "POST",
                uri = uri("/api/items?tag=a%20b"),
                headers = mapOf("X-Test" to listOf("hello"), "Content-Type" to listOf("application/json")),
                body = """{"name":"x"}""".toByteArray(),
            ),
        )
        assertEquals(200, response.status)
        assertEquals("POST", response.header("X-Echo-Method"))
        assertEquals("/api/items?tag=a%20b", response.header("X-Echo-Uri"))
        assertEquals("hello", response.header("X-Echo-Header"))
        assertEquals("application/json", response.header("X-Echo-Content-Type"))
        assertEquals("""{"name":"x"}""", response.body.decodeToString())
    }

    @Test
    fun `returns error status without throwing`() = runBlocking {
        val response = engine().execute(HttpRequest("GET", uri("/status/503"), emptyMap(), null))
        assertEquals(503, response.status)
        assertEquals(0, response.body.size)
    }
}
