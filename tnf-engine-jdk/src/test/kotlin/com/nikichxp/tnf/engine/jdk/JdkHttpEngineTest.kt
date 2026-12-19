package com.nikichxp.tnf.engine.jdk

import com.nikichxp.tnf.HttpEngineContract

class JdkHttpEngineTest : HttpEngineContract() {
    override fun engine() = JdkHttpEngine()
}
