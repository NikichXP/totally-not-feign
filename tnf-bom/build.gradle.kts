plugins {
    `java-platform`
    `maven-publish`
}

val springBootVersion: String by project

javaPlatform {
    allowDependencies()
}

dependencies {
    api(platform("org.springframework.boot:spring-boot-dependencies:$springBootVersion"))
    constraints {
        rootProject.subprojects.filter { it != project }.forEach { api(project(it.path)) }
    }
}

publishing {
    publications.create<MavenPublication>("maven") {
        from(components["javaPlatform"])
    }
}
