package com.nikichxp.tnf.http

import com.nikichxp.tnf.RemoteApiResponseException
import com.nikichxp.tnf.RemoteMethod
import com.nikichxp.tnf.SerializerEngine
import org.springframework.core.annotation.AnnotatedElementUtils
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder
import java.lang.reflect.Method
import java.lang.reflect.Parameter
import java.lang.reflect.Type
import java.util.concurrent.ConcurrentHashMap

class HttpContract private constructor(method: RemoteMethod) {
    private sealed interface Binding {
        class Path(val name: String) : Binding
        class Query(val name: String) : Binding
        class Header(val name: String) : Binding
        class Body(val type: Type) : Binding
    }

    private val typeMapping = AnnotatedElementUtils.findMergedAnnotation(method.apiType, RequestMapping::class.java)
    private val methodMapping = AnnotatedElementUtils.findMergedAnnotation(method.method, RequestMapping::class.java)
        ?: throw IllegalArgumentException("$method has no @RequestMapping")

    val httpMethod: String = (methodMapping.method.firstOrNull() ?: typeMapping?.method?.firstOrNull())?.name ?: "GET"
    private val paths = listOfNotNull(typeMapping?.path?.firstOrNull(), methodMapping.path.firstOrNull())
    private val produces = methodMapping.produces.firstOrNull() ?: typeMapping?.produces?.firstOrNull()
    private val consumes = methodMapping.consumes.firstOrNull() ?: typeMapping?.consumes?.firstOrNull()
    private val bindings = method.parameters.mapIndexed { i, p -> bind(method, p, method.parameterNames[i]) }

    fun encode(baseUrl: String, args: List<Any?>, serializer: SerializerEngine): HttpRequest {
        val uri = UriComponentsBuilder.fromUriString(baseUrl)
        paths.forEach { uri.path(it) }
        val variables = mutableMapOf<String, Any?>()
        val headers = mutableMapOf<String, MutableList<String>>()
        var body: ByteArray? = null
        bindings.forEachIndexed { i, binding ->
            val value = args[i] ?: return@forEachIndexed
            when (binding) {
                is Binding.Path -> variables[binding.name] = value
                is Binding.Query -> uri.queryParam(binding.name, *values(value))
                is Binding.Header -> headers.getOrPut(binding.name, ::mutableListOf) += values(value).map(Any?::toString)
                is Binding.Body -> body = serializer.serialize(value, binding.type)
            }
        }
        headers["Accept"] = mutableListOf(produces ?: serializer.contentType)
        if (body != null) headers["Content-Type"] = mutableListOf(consumes ?: serializer.contentType)
        return HttpRequest(httpMethod, uri.encode().buildAndExpand(variables).toUri(), headers, body)
    }

    fun decode(response: HttpResponse, method: RemoteMethod, serializer: SerializerEngine, request: HttpRequest): Any? {
        if (response.status == 404 && method.nullableReturn) return null
        if (response.status !in 200..299) throw RemoteApiResponseException(response.status, response.body, request.toString())
        return when (method.returnType) {
            Unit::class.java -> Unit
            Void.TYPE, Void::class.java -> null
            else -> if (response.body.isEmpty() && method.nullableReturn) null else serializer.deserialize(response.body, method.returnType)
        }
    }

    companion object {
        private val IDEMPOTENT = setOf("GET", "HEAD", "PUT", "DELETE", "OPTIONS", "TRACE")
        private val cache = ConcurrentHashMap<Method, HttpContract>()

        fun of(method: RemoteMethod): HttpContract = cache.computeIfAbsent(method.method) { HttpContract(method) }

        fun isIdempotent(method: RemoteMethod): Boolean = runCatching { of(method).httpMethod in IDEMPOTENT }.getOrDefault(false)

        private fun bind(method: RemoteMethod, parameter: Parameter, name: String): Binding {
            AnnotatedElementUtils.findMergedAnnotation(parameter, PathVariable::class.java)?.let { return Binding.Path(it.name.ifEmpty { name }) }
            AnnotatedElementUtils.findMergedAnnotation(parameter, RequestParam::class.java)?.let { return Binding.Query(it.name.ifEmpty { name }) }
            AnnotatedElementUtils.findMergedAnnotation(parameter, RequestHeader::class.java)?.let { return Binding.Header(it.name.ifEmpty { name }) }
            if (parameter.isAnnotationPresent(RequestBody::class.java)) return Binding.Body(parameter.parameterizedType)
            throw IllegalArgumentException("$method: parameter '$name' needs @PathVariable, @RequestParam, @RequestHeader or @RequestBody")
        }

        private fun values(value: Any): Array<Any?> = when (value) {
            is Collection<*> -> value.toTypedArray()
            is Array<*> -> arrayOf(*value)
            else -> arrayOf(value)
        }
    }
}
