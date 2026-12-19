package com.nikichxp.tnf

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.HttpTransport

class RemoteApiFactory(
    private val config: RemoteApiConfig = RemoteApiConfig(),
    private val defaultEngine: HttpEngine? = null,
    private val defaultSerializer: SerializerEngine? = null,
) {
    fun <T : Any> create(type: Class<T>, url: String? = null): T {
        val defaults = config.defaults
        val client = config.clients[type]
        val baseUrl = url?.ifBlank { null } ?: client?.url ?: defaults.url
            ?: throw IllegalStateException("No url for ${type.name}: use @RemoteApi(\"<url>\") or client<${type.simpleName}> { url = ... }")
        val engine = client?.engine ?: defaults.engine ?: defaultEngine
            ?: throw IllegalStateException("No HttpEngine for ${type.name}: declare an HttpEngine bean or set engine in remoteApis { }")
        val serializer = client?.serializer ?: defaults.serializer ?: defaultSerializer
            ?: throw IllegalStateException("No SerializerEngine for ${type.name}: add a tnf-serializer-* module or set serializer in remoteApis { }")
        val transport = HttpTransport(
            baseUrl = baseUrl,
            engine = engine,
            serializer = serializer,
            interceptors = defaults.interceptors + client?.interceptors.orEmpty(),
            timeout = client?.timeout ?: defaults.timeout,
        )
        val decorated = (defaults.decorators + client?.decorators.orEmpty()).fold<TransportDecorator, ClientTransport>(transport) { t, d -> d.decorate(t) }
        return RemoteApiProxies.create(type, decorated)
    }

    inline fun <reified T : Any> create(url: String? = null): T = create(T::class.java, url)
}
