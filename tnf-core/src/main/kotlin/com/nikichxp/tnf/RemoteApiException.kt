package com.nikichxp.tnf

import kotlin.time.Duration

open class RemoteApiException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

class RemoteApiResponseException(val status: Int, val body: ByteArray, target: String) :
    RemoteApiException("$target responded with HTTP $status: ${body.decodeToString().take(500)}")

class RemoteApiConnectionException(target: String, cause: Throwable) :
    RemoteApiException("$target failed: ${cause.message}", cause)

class RemoteApiTimeoutException(target: String, timeout: Duration) :
    RemoteApiException("$target timed out after $timeout")
