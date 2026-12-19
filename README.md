# totally-not-feign

Declarative HTTP clients for Kotlin + Spring Boot built from the same interface your controller implements.

```kotlin
@RequestMapping("/api/something")
interface SomeApi {
    @GetMapping("/{id}")
    suspend fun getSomething(@PathVariable id: String): Something?

    @PostMapping
    suspend fun saveSomething(@RequestBody something: Something): Something
}

@RestController
class SomeApiController : SomeApi {
    override suspend fun getSomething(id: String) = ...
    override suspend fun saveSomething(something: Something) = ...
}

@Service
class SomeService(@RemoteApi("\${services.some.url}") private val someApi: SomeApi) {
    suspend fun foo(id: String) = someApi.getSomething(id)
}
```

## Installation

Published through [JitPack](https://jitpack.io/#NikichXP/totally-not-feign). Versions are `<spring-boot-version>-<n>`: `4.2.1-1` is built and tested against Spring Boot 4.2.1.

```kotlin
repositories {
    mavenCentral()
    maven("https://jitpack.io")
}

dependencies {
    val tnf = "4.2.1-1"
    implementation(platform("com.github.nikichxp.totally-not-feign:tnf-bom:$tnf"))
    implementation("com.github.nikichxp.totally-not-feign:tnf-spring")
    implementation("com.github.nikichxp.totally-not-feign:tnf-engine-ktor")
    implementation("com.github.nikichxp.totally-not-feign:tnf-serializer-jackson")
    implementation("com.github.nikichxp.totally-not-feign:tnf-resilience4j")
    implementation("io.ktor:ktor-client-cio:<ktor-version>")
}
```

The shared API artifact needs only `tnf-core` (or just `spring-web` for the annotations).

| Module | What it is |
|---|---|
| `tnf-bom` | Versions of all modules plus the Spring Boot BOM |
| `tnf-core` | `@RemoteApi`, proxies, `HttpEngine` / `SerializerEngine` / `ClientTransport` SPI, `remoteApis { }` DSL |
| `tnf-spring` | Spring Boot autoconfiguration, `@RemoteApi` injection |
| `tnf-engine-ktor` | `KtorHttpEngine(HttpClient)`; bring your own ktor client engine |
| `tnf-engine-jdk` | `JdkHttpEngine(java.net.http.HttpClient)` |
| `tnf-engine-spring` | `RestClientHttpEngine(RestClient)` |
| `tnf-serializer-jackson` | Jackson 3 (`tools.jackson`), uses the context `JsonMapper` if present |
| `tnf-serializer-gson` | Gson, uses the context `Gson` if present |
| `tnf-serializer-kotlinx` | kotlinx.serialization, uses the context `Json` if present |
| `tnf-resilience4j` | Retry and circuit breaker decorators |

## Configuration

```kotlin
@Configuration
class RemoteApiSetup {
    @Bean
    fun httpEngine() = KtorHttpEngine(HttpClient(CIO))

    @Bean
    fun remoteApiConfig(@Value("\${s2s.token}") token: String) = remoteApis {
        defaults {
            timeout = 5.seconds
            header("X-Service-Token") { token }
        }
        client<SomeApi> {
            url = "http://some-service.some-namespace.svc.cluster.local"
            resilience(
                retry = Retry.of("some", remoteApiRetryConfig()),
                circuitBreaker = CircuitBreaker.of("some", remoteApiCircuitBreakerConfig()),
            )
        }
    }
}
```

- The URL comes from `@RemoteApi("...")` (placeholders supported) or from `client<T> { url = ... }`.
- `engine` and `serializer` can be overridden per client; otherwise the `HttpEngine` / `SerializerEngine` beans are used.
- A `SerializerEngine` bean is created automatically when a serializer module is on the classpath; declare your own bean to replace it.
- Without Spring: `RemoteApiFactory(config, engine, serializer).create<SomeApi>("http://...")`.

## Behaviour

- Supported parameters: `@PathVariable`, `@RequestParam` (collections become repeated params), `@RequestHeader`, `@RequestBody`.
- `suspend` and blocking methods are both supported; generic return types work.
- Non-2xx responses throw `RemoteApiResponseException(status, body)`. A 404 returns `null` when the return type is nullable.
- IO failures throw `RemoteApiConnectionException`, timeouts throw `RemoteApiTimeoutException`.
- Retries apply only to idempotent HTTP methods unless `retryNonIdempotent = true`, and only to transient failures (IO, timeout, 5xx, 429).
- Server side: Spring MVC needs `kotlinx-coroutines-reactor` for `suspend` controllers; WebFlux works out of the box.

## Transports

`ClientTransport.invoke(RemoteCall)` is the seam between the proxy and the wire. `HttpTransport` is the only implementation today; an RPC transport and a server-side exporter can be added as separate modules without touching the proxy or the DSL.

## License

Apache 2.0
