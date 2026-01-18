// orchestrator 모듈: VoIP Push 발송, 콜 상태 관리

dependencies {
    implementation(project(":common"))

    // Spring Web
    implementation("org.springframework.boot:spring-boot-starter-web")

    // APNs Push
    implementation("com.eatthepath:pushy:0.15.4")

    // Database (선택)
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    runtimeOnly("com.h2database:h2")
    // runtimeOnly("org.postgresql:postgresql")

    // Validation
    implementation("org.springframework.boot:spring-boot-starter-validation")
}
