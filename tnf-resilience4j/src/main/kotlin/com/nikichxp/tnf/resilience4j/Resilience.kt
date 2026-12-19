package com.nikichxp.tnf.resilience4j

import com.nikichxp.tnf.ClientSettings
import com.nikichxp.tnf.ClientTransport
import com.nikichxp.tnf.RemoteApiConnectionException
import com.nikichxp.tnf.RemoteApiResponseException
import com.nikichxp.tnf.RemoteApiTimeoutException
import com.nikichxp.tnf.RemoteCall
import com.nikichxp.tnf.TransportDecorator
import com.nikichxp.tnf.http.HttpContract
import io.github.resilience4j.circuitbreaker.CircuitBreaker
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig
import io.github.resilience4j.kotlin.circuitbreaker.executeSuspendFunction
import io.github.resilience4j.kotlin.retry.executeSuspendFunction
import io.github.resilience4j.retry.Retry
import io.github.resilience4j.retry.RetryConfig
import java.time.Duration

class ResilienceDecorator(
    private val circuitBreaker: CircuitBreaker? = null,
    private val retry: Retry? = null,
    private val retryNonIdempotent: Boolean = false,
) : TransportDecorator {
    override fun decorate(transport: ClientTransport): ClientTransport = object : ClientTransport {
        override suspend fun invoke(call: RemoteCall): Any? {
            val guarded: suspend () -> Any? =
                if (circuitBreaker == null) ({ transport.invoke(call) })
                else ({ circuitBreaker.executeSuspendFunction { transport.invoke(call) } })
            val retryable = retry != null && (retryNonIdempotent || HttpContract.isIdempotent(call.method))
            return if (retryable) retry.executeSuspendFunction(guarded) else guarded()
        }
    }
}

fun ClientSettings.resilience(
    circuitBreaker: CircuitBreaker? = null,
    retry: Retry? = null,
    retryNonIdempotent: Boolean = false,
) = decorate(ResilienceDecorator(circuitBreaker, retry, retryNonIdempotent))

fun isTransientFailure(error: Throwable): Boolean = when (error) {
    is RemoteApiConnectionException, is RemoteApiTimeoutException -> true
    is RemoteApiResponseException -> error.status >= 500 || error.status == 429
    else -> false
}

fun remoteApiRetryConfig(maxAttempts: Int = 3, wait: Duration = Duration.ofMillis(200)): RetryConfig =
    RetryConfig.custom<Any>()
        .maxAttempts(maxAttempts)
        .waitDuration(wait)
        .retryOnException(::isTransientFailure)
        .build()

fun remoteApiCircuitBreakerConfig(): CircuitBreakerConfig =
    CircuitBreakerConfig.custom()
        .recordException(::isTransientFailure)
        .build()
