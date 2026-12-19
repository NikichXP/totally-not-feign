package com.nikichxp.tnf

import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.http.RequestInterceptor
import kotlin.time.Duration

class ClientSettings {
    var url: String? = null
    var timeout: Duration? = null
    var engine: HttpEngine? = null
    var serializer: SerializerEngine? = null
    val interceptors = mutableListOf<RequestInterceptor>()
    val decorators = mutableListOf<TransportDecorator>()

    fun intercept(interceptor: RequestInterceptor) {
        interceptors += interceptor
    }

    fun header(name: String, value: () -> String) = intercept { it.withHeader(name, value()) }

    fun decorate(decorator: TransportDecorator) {
        decorators += decorator
    }
}

class RemoteApiConfig {
    val defaults = ClientSettings()
    val clients = mutableMapOf<Class<*>, ClientSettings>()

    fun defaults(block: ClientSettings.() -> Unit) = defaults.block()

    fun client(type: Class<*>, block: ClientSettings.() -> Unit) = clients.getOrPut(type, ::ClientSettings).block()

    inline fun <reified T : Any> client(noinline block: ClientSettings.() -> Unit) = client(T::class.java, block)
}

fun remoteApis(block: RemoteApiConfig.() -> Unit) = RemoteApiConfig().apply(block)
