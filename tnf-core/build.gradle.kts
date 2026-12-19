plugins {
    `java-test-fixtures`
}

dependencies {
    api("org.springframework:spring-web")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    testFixturesApi("org.junit.jupiter:junit-jupiter")
    testFixturesImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")

    testImplementation(project(":tnf-serializer-jackson"))
}
