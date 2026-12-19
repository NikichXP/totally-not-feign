val ktorVersion: String by project

dependencies {
    api(project(":tnf-core"))
    compileOnly("io.ktor:ktor-client-core:$ktorVersion")
    testImplementation(testFixtures(project(":tnf-core")))
    testImplementation("io.ktor:ktor-client-cio:$ktorVersion")
}
