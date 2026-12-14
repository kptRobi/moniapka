plugins {
    kotlin("jvm")
    id("org.jetbrains.kotlinx.kover")
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test { useJUnitPlatform() }

// Próg pokrycia silnika (ADR-0005): startowo 70%, docelowo 80%.
kover {
    reports {
        verify {
            rule("Pokrycie linii silnika") {
                minBound(80)
            }
        }
    }
}
