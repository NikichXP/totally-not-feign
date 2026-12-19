package com.nikichxp.tnf.engine.spring

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.HttpRequest
import com.nikichxp.tnf.http.HttpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.springframework.http.HttpMethod
import org.springframework.web.client.RestClient

class RestClientHttpEngine(private val restClient: RestClient = RestClient.create()) : HttpEngine {
    override suspend fun execute(request: HttpRequest): HttpResponse = runInterruptible(Dispatchers.IO) {
        val spec = restClient.method(HttpMethod.valueOf(request.method))
            .uri(request.uri)
            .headers { headers -> request.headers.forEach { (name, values) -> headers.addAll(name, values) } }
        request.body?.let { spec.body(it) }
        spec.exchange { _, response ->
            val headers = mutableMapOf<String, List<String>>()
            response.headers.forEach { name, values -> headers[name] = values }
            HttpResponse(response.statusCode.value(), headers, response.body.readAllBytes())
        }
    }
}
