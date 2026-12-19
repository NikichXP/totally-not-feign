plugins {
    kotlin("plugin.serialization")
}

dependencies {
    api(project(":tnf-core"))
    api("org.jetbrains.kotlinx:kotlinx-serialization-json")
}
