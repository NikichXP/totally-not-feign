package com.nikichxp.tnf.engine.ktor

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.HttpRequest
import com.nikichxp.tnf.http.HttpResponse
import io.ktor.client.HttpClient
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.ByteArrayContent
import io.ktor.util.toMap

class KtorHttpEngine(private val client: HttpClient) : HttpEngine {
    override suspend fun execute(request: HttpRequest): HttpResponse {
        val response = client.request(request.uri.toString()) {
            method = HttpMethod.parse(request.method)
            request.headers
                .filterKeys { !it.equals(HttpHeaders.ContentType, ignoreCase = true) }
                .forEach { (name, values) -> headers.appendAll(name, values) }
            request.body?.let { setBody(ByteArrayContent(it, request.contentType?.let(ContentType::parse))) }
        }
        return HttpResponse(response.status.value, response.headers.toMap(), response.bodyAsBytes())
    }
}
