# AGENTS.md — totally-not-feign

Kotlin library: declarative HTTP clients generated from Spring `@RequestMapping` interfaces shared between server and client. Published via JitPack (`com.github.nikichxp.totally-not-feign:<module>:<tag>`).

## Build

- `./gradlew build` (if it fails with "bad interpreter: Operation not permitted", use `sh gradlew`). Always run it after changes.
- JDK 17 bytecode, Kotlin `apiVersion`/`languageVersion` 2.2, compiled with `-java-parameters`.
- Shared build logic lives in the root `build.gradle.kts` `subprojects { }` block; module build files only list dependencies.
- Dependency versions come from the Spring Boot BOM (`springBootVersion` in `gradle.properties`). Only libraries outside it (ktor, resilience4j) get versions in `gradle.properties`.

## Versioning and release

- Version = `<springBootVersion>-<n>`, e.g. `4.2.1-1`. Bumping Spring Boot resets `n` to 1.
- Release = push a git tag with that version. CI rejects tags that don't start with the current `springBootVersion`, then triggers the JitPack build.
- Locally the version is `<springBootVersion>-SNAPSHOT` and the group is `com.nikichxp`; on JitPack both come from its env (`GROUP`, `ARTIFACT`, `VERSION`).

## Layout

- `tnf-core` — `@RemoteApi`, `RemoteApiProxies` (JDK proxy, suspend via `startCoroutineUninterceptedOrReturn`), `RemoteMethod`/`RemoteCall`, `ClientTransport` + `TransportDecorator`, `SerializerEngine`, `http/` (`HttpEngine`, `HttpContract`, `HttpTransport`), `remoteApis { }` DSL and `RemoteApiFactory`. Test fixtures: `HttpEngineContract`.
- `tnf-spring` — autoconfiguration; `RemoteApiCandidateResolver` replaces the bean factory's autowire candidate resolver and serves `@RemoteApi` injection points via `getSuggestedValue` (same mechanism as `@Value`). Serializer beans are wired by `@ConditionalOnClass` nested configurations.
- `tnf-engine-*` — one `HttpEngine` per client library. Engines must never throw on non-2xx.
- `tnf-serializer-*` — one `SerializerEngine` per library.
- `tnf-resilience4j` — `ResilienceDecorator` + `ClientSettings.resilience(...)`.
- `tnf-bom` — java-platform with every module and the Spring Boot BOM.

## Extending

- New engine: module `tnf-engine-<name>`, implement `HttpEngine`, add a test extending `HttpEngineContract` (`testImplementation(testFixtures(project(":tnf-core")))`), add it to `settings.gradle.kts`. Third-party clients the user brings themselves are `compileOnly`.
- New serializer: module `tnf-serializer-<name>`, implement `SerializerEngine`, add a nested configuration in `RemoteApiAutoConfiguration` and a `compileOnly` dependency in `tnf-spring`.
- RPC (planned): a new `ClientTransport` implementation (client) and an exporter module (server). `RemoteCall` already carries everything transport-agnostic; keep HTTP specifics inside `http/`.

## Conventions

- No comments in code; names carry the meaning.
- Small, focused JUnit 5 tests; prefer fakes and the JDK `HttpServer` over mocking libraries.
- Public API is Kotlin-first; keep it source-compatible within a Spring Boot line.
- Commits are authored by the repository owner; no AI attribution in commits or PRs.
