package com.nikichxp.tnf.spring

import com.nikichxp.tnf.RemoteApi
import com.nikichxp.tnf.engine.jdk.JdkHttpEngine
import com.nikichxp.tnf.remoteApis
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.SpringBootConfiguration
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.net.ServerSocket
import kotlin.time.Duration.Companion.seconds

data class Item(val id: String, val count: Int)

@RequestMapping("/api/items")
interface ItemApi {
    @GetMapping("/{id}")
    suspend fun get(@PathVariable id: String): Item?

    @PostMapping
    suspend fun save(@RequestBody item: Item, @RequestHeader("X-Client") client: String? = null): Item

    @GetMapping
    fun list(@RequestParam tags: List<String>): List<Item>
}

@RestController
class ItemController : ItemApi {
    override suspend fun get(id: String): Item? =
        if (id == "missing") throw ResponseStatusException(HttpStatus.NOT_FOUND) else Item(id, 1)

    override suspend fun save(item: Item, client: String?) = item.copy(id = "${item.id}-$client", count = item.count + 1)

    override fun list(tags: List<String>) = tags.map { Item(it, 0) }
}

@Service
class ItemClient(@RemoteApi("\${services.items.url}") val api: ItemApi)

@SpringBootConfiguration(proxyBeanMethods = false)
@EnableAutoConfiguration
@Import(ItemController::class, ItemClient::class)
class TestApp {
    @Bean
    fun httpEngine() = JdkHttpEngine()

    @Bean
    fun remoteApiConfig() = remoteApis {
        defaults { timeout = 5.seconds }
        client<ItemApi> { header("X-Client") { "e2e" } }
    }
}

@SpringBootTest(classes = [TestApp::class], webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class RemoteApiEndToEndTest(@Autowired private val client: ItemClient) {
    companion object {
        private val port = ServerSocket(0).use { it.localPort }

        @JvmStatic
        @DynamicPropertySource
        fun properties(registry: DynamicPropertyRegistry) {
            registry.add("server.port") { port }
            registry.add("services.items.url") { "http://localhost:$port" }
        }
    }

    @Test
    fun `client talks to controller through the shared interface`() = runBlocking {
        assertEquals(Item("42", 1), client.api.get("42"))
        assertNull(client.api.get("missing"))
        assertEquals(Item("a-e2e", 2), client.api.save(Item("a", 1)))
        assertEquals(listOf(Item("x", 0), Item("y", 0)), client.api.list(listOf("x", "y")))
    }
}
