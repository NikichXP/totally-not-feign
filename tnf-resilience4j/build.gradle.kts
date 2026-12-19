val resilience4jVersion: String by project

dependencies {
    api(project(":tnf-core"))
    api("io.github.resilience4j:resilience4j-kotlin:$resilience4jVersion")
    api("io.github.resilience4j:resilience4j-retry:$resilience4jVersion")
    api("io.github.resilience4j:resilience4j-circuitbreaker:$resilience4jVersion")
}
