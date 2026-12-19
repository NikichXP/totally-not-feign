dependencies {
    api(project(":tnf-core"))
    implementation("org.springframework.boot:spring-boot-autoconfigure")
    compileOnly(project(":tnf-serializer-jackson"))
    compileOnly(project(":tnf-serializer-gson"))
    compileOnly(project(":tnf-serializer-kotlinx"))

    testImplementation(project(":tnf-serializer-jackson"))
    testImplementation(project(":tnf-engine-jdk"))
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
}
