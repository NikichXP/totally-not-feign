package com.nikichxp.tnf.engine.ktor

import com.nikichxp.tnf.HttpEngineContract
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO

class KtorHttpEngineTest : HttpEngineContract() {
    override fun engine() = KtorHttpEngine(HttpClient(CIO))
}
