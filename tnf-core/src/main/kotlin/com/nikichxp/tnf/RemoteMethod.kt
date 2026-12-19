package com.nikichxp.tnf

import java.lang.reflect.Method
import java.lang.reflect.Parameter
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import kotlin.coroutines.Continuation
import kotlin.reflect.full.valueParameters
import kotlin.reflect.jvm.kotlinFunction

class RemoteMethod(val apiType: Class<*>, val method: Method) {
    val isSuspend: Boolean = method.parameterTypes.lastOrNull() == Continuation::class.java

    val parameters: List<Parameter> = method.parameters.toList().let { if (isSuspend) it.dropLast(1) else it }

    val returnType: Type = if (isSuspend) continuationResultType() else method.genericReturnType

    private val kotlinFunction = runCatching { method.kotlinFunction }.getOrNull()

    val nullableReturn: Boolean = kotlinFunction?.returnType?.isMarkedNullable ?: false

    val parameterNames: List<String> = parameters.mapIndexed { i, p ->
        kotlinFunction?.valueParameters?.getOrNull(i)?.name ?: p.name
    }

    override fun toString() = "${apiType.simpleName}.${method.name}"

    private fun continuationResultType(): Type {
        val argument = (method.genericParameterTypes.last() as ParameterizedType).actualTypeArguments[0]
        return if (argument is WildcardType) argument.lowerBounds.firstOrNull() ?: argument.upperBounds[0] else argument
    }
}

class RemoteCall(val method: RemoteMethod, val args: List<Any?>)
