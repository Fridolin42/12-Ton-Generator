plugins {
    kotlin("jvm") version "2.2.20"
}

group = "de.fridolin1"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}