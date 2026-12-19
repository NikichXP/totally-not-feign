package com.nikichxp.tnf.http

import com.nikichxp.tnf.ClientTransport
import com.nikichxp.tnf.RemoteApiConnectionException
import com.nikichxp.tnf.RemoteApiTimeoutException
import com.nikichxp.tnf.RemoteCall
import com.nikichxp.tnf.SerializerEngine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration

class HttpTransport(
    private val baseUrl: String,
    private val engine: HttpEngine,
    private val serializer: SerializerEngine,
    private val interceptors: List<RequestInterceptor> = emptyList(),
    private val timeout: Duration? = null,
) : ClientTransport {
    override suspend fun invoke(call: RemoteCall): Any? {
        val contract = HttpContract.of(call.method)
        val request = interceptors.fold(contract.encode(baseUrl, call.args, serializer)) { r, interceptor -> interceptor.intercept(r) }
        val response = try {
            if (timeout == null) engine.execute(request)
            else withTimeoutOrNull(timeout) { engine.execute(request) } ?: throw RemoteApiTimeoutException(request.toString(), timeout)
        } catch (e: IOException) {
            throw RemoteApiConnectionException(request.toString(), e)
        }
        return contract.decode(response, call.method, serializer, request)
    }
}
