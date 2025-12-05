plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.plugin.serialization)
    id("application")
}

group = "com.example"
version = "0.0.1"

application {
    mainClass = "com.edupilot.MainKt"
}

tasks.run.configure {
    standardInput = System.`in`
}

dependencies {
    implementation(platform("org.mongodb:mongodb-driver-bom:5.6.1"))
    implementation(libs.bson)
    implementation(libs.logback.classic)
    implementation("com.google.adk:google-adk:0.3.0")
    implementation("org.mongodb:mongodb-driver-kotlin-coroutine")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.18.2")
    testImplementation(libs.kotlin.test.junit)
}
