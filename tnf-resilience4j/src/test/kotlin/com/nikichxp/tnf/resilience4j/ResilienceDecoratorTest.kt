package com.nikichxp.tnf.resilience4j

import com.nikichxp.tnf.ClientTransport
import com.nikichxp.tnf.RemoteApiConnectionException
import com.nikichxp.tnf.RemoteCall
import com.nikichxp.tnf.RemoteMethod
import io.github.resilience4j.retry.Retry
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import java.io.IOException
import java.time.Duration

interface PingApi {
    @GetMapping("/ping")
    suspend fun ping(): String

    @PostMapping("/ping")
    suspend fun push(): String
}

class ResilienceDecoratorTest {
    private class FlakyTransport(private val failures: Int) : ClientTransport {
        var attempts = 0

        override suspend fun invoke(call: RemoteCall): Any? {
            attempts++
            if (attempts <= failures) throw RemoteApiConnectionException("ping", IOException("down"))
            return "pong"
        }
    }

    private val retry = Retry.of("test", remoteApiRetryConfig(maxAttempts = 3, wait = Duration.ofMillis(1)))

    private fun call(name: String) = RemoteCall(RemoteMethod(PingApi::class.java, PingApi::class.java.methods.first { it.name == name }), emptyList())

    @Test
    fun `retries idempotent calls on transient failures`() = runBlocking {
        val transport = FlakyTransport(failures = 2)
        assertEquals("pong", ResilienceDecorator(retry = retry).decorate(transport).invoke(call("ping")))
        assertEquals(3, transport.attempts)
    }

    @Test
    fun `does not retry non-idempotent calls`() {
        val transport = FlakyTransport(failures = 1)
        assertThrows<RemoteApiConnectionException> {
            runBlocking { ResilienceDecorator(retry = retry).decorate(transport).invoke(call("push")) }
        }
        assertEquals(1, transport.attempts)
    }
}
