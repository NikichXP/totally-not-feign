package com.nikichxp.tnf.spring

import com.nikichxp.tnf.RemoteApi
import com.nikichxp.tnf.RemoteApiFactory
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory
import org.springframework.beans.factory.config.DependencyDescriptor
import org.springframework.context.annotation.ContextAnnotationAutowireCandidateResolver
import java.util.concurrent.ConcurrentHashMap

class RemoteApiCandidateResolver(private val beanFactory: ConfigurableListableBeanFactory) : ContextAnnotationAutowireCandidateResolver() {
    private val proxies = ConcurrentHashMap<Pair<Class<*>, String>, Any>()

    init {
        setBeanFactory(beanFactory)
    }

    override fun getSuggestedValue(descriptor: DependencyDescriptor): Any? {
        val annotation = descriptor.annotations.filterIsInstance<RemoteApi>().firstOrNull() ?: return super.getSuggestedValue(descriptor)
        val url = beanFactory.resolveEmbeddedValue(annotation.value).orEmpty()
        val type = descriptor.dependencyType
        return proxies.computeIfAbsent(type to url) { beanFactory.getBean(RemoteApiFactory::class.java).create(type, url) }
    }
}
