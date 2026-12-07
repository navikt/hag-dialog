
plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    id("org.jmailen.kotlinter")
    application
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass = "no.nav.helsearbeidsgiver.AppKt"
}

group = "no.nav.helsearbeidsgiver"

version = "1.0.0"

repositories {
    val githubPassword = project.property("githubPassword") as String

    mavenCentral()
    maven {
        setUrl("https://maven.pkg.github.com/navikt/*")
        credentials {
            username = "x-access-token"
            password = githubPassword
        }
    }
}

dependencies {
    // Interne avhengigheter
    val arbeidsgiverNotifikasjonKlientVersion = project.property("arbeidsgiverNotifikasjonKlientVersion") as String
    val dialogportenClientVersion = project.property("dialogportenClientVersion") as String
    val utilsVersion = project.property("utilsVersion") as String
    implementation("no.nav.helsearbeidsgiver:arbeidsgiver-notifikasjon-klient:$arbeidsgiverNotifikasjonKlientVersion")
    implementation("no.nav.helsearbeidsgiver:dialogporten-client:$dialogportenClientVersion")
    implementation("no.nav.helsearbeidsgiver:utils:$utilsVersion")

    // Eksterne avhengigheter
    val bakgrunnsjobbVersion = project.property("bakgrunnsjobbVersion") as String
    val exposedVersion = project.property("exposedVersion") as String
    val flywayVersion = project.property("flywayVersion") as String
    val hikariVersion = project.property("hikariVersion") as String
    val kafkaVersion = project.property("kafkaVersion") as String
    val ktorVersion = project.property("ktorVersion") as String
    val logbackEncoderVersion = project.property("logbackEncoderVersion") as String
    val logbackVersion = project.property("logbackVersion") as String
    val microMeterVersion = project.property("microMeterVersion") as String
    val postgresqlVersion = project.property("postgresqlVersion") as String
    val unleashVersion = project.property("unleashVersion") as String
    val brregClientVersion = project.property("brregClientVersion") as String
    val nettyVersion = project.property("nettyVersion") as String

    implementation("ch.qos.logback:logback-classic:$logbackVersion")
    implementation("com.zaxxer:HikariCP:$hikariVersion")
    implementation("io.getunleash:unleash-client-java:$unleashVersion")
    implementation("io.ktor:ktor-client-apache5:$ktorVersion")
    implementation("io.ktor:ktor-client-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-client-core:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
    implementation("io.ktor:ktor-server-core:$ktorVersion")
    implementation("io.ktor:ktor-server-metrics-micrometer:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    implementation("io.micrometer:micrometer-registry-prometheus:$microMeterVersion")
    implementation("net.logstash.logback:logstash-logback-encoder:$logbackEncoderVersion")
    implementation("no.nav.helsearbeidsgiver:hag-bakgrunnsjobb:$bakgrunnsjobbVersion")
    implementation("org.apache.kafka:kafka-clients:$kafkaVersion")
    implementation("org.flywaydb:flyway-database-postgresql:$flywayVersion")
    implementation("org.jetbrains.exposed:exposed-core:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-dao:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-java-time:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-jdbc:$exposedVersion")
    implementation("org.jetbrains.exposed:exposed-json:$exposedVersion")
    implementation("org.postgresql:postgresql:$postgresqlVersion")
    implementation("no.nav.helsearbeidsgiver:brreg-client:$brregClientVersion")
    constraints {
        implementation("io.netty:netty-handler:$nettyVersion") {
            because("Retter en kritisk sårbarhet")
        }
    }
    // Test dependencies
    val kotestVersion = project.property("kotestVersion") as String
    val mockkVersion = project.property("mockkVersion") as String
    val testcontainersVersion = project.property("testcontainersVersion") as String
    testImplementation("io.kotest:kotest-assertions-core:$kotestVersion")
    testImplementation("io.kotest:kotest-runner-junit5:$kotestVersion")
    testImplementation("io.ktor:ktor-server-test-host:$ktorVersion")
    testImplementation("io.mockk:mockk:$mockkVersion")
    testImplementation(testFixtures("no.nav.helsearbeidsgiver:utils:$utilsVersion"))
    testImplementation("org.testcontainers:testcontainers-postgresql:$testcontainersVersion")
}

tasks {
    // `./gradlew build` kjører `assemble`, men lager ikke build/install/ (jar-filer og avhengigheter).
    // Dockerfilen kopierer build/install/*/lib, så installDist må kjøre som en del av assemble.
    assemble {
        dependsOn(installDist)
    }

    withType<Test> {
        useJUnitPlatform()
    }
}
