package com.nikichxp.tnf

import kotlinx.coroutines.runBlocking
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.startCoroutineUninterceptedOrReturn

object RemoteApiProxies {
    fun <T : Any> create(type: Class<T>, transport: ClientTransport): T {
        require(type.isInterface) { "${type.name} must be an interface" }
        val methods = ConcurrentHashMap<Method, RemoteMethod>()
        val handler = InvocationHandler { proxy, method, args ->
            val arguments = args?.toList().orEmpty()
            when {
                method.declaringClass == Any::class.java -> objectMethod(type, proxy, method, arguments)
                else -> invoke(methods.computeIfAbsent(method) { RemoteMethod(type, it) }, arguments, transport)
            }
        }
        return type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type), handler))
    }

    @Suppress("UNCHECKED_CAST")
    private fun invoke(method: RemoteMethod, args: List<Any?>, transport: ClientTransport): Any? {
        if (!method.isSuspend) return runBlocking { transport.invoke(RemoteCall(method, args)) }
        val call = RemoteCall(method, args.dropLast(1))
        val block: suspend () -> Any? = { transport.invoke(call) }
        return block.startCoroutineUninterceptedOrReturn(args.last() as Continuation<Any?>)
    }

    private fun objectMethod(type: Class<*>, proxy: Any, method: Method, args: List<Any?>): Any = when (method.name) {
        "equals" -> proxy === args[0]
        "hashCode" -> System.identityHashCode(proxy)
        else -> "RemoteApi(${type.name})"
    }
}
