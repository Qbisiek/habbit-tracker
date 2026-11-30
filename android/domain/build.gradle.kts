import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-test-fixtures`
    alias(libs.plugins.animalsniffer)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

animalsniffer {
    // testFixtures counts as a test source set for the plugin; the fakes run in the instrumented tests of app.
    checkTestSources = true
    defaultTargets = setOf("main", "testFixtures")
}

dependencies {
    // The ports expose Flow, so users of domain and its test fixtures need coroutines on their classpath.
    api(libs.kotlinx.coroutines.core)

    // domain runs on Android (main in the app, testFixtures in its instrumented tests), but as a JVM module it is not
    // seen by the NewApi check of Android Lint: animal-sniffer checks main and testFixtures against API 33 (minSdk).
    signature(variantOf(libs.gummy.bears.api33) { artifactType("signature") })

    testImplementation(libs.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
