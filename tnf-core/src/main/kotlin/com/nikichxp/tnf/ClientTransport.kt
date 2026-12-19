package com.nikichxp.tnf

interface ClientTransport {
    suspend fun invoke(call: RemoteCall): Any?
}

fun interface TransportDecorator {
    fun decorate(transport: ClientTransport): ClientTransport
}
