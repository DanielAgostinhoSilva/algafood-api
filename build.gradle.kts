plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.spring") version "2.4.21"
    kotlin("plugin.jpa") version "2.4.21"
    id("org.springframework.boot") version "4.2.0"
    id("io.spring.dependency-management") version "1.1.7"
    jacoco
}

group = "br.com.algawork"
version = "0.0.1-SNAPSHOT"
description = "algafood-api"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")
    // Envia os logs do Logback via OTLP. Não é gerenciado pelo BOM do Boot: manter
    // a versão alinhada ao opentelemetry-bom do Boot (2.34.x <-> SDK 1.68).
    implementation("io.opentelemetry.instrumentation:opentelemetry-logback-appender-1.0:2.34.0-alpha")
    // Spans das queries JDBC no trace (o Spring não instrumenta JDBC sozinho).
    // Não é gerenciado pelo BOM do Boot: a 2.3.x é a linha compatível com o Boot 4.
    implementation("net.ttddyy.observation:datasource-micrometer-spring-boot:2.3.1")
    // Atributos no padrão OpenTelemetry (db.query.text etc.) e o sanitize, que
    // troca literais do SQL por "?". É dependência opcional do starter acima.
    implementation("net.ttddyy.observation:datasource-micrometer-opentelemetry:2.3.1")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    // Desde o Flyway 10 o suporte a cada banco vem em módulo separado.
    implementation("org.flywaydb:flyway-mysql")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("tools.jackson.module:jackson-module-kotlin")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    runtimeOnly("com.mysql:mysql-connector-j")
    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    // Banco em memória só para os testes que sobem o contexto (perfil "test").
    testRuntimeOnly("com.h2database:h2")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("io.mockk:mockk:1.14.5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xemit-jvm-type-annotations")
    }
}

// O Hibernate precisa de entidades abertas (proxies lazy). O plugin.jpa já gera o
// construtor sem argumentos; o allOpen abre as classes e suas propriedades.
allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// Cobertura (padrão do time): LINE e INSTRUCTION = 100%,
// BRANCH/METHOD/CLASS/COMPLEXITY >= 90%. Verificada pela skill gen-tests
// (scripts/check-coverage.sh), que roda jacocoTestCoverageVerification.
val coverageExcludes = listOf<String>(
    // Válvula de exceção: só para classes tecnicamente impossíveis de cobrir
    // (ex.: código gerado). Formato: "br/com/algawork/algafood/**/Generated*".
)

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        csv.required = true
        html.required = true
        xml.required = false
    }
    classDirectories.setFrom(classDirectories.files.map { fileTree(it) { exclude(coverageExcludes) } })
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.jacocoTestReport)
    classDirectories.setFrom(classDirectories.files.map { fileTree(it) { exclude(coverageExcludes) } })
    violationRules {
        rule {
            limit { counter = "LINE"; minimum = "1.00".toBigDecimal() }
            limit { counter = "INSTRUCTION"; minimum = "1.00".toBigDecimal() }
            limit { counter = "BRANCH"; minimum = "0.90".toBigDecimal() }
            limit { counter = "METHOD"; minimum = "0.90".toBigDecimal() }
            limit { counter = "CLASS"; minimum = "0.90".toBigDecimal() }
            limit { counter = "COMPLEXITY"; minimum = "0.90".toBigDecimal() }
        }
    }
}
