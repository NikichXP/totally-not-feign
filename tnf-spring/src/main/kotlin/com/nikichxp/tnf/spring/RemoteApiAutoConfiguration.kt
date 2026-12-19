package com.nikichxp.tnf.spring

import com.google.gson.Gson
import com.nikichxp.tnf.RemoteApiConfig
import com.nikichxp.tnf.RemoteApiFactory
import com.nikichxp.tnf.SerializerEngine
import com.nikichxp.tnf.http.HttpEngine
import com.nikichxp.tnf.serializer.gson.GsonSerializerEngine
import com.nikichxp.tnf.serializer.jackson.JacksonSerializerEngine
import com.nikichxp.tnf.serializer.kotlinx.KotlinxSerializerEngine
import kotlinx.serialization.json.Json
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.config.BeanFactoryPostProcessor
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import
import tools.jackson.databind.json.JsonMapper

@AutoConfiguration
@Import(
    RemoteApiAutoConfiguration.JacksonSerializerConfiguration::class,
    RemoteApiAutoConfiguration.GsonSerializerConfiguration::class,
    RemoteApiAutoConfiguration.KotlinxSerializerConfiguration::class,
)
class RemoteApiAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    fun remoteApiConfig() = RemoteApiConfig()

    @Bean
    @ConditionalOnMissingBean
    fun remoteApiFactory(
        config: RemoteApiConfig,
        engine: ObjectProvider<HttpEngine>,
        serializer: ObjectProvider<SerializerEngine>,
    ) = RemoteApiFactory(config, engine.ifUnique, serializer.ifUnique)

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = ["com.nikichxp.tnf.serializer.jackson.JacksonSerializerEngine"])
    class JacksonSerializerConfiguration {
        @Bean
        @ConditionalOnMissingBean(SerializerEngine::class)
        fun jacksonSerializerEngine(mapper: ObjectProvider<JsonMapper>) =
            JacksonSerializerEngine(mapper.getIfUnique { JacksonSerializerEngine.defaultMapper() })
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = ["com.nikichxp.tnf.serializer.gson.GsonSerializerEngine"])
    class GsonSerializerConfiguration {
        @Bean
        @ConditionalOnMissingBean(SerializerEngine::class)
        fun gsonSerializerEngine(gson: ObjectProvider<Gson>) = GsonSerializerEngine(gson.getIfUnique { Gson() })
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = ["com.nikichxp.tnf.serializer.kotlinx.KotlinxSerializerEngine"])
    class KotlinxSerializerConfiguration {
        @Bean
        @ConditionalOnMissingBean(SerializerEngine::class)
        fun kotlinxSerializerEngine(json: ObjectProvider<Json>) =
            KotlinxSerializerEngine(json.getIfUnique { KotlinxSerializerEngine.defaultJson })
    }

    companion object {
        @Bean
        @JvmStatic
        fun remoteApiInjection(): BeanFactoryPostProcessor = BeanFactoryPostProcessor { beanFactory ->
            (beanFactory as DefaultListableBeanFactory).autowireCandidateResolver =
                RemoteApiCandidateResolver(beanFactory)
        }
    }
}
