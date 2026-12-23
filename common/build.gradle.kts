plugins {
    id("java-library")
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
    toolchain.languageVersion = JavaLanguageVersion.of(8)
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    api("org.tinylog:tinylog-api:2.7.0")
    api("org.tinylog:tinylog-impl:2.7.0")

    api("com.google.code.gson:gson:2.13.1")

    // Annotations
    compileOnly("org.jetbrains:annotations:24.1.0")
}

tasks.withType(JavaCompile::class) {
    options.encoding = "UTF-8"
}
