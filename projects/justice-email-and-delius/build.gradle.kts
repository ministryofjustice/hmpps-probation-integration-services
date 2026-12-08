import uk.gov.justice.digital.hmpps.extensions.ClassPathExtension

apply(plugin = "com.google.cloud.tools.jib")

dependencies {
    implementation(project(":libs:audit"))
    implementation(project(":libs:commons"))
    implementation(project(":libs:messaging"))

    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-data-ldap")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation(libs.azure.identity)
    implementation(libs.microsoft.graph)
    implementation(libs.html2md)

    dev(project(":libs:dev-tools"))
    dev("com.unboundid:unboundid-ldapsdk")
    dev("com.h2database:h2")
    dev("org.testcontainers:testcontainers-oracle-free")

    runtimeOnly("com.oracle.database.jdbc:ojdbc11")

    constraints {
        runtimeOnly("com.google.guava:guava:33.7.2-jre") {
            because("SNYK-JAVA-COMGOOGLEGUAVA-20825054")
        }
        runtimeOnly("org.jsoup:jsoup:1.23.2") {
            because("SNYK-JAVA-ORGJSOUP-19233597")
        }
    }

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation(libs.bundles.mockito)
}

configure<ClassPathExtension> {
    jacocoExclusions = listOf(
        "**/config/**",
        "**/entity/**",
        "**/AppKt.class"
    )
}
