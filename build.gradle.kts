plugins {
    `java-library`
    `maven-publish`
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
    withSourcesJar()
    withJavadocJar()
}

dependencies {
    api("org.slf4j:slf4j-api:2.0.16")
    api("org.springframework:spring-web:6.2.1")
    api("org.springframework:spring-webmvc:6.2.1")
    api("org.springframework:spring-context:6.2.1")
    api("org.aspectj:aspectjweaver:1.9.22.1")
    compileOnly("jakarta.servlet:jakarta.servlet-api:6.1.0")

    testImplementation("jakarta.servlet:jakarta.servlet-api:6.1.0")
    testImplementation("org.springframework:spring-test:6.2.1")
    testRuntimeOnly("org.slf4j:slf4j-simple:2.0.16")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.assertj:assertj-core:3.27.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

tasks.withType<Javadoc>().configureEach {
    // Malformed markup still fails the build; a missing @param on a method whose prose
    // already explains it does not. The alternative in practice is people writing
    // "@param name the name" to silence it, which is worse to read than nothing.
    (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:all,-missing", "-quiet")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}
