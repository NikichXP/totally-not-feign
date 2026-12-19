package com.nikichxp.tnf.engine.spring

import com.nikichxp.tnf.HttpEngineContract

class RestClientHttpEngineTest : HttpEngineContract() {
    override fun engine() = RestClientHttpEngine()
}
