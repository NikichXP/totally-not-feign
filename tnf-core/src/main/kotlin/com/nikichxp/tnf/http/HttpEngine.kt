package com.nikichxp.tnf.http

import java.net.URI

interface HttpEngine {
    suspend fun execute(request: HttpRequest): HttpResponse
}

fun interface RequestInterceptor {
    fun intercept(request: HttpRequest): HttpRequest
}

class HttpRequest(
    val method: String,
    val uri: URI,
    val headers: Map<String, List<String>>,
    val body: ByteArray?,
) {
    val contentType: String? get() = header("Content-Type")

    fun header(name: String): String? = headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

    fun withHeader(name: String, value: String) = HttpRequest(method, uri, headers + (name to listOf(value)), body)

    override fun toString() = "$method $uri"
}

class HttpResponse(
    val status: Int,
    val headers: Map<String, List<String>>,
    val body: ByteArray,
) {
    fun header(name: String): String? = headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()
}
