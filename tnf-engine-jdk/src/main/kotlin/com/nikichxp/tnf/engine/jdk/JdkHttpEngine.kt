package com.nikichxp.tnf.engine.jdk

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.HttpRequest
import com.nikichxp.tnf.http.HttpResponse
import kotlinx.coroutines.future.await
import java.net.http.HttpClient
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers

class JdkHttpEngine(private val client: HttpClient = HttpClient.newHttpClient()) : HttpEngine {
    override suspend fun execute(request: HttpRequest): HttpResponse {
        val builder = java.net.http.HttpRequest.newBuilder(request.uri)
            .method(request.method, request.body?.let(BodyPublishers::ofByteArray) ?: BodyPublishers.noBody())
        request.headers.forEach { (name, values) -> values.forEach { builder.header(name, it) } }
        val response = client.sendAsync(builder.build(), BodyHandlers.ofByteArray()).await()
        return HttpResponse(response.statusCode(), response.headers().map(), response.body())
    }
}
