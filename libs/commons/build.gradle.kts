import uk.gov.justice.digital.hmpps.extensions.ClassPathExtension

dependencies {
    api(libs.bundles.telemetry)
    compileOnly("org.springframework.boot:spring-boot-starter-data-jpa")
    compileOnly("org.springframework.boot:spring-boot-starter-data-ldap")
    compileOnly("org.hibernate.models:hibernate-models")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.eclipse.jetty:jetty-client")
    implementation("tools.jackson.module:jackson-module-kotlin")
    implementation(libs.flipt) {
        exclude("org.apache.httpcomponents", "httpclient")
    }

    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa")
    testImplementation("org.springframework.boot:spring-boot-starter-data-ldap")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.hibernate.models:hibernate-models")
    testImplementation(libs.bundles.mockito)
}

configure<ClassPathExtension> {
    jacocoExclusions = listOf(
        "**/exception/**",
        "**/config/**",
        "**/logging/**"
    )
}
