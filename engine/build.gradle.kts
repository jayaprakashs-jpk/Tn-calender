import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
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

dependencies {
    api(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

tasks.test {
    testLogging {
        events("failed")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// Regenerates app/src/main/assets/holidays_2026_2027.json from the engine rules plus the
// hand-entered government holiday list. Run: ./gradlew :engine:generateHolidaySeed
// Warning: this overwrites manual edits made directly in the JSON file.
tasks.register<JavaExec>("generateHolidaySeed") {
    group = "tamil naatkaatti"
    description = "Writes the editable holidays_2026_2027.json asset."
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.tamilnaatkaatti.pro.engine.seed.HolidaySeedGeneratorKt")
    args(layout.projectDirectory.file("../app/src/main/assets/holidays_2026_2027.json").asFile.absolutePath)
}
